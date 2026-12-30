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
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.math.roundToLong

class AcademyRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Please sign in with Google to continue.")
    }

    private inline fun <reified T> Query.observeList(path: String, ownerUid: String): Flow<List<T>> =
        snapshots()
            .map { snap ->
                snap.toObjects(T::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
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

    // --- User Profile ---

    fun observeUserProfile(uid: String): Flow<UserProfile?> = flow {
        if (uid.isBlank() || auth.currentUser?.uid != uid) {
            emit(null)
            return@flow
        }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid).snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveTeacherProfile(
        fullName: String,
        phone: String,
        subjects: String,
        branches: List<AcademyBranch> = listOf(AcademyBranch.GGC),
        isUpdate: Boolean,
        isApprovedAdmin: Boolean = false
    ): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val trimmedName = fullName.trim()
            require(trimmedName.length in 2..100) { "Full name must be 2 to 100 characters." }
            val normalizedBranches = branches.distinct().ifEmpty { listOf(AcademyBranch.GGC) }
            val primaryBranch = normalizedBranches.first()

            val docRef = db.collection("users").document(uid)
            val data = mutableMapOf<String, Any>(
                "displayName" to trimmedName,
                "email" to (auth.currentUser?.email ?: "").take(150),
                "subjects" to subjects.trim().take(200),
                "branch" to primaryBranch.name,
                "branches" to normalizedBranches.map { it.name },
                "profileComplete" to true,
                "alertsEnabled" to true,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (phone.isNotBlank()) data["studentPhone"] = phone.trim().take(20)

            if (isUpdate) {
                docRef.update(data).await()
            } else {
                val isAdmin = isApprovedAdmin || (
                    AcademyFormat.isPrimaryAdminEmail(auth.currentUser?.email) &&
                        (auth.currentUser?.isEmailVerified == true)
                    )
                data["uid"] = uid
                data["role"] = UserRole.TEACHER.name
                data["roleStatus"] = if (isAdmin) RoleStatus.APPROVED.name else RoleStatus.PENDING.name
                data["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(data).await()
            }
            val shouldPublishDirectory = if (isUpdate) {
                val roleStatus = runCatching { docRef.get().await().getString("roleStatus") }.getOrNull()
                roleStatus == RoleStatus.APPROVED.name || isApprovedAdmin
            } else {
                data["roleStatus"] == RoleStatus.APPROVED.name
            }
            if (shouldPublishDirectory) {
                runCatching {
                    syncFacultyDirectoryEntry(
                        uid = uid,
                        displayName = trimmedName,
                        subjects = subjects.trim().take(200),
                        branches = normalizedBranches,
                        active = true
                    )
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isUpdate) OperationType.UPDATE else OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveStudentProfileAndEnrollment(
        fullName: String,
        studentPhone: String,
        parentPhone: String,
        parentName: String,
        address: String,
        board: AcademicBoard,
        grade: Int,
        stream: AcademicStream,
        branch: AcademyBranch = AcademyBranch.GGC,
        rollNumber: String,
        batchId: String,
        isUpdate: Boolean
    ): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val cleanName = fullName.trim()
            val cleanStudentPhone = studentPhone.filter { it.isDigit() }
            val cleanParentPhone = parentPhone.filter { it.isDigit() }
            val cleanAddress = address.trim()

            require(cleanName.length in 2..100) { "Please enter your full name (2–100 characters)." }
            require(cleanStudentPhone.length in 10..15) { "Enter a valid 10-digit student mobile number." }
            require(cleanParentPhone.length in 10..15) { "Enter a valid 10-digit parent mobile number." }
            require(cleanAddress.length in 10..400) { "Please enter your complete residential address (min 10 characters)." }
            require(grade in 6..12) { "Grade must be between 6 and 12." }

            val userRef = db.collection("users").document(uid)
            val studentRef = db.collection("students").document(uid)
            val batch = db.batch()

            val userData = mutableMapOf<String, Any>(
                "displayName" to cleanName,
                "email" to (auth.currentUser?.email ?: "").take(150),
                "studentPhone" to cleanStudentPhone,
                "parentPhone" to cleanParentPhone,
                "address" to cleanAddress,
                "board" to board.name,
                "grade" to grade,
                "stream" to stream.name,
                "branch" to branch.name,
                "rollNumber" to rollNumber.trim().take(30),
                "profileComplete" to true,
                "alertsEnabled" to true,
                "updatedAt" to FieldValue.serverTimestamp()
            )

            if (isUpdate) {
                batch.update(userRef, userData)
            } else {
                userData["uid"] = uid
                userData["role"] = UserRole.STUDENT.name
                userData["roleStatus"] = RoleStatus.APPROVED.name
                userData["createdAt"] = FieldValue.serverTimestamp()
                batch.set(userRef, userData)
            }

            val existingStudent = studentRef.get().await()
            val studentData = mutableMapOf<String, Any>(
                "fullName" to cleanName,
                "rollNumber" to rollNumber.trim().take(30),
                "board" to board.name,
                "grade" to grade,
                "stream" to stream.name,
                "branch" to branch.name,
                "batchId" to batchId.trim().take(128),
                "studentPhone" to cleanStudentPhone,
                "parentName" to parentName.trim().take(100),
                "parentPhone" to cleanParentPhone,
                "address" to cleanAddress,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existingStudent.exists()) {
                batch.update(studentRef, studentData)
            } else {
                studentData["ownerUid"] = uid
                studentData["totalAnnualFee"] = 0L
                studentData["paidFee"] = 0L
                studentData["feeStatus"] = FeeStatus.PENDING.name
                studentData["attendancePresent"] = 0L
                studentData["attendanceTotal"] = 0L
                studentData["createdAt"] = FieldValue.serverTimestamp()
                batch.set(studentRef, studentData)
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateAlertsEnabled(enabled: Boolean): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            db.collection("users").document(uid).update(
                mapOf(
                    "alertsEnabled" to enabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeTeacherRequests(): Flow<List<UserProfile>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("users")
                .whereEqualTo("role", UserRole.TEACHER.name)
                .observeList("users", uid)
        )
    }

    suspend fun updateTeacherRoleStatus(targetUid: String, status: RoleStatus): Result<Unit> {
        val path = "users/$targetUid"
        return try {
            requireUserId()
            val userRef = db.collection("users").document(targetUid)
            userRef.update(
                mapOf(
                    "roleStatus" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            runCatching {
                val snap = userRef.get().await()
                val name = snap.getString("displayName").orEmpty().trim()
                if (name.length >= 2) {
                    val primaryBranch = AcademyBranch.fromRaw(snap.getString("branch"))
                    val parsedBranches = (snap.get("branches") as? List<*>)
                        ?.mapNotNull { raw ->
                            val s = raw as? String ?: return@mapNotNull null
                            AcademyBranch.entries.firstOrNull { it.name.equals(s, ignoreCase = true) }
                        }
                        ?.distinct()
                        ?.takeIf { it.isNotEmpty() }
                        ?: listOf(primaryBranch)
                    syncFacultyDirectoryEntry(
                        uid = targetUid,
                        displayName = name,
                        subjects = snap.getString("subjects").orEmpty(),
                        branches = parsedBranches,
                        active = (status == RoleStatus.APPROVED)
                    )
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Batches ---

    fun observeBatches(): Flow<List<AcademyBatch>> = flow {
        val uid = requireUserId()
        emitAll(db.collection("batches").observeList("batches", uid))
    }

    suspend fun seedAcademyBatches(): Result<Int> {
        val path = "batches"
        return try {
            val uid = requireUserId()
            val templates = listOf(
                Triple("class_6_cbse", "Class 6 Foundation • CBSE", Triple(AcademicBoard.CBSE, 6, AcademicStream.FOUNDATION)),
                Triple("class_7_icse", "Class 7 Foundation • ICSE", Triple(AcademicBoard.ICSE_ISC, 7, AcademicStream.FOUNDATION)),
                Triple("class_8_gseb", "Class 8 Foundation • GSEB", Triple(AcademicBoard.GSEB, 8, AcademicStream.FOUNDATION)),
                Triple("class_9_cbse", "Class 9 Foundation • CBSE", Triple(AcademicBoard.CBSE, 9, AcademicStream.FOUNDATION)),
                Triple("class_10_cbse", "Class 10 Boards • CBSE", Triple(AcademicBoard.CBSE, 10, AcademicStream.FOUNDATION)),
                Triple("class_10_icse", "Class 10 Boards • ICSE", Triple(AcademicBoard.ICSE_ISC, 10, AcademicStream.FOUNDATION)),
                Triple("class_10_gseb", "Class 10 Boards • GSEB", Triple(AcademicBoard.GSEB, 10, AcademicStream.FOUNDATION)),
                Triple("class_10_ib", "Class 10 MYP • IB", Triple(AcademicBoard.IB, 10, AcademicStream.FOUNDATION)),
                Triple("class_11_sci_cbse", "Class 11 Science • CBSE", Triple(AcademicBoard.CBSE, 11, AcademicStream.SCIENCE)),
                Triple("class_11_sci_gseb", "Class 11 Science • GSEB", Triple(AcademicBoard.GSEB, 11, AcademicStream.SCIENCE)),
                Triple("class_11_com_gseb", "Class 11 Commerce • GSEB", Triple(AcademicBoard.GSEB, 11, AcademicStream.COMMERCE)),
                Triple("class_11_com_isc", "Class 11 Commerce • ISC", Triple(AcademicBoard.ICSE_ISC, 11, AcademicStream.COMMERCE)),
                Triple("class_11_hum_ib", "Class 11 Humanities • IB DP", Triple(AcademicBoard.IB, 11, AcademicStream.HUMANITIES)),
                Triple("class_12_sci_cbse", "Class 12 Science • CBSE", Triple(AcademicBoard.CBSE, 12, AcademicStream.SCIENCE)),
                Triple("class_12_sci_gseb", "Class 12 Science • GSEB", Triple(AcademicBoard.GSEB, 12, AcademicStream.SCIENCE)),
                Triple("class_12_com_cbse", "Class 12 Commerce • CBSE", Triple(AcademicBoard.CBSE, 12, AcademicStream.COMMERCE)),
                Triple("class_12_com_gseb", "Class 12 Commerce • GSEB", Triple(AcademicBoard.GSEB, 12, AcademicStream.COMMERCE)),
                Triple("class_12_com_isc", "Class 12 Commerce • ISC", Triple(AcademicBoard.ICSE_ISC, 12, AcademicStream.COMMERCE)),
                Triple("class_12_hum_ib", "Class 12 Humanities • IB DP", Triple(AcademicBoard.IB, 12, AcademicStream.HUMANITIES))
            )

            val batch = db.batch()
            var createdCount = 0
            AcademyBranch.entries.forEach { branch ->
                templates.forEach { (baseId, baseName, meta) ->
                    val (board, grade, stream) = meta
                    val subjects = when (stream) {
                        AcademicStream.FOUNDATION -> "Maths, Science, English, Social Studies"
                        AcademicStream.SCIENCE -> "Physics, Chemistry, Maths / Biology"
                        AcademicStream.COMMERCE -> "Accountancy, Economics, Business Studies"
                        AcademicStream.HUMANITIES -> "History, Political Science, Psychology, English"
                    }
                    val schedule = when (branch) {
                        AcademyBranch.GOTA -> if (grade <= 9) "Mon–Fri • 3:30 PM – 5:00 PM" else "Mon–Sat • 5:15 PM – 7:15 PM"
                        AcademyBranch.NEW_RANIP -> if (grade <= 9) "Mon–Fri • 4:30 PM – 6:00 PM" else "Mon–Sat • 6:15 PM – 8:15 PM"
                        AcademyBranch.GGC -> if (grade <= 9) "Mon–Fri • 4:00 PM – 5:30 PM" else "Mon–Sat • 5:45 PM – 7:45 PM"
                    }
                    val docId = "${baseId}_${branch.name.lowercase()}"
                    val ref = db.collection("batches").document(docId)
                    batch.set(
                        ref,
                        mapOf(
                            "name" to "$baseName (${branch.shortLabel})",
                            "board" to board.name,
                            "grade" to grade,
                            "stream" to stream.name,
                            "branch" to branch.name,
                            "schedule" to schedule,
                            "subjects" to subjects,
                            "teacherUid" to uid,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    createdCount++
                }
            }
            batch.commit().await()
            Result.success(createdCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun createBatch(
        name: String,
        board: AcademicBoard,
        grade: Int,
        stream: AcademicStream,
        branch: AcademyBranch = AcademyBranch.GGC,
        schedule: String,
        subjects: String
    ): Result<Unit> {
        val path = "batches"
        return try {
            val uid = requireUserId()
            require(name.trim().length in 2..80) { "Batch name must be 2–80 characters." }
            val ref = db.collection("batches").document()
            ref.set(
                mapOf(
                    "name" to name.trim(),
                    "board" to board.name,
                    "grade" to grade.coerceIn(6, 12),
                    "stream" to stream.name,
                    "branch" to branch.name,
                    "schedule" to schedule.trim().take(100),
                    "subjects" to subjects.trim().take(200),
                    "teacherUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateBatch(
        batchId: String,
        name: String,
        board: AcademicBoard,
        grade: Int,
        stream: AcademicStream,
        branch: AcademyBranch,
        schedule: String,
        subjects: String
    ): Result<Unit> {
        val path = "batches/$batchId"
        return try {
            requireUserId()
            require(batchId.isNotBlank()) { "Batch ID missing." }
            require(name.trim().length in 2..80) { "Batch name must be 2–80 characters." }
            db.collection("batches").document(batchId).update(
                mapOf(
                    "name" to name.trim().take(80),
                    "board" to board.name,
                    "grade" to grade.coerceIn(6, 12),
                    "stream" to stream.name,
                    "branch" to branch.name,
                    "schedule" to schedule.trim().take(100),
                    "subjects" to subjects.trim().take(200),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Students ---

    fun observeAllStudents(): Flow<List<StudentRecord>> = flow {
        val uid = requireUserId()
        emitAll(db.collection("students").observeList("students", uid))
    }

    fun observeOwnStudentRecord(ownerUid: String): Flow<List<StudentRecord>> = flow {
        if (ownerUid.isBlank() || auth.currentUser?.uid != ownerUid) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("students")
                .whereEqualTo("ownerUid", ownerUid)
                .observeList("students", ownerUid)
        )
    }

    suspend fun addStudentByTeacher(
        fullName: String,
        rollNumber: String,
        board: AcademicBoard,
        grade: Int,
        stream: AcademicStream,
        branch: AcademyBranch = AcademyBranch.GGC,
        batchId: String,
        studentPhone: String,
        parentName: String,
        parentPhone: String,
        address: String,
        totalAnnualFee: Long
    ): Result<Unit> {
        val path = "students"
        return try {
            val uid = requireUserId()
            val cleanPhone = studentPhone.filter { it.isDigit() }
            val cleanParent = parentPhone.filter { it.isDigit() }
            require(fullName.trim().length in 2..100) { "Full name is required." }
            require(cleanPhone.length in 10..15) { "Valid student mobile number is required." }
            require(cleanParent.length in 10..15) { "Valid parent mobile number is required." }
            require(address.trim().length in 10..400) { "Full address is required (min 10 chars)." }

            val docRef = db.collection("students").document()
            docRef.set(
                mapOf(
                    "ownerUid" to "enrolled_${docRef.id}".take(128),
                    "fullName" to fullName.trim(),
                    "rollNumber" to rollNumber.trim().take(30),
                    "board" to board.name,
                    "grade" to grade.coerceIn(6, 12),
                    "stream" to stream.name,
                    "branch" to branch.name,
                    "batchId" to batchId.trim().take(128),
                    "studentPhone" to cleanPhone,
                    "parentName" to parentName.trim().take(100),
                    "parentPhone" to cleanParent,
                    "address" to address.trim().take(400),
                    "totalAnnualFee" to totalAnnualFee.coerceIn(0L, 5_000_000L),
                    "paidFee" to 0L,
                    "feeStatus" to FeeStatus.PENDING.name,
                    "attendancePresent" to 0L,
                    "attendanceTotal" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateStudentAnnualFee(studentId: String, totalAnnualFee: Long): Result<Unit> {
        val path = "students/$studentId"
        return try {
            requireUserId()
            val ref = db.collection("students").document(studentId)
            val snap = ref.get().await()
            val paid = (snap.getLong("paidFee") ?: 0L)
            val safeTotal = totalAnnualFee.coerceIn(0L, 5_000_000L)
            val status = AcademyFormat.computeFeeStatus(paid, safeTotal)
            ref.update(
                mapOf(
                    "totalAnnualFee" to safeTotal,
                    "feeStatus" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteStudentAccount(
        student: StudentRecord,
        deleteUserProfile: Boolean = false
    ): Result<Unit> {
        val path = "students/${student.id}"
        return try {
            requireUserId()
            val batch = db.batch()
            batch.delete(db.collection("students").document(student.id))
            if (deleteUserProfile && student.ownerUid.isNotBlank() && !student.ownerUid.startsWith("enrolled_")) {
                batch.delete(db.collection("users").document(student.ownerUid))
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Attendance ---

    fun observeAllAttendance(): Flow<List<AttendanceRecord>> = flow {
        val uid = requireUserId()
        emitAll(db.collection("attendance").observeList("attendance", uid))
    }

    fun observeOwnAttendance(ownerUid: String): Flow<List<AttendanceRecord>> = flow {
        if (ownerUid.isBlank() || auth.currentUser?.uid != ownerUid) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("attendance")
                .whereEqualTo("studentOwnerUid", ownerUid)
                .observeList("attendance", ownerUid)
        )
    }

    suspend fun saveAttendanceMarks(
        batchId: String,
        date: String,
        subject: String,
        marks: List<Pair<StudentRecord, AttendanceStatus>>
    ): Result<List<Pair<StudentRecord, AttendanceStatus>>> {
        val path = "attendance"
        return try {
            val uid = requireUserId()
            require(AcademyFormat.isValidIsoDate(date)) { "Invalid date format." }
            if (marks.isEmpty()) return Result.success(emptyList())

            // Read existing records for this batch/date to adjust aggregate counters accurately
            val existingByStudent = db.collection("attendance")
                .whereEqualTo("batchId", batchId)
                .whereEqualTo("date", date)
                .get()
                .await()
                .documents
                .associate { doc -> (doc.getString("studentId") ?: "") to (doc.getString("status") ?: "") }

            val batch = db.batch()
            marks.forEach { (student, status) ->
                val recordId = AcademyFormat.sanitizeId("${batchId}_${date}_${student.id}")
                val recordRef = db.collection("attendance").document(recordId)
                val previousStatus = existingByStudent[student.id]

                val payload = mutableMapOf<String, Any>(
                    "status" to status.name,
                    "studentName" to student.fullName.take(100),
                    "rollNumber" to student.rollNumber.take(30),
                    "subject" to subject.trim().take(80),
                    "markedByUid" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (previousStatus == null) {
                    payload["batchId"] = batchId.take(128)
                    payload["studentId"] = student.id.take(128)
                    payload["studentOwnerUid"] = student.ownerUid.take(128)
                    payload["date"] = date
                    batch.set(recordRef, payload)
                } else {
                    batch.update(recordRef, payload)
                }

                // Update aggregate counters on the student document
                val studentRef = db.collection("students").document(student.id)
                val wasPresent = previousStatus == AttendanceStatus.PRESENT.name || previousStatus == AttendanceStatus.LATE.name
                val isNowPresent = status == AttendanceStatus.PRESENT || status == AttendanceStatus.LATE
                var presentDelta = 0L
                var totalDelta = 0L
                if (previousStatus == null) {
                    totalDelta = 1L
                    if (isNowPresent) presentDelta = 1L
                } else if (!wasPresent && isNowPresent) {
                    presentDelta = 1L
                } else if (wasPresent && !isNowPresent) {
                    presentDelta = -1L
                }
                if (presentDelta != 0L || totalDelta != 0L) {
                    val newPresent = (student.attendancePresent + presentDelta).coerceAtLeast(0L)
                    val newTotal = (student.attendanceTotal + totalDelta).coerceAtLeast(0L)
                    batch.update(
                        studentRef,
                        mapOf(
                            "attendancePresent" to newPresent,
                            "attendanceTotal" to newTotal,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            batch.commit().await()

            // Automatically queue attendance alert notifications for Absent / Late students
            val alertMarks = marks.filter { (_, status) ->
                status == AttendanceStatus.ABSENT || status == AttendanceStatus.LATE
            }
            if (alertMarks.isNotEmpty()) {
                val displayDate = AcademyFormat.formatDisplayDate(date)
                val alertBatch = db.batch()
                alertMarks.forEach { (student, status) ->
                    if (student.ownerUid.isBlank()) return@forEach
                    val alertRef = db.collection("pushNotifications").document()
                    val statusWord = if (status == AttendanceStatus.ABSENT) "Absent" else "Late"
                    val msg = "${student.fullName} was marked $statusWord for ${subject.trim().ifBlank { "class" }} on $displayDate (${student.branchEnum.shortLabel})."
                    val alertPayload = mutableMapOf<String, Any>(
                        "type" to PushAlertType.ATTENDANCE_ALERT.name,
                        "title" to "Attendance Alert: $statusWord",
                        "message" to msg.take(1000),
                        "targetScope" to "STUDENT",
                        "targetStudentOwnerUid" to student.ownerUid.take(128),
                        "targetStudentId" to student.id.take(128),
                        "targetBranch" to student.branchEnum.name,
                        "targetBoard" to student.boardEnum.name,
                        "targetGrade" to student.gradeInt,
                        "dispatchChannel" to "IN_APP_AND_GATEWAY_READY",
                        "gatewayStatus" to "GATEWAY_NOT_CONFIGURED",
                        "senderUid" to uid,
                        "senderName" to "MIT Sir's Faculty",
                        "status" to "QUEUED",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                    if (student.parentOwnerUid.isNotBlank()) {
                        alertPayload["targetParentUid"] = student.parentOwnerUid.take(128)
                    }
                    if (student.parentPhone.isNotBlank()) {
                        alertPayload["parentPhone"] = student.parentPhone.trim().take(20)
                    }
                    alertBatch.set(alertRef, alertPayload)
                }
                runCatching { alertBatch.commit().await() }
            }
            Result.success(alertMarks)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Fee Payments ---

    fun observeAllFeePayments(): Flow<List<FeePayment>> = flow {
        val uid = requireUserId()
        emitAll(db.collection("feePayments").observeList("feePayments", uid))
    }

    fun observeOwnFeePayments(ownerUid: String): Flow<List<FeePayment>> = flow {
        if (ownerUid.isBlank() || auth.currentUser?.uid != ownerUid) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("feePayments")
                .whereEqualTo("studentOwnerUid", ownerUid)
                .observeList("feePayments", ownerUid)
        )
    }

    suspend fun recordFeePayment(
        student: StudentRecord,
        amountInr: Long,
        paymentMode: PaymentMode,
        installmentLabel: String,
        notes: String
    ): Result<String> {
        val path = "feePayments"
        return try {
            val uid = requireUserId()
            require(amountInr in 1..5_000_000L) { "Amount must be greater than ₹0." }
            require(installmentLabel.trim().length in 1..80) { "Installment label is required." }

            val receiptNo = "AA-${System.currentTimeMillis().toString().takeLast(6)}"
            val paymentRef = db.collection("feePayments").document()
            val studentRef = db.collection("students").document(student.id)

            db.runTransaction { tx ->
                val snap = tx.get(studentRef)
                val currentPaid = snap.getLong("paidFee") ?: 0L
                val totalFee = (snap.getLong("totalAnnualFee") ?: student.totalAnnualFee)
                val newPaid = (currentPaid + amountInr).coerceAtMost(5_000_000L)
                val effectiveTotal = maxOf(totalFee, newPaid)
                val newStatus = AcademyFormat.computeFeeStatus(newPaid, effectiveTotal)

                val payMap = mutableMapOf<String, Any>(
                    "studentId" to student.id,
                    "studentOwnerUid" to student.ownerUid,
                    "studentName" to student.fullName.take(100),
                    "batchId" to student.batchId.take(128),
                    "amountInr" to amountInr,
                    "paymentMode" to paymentMode.name,
                    "installmentLabel" to installmentLabel.trim().take(80),
                    "receiptNumber" to receiptNo,
                    "recordedByUid" to uid,
                    "paidAt" to FieldValue.serverTimestamp()
                )
                if (notes.isNotBlank()) payMap["notes"] = notes.trim().take(200)

                tx.set(paymentRef, payMap)
                tx.update(
                    studentRef,
                    mapOf(
                        "totalAnnualFee" to effectiveTotal,
                        "paidFee" to newPaid,
                        "feeStatus" to newStatus.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(receiptNo)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Homework & Chunked Media / PDF ---

    fun observeHomework(): Flow<List<HomeworkAssignment>> = flow {
        val uid = requireUserId()
        emitAll(db.collection("homework").observeList("homework", uid))
    }

    suspend fun createHomework(
        title: String,
        instructions: String,
        subject: String,
        batchId: String,
        board: AcademicBoard,
        grade: Int,
        stream: AcademicStream,
        dueDate: String,
        submissionType: SubmissionType,
        attachment: PreparedUploadFile?,
        externalLinkUrl: String,
        authorName: String,
        alsoNotifyStudents: Boolean = true,
        targetStreamOverride: String? = null,
        targetStreams: List<String> = emptyList()
    ): Result<Unit> {
        val path = "homework"
        return try {
            val uid = requireUserId()
            require(title.trim().length in 2..120) { "Homework title is required." }
            require(instructions.trim().isNotEmpty()) { "Homework instructions are required." }
            require(subject.trim().isNotEmpty()) { "Subject is required." }
            require(AcademyFormat.isValidIsoDate(dueDate)) { "Use due date format YYYY-MM-DD." }

            val safeStream = if (grade in 6..10) {
                AcademicStream.FOUNDATION.name
            } else {
                targetStreamOverride?.takeIf { it.isNotBlank() } ?: stream.name
            }
            val docRef = db.collection("homework").document()
            val payload = mutableMapOf<String, Any>(
                "title" to title.trim().take(120),
                "instructions" to instructions.trim().take(1500),
                "subject" to subject.trim().take(60),
                "batchId" to batchId.take(128),
                "board" to board.name,
                "grade" to grade.coerceIn(6, 12),
                "stream" to safeStream,
                "dueDate" to dueDate,
                "submissionType" to submissionType.name,
                "attachmentSizeBytes" to (attachment?.sizeBytes ?: 0L),
                "attachmentChunkCount" to (attachment?.chunks?.size?.toLong() ?: 0L),
                "authorUid" to uid,
                "authorName" to authorName.ifBlank { "Faculty" }.take(100),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (grade in 11..12 && targetStreams.isNotEmpty()) {
                payload["targetStreams"] = targetStreams
            }
            if (attachment != null) {
                payload["attachmentName"] = attachment.fileName.take(150)
                payload["attachmentMimeType"] = attachment.mimeType.take(100)
            }
            if (externalLinkUrl.isNotBlank()) {
                payload["externalLinkUrl"] = externalLinkUrl.trim().take(400)
            }
            docRef.set(payload).await()

            attachment?.chunks?.forEachIndexed { idx, chunkData ->
                docRef.collection("chunks").document("chunk_$idx").set(
                    mapOf(
                        "index" to idx,
                        "data" to chunkData,
                        "ownerUid" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            if (alsoNotifyStudents) {
                val pdfNote = if (submissionType == SubmissionType.HOME_PDF_REQUIRED) {
                    " PDF submission from home is required."
                } else ""
                postExamUpdate(
                    title = "New Homework: ${title.trim().take(80)}",
                    message = "${subject.trim()} — Due ${AcademyFormat.formatDisplayDate(dueDate)}.$pdfNote ${instructions.trim().take(180)}",
                    category = UpdateCategory.HOMEWORK_POSTED,
                    targetBoard = board.name,
                    targetGrade = grade,
                    targetStream = stream.name,
                    batchId = batchId,
                    examDate = dueDate,
                    authorName = authorName,
                    important = submissionType == SubmissionType.HOME_PDF_REQUIRED
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteHomework(homeworkId: String): Result<Unit> {
        val path = "homework/$homeworkId"
        return try {
            requireUserId()
            val docRef = db.collection("homework").document(homeworkId)
            val chunksSnap = runCatching { docRef.collection("chunks").get().await() }.getOrNull()
            val batch = db.batch()
            chunksSnap?.documents?.forEach { batch.delete(it.reference) }
            batch.delete(docRef)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun downloadHomeworkChunks(homeworkId: String): Result<List<String>> {
        val path = "homework/$homeworkId/chunks"
        return try {
            requireUserId()
            val snap = db.collection("homework").document(homeworkId).collection("chunks").get().await()
            val chunks = snap.documents
                .sortedBy { (it.getLong("index") ?: 0L) }
                .mapNotNull { it.getString("data") }
            Result.success(chunks)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    // --- Homework Submissions (Student PDF) ---

    fun observeAllSubmissions(): Flow<List<HomeworkSubmission>> = flow {
        val uid = requireUserId()
        emitAll(db.collection("homeworkSubmissions").observeList("homeworkSubmissions", uid))
    }

    fun observeOwnSubmissions(ownerUid: String): Flow<List<HomeworkSubmission>> = flow {
        if (ownerUid.isBlank() || auth.currentUser?.uid != ownerUid) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("homeworkSubmissions")
                .whereEqualTo("studentOwnerUid", ownerUid)
                .observeList("homeworkSubmissions", ownerUid)
        )
    }

    suspend fun submitHomeworkPdf(
        homework: HomeworkAssignment,
        student: StudentRecord,
        pdfFile: PreparedUploadFile?,
        externalLinkUrl: String,
        studentNote: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required."))
        val subId = AcademyFormat.sanitizeId("${homework.id}_${uid}")
        val path = "homeworkSubmissions/$subId"
        return try {
            require(pdfFile != null || externalLinkUrl.isNotBlank()) {
                "Please upload a PDF file or attach a Drive PDF link."
            }
            if (pdfFile != null) {
                require(pdfFile.mimeType == "application/pdf") { "Only PDF files are allowed for submissions." }
            }

            val docRef = db.collection("homeworkSubmissions").document(subId)
            val existing = docRef.get().await()

            val payload = mutableMapOf<String, Any>(
                "fileSizeBytes" to (pdfFile?.sizeBytes ?: 0L),
                "chunkCount" to (pdfFile?.chunks?.size?.toLong() ?: 0L),
                "status" to SubmissionStatus.SUBMITTED.name,
                "submittedAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (pdfFile != null) {
                payload["fileName"] = pdfFile.fileName.take(150)
                payload["mimeType"] = "application/pdf"
            }
            if (externalLinkUrl.isNotBlank()) {
                payload["externalLinkUrl"] = externalLinkUrl.trim().take(400)
            }
            if (studentNote.isNotBlank()) {
                payload["studentNote"] = studentNote.trim().take(400)
            }

            if (existing.exists()) {
                docRef.update(payload).await()
            } else {
                payload["homeworkId"] = homework.id
                payload["batchId"] = homework.batchId.take(128)
                payload["studentId"] = student.id
                payload["studentOwnerUid"] = uid
                payload["studentName"] = student.fullName.take(100)
                payload["rollNumber"] = student.rollNumber.take(30)
                docRef.set(payload).await()
            }

            if (pdfFile != null) {
                // Clean old chunks if resubmitting fewer chunks
                val oldChunks = docRef.collection("chunks")
                    .whereEqualTo("ownerUid", uid)
                    .get()
                    .await()
                oldChunks.documents.forEach { oldDoc ->
                    val oldIdx = oldDoc.id.removePrefix("chunk_").toIntOrNull() ?: -1
                    if (oldIdx >= pdfFile.chunks.size) {
                        oldDoc.reference.delete().await()
                    }
                }
                pdfFile.chunks.forEachIndexed { idx, chunkData ->
                    docRef.collection("chunks").document("chunk_$idx").set(
                        mapOf(
                            "index" to idx,
                            "data" to chunkData,
                            "ownerUid" to uid,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun downloadSubmissionChunks(submissionId: String, studentOwnerUid: String, isTeacher: Boolean): Result<List<String>> {
        val path = "homeworkSubmissions/$submissionId/chunks"
        return try {
            val uid = requireUserId()
            val colRef = db.collection("homeworkSubmissions").document(submissionId).collection("chunks")
            val query = if (isTeacher) colRef else colRef.whereEqualTo("ownerUid", uid)
            val snap = query.get().await()
            val chunks = snap.documents
                .sortedBy { (it.getLong("index") ?: 0L) }
                .mapNotNull { it.getString("data") }
            Result.success(chunks)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun reviewSubmission(
        submissionId: String,
        status: SubmissionStatus,
        feedback: String
    ): Result<Unit> {
        val path = "homeworkSubmissions/$submissionId"
        return try {
            requireUserId()
            db.collection("homeworkSubmissions").document(submissionId).update(
                mapOf(
                    "status" to status.name,
                    "teacherFeedback" to feedback.trim().take(500),
                    "reviewedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Test Results ---

    fun observeAllTestResults(): Flow<List<TestResult>> = flow {
        val uid = requireUserId()
        emitAll(db.collection("testResults").observeList("testResults", uid))
    }

    fun observeOwnTestResults(ownerUid: String): Flow<List<TestResult>> = flow {
        if (ownerUid.isBlank() || auth.currentUser?.uid != ownerUid) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("testResults")
                .whereEqualTo("studentOwnerUid", ownerUid)
                .observeList("testResults", ownerUid)
        )
    }

    suspend fun publishTestResults(
        testTitle: String,
        subject: String,
        batchId: String,
        board: AcademicBoard,
        grade: Int,
        stream: AcademicStream,
        maxMarks: Double,
        examDate: String,
        entries: List<Triple<StudentRecord, Double, String>>,
        authorName: String,
        alsoNotifyStudents: Boolean = true
    ): Result<Unit> {
        val path = "testResults"
        return try {
            val uid = requireUserId()
            require(testTitle.trim().length in 2..120) { "Test title is required." }
            require(maxMarks > 0.0) { "Max marks must be greater than zero." }
            require(AcademyFormat.isValidIsoDate(examDate)) { "Invalid exam date." }
            require(entries.isNotEmpty()) { "Enter marks for at least one student." }

            val batch = db.batch()
            entries.forEach { (student, marks, remarks) ->
                val safeMarks = marks.coerceIn(0.0, maxMarks)
                val pct = ((safeMarks / maxMarks) * 1000.0).roundToLong() / 10.0
                val gradeLabel = AcademyFormat.computeGradeLabel(pct)
                val docId = AcademyFormat.sanitizeId("${testTitle.take(20)}_${examDate}_${student.id}")
                val ref = db.collection("testResults").document(docId)
                val map = mutableMapOf<String, Any>(
                    "testTitle" to testTitle.trim().take(120),
                    "subject" to subject.trim().take(60),
                    "batchId" to batchId.take(128),
                    "board" to board.name,
                    "grade" to grade.coerceIn(6, 12),
                    "stream" to stream.name,
                    "studentId" to student.id,
                    "studentOwnerUid" to student.ownerUid,
                    "studentName" to student.fullName.take(100),
                    "marksObtained" to safeMarks,
                    "maxMarks" to maxMarks,
                    "percentage" to pct,
                    "gradeLabel" to gradeLabel,
                    "examDate" to examDate,
                    "publishedByUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (remarks.isNotBlank()) map["remarks"] = remarks.trim().take(300)
                batch.set(ref, map)
            }
            batch.commit().await()

            if (alsoNotifyStudents) {
                postExamUpdate(
                    title = "Results Published: ${testTitle.trim().take(80)}",
                    message = "$subject marks for ${AcademyFormat.batchDisplayLabel(board, grade, stream)} are now live in your Results tab.",
                    category = UpdateCategory.RESULT_PUBLISHED,
                    targetBoard = board.name,
                    targetGrade = grade,
                    targetStream = stream.name,
                    batchId = batchId,
                    examDate = examDate,
                    authorName = authorName,
                    important = true
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Exam Updates ---

    fun observeExamUpdates(): Flow<List<ExamUpdate>> = flow {
        val uid = requireUserId()
        emitAll(db.collection("examUpdates").observeList("examUpdates", uid))
    }

    suspend fun postExamUpdate(
        title: String,
        message: String,
        category: UpdateCategory,
        targetBoard: String,
        targetGrade: Int,
        targetStream: String,
        batchId: String,
        examDate: String,
        authorName: String,
        important: Boolean,
        targetStreams: List<String> = emptyList()
    ): Result<Unit> {
        val path = "examUpdates"
        return try {
            val uid = requireUserId()
            require(title.trim().length in 2..120) { "Update title is required." }
            require(message.trim().length in 2..1500) { "Update message is required." }

            val safeTargetStream = if (targetGrade in 11..12) targetStream.ifBlank { "ALL" } else "ALL"
            val ref = db.collection("examUpdates").document()
            val map = mutableMapOf<String, Any>(
                "title" to title.trim().take(120),
                "message" to message.trim().take(1500),
                "category" to category.name,
                "targetBoard" to targetBoard,
                "targetGrade" to if (targetGrade in 6..12) targetGrade else 0,
                "targetStream" to safeTargetStream,
                "authorUid" to uid,
                "authorName" to authorName.ifBlank { "MIT Sir's Faculty" }.take(100),
                "important" to important,
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (targetGrade in 11..12 && targetStreams.isNotEmpty()) {
                map["targetStreams"] = targetStreams
            }
            if (batchId.isNotBlank()) map["batchId"] = batchId.take(128)
            if (examDate.isNotBlank()) map["examDate"] = examDate.take(20)
            ref.set(map).await()

            // Mirror broadcast exam update into FCM pushNotifications queue
            val topic = when {
                batchId.endsWith("_ggc") || batchId.endsWith("_gota") || batchId.endsWith("_new_ranip") -> {
                    val branchSuffix = batchId.substringAfterLast("_")
                    if (targetBoard != "ALL" && targetGrade in 6..12) {
                        "batch_${branchSuffix}_${targetBoard.lowercase()}_${targetGrade}"
                    } else {
                        "branch_$branchSuffix"
                    }
                }
                else -> "all_students"
            }
            val targetScope = if (topic == "all_students") "ALL" else "BRANCH_BATCH"
            val targetBranch = when {
                batchId.endsWith("_gota") -> AcademyBranch.GOTA.name
                batchId.endsWith("_new_ranip") -> AcademyBranch.NEW_RANIP.name
                batchId.endsWith("_ggc") -> AcademyBranch.GGC.name
                else -> "ALL"
            }
            runCatching {
                val pushPayload = mutableMapOf<String, Any>(
                    "type" to PushAlertType.EXAM_ALERT.name,
                    "title" to "${category.label}: ${title.trim()}".take(120),
                    "message" to message.trim().take(1000),
                    "targetScope" to targetScope,
                    "targetBranch" to targetBranch,
                    "targetBoard" to targetBoard,
                    "targetGrade" to if (targetGrade in 6..12) targetGrade else 0,
                    "targetStream" to safeTargetStream,
                    "targetTopic" to topic,
                    "senderUid" to uid,
                    "senderName" to authorName.ifBlank { "MIT Sir's Faculty" }.take(100),
                    "status" to "QUEUED",
                    "createdAt" to FieldValue.serverTimestamp()
                )
                if (targetGrade in 11..12 && targetStreams.isNotEmpty()) {
                    pushPayload["targetStreams"] = targetStreams
                }
                db.collection("pushNotifications").document().set(pushPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteExamUpdate(updateId: String): Result<Unit> {
        val path = "examUpdates/$updateId"
        return try {
            requireUserId()
            db.collection("examUpdates").document(updateId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Push Notifications (FCM Queue & Personal Alerts) ---

    fun observeOwnPushAlerts(ownerUid: String): Flow<List<PushNotificationAlert>> = flow {
        if (ownerUid.isBlank() || auth.currentUser?.uid != ownerUid) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("pushNotifications")
                .whereEqualTo("targetStudentOwnerUid", ownerUid)
                .observeList("pushNotifications", ownerUid)
        )
    }

    suspend fun sendFeeReminder(
        student: StudentRecord,
        senderName: String,
        customMessage: String = ""
    ): Result<Unit> {
        val path = "pushNotifications"
        return try {
            val uid = requireUserId()
            val pendingAmt = student.pendingFee
            val body = customMessage.trim().ifBlank {
                if (pendingAmt > 0L) {
                    "Friendly reminder: tuition fee balance of ${AcademyFormat.formatInr(pendingAmt)} is pending for ${student.fullName} (${student.branchEnum.shortLabel}). Please clear it at your earliest convenience."
                } else {
                    "Fee reminder from MIT Sir's Anadkat Academy (${student.branchEnum.shortLabel}) for ${student.fullName}. Please contact the office for installment details."
                }
            }
            db.collection("pushNotifications").document().set(
                mapOf(
                    "type" to PushAlertType.FEE_REMINDER.name,
                    "title" to if (pendingAmt > 0L) "Fee Reminder • ${AcademyFormat.formatInr(pendingAmt)} Due" else "Fee Reminder",
                    "message" to body.take(1000),
                    "targetScope" to "STUDENT",
                    "targetStudentOwnerUid" to student.ownerUid.take(128),
                    "targetStudentId" to student.id.take(128),
                    "targetBranch" to student.branchEnum.name,
                    "targetBoard" to student.boardEnum.name,
                    "targetGrade" to student.gradeInt,
                    "senderUid" to uid,
                    "senderName" to senderName.ifBlank { "MIT Sir's Faculty" }.take(100),
                    "status" to "QUEUED",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendBulkFeeReminders(
        students: List<StudentRecord>,
        senderName: String
    ): Result<Int> {
        val path = "pushNotifications"
        return try {
            val uid = requireUserId()
            val targets = students.filter { it.pendingFee > 0L && it.ownerUid.isNotBlank() }
            if (targets.isEmpty()) return Result.success(0)
            val batch = db.batch()
            targets.forEach { student ->
                val ref = db.collection("pushNotifications").document()
                val pending = AcademyFormat.formatInr(student.pendingFee)
                batch.set(
                    ref,
                    mapOf(
                        "type" to PushAlertType.FEE_REMINDER.name,
                        "title" to "Fee Reminder • $pending Due",
                        "message" to "Tuition fee balance of $pending is pending for ${student.fullName} (${student.branchEnum.shortLabel}). Kindly contact the academy office or pay via UPI.",
                        "targetScope" to "STUDENT",
                        "targetStudentOwnerUid" to student.ownerUid.take(128),
                        "targetStudentId" to student.id.take(128),
                        "targetBranch" to student.branchEnum.name,
                        "targetBoard" to student.boardEnum.name,
                        "targetGrade" to student.gradeInt,
                        "senderUid" to uid,
                        "senderName" to senderName.ifBlank { "MIT Sir's Faculty" }.take(100),
                        "status" to "QUEUED",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(targets.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- AI MIT Sir Doubt History ---

    fun observeOwnAiDoubts(ownerUid: String): Flow<List<AiDoubtRecord>> = flow {
        if (ownerUid.isBlank() || auth.currentUser?.uid != ownerUid) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("aiDoubts")
                .whereEqualTo("ownerUid", ownerUid)
                .observeList<AiDoubtRecord>("aiDoubts", ownerUid)
                .map { list -> list.sortedByDescending { it.createdAt?.seconds ?: 0L } }
        )
    }

    suspend fun saveAiDoubt(
        subject: String,
        questionText: String,
        answerText: String,
        language: DoubtLanguage = DoubtLanguage.ENGLISH,
        threadJson: String = "",
        attachmentName: String = "",
        attachmentMimeType: String = "",
        attachmentSizeBytes: Long = 0L
    ): Result<String> {
        val path = "aiDoubts"
        return try {
            val uid = requireUserId()
            val cleanQuestion = questionText.trim().take(2000)
            val cleanAnswer = answerText.trim().take(15000)
            val cleanAttachmentName = attachmentName.trim().take(150)
            require(cleanAnswer.isNotEmpty()) { "Answer cannot be empty." }
            require(cleanQuestion.isNotEmpty() || cleanAttachmentName.isNotEmpty()) {
                "Question text or attachment name is required."
            }
            val safeMime = when (attachmentMimeType) {
                "image/jpeg", "image/png", "image/webp", "application/pdf" -> attachmentMimeType
                else -> ""
            }
            val ref = db.collection("aiDoubts").document()
            val payload = mutableMapOf<String, Any>(
                "ownerUid" to uid,
                "subject" to subject.trim().ifBlank { "General" }.take(60),
                "questionText" to cleanQuestion,
                "answerText" to cleanAnswer,
                "language" to language.name,
                "threadJson" to threadJson.take(30000),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanAttachmentName.isNotEmpty()) {
                payload["attachmentName"] = cleanAttachmentName
                if (safeMime.isNotEmpty()) {
                    payload["attachmentMimeType"] = safeMime
                }
                payload["attachmentSizeBytes"] = attachmentSizeBytes.coerceIn(0L, 10_485_760L)
            }
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateAiDoubtThread(
        doubtId: String,
        latestAnswerText: String,
        language: DoubtLanguage,
        threadJson: String
    ): Result<Unit> {
        val path = "aiDoubts/$doubtId"
        return try {
            requireUserId()
            db.collection("aiDoubts").document(doubtId).update(
                mapOf(
                    "answerText" to latestAnswerText.trim().take(15000),
                    "language" to language.name,
                    "threadJson" to threadJson.take(30000),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAiDoubt(doubtId: String): Result<Unit> {
        val path = "aiDoubts/$doubtId"
        return try {
            requireUserId()
            db.collection("aiDoubts").document(doubtId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Teacher Edit Controls ---

    suspend fun updateStudentDetailsByTeacher(
        studentId: String,
        fullName: String,
        rollNumber: String,
        board: AcademicBoard,
        grade: Int,
        stream: AcademicStream,
        branch: AcademyBranch,
        batchId: String,
        studentPhone: String,
        parentName: String,
        parentPhone: String,
        address: String
    ): Result<Unit> {
        val path = "students/$studentId"
        return try {
            requireUserId()
            val cleanPhone = studentPhone.filter { it.isDigit() }
            val cleanParent = parentPhone.filter { it.isDigit() }
            require(fullName.trim().length in 2..100) { "Full name must be 2–100 characters." }
            require(cleanPhone.length in 10..15) { "Valid student mobile number is required." }
            require(cleanParent.length in 10..15) { "Valid parent mobile number is required." }
            require(address.trim().length in 10..400) { "Full address is required (min 10 chars)." }

            db.collection("students").document(studentId).update(
                mapOf(
                    "fullName" to fullName.trim().take(100),
                    "rollNumber" to rollNumber.trim().take(30),
                    "board" to board.name,
                    "grade" to grade.coerceIn(6, 12),
                    "stream" to stream.name,
                    "branch" to branch.name,
                    "batchId" to batchId.trim().take(128),
                    "studentPhone" to cleanPhone,
                    "parentName" to parentName.trim().take(100),
                    "parentPhone" to cleanParent,
                    "address" to address.trim().take(400),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateHomework(
        homeworkId: String,
        title: String,
        instructions: String,
        subject: String,
        batchId: String,
        board: AcademicBoard,
        grade: Int,
        stream: AcademicStream,
        dueDate: String,
        submissionType: SubmissionType,
        externalLinkUrl: String
    ): Result<Unit> {
        val path = "homework/$homeworkId"
        return try {
            requireUserId()
            require(title.trim().length in 2..120) { "Homework title is required." }
            require(instructions.trim().isNotEmpty()) { "Homework instructions are required." }
            require(subject.trim().isNotEmpty()) { "Subject is required." }
            require(AcademyFormat.isValidIsoDate(dueDate)) { "Use due date format YYYY-MM-DD." }

            db.collection("homework").document(homeworkId).update(
                mapOf(
                    "title" to title.trim().take(120),
                    "instructions" to instructions.trim().take(1500),
                    "subject" to subject.trim().take(60),
                    "batchId" to batchId.take(128),
                    "board" to board.name,
                    "grade" to grade.coerceIn(6, 12),
                    "stream" to stream.name,
                    "dueDate" to dueDate,
                    "submissionType" to submissionType.name,
                    "externalLinkUrl" to externalLinkUrl.trim().take(400),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateExamUpdate(
        updateId: String,
        title: String,
        message: String,
        category: UpdateCategory,
        targetBoard: String,
        targetGrade: Int,
        targetStream: String,
        batchId: String,
        examDate: String,
        important: Boolean
    ): Result<Unit> {
        val path = "examUpdates/$updateId"
        return try {
            requireUserId()
            require(title.trim().length in 2..120) { "Update title is required." }
            require(message.trim().length in 2..1500) { "Update message is required." }

            db.collection("examUpdates").document(updateId).update(
                mapOf(
                    "title" to title.trim().take(120),
                    "message" to message.trim().take(1500),
                    "category" to category.name,
                    "targetBoard" to targetBoard,
                    "targetGrade" to if (targetGrade in 6..12) targetGrade else 0,
                    "targetStream" to targetStream,
                    "batchId" to batchId.take(128),
                    "examDate" to examDate.take(20),
                    "important" to important
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateTestResult(
        resultId: String,
        testTitle: String,
        subject: String,
        marksObtained: Double,
        maxMarks: Double,
        examDate: String,
        remarks: String
    ): Result<Unit> {
        val path = "testResults/$resultId"
        return try {
            requireUserId()
            require(testTitle.trim().length in 2..120) { "Test title is required." }
            require(subject.trim().isNotEmpty()) { "Subject is required." }
            require(maxMarks > 0.0) { "Max marks must be greater than zero." }
            require(AcademyFormat.isValidIsoDate(examDate)) { "Invalid exam date (use YYYY-MM-DD)." }

            val safeMarks = marksObtained.coerceIn(0.0, maxMarks)
            val pct = ((safeMarks / maxMarks) * 1000.0).roundToLong() / 10.0
            val gradeLabel = AcademyFormat.computeGradeLabel(pct)
            db.collection("testResults").document(resultId).update(
                mapOf(
                    "testTitle" to testTitle.trim().take(120),
                    "subject" to subject.trim().take(60),
                    "marksObtained" to safeMarks,
                    "maxMarks" to maxMarks,
                    "percentage" to pct,
                    "gradeLabel" to gradeLabel,
                    "examDate" to examDate,
                    "remarks" to remarks.trim().take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Faculty Test Update Requests (Faculty -> Main Admin) ---

    fun observeAllTestRequests(): Flow<List<TestRequest>> = flow {
        val uid = requireUserId()
        emitAll(db.collection("testRequests").observeList("testRequests", uid))
    }

    fun observeOwnTestRequests(requesterUid: String): Flow<List<TestRequest>> = flow {
        if (requesterUid.isBlank() || auth.currentUser?.uid != requesterUid) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("testRequests")
                .whereEqualTo("requesterUid", requesterUid)
                .observeList("testRequests", requesterUid)
        )
    }

    suspend fun createTestRequest(
        requesterName: String,
        testTitle: String,
        subject: String,
        proposedDate: String,
        board: AcademicBoard,
        grade: Int,
        stream: AcademicStream,
        branch: AcademyBranch,
        message: String
    ): Result<Unit> {
        val path = "testRequests"
        return try {
            val uid = requireUserId()
            require(testTitle.trim().length in 2..120) { "Enter a test title (2–120 characters)." }
            require(subject.trim().isNotEmpty()) { "Enter the subject name." }
            require(AcademyFormat.isValidIsoDate(proposedDate)) { "Use date format YYYY-MM-DD." }

            val payload = mutableMapOf<String, Any>(
                "requesterUid" to uid,
                "requesterName" to requesterName.ifBlank { "Faculty" }.take(100),
                "testTitle" to testTitle.trim().take(120),
                "subject" to subject.trim().take(60),
                "proposedDate" to proposedDate,
                "board" to board.name,
                "grade" to grade.coerceIn(6, 12),
                "stream" to stream.name,
                "branch" to branch.name,
                "status" to TestRequestStatus.PENDING.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (message.isNotBlank()) {
                payload["message"] = message.trim().take(1000)
            }
            db.collection("testRequests").document().set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun resolveTestRequest(
        request: TestRequest,
        approve: Boolean,
        adminNote: String,
        adminName: String
    ): Result<Unit> {
        val path = "testRequests/${request.id}"
        return try {
            requireUserId()
            val newStatus = if (approve) TestRequestStatus.APPROVED else TestRequestStatus.REJECTED
            val updates = mutableMapOf<String, Any>(
                "status" to newStatus.name,
                "adminNote" to adminNote.trim().take(500),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("testRequests").document(request.id).update(updates).await()

            if (approve) {
                val batchLabel = AcademyFormat.batchDisplayLabel(
                    request.boardEnum, request.gradeInt, request.streamEnum, request.branchEnum
                )
                val bodyText = buildString {
                    append("${request.subject} test scheduled for ${AcademyFormat.formatDisplayDate(request.proposedDate)} ($batchLabel).")
                    if (request.message.isNotBlank()) {
                        append("\n${request.message.trim()}")
                    }
                    if (adminNote.isNotBlank()) {
                        append("\nNote: ${adminNote.trim()}")
                    }
                    append("\nRequested by ${request.requesterName}.")
                }
                postExamUpdate(
                    title = request.testTitle,
                    message = bodyText.take(1500),
                    category = UpdateCategory.EXAM_SCHEDULE,
                    targetBoard = request.boardEnum.name,
                    targetGrade = request.gradeInt,
                    targetStream = request.streamEnum.name,
                    batchId = "",
                    examDate = request.proposedDate,
                    authorName = adminName.ifBlank { "MIT Sir's Academy Admin" },
                    important = true
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTestRequest(requestId: String): Result<Unit> {
        val path = "testRequests/$requestId"
        return try {
            requireUserId()
            db.collection("testRequests").document(requestId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Co-Admin Accounts (Primary Owner Admin Only) ---

    fun observeIsCoAdmin(email: String): Flow<Boolean> = callbackFlow {
        val normalized = AcademyFormat.normalizeEmail(email)
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank() || !AcademyFormat.isValidEmail(normalized)) {
            trySend(false)
            close()
            return@callbackFlow
        }
        val docId = AcademyFormat.emailToAdminDocId(normalized)
        val registration = db.collection("adminAccounts").document(docId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(false)
                    return@addSnapshotListener
                }
                val doc = snapshot?.toObject(AdminAccount::class.java)
                val isActive = doc != null &&
                    doc.active &&
                    doc.email.equals(normalized, ignoreCase = true)
                trySend(isActive)
            }
        awaitClose { registration.remove() }
    }

    fun observeAdminAccounts(): Flow<List<AdminAccount>> = flow {
        val uid = requireUserId()
        emitAll(db.collection("adminAccounts").observeList("adminAccounts", uid))
    }

    suspend fun upsertAdminAccount(
        email: String,
        displayName: String,
        branchScope: String,
        note: String,
        addedByName: String
    ): Result<Unit> {
        val normalizedEmail = AcademyFormat.normalizeAdminIdentifier(email)
        val docId = AcademyFormat.emailToAdminDocId(normalizedEmail)
        val path = "adminAccounts/$docId"
        return try {
            val uid = requireUserId()
            require(AcademyFormat.isValidEmail(normalizedEmail)) {
                "Enter a valid Google email or academy username (3–24 chars)."
            }
            require(!AcademyFormat.isPrimaryAdminEmail(normalizedEmail)) {
                "That email is already a Primary Owner Admin."
            }
            val cleanName = displayName.trim()
            require(cleanName.length in 2..100) { "Name must be 2 to 100 characters." }
            val cleanBranch = if (branchScope in listOf("ALL", "GGC", "GOTA", "NEW_RANIP")) branchScope else "ALL"

            val docRef = db.collection("adminAccounts").document(docId)
            val existing = docRef.get().await()
            if (existing.exists()) {
                val updates = mutableMapOf<String, Any>(
                    "displayName" to cleanName,
                    "branch" to cleanBranch,
                    "note" to note.trim().take(200),
                    "active" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updates).await()
            } else {
                val payload = mutableMapOf<String, Any>(
                    "email" to normalizedEmail,
                    "displayName" to cleanName,
                    "branch" to cleanBranch,
                    "active" to true,
                    "addedByUid" to uid,
                    "addedByName" to addedByName.ifBlank { "Owner Admin" }.take(100),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (note.isNotBlank()) {
                    payload["note"] = note.trim().take(200)
                }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun setAdminAccountActive(account: AdminAccount, active: Boolean): Result<Unit> {
        val path = "adminAccounts/${account.id}"
        return try {
            requireUserId()
            db.collection("adminAccounts").document(account.id).update(
                mapOf(
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAdminAccount(adminId: String): Result<Unit> {
        val path = "adminAccounts/$adminId"
        return try {
            requireUserId()
            db.collection("adminAccounts").document(adminId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Faculty Directory (PII-free for student doubt selection) ---

    fun observeFacultyDirectory(): Flow<List<FacultyDirectoryEntry>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("facultyDirectory")
                .observeList<FacultyDirectoryEntry>("facultyDirectory", uid)
                .map { list ->
                    list.filter { it.active && it.displayName.isNotBlank() }
                        .sortedBy { it.displayName.lowercase() }
                }
        )
    }

    suspend fun syncFacultyDirectoryEntry(
        uid: String,
        displayName: String,
        subjects: String,
        branches: List<AcademyBranch>,
        active: Boolean = true
    ): Result<Unit> {
        val safeUid = uid.trim()
        val cleanName = displayName.trim().take(100)
        if (safeUid.isBlank() || cleanName.length < 2) {
            return Result.success(Unit)
        }
        val normalizedBranches = branches.distinct().ifEmpty { listOf(AcademyBranch.GGC) }
        val primaryBranch = normalizedBranches.first()
        val path = "facultyDirectory/$safeUid"
        return try {
            requireUserId()
            val payload = mapOf(
                "uid" to safeUid,
                "displayName" to cleanName,
                "subjects" to subjects.trim().take(200),
                "branch" to primaryBranch.name,
                "branches" to normalizedBranches.map { it.name },
                "active" to active,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("facultyDirectory").document(safeUid).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Student → Teacher Doubts & Solution PDFs ---

    fun observeOwnTeacherDoubts(studentOwnerUid: String): Flow<List<TeacherDoubt>> = flow {
        if (studentOwnerUid.isBlank() || auth.currentUser?.uid != studentOwnerUid) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("teacherDoubts")
                .whereEqualTo("studentOwnerUid", studentOwnerUid)
                .observeList<TeacherDoubt>("teacherDoubts", studentOwnerUid)
                .map { list -> list.sortedByDescending { it.createdAt?.seconds ?: 0L } }
        )
    }

    fun observeAllTeacherDoubts(): Flow<List<TeacherDoubt>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("teacherDoubts")
                .observeList<TeacherDoubt>("teacherDoubts", uid)
                .map { list ->
                    list.sortedWith(
                        compareBy<TeacherDoubt> { if (it.isPending) 0 else 1 }
                            .thenByDescending { it.createdAt?.seconds ?: 0L }
                    )
                }
        )
    }

    suspend fun createTeacherDoubt(
        studentName: String,
        board: AcademicBoard,
        grade: Int,
        stream: AcademicStream,
        branch: AcademyBranch,
        subject: String,
        teacherUid: String,
        teacherName: String,
        message: String,
        attachment: PreparedUploadFile?
    ): Result<String> {
        val path = "teacherDoubts"
        return try {
            val uid = requireUserId()
            val cleanSubject = subject.trim().take(60)
            val cleanMessage = message.trim().take(2000)
            require(cleanSubject.isNotEmpty()) { "Please select a subject." }
            require(cleanMessage.isNotEmpty() || attachment != null) {
                "Write your doubt message or attach a photo / PDF."
            }

            val docRef = db.collection("teacherDoubts").document()
            val payload = mutableMapOf<String, Any>(
                "studentOwnerUid" to uid,
                "studentName" to studentName.trim().ifBlank { "Student" }.take(100),
                "board" to board.name,
                "grade" to grade.coerceIn(6, 12),
                "stream" to stream.name,
                "branch" to branch.name,
                "subject" to cleanSubject,
                "teacherUid" to teacherUid.trim().ifBlank { "ANY" }.take(128),
                "teacherName" to teacherName.trim().ifBlank { "Any Available Teacher" }.take(100),
                "attachmentSizeBytes" to (attachment?.sizeBytes ?: 0L),
                "attachmentChunkCount" to (attachment?.chunks?.size?.toLong() ?: 0L),
                "status" to TeacherDoubtStatus.PENDING.name,
                "solutionSizeBytes" to 0L,
                "solutionChunkCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanMessage.isNotEmpty()) {
                payload["message"] = cleanMessage
            }
            if (attachment != null) {
                payload["attachmentName"] = attachment.fileName.take(150)
                payload["attachmentMimeType"] = attachment.mimeType.take(100)
            }

            docRef.set(payload).await()

            attachment?.chunks?.forEachIndexed { idx, chunkData ->
                docRef.collection("questionChunks").document("chunk_$idx").set(
                    mapOf(
                        "index" to idx,
                        "data" to chunkData,
                        "ownerUid" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun solveTeacherDoubt(
        doubtId: String,
        solutionNote: String,
        solutionPdf: PreparedUploadFile?,
        solutionVideo: com.example.util.UploadedDriveVideo? = null,
        solverName: String
    ): Result<Unit> {
        val path = "teacherDoubts/$doubtId"
        return try {
            val uid = requireUserId()
            val cleanNote = solutionNote.trim().take(3000)
            require(cleanNote.isNotEmpty() || solutionPdf != null || solutionVideo != null) {
                "Please write a solution explanation, attach a PDF, or upload a video."
            }
            if (solutionPdf != null) {
                require(solutionPdf.mimeType == "application/pdf") {
                    "Only PDF files are supported for solution replies."
                }
            }

            val docRef = db.collection("teacherDoubts").document(doubtId)
            val updates = mutableMapOf<String, Any>(
                "status" to TeacherDoubtStatus.SOLVED.name,
                "solutionNote" to cleanNote,
                "solvedByUid" to uid,
                "solvedByName" to solverName.trim().ifBlank { "Faculty" }.take(100),
                "solvedAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            if (solutionPdf != null) {
                // Remove stale chunks if re-uploading a smaller PDF
                val oldChunks = runCatching { docRef.collection("solutionChunks").get().await() }.getOrNull()
                oldChunks?.documents?.forEach { oldDoc ->
                    val oldIdx = oldDoc.id.removePrefix("chunk_").toIntOrNull() ?: -1
                    if (oldIdx >= solutionPdf.chunks.size) {
                        runCatching { oldDoc.reference.delete().await() }
                    }
                }
                solutionPdf.chunks.forEachIndexed { idx, chunkData ->
                    docRef.collection("solutionChunks").document("chunk_$idx").set(
                        mapOf(
                            "index" to idx,
                            "data" to chunkData,
                            "ownerUid" to uid,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                updates["solutionFileName"] = solutionPdf.fileName.take(150)
                updates["solutionMimeType"] = "application/pdf"
                updates["solutionSizeBytes"] = solutionPdf.sizeBytes
                updates["solutionChunkCount"] = solutionPdf.chunks.size.toLong()
            }

            if (solutionVideo != null) {
                updates["solutionVideoDriveFileId"] = solutionVideo.fileId.take(128)
                updates["solutionVideoUrl"] = solutionVideo.viewUrl.take(500)
                updates["solutionVideoName"] = solutionVideo.fileName.take(150)
                updates["solutionVideoMimeType"] = solutionVideo.mimeType
                updates["solutionVideoSizeBytes"] = solutionVideo.sizeBytes
                updates["videoFirstViewedAt"] = FieldValue.delete()
                updates["videoDeleteAfter"] = FieldValue.delete()
                updates["videoDeletedAt"] = FieldValue.delete()
            }

            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markDoubtVideoViewed(doubtId: String): Result<Unit> {
        val path = "teacherDoubts/$doubtId"
        return try {
            requireUserId()
            val deleteAfterDate = java.util.Date(System.currentTimeMillis() + 24L * 60L * 60L * 1000L)
            db.collection("teacherDoubts").document(doubtId).update(
                mapOf(
                    "videoFirstViewedAt" to FieldValue.serverTimestamp(),
                    "videoDeleteAfter" to com.google.firebase.Timestamp(deleteAfterDate),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun markDoubtVideoDeleted(doubtId: String): Result<Unit> {
        val path = "teacherDoubts/$doubtId"
        return try {
            requireUserId()
            db.collection("teacherDoubts").document(doubtId).update(
                mapOf(
                    "solutionVideoUrl" to "",
                    "videoDeletedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeDriveBridgeConfig(): Flow<com.example.util.DriveBridgeConfig> = callbackFlow {
        val listener = db.collection("academyConfig").document("driveBridge")
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    trySend(com.example.util.DriveBridgeConfig())
                    return@addSnapshotListener
                }
                val cfg = if (snap != null && snap.exists()) {
                    com.example.util.DriveBridgeConfig(
                        webAppUrl = snap.getString("webAppUrl").orEmpty().trim(),
                        bridgeSecret = snap.getString("bridgeSecret").orEmpty().trim(),
                        ownerEmail = snap.getString("ownerEmail").orEmpty().trim()
                    )
                } else com.example.util.DriveBridgeConfig()
                trySend(cfg)
            }
        awaitClose { listener.remove() }
    }

    suspend fun saveDriveBridgeConfig(config: com.example.util.DriveBridgeConfig): Result<Unit> {
        val path = "academyConfig/driveBridge"
        return try {
            val uid = requireUserId()
            require(config.isConfigured) { "Enter a valid Apps Script /exec URL and secret (min 12 chars)." }
            val payload = mutableMapOf<String, Any>(
                "webAppUrl" to config.webAppUrl.trim().take(400),
                "bridgeSecret" to config.bridgeSecret.trim().take(128),
                "updatedByUid" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (config.ownerEmail.isNotBlank()) {
                payload["ownerEmail"] = config.ownerEmail.trim().take(150)
            }
            db.collection("academyConfig").document("driveBridge").set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeRazorpayPublicConfig(): Flow<com.example.util.RazorpayPublicConfig> = callbackFlow {
        val listener = db.collection("academyConfig").document("razorpayBridge")
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    trySend(com.example.util.RazorpayPublicConfig())
                    return@addSnapshotListener
                }
                val cfg = if (snap != null && snap.exists()) {
                    com.example.util.RazorpayPublicConfig(
                        webAppUrl = snap.getString("webAppUrl").orEmpty().trim(),
                        keyId = snap.getString("keyId").orEmpty().trim(),
                        mode = snap.getString("mode").orEmpty().ifBlank { "test" }
                    )
                } else com.example.util.RazorpayPublicConfig()
                trySend(cfg)
            }
        awaitClose { listener.remove() }
    }

    fun observeRazorpayAdminSecret(): Flow<String> = callbackFlow {
        val listener = db.collection("academyConfig").document("razorpayAdmin")
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    trySend("")
                    return@addSnapshotListener
                }
                trySend(snap?.getString("adminSecret").orEmpty().trim())
            }
        awaitClose { listener.remove() }
    }

    suspend fun saveRazorpayConfig(config: com.example.util.RazorpayAdminConfig): Result<Unit> {
        val path = "academyConfig/razorpayBridge"
        return try {
            val uid = requireUserId()
            require(config.isConfigured) { "Enter a valid Apps Script /exec URL and admin secret (min 12 chars)." }
            val safeMode = if (config.mode == "live" || config.keyId.startsWith("rzp_live_")) "live" else "test"
            val publicPayload = mutableMapOf<String, Any>(
                "webAppUrl" to config.webAppUrl.trim().take(400),
                "mode" to safeMode,
                "updatedByUid" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (config.keyId.isNotBlank()) {
                publicPayload["keyId"] = config.keyId.trim().take(80)
            }
            val adminPayload = mapOf<String, Any>(
                "adminSecret" to config.adminSecret.trim().take(128),
                "updatedByUid" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val batch = db.batch()
            batch.set(db.collection("academyConfig").document("razorpayBridge"), publicPayload)
            batch.set(db.collection("academyConfig").document("razorpayAdmin"), adminPayload)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeStudentOnlinePaymentLogs(studentOwnerUid: String): Flow<List<OnlinePaymentLog>> = callbackFlow {
        val listener = db.collection("onlinePaymentLogs")
            .whereEqualTo("studentOwnerUid", studentOwnerUid)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { it.toObject(OnlinePaymentLog::class.java) }
                    ?.sortedByDescending { it.createdAt?.seconds ?: 0L }
                    .orEmpty()
                trySend(list)
            }
        awaitClose { listener.remove() }
    }

    fun observeAllOnlinePaymentLogs(): Flow<List<OnlinePaymentLog>> = callbackFlow {
        val listener = db.collection("onlinePaymentLogs")
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { it.toObject(OnlinePaymentLog::class.java) }
                    ?.sortedByDescending { it.createdAt?.seconds ?: 0L }
                    .orEmpty()
                trySend(list)
            }
        awaitClose { listener.remove() }
    }

    suspend fun submitOnlinePaymentLog(
        student: StudentRecord,
        paymentId: String,
        orderId: String,
        amountInr: Long,
        installmentLabel: String,
        method: String
    ): Result<Unit> {
        val path = "onlinePaymentLogs/$paymentId"
        return try {
            val uid = requireUserId()
            val payload = mapOf<String, Any>(
                "paymentId" to paymentId.trim(),
                "orderId" to orderId.trim(),
                "studentId" to student.id,
                "studentOwnerUid" to uid,
                "studentName" to student.fullName.take(100),
                "amountInr" to amountInr.coerceIn(1L, 500_000L),
                "installmentLabel" to installmentLabel.trim().ifBlank { "Online Tuition Fee" }.take(80),
                "method" to method.trim().ifBlank { "online" }.take(40),
                "status" to "PENDING_ADMIN_CONFIRM",
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("onlinePaymentLogs").document(paymentId.trim()).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun confirmOnlinePaymentAndIssueReceipt(
        log: OnlinePaymentLog,
        student: StudentRecord,
        adminNote: String = "Verified via Razorpay"
    ): Result<String> {
        val path = "onlinePaymentLogs/${log.paymentId}"
        return try {
            val uid = requireUserId()
            val receiptNo = "RZP-${log.paymentId.takeLast(6).uppercase()}"
            val paymentRef = db.collection("feePayments").document()
            val studentRef = db.collection("students").document(student.id)
            val logRef = db.collection("onlinePaymentLogs").document(log.paymentId)

            db.runTransaction { tx ->
                val snap = tx.get(studentRef)
                val currentPaid = snap.getLong("paidFee") ?: 0L
                val totalFee = snap.getLong("totalAnnualFee") ?: student.totalAnnualFee
                val newPaid = (currentPaid + log.amountInr).coerceAtMost(5_000_000L)
                val effectiveTotal = maxOf(totalFee, newPaid)
                val newStatus = AcademyFormat.computeFeeStatus(newPaid, effectiveTotal)

                val payMap = mutableMapOf<String, Any>(
                    "studentId" to student.id,
                    "studentOwnerUid" to student.ownerUid,
                    "studentName" to student.fullName,
                    "amountInr" to log.amountInr,
                    "paymentMode" to PaymentMode.UPI.name,
                    "installmentLabel" to log.installmentLabel.ifBlank { "Online Tuition Fee" }.take(80),
                    "receiptNumber" to receiptNo,
                    "notes" to "Razorpay ${log.paymentId} (${log.method})".take(200),
                    "recordedByUid" to uid,
                    "paidAt" to FieldValue.serverTimestamp()
                )
                if (student.batchId.isNotBlank()) payMap["batchId"] = student.batchId
                tx.set(paymentRef, payMap)

                tx.update(
                    studentRef,
                    mapOf(
                        "paidFee" to newPaid,
                        "totalAnnualFee" to effectiveTotal,
                        "feeStatus" to newStatus.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.update(
                    logRef,
                    mapOf(
                        "status" to "CONFIRMED",
                        "receiptNumber" to receiptNo,
                        "adminNote" to adminNote.trim().take(200),
                        "verifiedByUid" to uid,
                        "verifiedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(receiptNo)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun markOnlinePaymentFailed(paymentId: String, note: String): Result<Unit> {
        val path = "onlinePaymentLogs/$paymentId"
        return try {
            val uid = requireUserId()
            db.collection("onlinePaymentLogs").document(paymentId).update(
                mapOf(
                    "status" to "FAILED",
                    "adminNote" to note.trim().take(200),
                    "verifiedByUid" to uid,
                    "verifiedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun sendDoubtFollowUp(
        doubtId: String,
        followUpMessage: String
    ): Result<Unit> {
        val path = "teacherDoubts/$doubtId"
        return try {
            requireUserId()
            val cleanMsg = followUpMessage.trim().take(1000)
            require(cleanMsg.isNotEmpty()) { "Please write your follow-up question." }
            db.collection("teacherDoubts").document(doubtId).update(
                mapOf(
                    "followUpMessage" to cleanMsg,
                    "followUpAt" to FieldValue.serverTimestamp(),
                    "status" to TeacherDoubtStatus.PENDING.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTeacherDoubt(doubtId: String): Result<Unit> {
        val path = "teacherDoubts/$doubtId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("teacherDoubts").document(doubtId)
            val qChunks = runCatching {
                docRef.collection("questionChunks").whereEqualTo("ownerUid", uid).get().await()
            }.getOrNull()
            qChunks?.documents?.forEach { runCatching { it.reference.delete().await() } }
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun downloadDoubtQuestionChunks(
        doubtId: String,
        isTeacher: Boolean
    ): Result<List<String>> {
        val path = "teacherDoubts/$doubtId/questionChunks"
        return try {
            val uid = requireUserId()
            val colRef = db.collection("teacherDoubts").document(doubtId).collection("questionChunks")
            val query = if (isTeacher) colRef else colRef.whereEqualTo("ownerUid", uid)
            val snap = query.get().await()
            val chunks = snap.documents
                .sortedBy { it.getLong("index") ?: 0L }
                .mapNotNull { it.getString("data") }
            Result.success(chunks)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun downloadDoubtSolutionChunks(doubtId: String): Result<List<String>> {
        val path = "teacherDoubts/$doubtId/solutionChunks"
        return try {
            requireUserId()
            val snap = db.collection("teacherDoubts").document(doubtId)
                .collection("solutionChunks")
                .get()
                .await()
            val chunks = snap.documents
                .sortedBy { it.getLong("index") ?: 0L }
                .mapNotNull { it.getString("data") }
            Result.success(chunks)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    // =========================================================================
    // LECTURE-ENDING QUIZZES & ANTI-CHEAT LOCKED ATTEMPTS
    // =========================================================================

    fun observeLectureQuizzes(): Flow<List<LectureQuiz>> = flow {
        val uid = requireUserId()
        emitAll(db.collection("lectureQuizzes").observeList<LectureQuiz>("lectureQuizzes", uid))
    }

    fun observeAllQuizAttempts(): Flow<List<QuizAttempt>> = flow {
        val uid = requireUserId()
        emitAll(db.collection("quizAttempts").observeList<QuizAttempt>("quizAttempts", uid))
    }

    fun observeOwnQuizAttempts(studentOwnerUid: String): Flow<List<QuizAttempt>> = flow {
        val uid = requireUserId()
        val effectiveUid = studentOwnerUid.ifBlank { uid }
        emitAll(
            db.collection("quizAttempts")
                .whereEqualTo("studentOwnerUid", effectiveUid)
                .observeList<QuizAttempt>("quizAttempts", effectiveUid)
        )
    }

    suspend fun createLectureQuiz(
        title: String,
        subject: String,
        instructions: String,
        board: AcademicBoard,
        grade: Int,
        stream: AcademicStream,
        branch: String,
        batchId: String,
        durationMinutes: Int,
        availableUntilMillis: Long,
        questions: List<QuizQuestion>,
        authorName: String,
        sendAlert: Boolean = false,
        targetStreamOverride: String? = null,
        targetStreams: List<String> = emptyList()
    ): Result<String> {
        val path = "lectureQuizzes"
        return try {
            val uid = requireUserId()
            require(title.trim().length >= 2) { "Quiz title must be at least 2 characters." }
            require(subject.isNotBlank()) { "Please enter a subject." }
            require(questions.isNotEmpty()) { "Add at least one question." }
            val totalMarks = questions.sumOf { it.marks }.coerceIn(0.5, 1000.0)
            val safeDuration = durationMinutes.coerceIn(1, 180)
            val safeStream = if (grade in 6..10) {
                AcademicStream.FOUNDATION.name
            } else {
                targetStreamOverride?.takeIf { it.isNotBlank() } ?: stream.name
            }
            val docRef = db.collection("lectureQuizzes").document()
            val payload = mutableMapOf<String, Any>(
                "title" to title.trim().take(120),
                "subject" to subject.trim().take(60),
                "board" to board.name,
                "grade" to grade.coerceIn(6, 12),
                "stream" to safeStream,
                "branch" to (if (branch == "ALL" || branch.isBlank()) "ALL" else AcademyBranch.fromRaw(branch).name),
                "durationMinutes" to safeDuration,
                "availableUntil" to Timestamp(java.util.Date(availableUntilMillis)),
                "totalMarks" to totalMarks,
                "questionsJson" to QuizCodec.encodeQuestions(questions),
                "questionCount" to questions.size.coerceIn(1, 100),
                "status" to QuizStatus.ACTIVE.name,
                "authorUid" to uid,
                "authorName" to authorName.trim().ifBlank { "Faculty" }.take(100),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (grade in 11..12 && targetStreams.isNotEmpty()) {
                payload["targetStreams"] = targetStreams
            }
            if (instructions.isNotBlank()) payload["instructions"] = instructions.trim().take(1000)
            if (batchId.isNotBlank()) payload["batchId"] = batchId.trim().take(128)
            docRef.set(payload).await()

            if (sendAlert) {
                runCatching {
                    val deadlineStr = QuizCodec.formatDeadlineMillis(availableUntilMillis)
                    val safeBranch = if (branch == "ALL" || branch.isBlank()) "ALL" else AcademyBranch.fromRaw(branch).name
                    val topic = if (safeBranch != "ALL") {
                        "batch_${safeBranch.lowercase()}_${board.name.lowercase()}_${grade.coerceIn(6, 12)}"
                    } else {
                        "all_students"
                    }
                    val targetScope = if (topic == "all_students") "ALL" else "BRANCH_BATCH"
                    db.collection("pushNotifications").document().set(
                        mapOf(
                            "type" to PushAlertType.EXAM_ALERT.name,
                            "title" to "Lecture Quiz • ${subject.trim().take(40)}".take(120),
                            "message" to "${title.trim().take(80)} • $safeDuration min timer • Submit before $deadlineStr. Leaving app auto-submits.".take(1000),
                            "targetScope" to targetScope,
                            "targetBranch" to safeBranch,
                            "targetBoard" to board.name,
                            "targetGrade" to grade.coerceIn(6, 12),
                            "targetTopic" to topic,
                            "senderUid" to uid,
                            "senderName" to authorName.trim().ifBlank { "MIT Sir's Faculty" }.take(100),
                            "status" to "QUEUED",
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateLectureQuiz(
        quizId: String,
        title: String,
        subject: String,
        instructions: String,
        board: AcademicBoard,
        grade: Int,
        stream: AcademicStream,
        branch: String,
        batchId: String,
        durationMinutes: Int,
        availableUntilMillis: Long,
        questions: List<QuizQuestion>,
        status: QuizStatus = QuizStatus.ACTIVE
    ): Result<Unit> {
        val path = "lectureQuizzes/$quizId"
        return try {
            requireUserId()
            require(title.trim().length >= 2) { "Quiz title must be at least 2 characters." }
            require(subject.isNotBlank()) { "Please enter a subject." }
            require(questions.isNotEmpty()) { "Add at least one question." }
            val totalMarks = questions.sumOf { it.marks }.coerceIn(0.5, 1000.0)
            val updates = mutableMapOf<String, Any>(
                "title" to title.trim().take(120),
                "subject" to subject.trim().take(60),
                "instructions" to instructions.trim().take(1000),
                "board" to board.name,
                "grade" to grade.coerceIn(6, 12),
                "stream" to stream.name,
                "branch" to (if (branch == "ALL" || branch.isBlank()) "ALL" else AcademyBranch.fromRaw(branch).name),
                "batchId" to batchId.trim().take(128),
                "durationMinutes" to durationMinutes.coerceIn(1, 180),
                "availableUntil" to Timestamp(java.util.Date(availableUntilMillis)),
                "totalMarks" to totalMarks,
                "questionsJson" to QuizCodec.encodeQuestions(questions),
                "questionCount" to questions.size.coerceIn(1, 100),
                "status" to status.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("lectureQuizzes").document(quizId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setLectureQuizStatus(quizId: String, status: QuizStatus): Result<Unit> {
        val path = "lectureQuizzes/$quizId"
        return try {
            requireUserId()
            db.collection("lectureQuizzes").document(quizId).update(
                mapOf(
                    "status" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteLectureQuiz(quizId: String): Result<Unit> {
        val path = "lectureQuizzes/$quizId"
        return try {
            requireUserId()
            val attemptDocs = runCatching {
                db.collection("quizAttempts").whereEqualTo("quizId", quizId).get().await()
            }.getOrNull()
            attemptDocs?.documents?.forEach { runCatching { it.reference.delete().await() } }
            db.collection("lectureQuizzes").document(quizId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun startQuizAttempt(
        quiz: LectureQuiz,
        profile: UserProfile,
        student: StudentRecord?
    ): Result<QuizAttempt> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val attemptId = QuizCodec.deterministicAttemptId(quiz.id, uid)
        val path = "quizAttempts/$attemptId"
        return try {
            val docRef = db.collection("quizAttempts").document(attemptId)
            val existingSnap = docRef.get().await()
            if (existingSnap.exists()) {
                val existingAttempt = existingSnap.toObject(QuizAttempt::class.java)
                if (existingAttempt != null) {
                    return Result.success(existingAttempt)
                }
            }
            val nowMs = System.currentTimeMillis()
            val durationEndMs = nowMs + quiz.durationMinutesInt * 60_000L
            val effectiveDeadlineMs = if (quiz.availableUntilMillis > 0L) {
                minOf(durationEndMs, quiz.availableUntilMillis)
            } else {
                durationEndMs
            }
            require(effectiveDeadlineMs > nowMs + 1000L) {
                "This quiz availability deadline has already passed."
            }
            val safeMax = quiz.totalMarks.coerceAtLeast(1.0)
            val deadlineTs = Timestamp(java.util.Date(effectiveDeadlineMs))
            val payload = mutableMapOf<String, Any>(
                "quizId" to quiz.id,
                "quizTitle" to quiz.title.take(120),
                "subject" to quiz.subject.take(60),
                "board" to profile.board,
                "grade" to profile.gradeInt,
                "stream" to profile.stream,
                "branch" to profile.branch,
                "studentId" to (student?.id?.ifBlank { uid } ?: uid),
                "studentOwnerUid" to uid,
                "studentName" to profile.displayName.ifBlank { "Student" }.take(100),
                "status" to "IN_PROGRESS",
                "answersJson" to "{}",
                "score" to 0.0,
                "maxMarks" to safeMax,
                "percentage" to 0.0,
                "gradeLabel" to "In Progress",
                "submitReason" to QuizSubmitReason.IN_PROGRESS.name,
                "leftAppDetected" to false,
                "startedAt" to FieldValue.serverTimestamp(),
                "deadlineAt" to deadlineTs,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!student?.batchId.isNullOrBlank()) payload["batchId"] = student!!.batchId
            val roll = student?.rollNumber?.ifBlank { profile.rollNumber } ?: profile.rollNumber
            if (roll.isNotBlank()) payload["rollNumber"] = roll.take(40)
            docRef.set(payload).await()
            val created = QuizAttempt(
                id = attemptId,
                quizId = quiz.id,
                quizTitle = quiz.title,
                subject = quiz.subject,
                board = profile.board,
                grade = profile.grade,
                stream = profile.stream,
                branch = profile.branch,
                batchId = student?.batchId.orEmpty(),
                studentId = student?.id?.ifBlank { uid } ?: uid,
                studentOwnerUid = uid,
                studentName = profile.displayName.ifBlank { "Student" },
                rollNumber = roll,
                status = "IN_PROGRESS",
                answersJson = "{}",
                score = 0.0,
                maxMarks = safeMax,
                percentage = 0.0,
                gradeLabel = "In Progress",
                submitReason = QuizSubmitReason.IN_PROGRESS.name,
                leftAppDetected = false,
                startedAt = Timestamp(java.util.Date(nowMs)),
                deadlineAt = deadlineTs
            )
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveQuizAttemptProgress(
        attemptId: String,
        answers: Map<String, Int>
    ): Result<Unit> {
        val path = "quizAttempts/$attemptId"
        return try {
            requireUserId()
            db.collection("quizAttempts").document(attemptId).update(
                mapOf(
                    "answersJson" to QuizCodec.encodeAnswers(answers),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun submitQuizAttempt(
        attemptId: String,
        quiz: LectureQuiz,
        answers: Map<String, Int>,
        reason: QuizSubmitReason
    ): Result<QuizAttempt> {
        val path = "quizAttempts/$attemptId"
        return try {
            requireUserId()
            val graded = QuizCodec.grade(quiz.parsedQuestions, answers)
            val safeReason = if (reason == QuizSubmitReason.IN_PROGRESS) QuizSubmitReason.MANUAL else reason
            val leftApp = safeReason == QuizSubmitReason.LEFT_APP
            val encodedAnswers = QuizCodec.encodeAnswers(answers)
            val updateMap = mapOf<String, Any>(
                "answersJson" to encodedAnswers,
                "score" to graded.score,
                "percentage" to graded.percentage,
                "gradeLabel" to graded.gradeLabel,
                "status" to "SUBMITTED",
                "submitReason" to safeReason.name,
                "leftAppDetected" to leftApp,
                "submittedAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("quizAttempts").document(attemptId).update(updateMap).await()
            val snap = runCatching { db.collection("quizAttempts").document(attemptId).get().await() }.getOrNull()
            val attempt = snap?.toObject(QuizAttempt::class.java) ?: QuizAttempt(
                id = attemptId,
                quizId = quiz.id,
                quizTitle = quiz.title,
                subject = quiz.subject,
                status = "SUBMITTED",
                answersJson = encodedAnswers,
                score = graded.score,
                maxMarks = graded.maxMarks,
                percentage = graded.percentage,
                gradeLabel = graded.gradeLabel,
                submitReason = safeReason.name,
                leftAppDetected = leftApp,
                submittedAt = Timestamp.now()
            )
            Result.success(attempt)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun resetQuizAttempt(attemptId: String): Result<Unit> {
        val path = "quizAttempts/$attemptId"
        return try {
            requireUserId()
            db.collection("quizAttempts").document(attemptId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Parent / Guardian Read-Only Portal ---

    suspend fun saveParentProfile(
        fullName: String,
        phone: String,
        branch: AcademyBranch = AcademyBranch.GGC,
        childHint: String = "",
        isUpdate: Boolean = false
    ): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val trimmedName = fullName.trim()
            require(trimmedName.length in 2..100) { "Parent name must be 2 to 100 characters." }
            val cleanPhone = phone.trim().take(20)
            require(cleanPhone.length >= 10) { "Please enter a valid 10-digit phone number." }

            val docRef = db.collection("users").document(uid)
            val data = mutableMapOf<String, Any>(
                "displayName" to trimmedName,
                "email" to (auth.currentUser?.email ?: "").take(150),
                "parentPhone" to cleanPhone,
                "branch" to branch.name,
                "childHint" to childHint.trim().take(200),
                "profileComplete" to true,
                "alertsEnabled" to true,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isUpdate) {
                docRef.update(data).await()
            } else {
                data["uid"] = uid
                data["role"] = UserRole.PARENT.name
                data["roleStatus"] = RoleStatus.APPROVED.name
                data["linkedStudentIds"] = emptyList<String>()
                data["linkedStudentOwnerUids"] = emptyList<String>()
                data["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(data).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isUpdate) OperationType.UPDATE else OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitParentLinkRequest(profile: UserProfile, childHint: String): Result<Unit> {
        val path = "adminInbox"
        return try {
            val uid = requireUserId()
            val cleanHint = childHint.trim().ifBlank { profile.childHint.trim() }
            require(cleanHint.isNotBlank()) { "Please enter your child's name, roll number, or email." }
            val msg = buildString {
                append("Parent: ${profile.displayName}")
                if (profile.email.isNotBlank()) append(" (${profile.email})")
                if (profile.parentPhone.isNotBlank()) append(" • Phone: ${profile.parentPhone}")
                append("\nParent UID: $uid")
                append("\nChild hint: $cleanHint")
            }
            db.collection("adminInbox").add(
                mapOf(
                    "type" to AdminInboxType.PARENT_LINK_REQUEST.name,
                    "severity" to AdminInboxSeverity.INFO.name,
                    "title" to "Parent Link Request: ${profile.displayName}".take(120),
                    "message" to msg.take(1000),
                    "branch" to profile.branchEnum.name,
                    "referenceId" to uid,
                    "resolved" to false,
                    "createdByUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun linkParentToStudent(student: StudentRecord, parentEmailOrUid: String): Result<String> {
        val path = "students/${student.id}"
        return try {
            requireUserId()
            val key = parentEmailOrUid.trim()
            require(key.isNotBlank()) { "Enter the parent's registered email or Parent UID." }

            // Look up parent user doc by email (case-sensitive stored lowercase first, fallback direct UID)
            val parentDoc = if (key.contains("@")) {
                val lower = key.lowercase(java.util.Locale.US)
                val byEmail = db.collection("users")
                    .whereEqualTo("role", UserRole.PARENT.name)
                    .whereEqualTo("email", lower)
                    .get().await().documents.firstOrNull()
                    ?: db.collection("users")
                        .whereEqualTo("role", UserRole.PARENT.name)
                        .whereEqualTo("email", key)
                        .get().await().documents.firstOrNull()
                byEmail
            } else {
                val snap = db.collection("users").document(key).get().await()
                if (snap.exists() && snap.getString("role") == UserRole.PARENT.name) snap else null
            } ?: return Result.failure(IllegalArgumentException("No Parent account found for \"$key\". Ask the parent to sign up as Parent / Guardian first."))

            val parentUid = parentDoc.id
            val parentEmail = (parentDoc.getString("email") ?: "").trim()

            // Remove old parent's link if changing
            val prevParentUid = student.parentOwnerUid.trim()
            val batch = db.batch()
            if (prevParentUid.isNotBlank() && prevParentUid != parentUid) {
                batch.update(
                    db.collection("users").document(prevParentUid),
                    mapOf(
                        "linkedStudentIds" to FieldValue.arrayRemove(student.id),
                        "linkedStudentOwnerUids" to FieldValue.arrayRemove(student.ownerUid),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.update(
                db.collection("students").document(student.id),
                mapOf(
                    "parentOwnerUid" to parentUid,
                    "parentEmail" to parentEmail.take(150),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val parentUpdate = mutableMapOf<String, Any>(
                "linkedStudentIds" to FieldValue.arrayUnion(student.id),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (student.ownerUid.isNotBlank()) {
                parentUpdate["linkedStudentOwnerUids"] = FieldValue.arrayUnion(student.ownerUid)
            }
            batch.update(db.collection("users").document(parentUid), parentUpdate)
            batch.commit().await()
            Result.success(parentDoc.getString("displayName") ?: parentEmail.ifBlank { parentUid })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun unlinkParentFromStudent(student: StudentRecord): Result<Unit> {
        val path = "students/${student.id}"
        return try {
            requireUserId()
            val prevParentUid = student.parentOwnerUid.trim()
            val batch = db.batch()
            batch.update(
                db.collection("students").document(student.id),
                mapOf(
                    "parentOwnerUid" to "",
                    "parentEmail" to "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (prevParentUid.isNotBlank()) {
                batch.update(
                    db.collection("users").document(prevParentUid),
                    mapOf(
                        "linkedStudentIds" to FieldValue.arrayRemove(student.id),
                        "linkedStudentOwnerUids" to FieldValue.arrayRemove(student.ownerUid),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeLinkedChildren(parentUid: String): Flow<List<StudentRecord>> = flow {
        requireUserId()
        emitAll(
            db.collection("students")
                .whereEqualTo("parentOwnerUid", parentUid)
                .observeList("students", parentUid)
        )
    }

    fun observeParentTargetedAlerts(parentUid: String): Flow<List<PushNotificationAlert>> = flow {
        requireUserId()
        emitAll(
            db.collection("pushNotifications")
                .whereEqualTo("targetParentUid", parentUid)
                .observeList("pushNotifications", parentUid)
        )
    }
}
