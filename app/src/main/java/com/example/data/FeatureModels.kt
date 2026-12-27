package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// =============================================================================
// 1. Student Paper Checking & AI Practice Loop
// =============================================================================

enum class PracticeStatus(val label: String) {
    NONE("No Mistakes"),
    PENDING("Practice Due"),
    VERIFYING("AI Checking"),
    NEEDS_RETRY("Retry Required"),
    COMPLETED("AI Verified"),
    OVERDUE("Deadline Missed");

    companion object {
        fun fromRaw(raw: String?): PracticeStatus =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

data class CheckedPaperQuestion(
    val qNo: String = "",
    val questionSnippet: String = "",
    val studentAnswerSummary: String = "",
    val status: String = "WRONG", // CORRECT | PARTIAL | WRONG | BLANK
    val marksAwarded: Double = 0.0,
    val maxMarks: Double = 1.0,
    val feedback: String = ""
) {
    val needsPractice: Boolean get() = status != "CORRECT"
}

data class PracticeQuestionItem(
    val id: String = "",
    val sourceQNo: String = "",
    val sourceTopic: String = "",
    val prompt: String = "",
    val hint: String = ""
)

@Keep
@IgnoreExtraProperties
data class PracticeDeadlineRule(
    @DocumentId val id: String = "practiceRule",
    val mode: String = "RELATIVE_HOURS", // RELATIVE_HOURS | FIXED_DATE
    val deadlineHours: Long = 48L,
    val fixedDeadlineAt: Timestamp? = null,
    val note: String = "",
    val updatedByUid: String = "",
    val updatedByName: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun computeDeadlineFrom(nowMillis: Long = System.currentTimeMillis()): Timestamp {
        if (mode == "FIXED_DATE" && fixedDeadlineAt != null && fixedDeadlineAt.toDate().time > nowMillis) {
            return fixedDeadlineAt
        }
        val safeHours = deadlineHours.coerceIn(1L, 720L)
        return Timestamp(Date(nowMillis + safeHours * 3600_000L))
    }

    val summaryLabel: String
        get() = if (mode == "FIXED_DATE" && fixedDeadlineAt != null) {
            "Fixed: ${FeatureFormat.formatDateTime(fixedDeadlineAt)}"
        } else {
            "Uniform ${deadlineHours.coerceIn(1L, 720L)}h after paper publish"
        }
}

@Keep
@IgnoreExtraProperties
data class CheckedPaper(
    @DocumentId val id: String = "",
    val testTitle: String = "",
    val subject: String = "",
    val board: String = AcademicBoard.CBSE.name,
    val grade: Long = 10L,
    val stream: String = AcademicStream.FOUNDATION.name,
    val branch: String = AcademyBranch.GGC.name,
    val batchId: String = "",
    val studentId: String = "",
    val studentOwnerUid: String = "",
    val studentName: String = "",
    val rollNumber: String = "",
    val examDate: String = "",
    val marksObtained: Double = 0.0,
    val maxMarks: Double = 100.0,
    val percentage: Double = 0.0,
    val gradeLabel: String = "",
    val teacherFeedback: String = "",
    val questionsJson: String = "[]",
    val wrongCount: Long = 0L,
    val practiceQuestionsJson: String = "[]",
    val practiceCount: Long = 0L,
    val practiceStatus: String = PracticeStatus.NONE.name,
    val practiceDeadlineAt: Timestamp? = null,
    val practicePdfName: String = "",
    val practicePdfSizeBytes: Long = 0L,
    val practicePdfChunkCount: Long = 0L,
    val aiVerificationSummary: String = "",
    val aiVerifiedAt: Timestamp? = null,
    val deadlineAlertSent: Boolean = false,
    val publishedByUid: String = "",
    val publishedByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val practiceStatusEnum: PracticeStatus get() = PracticeStatus.fromRaw(practiceStatus)
    val boardEnum: AcademicBoard get() = AcademicBoard.fromRaw(board)
    val streamEnum: AcademicStream get() = AcademicStream.fromRaw(stream)
    val branchEnum: AcademyBranch get() = AcademyBranch.fromRaw(branch)
    val gradeInt: Int get() = grade.toInt().coerceIn(6, 12)
    val parsedQuestions: List<CheckedPaperQuestion> get() = FeatureCodec.decodeCheckedQuestions(questionsJson)
    val parsedPracticeQuestions: List<PracticeQuestionItem> get() = FeatureCodec.decodePracticeQuestions(practiceQuestionsJson)
    val deadlineMillis: Long get() = practiceDeadlineAt?.toDate()?.time ?: 0L
    val hasPracticeTask: Boolean get() = practiceCount > 0L
    val overdueNow: Boolean
        get() = hasPracticeTask &&
            practiceStatusEnum != PracticeStatus.COMPLETED &&
            deadlineMillis > 0L &&
            System.currentTimeMillis() > deadlineMillis
    val hasUploadedPdf: Boolean get() = practicePdfChunkCount > 0L && practicePdfName.isNotBlank()
}

// =============================================================================
// 2. Take Tests from Home (Remote Online Tests)
// =============================================================================

data class OnlineTestQuestion(
    val id: String = "",
    val type: String = "MCQ", // MCQ | SHORT_ANSWER
    val text: String = "",
    val marks: Double = 1.0,
    val options: List<String> = listOf("", "", "", ""),
    val correctIndex: Int = 0
)

@Keep
@IgnoreExtraProperties
data class OnlineTest(
    @DocumentId val id: String = "",
    val title: String = "",
    val subject: String = "",
    val instructions: String = "",
    val board: String = AcademicBoard.CBSE.name,
    val grade: Long = 10L,
    val stream: String = AcademicStream.FOUNDATION.name,
    val targetStreams: List<String> = emptyList(),
    val branch: String = "ALL",
    val batchId: String = "",
    val durationMinutes: Long = 45L,
    val dueAt: Timestamp? = null,
    val totalMarks: Double = 10.0,
    val questionsJson: String = "[]",
    val questionCount: Long = 0L,
    val status: String = "ACTIVE", // ACTIVE | CLOSED
    val authorUid: String = "",
    val authorName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val boardEnum: AcademicBoard get() = AcademicBoard.fromRaw(board)
    val streamEnum: AcademicStream get() = AcademicStream.fromRaw(stream)
    val gradeInt: Int get() = grade.toInt().coerceIn(6, 12)
    val active: Boolean get() = status == "ACTIVE"
    val dueMillis: Long get() = dueAt?.toDate()?.time ?: 0L
    val pastDue: Boolean get() = dueMillis > 0L && System.currentTimeMillis() > dueMillis
    val parsedQuestions: List<OnlineTestQuestion> get() = FeatureCodec.decodeOnlineTestQuestions(questionsJson)
    val branchLabel: String
        get() = if (branch == "ALL" || branch.isBlank()) "All Branches" else AcademyBranch.fromRaw(branch).shortLabel

    fun matchesStudent(profile: UserProfile, student: StudentRecord?): Boolean {
        val boardOk = board == profile.board
        val gradeOk = gradeInt == profile.gradeInt
        val effectiveStream = student?.stream?.takeIf { it.isNotBlank() } ?: profile.stream
        val streamOk = AcademicStream.matchesStreamTarget(
            studentGrade = profile.gradeInt,
            studentStreamRaw = effectiveStream,
            targetStream = stream,
            targetStreams = targetStreams
        )
        val branchOk = branch == "ALL" || branch.isBlank() || branch == profile.branch
        val batchOk = batchId.isBlank() || student?.batchId.isNullOrBlank() || batchId == student?.batchId
        return boardOk && gradeOk && streamOk && branchOk && batchOk
    }
}

@Keep
@IgnoreExtraProperties
data class OnlineTestSubmission(
    @DocumentId val id: String = "",
    val testId: String = "",
    val testTitle: String = "",
    val subject: String = "",
    val studentId: String = "",
    val studentOwnerUid: String = "",
    val studentName: String = "",
    val rollNumber: String = "",
    val answersJson: String = "{}",
    val autoScore: Double = 0.0,
    val totalScore: Double = 0.0,
    val maxMarks: Double = 1.0,
    val percentage: Double = 0.0,
    val status: String = "SUBMITTED", // SUBMITTED | GRADED
    val teacherFeedback: String = "",
    val submitReason: String = "MANUAL", // MANUAL | TIME_EXPIRED
    @ServerTimestamp val submittedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedAnswers: Map<String, String> get() = FeatureCodec.decodeStringMap(answersJson)
}

// =============================================================================
// 3. Admin Inbox (Centralized Actionable Alerts)
// =============================================================================

enum class AdminInboxType(val label: String) {
    AT_RISK_STUDENT("At-Risk Student"),
    MISSED_PRACTICE_DEADLINE("Missed Practice"),
    STUDENT_UPDATE("Student Update"),
    PRACTICE_COMPLETED("Practice Verified"),
    LEAVE_REQUEST("Leave Request"),
    PARENT_LINK_REQUEST("Parent Link Request"),
    SYSTEM("Alert");

    companion object {
        fun fromRaw(raw: String?): AdminInboxType =
            entries.firstOrNull { it.name == raw } ?: SYSTEM
    }
}

enum class AdminInboxSeverity(val label: String) {
    CRITICAL("Critical"),
    WARNING("Warning"),
    INFO("Info");

    companion object {
        fun fromRaw(raw: String?): AdminInboxSeverity =
            entries.firstOrNull { it.name == raw } ?: INFO
    }
}

@Keep
@IgnoreExtraProperties
data class AdminInboxItem(
    @DocumentId val id: String = "",
    val type: String = AdminInboxType.STUDENT_UPDATE.name,
    val severity: String = AdminInboxSeverity.INFO.name,
    val title: String = "",
    val message: String = "",
    val studentId: String = "",
    val studentOwnerUid: String = "",
    val studentName: String = "",
    val branch: String = "ALL",
    val referenceId: String = "",
    val resolved: Boolean = false,
    val resolvedByName: String = "",
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val typeEnum: AdminInboxType get() = AdminInboxType.fromRaw(type)
    val severityEnum: AdminInboxSeverity get() = AdminInboxSeverity.fromRaw(severity)
}

// =============================================================================
// 4. Role-Split Leave Management
// =============================================================================

enum class LeaveCategory(val label: String) {
    CASUAL("Casual Leave"),
    APPROVED("Approved Leave"),
    STUDENT_ADVANCE("Student Leave");

    companion object {
        fun fromRaw(raw: String?): LeaveCategory =
            entries.firstOrNull { it.name == raw } ?: CASUAL
    }
}

enum class LeaveStatus(val label: String) {
    PENDING("Pending Review"),
    APPROVED("Approved"),
    REJECTED("Rejected");

    companion object {
        fun fromRaw(raw: String?): LeaveStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

@Keep
@IgnoreExtraProperties
data class LeaveRequest(
    @DocumentId val id: String = "",
    val applicantUid: String = "",
    val applicantName: String = "",
    val applicantRole: String = UserRole.STUDENT.name, // STUDENT | TEACHER
    val branch: String = AcademyBranch.GGC.name,
    val category: String = LeaveCategory.STUDENT_ADVANCE.name,
    val startDate: String = "",
    val endDate: String = "",
    val reason: String = "",
    val status: String = LeaveStatus.PENDING.name,
    val reviewerNote: String = "",
    val reviewedByUid: String = "",
    val reviewedByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val categoryEnum: LeaveCategory get() = LeaveCategory.fromRaw(category)
    val statusEnum: LeaveStatus get() = LeaveStatus.fromRaw(status)
    val branchEnum: AcademyBranch get() = AcademyBranch.fromRaw(branch)
}

// =============================================================================
// 5. Operable Class Timetable
// =============================================================================

enum class DayOfWeekSlot(val shortLabel: String, val fullLabel: String, val order: Int) {
    MON("Mon", "Monday", 1),
    TUE("Tue", "Tuesday", 2),
    WED("Wed", "Wednesday", 3),
    THU("Thu", "Thursday", 4),
    FRI("Fri", "Friday", 5),
    SAT("Sat", "Saturday", 6),
    SUN("Sun", "Sunday", 7);

    companion object {
        fun fromRaw(raw: String?): DayOfWeekSlot =
            entries.firstOrNull { it.name == raw } ?: MON
    }
}

@Keep
@IgnoreExtraProperties
data class TimetableSlot(
    @DocumentId val id: String = "",
    val day: String = DayOfWeekSlot.MON.name,
    val startTime: String = "04:00 PM",
    val endTime: String = "05:00 PM",
    val sortMinutes: Long = 960L,
    val subject: String = "",
    val teacherName: String = "",
    val room: String = "",
    val board: String = AcademicBoard.CBSE.name,
    val grade: Long = 10L,
    val stream: String = AcademicStream.FOUNDATION.name,
    val targetStreams: List<String> = emptyList(),
    val branch: String = AcademyBranch.GGC.name,
    val batchId: String = "",
    val notes: String = "",
    val updatedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val dayEnum: DayOfWeekSlot get() = DayOfWeekSlot.fromRaw(day)
    val boardEnum: AcademicBoard get() = AcademicBoard.fromRaw(board)
    val streamEnum: AcademicStream get() = AcademicStream.fromRaw(stream)
    val branchEnum: AcademyBranch get() = AcademyBranch.fromRaw(branch)
    val gradeInt: Int get() = grade.toInt().coerceIn(6, 12)

    fun matchesStudent(profile: UserProfile, student: StudentRecord?): Boolean {
        val boardOk = board == profile.board
        val gradeOk = gradeInt == profile.gradeInt
        val effectiveStream = student?.stream?.takeIf { it.isNotBlank() } ?: profile.stream
        val streamOk = AcademicStream.matchesStreamTarget(
            studentGrade = profile.gradeInt,
            studentStreamRaw = effectiveStream,
            targetStream = stream,
            targetStreams = targetStreams
        )
        val branchOk = branch == profile.branch
        val batchOk = batchId.isBlank() || student?.batchId.isNullOrBlank() || batchId == student?.batchId
        return boardOk && gradeOk && streamOk && branchOk && batchOk
    }
}

// =============================================================================
// 6. Admin Advertisement, Event & Announcement Popups
// =============================================================================

enum class PopupKind(val label: String) {
    ANNOUNCEMENT("Announcement"),
    EVENT("Event"),
    ADVERTISEMENT("Highlight");

    companion object {
        fun fromRaw(raw: String?): PopupKind =
            entries.firstOrNull { it.name == raw } ?: ANNOUNCEMENT
    }
}

enum class PopupAudience(val label: String) {
    ALL("Everyone"),
    STUDENTS("Students"),
    TEACHERS("Teachers");

    companion object {
        fun fromRaw(raw: String?): PopupAudience =
            entries.firstOrNull { it.name == raw } ?: ALL
    }
}

enum class PopupFrequency(val label: String) {
    ONCE_PER_USER("Once per user"),
    ONCE_PER_SESSION("Once per session");

    companion object {
        fun fromRaw(raw: String?): PopupFrequency =
            entries.firstOrNull { it.name == raw } ?: ONCE_PER_USER
    }
}

@Keep
@IgnoreExtraProperties
data class AcademyPopup(
    @DocumentId val id: String = "",
    val kind: String = PopupKind.ANNOUNCEMENT.name,
    val title: String = "",
    val message: String = "",
    val imageUrl: String = "",
    val ctaLabel: String = "",
    val ctaUrl: String = "",
    val audience: String = PopupAudience.ALL.name,
    val targetGrade: Long = 0L,
    val targetStream: String = "ALL",
    val targetStreams: List<String> = emptyList(),
    val frequency: String = PopupFrequency.ONCE_PER_USER.name,
    val active: Boolean = true,
    val expiresAt: Timestamp? = null,
    val createdByUid: String = "",
    val createdByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val kindEnum: PopupKind get() = PopupKind.fromRaw(kind)
    val audienceEnum: PopupAudience get() = PopupAudience.fromRaw(audience)
    val frequencyEnum: PopupFrequency get() = PopupFrequency.fromRaw(frequency)
    val targetGradeInt: Int get() = targetGrade.toInt()
    val expired: Boolean get() = expiresAt != null && System.currentTimeMillis() > expiresAt.toDate().time

    fun matchesRole(role: UserRole): Boolean = when (audienceEnum) {
        PopupAudience.ALL -> true
        PopupAudience.STUDENTS -> role == UserRole.STUDENT
        PopupAudience.TEACHERS -> role == UserRole.TEACHER
    }

    fun matchesTarget(role: UserRole, grade: Int?, streamRaw: String?): Boolean {
        if (!matchesRole(role)) return false
        if (role != UserRole.STUDENT) return true
        val g = grade ?: return true
        if (targetGradeInt in 6..12 && targetGradeInt != g) return false
        if (g in 11..12) {
            return AcademicStream.matchesStreamTarget(
                studentGrade = g,
                studentStreamRaw = streamRaw,
                targetStream = targetStream,
                targetStreams = targetStreams
            )
        }
        return true
    }
}

// =============================================================================
// 7. Usage Monitoring Logs (Admin Dashboard)
// =============================================================================

@Keep
@IgnoreExtraProperties
data class UsageLogEntry(
    @DocumentId val id: String = "",
    val userUid: String = "",
    val userName: String = "",
    val userRole: String = UserRole.STUDENT.name,
    val featureKey: String = "HOME",
    val actionLabel: String = "",
    val branch: String = AcademyBranch.GGC.name,
    val platform: String = "android",
    @ServerTimestamp val createdAt: Timestamp? = null
)

// =============================================================================
// Formatting & Codec Helpers
// =============================================================================

object FeatureFormat {
    private val dateTimeFmt = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
    private val shortDateFmt = SimpleDateFormat("dd MMM", Locale.getDefault())
    private val timeOnlyFmt = SimpleDateFormat("hh:mm a", Locale.getDefault())

    fun formatDateTime(ts: Timestamp?): String {
        if (ts == null) return "—"
        return dateTimeFmt.format(ts.toDate())
    }

    fun formatDateTimeMillis(millis: Long): String {
        if (millis <= 0L) return "—"
        return dateTimeFmt.format(Date(millis))
    }

    fun formatShortDate(iso: String): String {
        if (iso.isBlank()) return ""
        return runCatching {
            val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(iso)
            if (parsed != null) shortDateFmt.format(parsed) else iso
        }.getOrDefault(iso)
    }

    fun formatTimeAgo(ts: Timestamp?): String {
        if (ts == null) return "Just now"
        val diffMin = ((System.currentTimeMillis() - ts.toDate().time) / 60_000L).coerceAtLeast(0L)
        return when {
            diffMin < 1L -> "Just now"
            diffMin < 60L -> "${diffMin}m ago"
            diffMin < 1440L -> "${diffMin / 60L}h ago"
            else -> shortDateFmt.format(ts.toDate())
        }
    }

    fun parseSortMinutes(timeLabel: String): Long {
        return runCatching {
            val dt = timeOnlyFmt.parse(timeLabel.trim()) ?: return@runCatching 960L
            val cal = java.util.Calendar.getInstance().apply { time = dt }
            (cal.get(java.util.Calendar.HOUR_OF_DAY) * 60 + cal.get(java.util.Calendar.MINUTE)).toLong()
        }.getOrDefault(960L)
    }

    fun isSafeHttpsUrl(raw: String): Boolean {
        val clean = raw.trim()
        if (clean.isEmpty()) return false
        return clean.startsWith("https://", ignoreCase = true) || clean.startsWith("http://", ignoreCase = true)
    }
}

object FeatureCodec {
    fun encodeCheckedQuestions(items: List<CheckedPaperQuestion>): String {
        val arr = JSONArray()
        items.forEach { q ->
            val o = JSONObject()
            o.put("qNo", q.qNo)
            o.put("questionSnippet", q.questionSnippet)
            o.put("studentAnswerSummary", q.studentAnswerSummary)
            o.put("status", q.status)
            o.put("marksAwarded", q.marksAwarded)
            o.put("maxMarks", q.maxMarks)
            o.put("feedback", q.feedback)
            arr.put(o)
        }
        return arr.toString()
    }

    fun decodeCheckedQuestions(json: String): List<CheckedPaperQuestion> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                CheckedPaperQuestion(
                    qNo = o.optString("qNo", "Q${i + 1}"),
                    questionSnippet = o.optString("questionSnippet", ""),
                    studentAnswerSummary = o.optString("studentAnswerSummary", ""),
                    status = o.optString("status", "WRONG"),
                    marksAwarded = o.optDouble("marksAwarded", 0.0),
                    maxMarks = o.optDouble("maxMarks", 1.0),
                    feedback = o.optString("feedback", "")
                )
            }
        }.getOrDefault(emptyList())
    }

    fun encodePracticeQuestions(items: List<PracticeQuestionItem>): String {
        val arr = JSONArray()
        items.forEachIndexed { idx, p ->
            val o = JSONObject()
            o.put("id", p.id.ifBlank { "p${idx + 1}" })
            o.put("sourceQNo", p.sourceQNo)
            o.put("sourceTopic", p.sourceTopic)
            o.put("prompt", p.prompt)
            o.put("hint", p.hint)
            arr.put(o)
        }
        return arr.toString()
    }

    fun decodePracticeQuestions(json: String): List<PracticeQuestionItem> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                PracticeQuestionItem(
                    id = o.optString("id", "p${i + 1}"),
                    sourceQNo = o.optString("sourceQNo", ""),
                    sourceTopic = o.optString("sourceTopic", ""),
                    prompt = o.optString("prompt", ""),
                    hint = o.optString("hint", "")
                )
            }
        }.getOrDefault(emptyList())
    }

    fun encodeOnlineTestQuestions(items: List<OnlineTestQuestion>): String {
        val arr = JSONArray()
        items.forEachIndexed { idx, q ->
            val o = JSONObject()
            o.put("id", q.id.ifBlank { "t${idx + 1}" })
            o.put("type", if (q.type == "SHORT_ANSWER") "SHORT_ANSWER" else "MCQ")
            o.put("text", q.text.trim())
            o.put("marks", q.marks.coerceIn(0.5, 100.0))
            val opts = JSONArray()
            (q.options + listOf("", "", "", "")).take(4).forEach { opts.put(it.trim()) }
            o.put("options", opts)
            o.put("correctIndex", q.correctIndex.coerceIn(0, 3))
            arr.put(o)
        }
        return arr.toString()
    }

    fun decodeOnlineTestQuestions(json: String): List<OnlineTestQuestion> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                val optsArr = o.optJSONArray("options")
                val opts = if (optsArr != null) {
                    (List(optsArr.length()) { j -> optsArr.optString(j) } + listOf("", "", "", "")).take(4)
                } else listOf("", "", "", "")
                OnlineTestQuestion(
                    id = o.optString("id", "t${i + 1}"),
                    type = o.optString("type", "MCQ"),
                    text = o.optString("text", ""),
                    marks = o.optDouble("marks", 1.0).coerceIn(0.5, 100.0),
                    options = opts,
                    correctIndex = o.optInt("correctIndex", 0).coerceIn(0, 3)
                )
            }
        }.getOrDefault(emptyList())
    }

    fun encodeStringMap(map: Map<String, String>): String {
        val o = JSONObject()
        map.forEach { (k, v) -> if (k.isNotBlank()) o.put(k, v) }
        return o.toString()
    }

    fun decodeStringMap(json: String): Map<String, String> {
        if (json.isBlank()) return emptyMap()
        return runCatching {
            val o = JSONObject(json)
            val result = mutableMapOf<String, String>()
            val keys = o.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                result[k] = o.optString(k, "")
            }
            result
        }.getOrDefault(emptyMap())
    }
}

