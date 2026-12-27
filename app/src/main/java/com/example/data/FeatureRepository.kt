package com.example.data

import android.content.Context
import com.example.R
import com.example.util.PreparedUploadFile
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/**
 * Dedicated repository for the academy expansion modules:
 * Checked Papers & AI Practice Loop, Online Home Tests, Admin Inbox,
 * Role-Split Leave Requests, Operable Timetable, Popups, and Usage Logs.
 * Always targets the project's named Firestore database.
 */
class FeatureRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Please sign in with Google to continue.")

    private inline fun <reified T> Query.observeList(path: String, ownerUid: String): Flow<List<T>> =
        snapshots()
            .map { snap -> snap.toObjects(T::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == ownerUid) {
                    handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                }
                throw error
            }

    // =========================================================================
    // 1. Practice Deadline Rule (Admin-controlled uniform fairness rule)
    // =========================================================================

    fun observePracticeRule(): Flow<PracticeDeadlineRule> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(PracticeDeadlineRule())
            return@flow
        }
        emitAll(
            db.collection("academyConfig").document("practiceRule").snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(PracticeDeadlineRule::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?: PracticeDeadlineRule()
                    } else PracticeDeadlineRule()
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    emit(PracticeDeadlineRule())
                }
        )
    }

    suspend fun savePracticeRule(
        mode: String,
        deadlineHours: Long,
        fixedDeadlineAt: Timestamp?,
        note: String,
        updatedByName: String
    ): Result<Unit> = runMutation("academyConfig/practiceRule", OperationType.UPDATE) {
        val uid = requireUserId()
        val data = mutableMapOf<String, Any>(
            "mode" to if (mode == "FIXED_DATE") "FIXED_DATE" else "RELATIVE_HOURS",
            "deadlineHours" to deadlineHours.coerceIn(1L, 720L),
            "note" to note.trim().take(240),
            "updatedByUid" to uid,
            "updatedByName" to updatedByName.trim().take(100),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (fixedDeadlineAt != null) data["fixedDeadlineAt"] = fixedDeadlineAt
        db.collection("academyConfig").document("practiceRule").set(data).await()
    }

    // =========================================================================
    // 2. Checked Papers & AI Practice Loop
    // =========================================================================

    fun observeAllCheckedPapers(): Flow<List<CheckedPaper>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(emptyList()); return@flow
        }
        emitAll(
            db.collection("checkedPapers")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .observeList("checkedPapers", uid)
        )
    }

    fun observeOwnCheckedPapers(ownerUid: String): Flow<List<CheckedPaper>> = flow {
        if (ownerUid.isBlank() || auth.currentUser?.uid != ownerUid) {
            emit(emptyList()); return@flow
        }
        emitAll(
            db.collection("checkedPapers")
                .whereEqualTo("studentOwnerUid", ownerUid)
                .observeList<CheckedPaper>("checkedPapers", ownerUid)
                .map { list -> list.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L } }
        )
    }

    suspend fun publishCheckedPaper(
        student: StudentRecord,
        testTitle: String,
        subject: String,
        examDate: String,
        marksObtained: Double,
        maxMarks: Double,
        teacherFeedback: String,
        questions: List<CheckedPaperQuestion>,
        practiceQuestions: List<PracticeQuestionItem>,
        uniformDeadlineAt: Timestamp?,
        authorName: String
    ): Result<String> = runMutation("checkedPapers", OperationType.CREATE) {
        val uid = requireUserId()
        val docRef = db.collection("checkedPapers").document()
        val safeMax = maxMarks.coerceAtLeast(1.0)
        val safeGot = marksObtained.coerceIn(0.0, safeMax)
        val pct = ((safeGot / safeMax) * 100.0).coerceIn(0.0, 100.0)
        val wrongCount = questions.count { it.needsPractice }.toLong()
        val status = if (practiceQuestions.isNotEmpty()) PracticeStatus.PENDING.name else PracticeStatus.NONE.name
        val data = mutableMapOf<String, Any>(
            "testTitle" to testTitle.trim().ifBlank { "Class Test" }.take(120),
            "subject" to subject.trim().ifBlank { "General" }.take(60),
            "board" to student.board,
            "grade" to student.gradeInt.toLong(),
            "stream" to student.stream,
            "branch" to student.branch,
            "batchId" to student.batchId,
            "studentId" to student.id,
            "studentOwnerUid" to student.ownerUid,
            "studentName" to student.fullName.take(100),
            "rollNumber" to student.rollNumber.take(30),
            "examDate" to if (AcademyFormat.isValidIsoDate(examDate)) examDate else AcademyFormat.todayIso(),
            "marksObtained" to safeGot,
            "maxMarks" to safeMax,
            "percentage" to pct,
            "gradeLabel" to AcademyFormat.computeGradeLabel(pct),
            "teacherFeedback" to teacherFeedback.trim().take(1500),
            "questionsJson" to FeatureCodec.encodeCheckedQuestions(questions).take(45_000),
            "wrongCount" to wrongCount,
            "practiceQuestionsJson" to FeatureCodec.encodePracticeQuestions(practiceQuestions).take(45_000),
            "practiceCount" to practiceQuestions.size.toLong(),
            "practiceStatus" to status,
            "practicePdfSizeBytes" to 0L,
            "practicePdfChunkCount" to 0L,
            "deadlineAlertSent" to false,
            "publishedByUid" to uid,
            "publishedByName" to authorName.trim().ifBlank { "Teacher" }.take(100),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (uniformDeadlineAt != null && practiceQuestions.isNotEmpty()) {
            data["practiceDeadlineAt"] = uniformDeadlineAt
        }
        docRef.set(data).await()
        // Notify student about checked paper + practice task
        runCatching {
            val alertMsg = if (practiceQuestions.isNotEmpty()) {
                "$subject paper checked (${pct.toInt()}%). ${practiceQuestions.size} AI practice questions assigned."
            } else {
                "$subject paper checked (${pct.toInt()}%). Great job — no practice mistakes found!"
            }
            db.collection("pushNotifications").document().set(
                mapOf(
                    "type" to PushAlertType.EXAM_ALERT.name,
                    "title" to "Paper Checked: ${testTitle.take(60)}",
                    "message" to alertMsg.take(1000),
                    "targetScope" to "STUDENT",
                    "targetStudentOwnerUid" to student.ownerUid,
                    "targetStudentId" to student.id,
                    "senderUid" to uid,
                    "senderName" to authorName.ifBlank { "Academy" }.take(100),
                    "status" to "QUEUED",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        docRef.id
    }

    suspend fun saveVerifiedPracticePdf(
        paper: CheckedPaper,
        upload: PreparedUploadFile,
        passed: Boolean,
        aiSummary: String
    ): Result<Unit> = runMutation("checkedPapers/${paper.id}", OperationType.UPDATE) {
        val uid = requireUserId()
        val docRef = db.collection("checkedPapers").document(paper.id)
        // Store PDF chunks cleanly inside checkedPapers/{paperId}/practiceChunks
        val existingChunks = runCatching { docRef.collection("practiceChunks").get().await().documents }.getOrDefault(emptyList())
        existingChunks.forEach { runCatching { it.reference.delete().await() } }
        upload.chunks.forEachIndexed { idx, chunk ->
            docRef.collection("practiceChunks").document("chunk_$idx").set(
                mapOf(
                    "index" to idx.toLong(),
                    "data" to chunk,
                    "ownerUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        val nextStatus = if (passed) PracticeStatus.COMPLETED.name else PracticeStatus.NEEDS_RETRY.name
        val updateMap = mutableMapOf<String, Any>(
            "practicePdfName" to upload.fileName.take(150),
            "practicePdfSizeBytes" to upload.sizeBytes,
            "practicePdfChunkCount" to upload.chunks.size.toLong(),
            "practiceStatus" to nextStatus,
            "aiVerificationSummary" to aiSummary.trim().take(1500),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (passed) {
            updateMap["aiVerifiedAt"] = FieldValue.serverTimestamp()
        }
        docRef.update(updateMap).await()

        if (passed) {
            runCatching {
                createAdminInboxItemInternal(
                    docId = "practice_done_${paper.id}",
                    type = AdminInboxType.PRACTICE_COMPLETED,
                    severity = AdminInboxSeverity.INFO,
                    title = "Practice Verified: ${paper.studentName}",
                    message = "${paper.studentName} completed all ${paper.practiceCount} AI practice questions for ${paper.testTitle} (${paper.subject}). AI verified PDF: ${upload.fileName}.",
                    studentId = paper.studentId,
                    studentOwnerUid = paper.studentOwnerUid,
                    studentName = paper.studentName,
                    branch = paper.branch,
                    referenceId = paper.id,
                    createdByUid = uid
                )
            }
        }
    }

    suspend fun flagMissedPracticeDeadline(paper: CheckedPaper): Result<Unit> =
        runMutation("checkedPapers/${paper.id}", OperationType.UPDATE) {
            val uid = requireUserId()
            if (paper.deadlineAlertSent || paper.practiceStatusEnum == PracticeStatus.COMPLETED) return@runMutation
            val docRef = db.collection("checkedPapers").document(paper.id)
            docRef.update(
                mapOf(
                    "practiceStatus" to PracticeStatus.OVERDUE.name,
                    "deadlineAlertSent" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            createAdminInboxItemInternal(
                docId = "practice_missed_${paper.id}",
                type = AdminInboxType.MISSED_PRACTICE_DEADLINE,
                severity = AdminInboxSeverity.CRITICAL,
                title = "Missed Practice Deadline: ${paper.studentName}",
                message = "${paper.studentName} did not submit AI-verified practice work (${paper.practiceCount} questions) for ${paper.testTitle} (${paper.subject}) before ${FeatureFormat.formatDateTime(paper.practiceDeadlineAt)}.",
                studentId = paper.studentId,
                studentOwnerUid = paper.studentOwnerUid,
                studentName = paper.studentName,
                branch = paper.branch,
                referenceId = paper.id,
                createdByUid = uid
            )
        }

    suspend fun downloadPracticePdfBytes(paperId: String, chunkCount: Int): Result<ByteArray> =
        runMutation("checkedPapers/$paperId/practiceChunks", OperationType.GET) {
            requireUserId()
            val snap = db.collection("checkedPapers").document(paperId)
                .collection("practiceChunks")
                .orderBy("index", Query.Direction.ASCENDING)
                .get()
                .await()
            val joined = snap.documents.take(chunkCount.coerceAtLeast(1))
                .joinToString(separator = "") { it.getString("data").orEmpty() }
            android.util.Base64.decode(joined, android.util.Base64.DEFAULT)
        }

    // =========================================================================
    // 3. Take Tests from Home (Remote Online Tests)
    // =========================================================================

    fun observeOnlineTests(): Flow<List<OnlineTest>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) { emit(emptyList()); return@flow }
        emitAll(
            db.collection("onlineTests")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .observeList("onlineTests", uid)
        )
    }

    fun observeAllOnlineTestSubmissions(): Flow<List<OnlineTestSubmission>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) { emit(emptyList()); return@flow }
        emitAll(
            db.collection("onlineTestSubmissions")
                .orderBy("submittedAt", Query.Direction.DESCENDING)
                .observeList("onlineTestSubmissions", uid)
        )
    }

    fun observeOwnOnlineTestSubmissions(ownerUid: String): Flow<List<OnlineTestSubmission>> = flow {
        if (ownerUid.isBlank() || auth.currentUser?.uid != ownerUid) {
            emit(emptyList()); return@flow
        }
        emitAll(
            db.collection("onlineTestSubmissions")
                .whereEqualTo("studentOwnerUid", ownerUid)
                .observeList("onlineTestSubmissions", ownerUid)
        )
    }

    suspend fun createOnlineTest(
        title: String,
        subject: String,
        instructions: String,
        board: AcademicBoard,
        grade: Int,
        stream: AcademicStream,
        branch: String,
        durationMinutes: Int,
        dueAt: Timestamp,
        questions: List<OnlineTestQuestion>,
        authorName: String,
        targetStreamOverride: String? = null,
        targetStreams: List<String> = emptyList()
    ): Result<Unit> = runMutation("onlineTests", OperationType.CREATE) {
        val uid = requireUserId()
        require(questions.isNotEmpty()) { "Add at least one question." }
        val totalMarks = questions.sumOf { it.marks }.coerceAtLeast(1.0)
        val safeStream = if (grade in 6..10) {
            AcademicStream.FOUNDATION.name
        } else {
            targetStreamOverride?.takeIf { it.isNotBlank() } ?: stream.name
        }
        val payload = mutableMapOf<String, Any>(
            "title" to title.trim().take(120),
            "subject" to subject.trim().take(60),
            "instructions" to instructions.trim().take(1200),
            "board" to board.name,
            "grade" to grade.coerceIn(6, 12).toLong(),
            "stream" to safeStream,
            "branch" to branch.ifBlank { "ALL" },
            "batchId" to "",
            "durationMinutes" to durationMinutes.coerceIn(5, 240).toLong(),
            "dueAt" to dueAt,
            "totalMarks" to totalMarks,
            "questionsJson" to FeatureCodec.encodeOnlineTestQuestions(questions).take(45_000),
            "questionCount" to questions.size.toLong(),
            "status" to "ACTIVE",
            "authorUid" to uid,
            "authorName" to authorName.trim().ifBlank { "Teacher" }.take(100),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (grade in 11..12 && targetStreams.isNotEmpty()) {
            payload["targetStreams"] = targetStreams
        }
        db.collection("onlineTests").document().set(payload).await()
    }

    suspend fun setOnlineTestStatus(testId: String, active: Boolean): Result<Unit> =
        runMutation("onlineTests/$testId", OperationType.UPDATE) {
            requireUserId()
            db.collection("onlineTests").document(testId).update(
                mapOf(
                    "status" to if (active) "ACTIVE" else "CLOSED",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun submitOnlineTest(
        test: OnlineTest,
        student: StudentRecord?,
        profile: UserProfile,
        answers: Map<String, String>,
        submitReason: String
    ): Result<Unit> = runMutation("onlineTestSubmissions", OperationType.CREATE) {
        val uid = requireUserId()
        val questions = test.parsedQuestions
        val maxMarks = questions.sumOf { it.marks }.coerceAtLeast(1.0)
        var autoScore = 0.0
        questions.forEach { q ->
            if (q.type == "MCQ") {
                val picked = answers[q.id]?.toIntOrNull()
                if (picked != null && picked == q.correctIndex) autoScore += q.marks
            }
        }
        val pct = ((autoScore / maxMarks) * 100.0).coerceIn(0.0, 100.0)
        val hasShortAnswer = questions.any { it.type == "SHORT_ANSWER" }
        val docId = "${test.id}_$uid"
        db.collection("onlineTestSubmissions").document(docId).set(
            mapOf(
                "testId" to test.id,
                "testTitle" to test.title.take(120),
                "subject" to test.subject.take(60),
                "studentId" to (student?.id ?: uid),
                "studentOwnerUid" to uid,
                "studentName" to (student?.fullName ?: profile.displayName).take(100),
                "rollNumber" to (student?.rollNumber ?: profile.rollNumber).take(30),
                "answersJson" to FeatureCodec.encodeStringMap(answers).take(25_000),
                "autoScore" to autoScore,
                "totalScore" to autoScore,
                "maxMarks" to maxMarks,
                "percentage" to pct,
                "status" to if (hasShortAnswer) "SUBMITTED" else "GRADED",
                "submitReason" to if (submitReason == "TIME_EXPIRED") "TIME_EXPIRED" else "MANUAL",
                "submittedAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun gradeOnlineTestSubmission(
        submissionId: String,
        totalScore: Double,
        maxMarks: Double,
        feedback: String
    ): Result<Unit> = runMutation("onlineTestSubmissions/$submissionId", OperationType.UPDATE) {
        requireUserId()
        val safeMax = maxMarks.coerceAtLeast(1.0)
        val safeScore = totalScore.coerceIn(0.0, safeMax)
        val pct = ((safeScore / safeMax) * 100.0).coerceIn(0.0, 100.0)
        db.collection("onlineTestSubmissions").document(submissionId).update(
            mapOf(
                "totalScore" to safeScore,
                "percentage" to pct,
                "status" to "GRADED",
                "teacherFeedback" to feedback.trim().take(500),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    // =========================================================================
    // 4. Admin Inbox (Centralized Alerts + Auto-Surfaced At-Risk Students)
    // =========================================================================

    fun observeAdminInbox(): Flow<List<AdminInboxItem>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) { emit(emptyList()); return@flow }
        emitAll(
            db.collection("adminInbox")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .observeList("adminInbox", uid)
        )
    }

    private suspend fun createAdminInboxItemInternal(
        docId: String,
        type: AdminInboxType,
        severity: AdminInboxSeverity,
        title: String,
        message: String,
        studentId: String,
        studentOwnerUid: String,
        studentName: String,
        branch: String,
        referenceId: String,
        createdByUid: String
    ) {
        val safeId = AcademyFormat.sanitizeId(docId).ifBlank { db.collection("adminInbox").document().id }
        val ref = db.collection("adminInbox").document(safeId)
        val existing = runCatching { ref.get().await() }.getOrNull()
        if (existing != null && existing.exists()) return
        ref.set(
            mapOf(
                "type" to type.name,
                "severity" to severity.name,
                "title" to title.trim().take(120),
                "message" to message.trim().take(1000),
                "studentId" to studentId.take(128),
                "studentOwnerUid" to studentOwnerUid.take(128),
                "studentName" to studentName.take(100),
                "branch" to branch.ifBlank { "ALL" },
                "referenceId" to referenceId.take(128),
                "resolved" to false,
                "createdByUid" to createdByUid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun surfaceAtRiskAlert(
        student: StudentRecord,
        severity: AdminInboxSeverity,
        reasonsSummary: String
    ): Result<Unit> = runMutation("adminInbox", OperationType.CREATE) {
        val uid = requireUserId()
        val todayTag = AcademyFormat.todayIso().replace("-", "")
        createAdminInboxItemInternal(
            docId = "at_risk_${student.id}_$todayTag",
            type = AdminInboxType.AT_RISK_STUDENT,
            severity = severity,
            title = "At-Risk Alert: ${student.fullName}",
            message = "${student.branchEnum.shortLabel} • ${student.boardEnum.shortLabel} ${student.gradeInt}th — $reasonsSummary",
            studentId = student.id,
            studentOwnerUid = student.ownerUid,
            studentName = student.fullName,
            branch = student.branch,
            referenceId = student.id,
            createdByUid = uid
        )
    }

    suspend fun postAdminInboxNote(
        title: String,
        message: String,
        severity: AdminInboxSeverity,
        studentName: String = "",
        branch: String = "ALL"
    ): Result<Unit> = runMutation("adminInbox", OperationType.CREATE) {
        val uid = requireUserId()
        val docRef = db.collection("adminInbox").document()
        docRef.set(
            mapOf(
                "type" to AdminInboxType.STUDENT_UPDATE.name,
                "severity" to severity.name,
                "title" to title.trim().take(120),
                "message" to message.trim().take(1000),
                "studentId" to "",
                "studentOwnerUid" to "",
                "studentName" to studentName.trim().take(100),
                "branch" to branch.ifBlank { "ALL" },
                "referenceId" to "",
                "resolved" to false,
                "createdByUid" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun setAdminInboxResolved(itemId: String, resolved: Boolean, resolverName: String): Result<Unit> =
        runMutation("adminInbox/$itemId", OperationType.UPDATE) {
            requireUserId()
            db.collection("adminInbox").document(itemId).update(
                mapOf(
                    "resolved" to resolved,
                    "resolvedByName" to if (resolved) resolverName.trim().take(100) else "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    // =========================================================================
    // 5. Role-Split Leave Management
    // =========================================================================

    fun observeAllLeaveRequests(): Flow<List<LeaveRequest>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) { emit(emptyList()); return@flow }
        emitAll(
            db.collection("leaveRequests")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .observeList("leaveRequests", uid)
        )
    }

    fun observeOwnLeaveRequests(ownerUid: String): Flow<List<LeaveRequest>> = flow {
        if (ownerUid.isBlank() || auth.currentUser?.uid != ownerUid) {
            emit(emptyList()); return@flow
        }
        emitAll(
            db.collection("leaveRequests")
                .whereEqualTo("applicantUid", ownerUid)
                .observeList<LeaveRequest>("leaveRequests", ownerUid)
                .map { list -> list.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L } }
        )
    }

    suspend fun submitLeaveRequest(
        profile: UserProfile,
        category: LeaveCategory,
        startDate: String,
        endDate: String,
        reason: String,
        childLabel: String = ""
    ): Result<Unit> = runMutation("leaveRequests", OperationType.CREATE) {
        val uid = requireUserId()
        val isParent = profile.roleEnum == UserRole.PARENT
        val effectiveCategory = if (profile.roleEnum == UserRole.STUDENT || isParent) {
            LeaveCategory.STUDENT_ADVANCE
        } else category
        val displayApplicant = if (isParent && childLabel.isNotBlank()) {
            "${childLabel.trim()} (via ${profile.displayName.ifBlank { "Parent" }})"
        } else {
            profile.displayName.ifBlank { "Member" }
        }
        val ref = db.collection("leaveRequests").document()
        ref.set(
            mapOf(
                "applicantUid" to uid,
                "applicantName" to displayApplicant.take(100),
                "applicantRole" to profile.role,
                "branch" to profile.branch,
                "category" to effectiveCategory.name,
                "startDate" to startDate,
                "endDate" to endDate,
                "reason" to reason.trim().take(1000),
                "status" to LeaveStatus.PENDING.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        runCatching {
            createAdminInboxItemInternal(
                docId = "leave_${ref.id}",
                type = AdminInboxType.LEAVE_REQUEST,
                severity = AdminInboxSeverity.INFO,
                title = "Leave Request: $displayApplicant".take(120),
                message = "${effectiveCategory.label} from ${FeatureFormat.formatShortDate(startDate)} to ${FeatureFormat.formatShortDate(endDate)} — ${reason.take(240)}",
                studentId = if (profile.roleEnum == UserRole.STUDENT) uid else "",
                studentOwnerUid = uid,
                studentName = displayApplicant.take(100),
                branch = profile.branch,
                referenceId = ref.id,
                createdByUid = uid
            )
        }
    }

    suspend fun reviewLeaveRequest(
        requestId: String,
        status: LeaveStatus,
        reviewerNote: String,
        reviewerName: String,
        category: LeaveCategory? = null
    ): Result<Unit> = runMutation("leaveRequests/$requestId", OperationType.UPDATE) {
        val uid = requireUserId()
        val updates = mutableMapOf<String, Any>(
            "status" to status.name,
            "reviewerNote" to reviewerNote.trim().take(500),
            "reviewedByUid" to uid,
            "reviewedByName" to reviewerName.trim().take(100),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (category != null) updates["category"] = category.name
        db.collection("leaveRequests").document(requestId).update(updates).await()
    }

    // =========================================================================
    // 6. Operable Class Timetable (Admin write, Students/Teachers read-only)
    // =========================================================================

    fun observeTimetableSlots(): Flow<List<TimetableSlot>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) { emit(emptyList()); return@flow }
        emitAll(
            db.collection("timetableSlots")
                .observeList<TimetableSlot>("timetableSlots", uid)
                .map { list ->
                    list.sortedWith(compareBy({ it.dayEnum.order }, { it.sortMinutes }))
                }
        )
    }

    suspend fun upsertTimetableSlot(
        slotId: String?,
        day: DayOfWeekSlot,
        startTime: String,
        endTime: String,
        subject: String,
        teacherName: String,
        room: String,
        board: AcademicBoard,
        grade: Int,
        stream: AcademicStream,
        branch: AcademyBranch,
        notes: String,
        targetStreamOverride: String? = null,
        targetStreams: List<String> = emptyList()
    ): Result<Unit> = runMutation("timetableSlots", if (slotId == null) OperationType.CREATE else OperationType.UPDATE) {
        val uid = requireUserId()
        val sortMin = FeatureFormat.parseSortMinutes(startTime)
        val safeStream = if (grade in 6..10) {
            AcademicStream.FOUNDATION.name
        } else {
            targetStreamOverride?.takeIf { it.isNotBlank() } ?: stream.name
        }
        val payload = mutableMapOf<String, Any>(
            "day" to day.name,
            "startTime" to startTime.trim().take(20),
            "endTime" to endTime.trim().take(20),
            "sortMinutes" to sortMin,
            "subject" to subject.trim().take(60),
            "teacherName" to teacherName.trim().take(100),
            "room" to room.trim().take(40),
            "board" to board.name,
            "grade" to grade.coerceIn(6, 12).toLong(),
            "stream" to safeStream,
            "branch" to branch.name,
            "batchId" to "",
            "notes" to notes.trim().take(240),
            "updatedByUid" to uid,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (grade in 11..12 && targetStreams.isNotEmpty()) {
            payload["targetStreams"] = targetStreams
        }
        if (slotId.isNullOrBlank()) {
            db.collection("timetableSlots").document().set(
                payload + ("createdAt" to FieldValue.serverTimestamp())
            ).await()
        } else {
            db.collection("timetableSlots").document(slotId).update(payload).await()
        }
    }

    suspend fun deleteTimetableSlot(slotId: String): Result<Unit> =
        runMutation("timetableSlots/$slotId", OperationType.DELETE) {
            requireUserId()
            db.collection("timetableSlots").document(slotId).delete().await()
        }

    // =========================================================================
    // 7. Admin Advertisement, Event & Announcement Popups
    // =========================================================================

    fun observePopups(): Flow<List<AcademyPopup>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) { emit(emptyList()); return@flow }
        emitAll(
            db.collection("academyPopups")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .observeList("academyPopups", uid)
        )
    }

    suspend fun savePopup(
        popupId: String?,
        kind: PopupKind,
        title: String,
        message: String,
        imageUrl: String,
        ctaLabel: String,
        ctaUrl: String,
        audience: PopupAudience,
        frequency: PopupFrequency,
        active: Boolean,
        expiresAt: Timestamp?,
        authorName: String,
        targetGrade: Int = 0,
        targetStream: String = "ALL",
        targetStreams: List<String> = emptyList()
    ): Result<Unit> = runMutation("academyPopups", if (popupId == null) OperationType.CREATE else OperationType.UPDATE) {
        val uid = requireUserId()
        val data = mutableMapOf<String, Any>(
            "kind" to kind.name,
            "title" to title.trim().take(120),
            "message" to message.trim().take(1500),
            "imageUrl" to imageUrl.trim().take(500),
            "ctaLabel" to ctaLabel.trim().take(50),
            "ctaUrl" to ctaUrl.trim().take(500),
            "audience" to audience.name,
            "targetGrade" to targetGrade.toLong(),
            "targetStream" to (if (targetGrade in 11..12) targetStream.ifBlank { "ALL" } else "ALL"),
            "frequency" to frequency.name,
            "active" to active,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (targetGrade in 11..12 && targetStreams.isNotEmpty()) {
            data["targetStreams"] = targetStreams
        }
        if (expiresAt != null) data["expiresAt"] = expiresAt
        if (popupId.isNullOrBlank()) {
            data["createdByUid"] = uid
            data["createdByName"] = authorName.trim().ifBlank { "Admin" }.take(100)
            data["createdAt"] = FieldValue.serverTimestamp()
            db.collection("academyPopups").document().set(data).await()
        } else {
            db.collection("academyPopups").document(popupId).update(data).await()
        }
    }

    suspend fun setPopupActive(popupId: String, active: Boolean): Result<Unit> =
        runMutation("academyPopups/$popupId", OperationType.UPDATE) {
            requireUserId()
            db.collection("academyPopups").document(popupId).update(
                mapOf("active" to active, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
        }

    suspend fun deletePopup(popupId: String): Result<Unit> =
        runMutation("academyPopups/$popupId", OperationType.DELETE) {
            requireUserId()
            db.collection("academyPopups").document(popupId).delete().await()
        }

    // =========================================================================
    // 8. Usage Monitoring Dashboard Logs
    // =========================================================================

    fun observeUsageLogs(limitCount: Long = 200L): Flow<List<UsageLogEntry>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) { emit(emptyList()); return@flow }
        emitAll(
            db.collection("usageLogs")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(limitCount)
                .observeList("usageLogs", uid)
        )
    }

    suspend fun logUsageEvent(
        profile: UserProfile,
        featureKey: String,
        actionLabel: String
    ): Result<Unit> = runMutation("usageLogs", OperationType.CREATE) {
        val uid = auth.currentUser?.uid ?: return@runMutation
        db.collection("usageLogs").document().set(
            mapOf(
                "userUid" to uid,
                "userName" to profile.displayName.ifBlank { "User" }.take(100),
                "userRole" to profile.role,
                "featureKey" to featureKey.trim().uppercase().take(40),
                "actionLabel" to actionLabel.trim().take(120),
                "branch" to profile.branch,
                "platform" to "android",
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    // =========================================================================
    // 9. Fee Installment Plans & Scheduled Reminders
    // =========================================================================

    fun observeAllFeeInstallments(): Flow<List<FeeInstallment>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) { emit(emptyList()); return@flow }
        emitAll(
            db.collection("feeInstallments")
                .observeList<FeeInstallment>("feeInstallments", uid)
                .map { list -> list.sortedBy { it.dueDate } }
        )
    }

    fun observeOwnFeeInstallments(ownerUid: String): Flow<List<FeeInstallment>> = flow {
        if (ownerUid.isBlank()) { emit(emptyList()); return@flow }
        emitAll(
            db.collection("feeInstallments")
                .whereEqualTo("studentOwnerUid", ownerUid)
                .observeList<FeeInstallment>("feeInstallments", auth.currentUser?.uid.orEmpty())
                .map { list -> list.sortedBy { it.dueDate } }
        )
    }

    suspend fun createInstallmentPlan(
        student: StudentRecord,
        installmentCount: Int,
        firstDueDate: String,
        intervalDays: Int,
        reminderDaysBefore: Long
    ): Result<Int> = runMutation("feeInstallments", OperationType.CREATE) {
        val uid = requireUserId()
        val count = installmentCount.coerceIn(1, 12)
        val total = student.pendingFee.coerceAtLeast(0L)
        if (total <= 0L) throw IllegalStateException("No pending fee balance to split into installments.")
        val baseAmount = total / count
        val remainder = total - (baseAmount * count)
        val fmt = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
        val cal = java.util.Calendar.getInstance()
        val parsedStart = runCatching { fmt.parse(firstDueDate) }.getOrNull()
        if (parsedStart != null) cal.time = parsedStart
        val safeInterval = intervalDays.coerceIn(7, 180)
        val safeReminder = reminderDaysBefore.coerceIn(0L, 30L)
        val batch = db.batch()
        for (i in 0 until count) {
            if (i > 0) cal.add(java.util.Calendar.DAY_OF_YEAR, safeInterval)
            val amt = if (i == count - 1) baseAmount + remainder else baseAmount
            if (amt <= 0L) continue
            val docRef = db.collection("feeInstallments").document()
            batch.set(
                docRef,
                mapOf(
                    "studentId" to student.id,
                    "studentOwnerUid" to student.ownerUid,
                    "studentName" to student.fullName.take(100),
                    "branch" to student.branch,
                    "title" to "Installment ${i + 1} of $count",
                    "amountInr" to amt,
                    "dueDate" to fmt.format(cal.time),
                    "status" to "PENDING",
                    "reminderDaysBefore" to safeReminder,
                    "createdByUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }
        batch.commit().await()
        count
    }

    suspend fun markInstallmentPaid(
        installment: FeeInstallment,
        receiptNumber: String = ""
    ): Result<Unit> = runMutation("feeInstallments/${installment.id}", OperationType.UPDATE) {
        requireUserId()
        val updates = mutableMapOf<String, Any>(
            "status" to "PAID",
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (receiptNumber.isNotBlank()) updates["paidReceiptNumber"] = receiptNumber.take(40)
        db.collection("feeInstallments").document(installment.id).update(updates).await()
    }

    suspend fun deleteFeeInstallment(installmentId: String): Result<Unit> =
        runMutation("feeInstallments/$installmentId", OperationType.DELETE) {
            requireUserId()
            db.collection("feeInstallments").document(installmentId).delete().await()
        }

    suspend fun sendInstallmentReminder(
        installment: FeeInstallment,
        senderName: String,
        parentOwnerUid: String = ""
    ): Result<Unit> = runMutation("pushNotifications", OperationType.CREATE) {
        val uid = requireUserId()
        val overdue = installment.isOverdueNow
        val statusText = if (overdue) "OVERDUE" else "due on ${installment.dueDate}"
        val title = if (overdue) "Overdue Fee: ${installment.title}" else "Fee Reminder: ${installment.title}"
        val msg = "Reminder for ${installment.studentName}: ${AcademyFormat.formatInr(installment.amountInr)} (${installment.title}) is $statusText."
        db.collection("pushNotifications").document().set(
            mapOf(
                "type" to PushAlertType.FEE_REMINDER.name,
                "title" to title.take(80),
                "message" to msg.take(1000),
                "targetScope" to "STUDENT",
                "targetStudentOwnerUid" to installment.studentOwnerUid,
                "targetStudentId" to installment.studentId,
                "senderUid" to uid,
                "senderName" to senderName.ifBlank { "Academy" }.take(100),
                "status" to "QUEUED",
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
        if (parentOwnerUid.isNotBlank()) {
            runCatching {
                db.collection("pushNotifications").document().set(
                    mapOf(
                        "type" to PushAlertType.FEE_REMINDER.name,
                        "title" to title.take(80),
                        "message" to msg.take(1000),
                        "targetScope" to "PARENT",
                        "targetParentUid" to parentOwnerUid,
                        "targetStudentOwnerUid" to installment.studentOwnerUid,
                        "targetStudentId" to installment.studentId,
                        "senderUid" to uid,
                        "senderName" to senderName.ifBlank { "Academy" }.take(100),
                        "status" to "QUEUED",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }
        val nextStatus = if (overdue) "OVERDUE" else "PENDING"
        db.collection("feeInstallments").document(installment.id).update(
            mapOf(
                "status" to nextStatus,
                "lastReminderSentAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    // =========================================================================
    // 10. One-Tap Parent Invite Codes
    // =========================================================================

    fun observeParentInviteCodes(): Flow<List<ParentInviteCode>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) { emit(emptyList()); return@flow }
        emitAll(
            db.collection("parentInviteCodes")
                .observeList<ParentInviteCode>("parentInviteCodes", uid)
                .map { list -> list.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L } }
        )
    }

    suspend fun generateParentInviteCode(student: StudentRecord): Result<String> =
        runMutation("parentInviteCodes", OperationType.CREATE) {
            val uid = requireUserId()
            val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
            val rnd = java.security.SecureRandom()
            val code = (1..6).map { alphabet[rnd.nextInt(alphabet.length)] }.joinToString("")
            val expiresAt = Timestamp(java.util.Date(System.currentTimeMillis() + 7L * 86_400_000L))
            db.collection("parentInviteCodes").document(code).set(
                mapOf(
                    "code" to code,
                    "studentId" to student.id,
                    "studentOwnerUid" to student.ownerUid,
                    "studentName" to student.fullName.take(100),
                    "branch" to student.branch,
                    "used" to false,
                    "createdByUid" to uid,
                    "expiresAt" to expiresAt,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            code
        }

    suspend fun redeemParentInviteCode(profile: UserProfile, rawCode: String): Result<String> =
        runMutation("parentInviteCodes", OperationType.UPDATE) {
            val uid = requireUserId()
            val code = rawCode.trim().uppercase().replace(Regex("[^A-Z0-9]"), "")
            if (code.length < 6 || code.length > 10) {
                throw IllegalArgumentException("Enter the 6-character invite code shared by the academy.")
            }
            val codeRef = db.collection("parentInviteCodes").document(code)
            val snap = codeRef.get().await()
            if (!snap.exists()) {
                throw IllegalArgumentException("Invite code not found. Please double-check the code.")
            }
            val used = snap.getBoolean("used") == true
            if (used) {
                throw IllegalStateException("This invite code has already been used.")
            }
            val exp = snap.getTimestamp("expiresAt")
            if (exp != null && exp.toDate().time < System.currentTimeMillis()) {
                throw IllegalStateException("This invite code has expired. Ask the academy for a new code.")
            }
            val studentId = snap.getString("studentId").orEmpty()
            val studentOwnerUid = snap.getString("studentOwnerUid").orEmpty()
            val studentName = snap.getString("studentName").orEmpty().ifBlank { "Student" }
            if (studentId.isBlank() || studentOwnerUid.isBlank()) {
                throw IllegalStateException("Invite code is incomplete. Contact the academy.")
            }
            val email = auth.currentUser?.email.orEmpty().ifBlank { profile.email }
            val batch = db.batch()
            batch.update(
                codeRef,
                mapOf(
                    "used" to true,
                    "usedByUid" to uid,
                    "usedByEmail" to email.take(150),
                    "usedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("students").document(studentId),
                mapOf(
                    "parentOwnerUid" to uid,
                    "parentEmail" to email.take(150),
                    "lastInviteCodeUsed" to code,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "linkedStudentIds" to FieldValue.arrayUnion(studentId),
                    "linkedStudentOwnerUids" to FieldValue.arrayUnion(studentOwnerUid),
                    "pendingInviteCode" to code,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            studentName
        }

    private suspend fun <T> runMutation(
        path: String,
        op: OperationType,
        block: suspend () -> T
    ): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, op, path)
        Result.failure(e)
    }
}