// =============================================================================
// 9. Fee Installment Plans & Scheduled Reminders
// =============================================================================

@Keep
@IgnoreExtraProperties
data class FeeInstallment(
    @DocumentId val id: String = "",
    val studentId: String = "",
    val studentOwnerUid: String = "",
    val studentName: String = "",
    val branch: String = AcademyBranch.GGC.name,
    val title: String = "",
    val amountInr: Long = 0L,
    val dueDate: String = "",
    val status: String = "PENDING", // PENDING | PAID | OVERDUE
    val reminderDaysBefore: Long = 3L,
    val lastReminderSentAt: Timestamp? = null,
    val paidReceiptNumber: String = "",
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val isPaid: Boolean get() = status == "PAID"

    val isOverdueNow: Boolean
        get() {
            if (isPaid || dueDate.isBlank()) return false
            return dueDate < AcademyFormat.todayIso()
        }

    val isDueSoon: Boolean
        get() {
            if (isPaid || isOverdueNow || dueDate.isBlank()) return false
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val dueMs = runCatching { fmt.parse(dueDate)?.time }.getOrNull() ?: return false
            val diffDays = ((dueMs - System.currentTimeMillis()) / 86_400_000L)
            return diffDays in 0..reminderDaysBefore.coerceIn(0L, 30L)
        }
}

// =============================================================================
// 10. One-Tap Parent Invite Codes
// =============================================================================

@Keep
@IgnoreExtraProperties
data class ParentInviteCode(
    @DocumentId val id: String = "",
    val code: String = "",
    val studentId: String = "",
    val studentOwnerUid: String = "",
    val studentName: String = "",
    val branch: String = AcademyBranch.GGC.name,
    val used: Boolean = false,
    val usedByUid: String = "",
    val usedByEmail: String = "",
    val createdByUid: String = "",
    val expiresAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val isExpired: Boolean
        get() = expiresAt != null && expiresAt.toDate().time < System.currentTimeMillis()
}

