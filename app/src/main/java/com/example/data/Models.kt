package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt
import org.json.JSONArray
import org.json.JSONObject

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class UserRole(val label: String) {
    TEACHER("Admin / Teacher"),
    STUDENT("Student"),
    PARENT("Parent / Guardian");

    companion object {
        fun fromRaw(raw: String?): UserRole =
            entries.firstOrNull { it.name == raw } ?: STUDENT
    }
}

enum class RoleStatus(val label: String) {
    APPROVED("Approved"),
    PENDING("Pending Approval"),
    REJECTED("Rejected");

    companion object {
        fun fromRaw(raw: String?): RoleStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class AcademicBoard(val label: String, val shortLabel: String) {
    CBSE("CBSE", "CBSE"),
    ICSE_ISC("ICSE / ISC", "ICSE/ISC"),
    GSEB("GSEB", "GSEB"),
    IB("IB", "IB");

    companion object {
        fun fromRaw(raw: String?): AcademicBoard =
            entries.firstOrNull { it.name == raw } ?: CBSE
    }
}

enum class AcademyBranch(
    val label: String,
    val shortLabel: String,
    val badgeLabel: String,
    val address: String,
    val phone: String,
    val telUri: String,
    val timings: String,
    val mapsQuery: String
) {
    GGC(
        label = "GGC (Godrej Garden City)",
        shortLabel = "GGC",
        badgeLabel = "Main Hub",
        address = "F-39 to F-44, City Square Mall (Above Sales India), Godrej Garden City, Jagatpur, Chandkheda, Ahmedabad, Gujarat – 382470",
        phone = "+91 94289 88464",
        telUri = "tel:+919428988464",
        timings = "Mon–Sat: 11:00 AM – 1:30 PM & 3:00 PM – 8:30 PM • Sun: 11:00 AM – 1:00 PM",
        mapsQuery = "geo:0,0?q=City+Square+Mall,+Godrej+Garden+City,+Jagatpur,+Chandkheda,+Ahmedabad+382470"
    ),
    GOTA(
        label = "Gota Branch",
        shortLabel = "Gota",
        badgeLabel = "New S.G. Road",
        address = "C-202, Shukan Gold, Near Vandemataram City, New S.G. Road, Gota, Ahmedabad, Gujarat",
        phone = "+91 90336 52262",
        telUri = "tel:+919033652262",
        timings = "Mon–Sat: 8:00 AM – 8:00 PM",
        mapsQuery = "geo:0,0?q=Shukan+Gold,+Near+Vandemataram+City,+New+SG+Road,+Gota,+Ahmedabad"
    ),
    NEW_RANIP(
        label = "New Ranip Branch",
        shortLabel = "New Ranip",
        badgeLabel = "Ahmedabad",
        address = "New Ranip, Ahmedabad, Gujarat",
        phone = "+91 94289 88464",
        telUri = "tel:+919428988464",
        timings = "Call +91 94289 88464 for New Ranip batch timings",
        mapsQuery = "geo:0,0?q=New+Ranip,+Ahmedabad,+Gujarat"
    );

    companion object {
        fun fromRaw(raw: String?): AcademyBranch =
            entries.firstOrNull { it.name == raw } ?: GGC
    }
}

enum class AcademicStream(val label: String) {
    FOUNDATION("Foundation"),
    SCIENCE("Science"),
    COMMERCE("Commerce"),
    HUMANITIES("Arts");

    companion object {
        fun fromRaw(raw: String?): AcademicStream =
            fromRawOrNull(raw) ?: FOUNDATION

        fun fromRawOrNull(raw: String?): AcademicStream? {
            val clean = raw?.trim()?.uppercase(Locale.US).orEmpty()
            return when (clean) {
                "FOUNDATION" -> FOUNDATION
                "SCIENCE" -> SCIENCE
                "COMMERCE" -> COMMERCE
                "HUMANITIES", "ARTS" -> HUMANITIES
                else -> null
            }
        }

        fun availableForGrade(grade: Int): List<AcademicStream> =
            if (grade in 6..10) listOf(FOUNDATION)
            else listOf(SCIENCE, COMMERCE, HUMANITIES)

        fun displayLabelFor(grade: Int, rawStream: String?): String {
            if (grade in 6..10) return FOUNDATION.label
            return when (val parsed = fromRawOrNull(rawStream)) {
                SCIENCE, COMMERCE, HUMANITIES -> parsed.label
                else -> "Unassigned / All"
            }
        }

        /**
         * Normalizes multi-stream targeting list to canonical Firestore keys (`SCIENCE`, `COMMERCE`, `HUMANITIES`).
         * Empty list means "ALL" streams.
         */
        fun normalizeTargets(streams: Collection<AcademicStream>): List<String> {
            val senior = streams.filter { it != FOUNDATION }.map { it.name }.distinct()
            return if (senior.isEmpty() || senior.size >= 3) emptyList() else senior
        }

        /**
         * Checks whether a student in (grade, streamRaw) matches a targeted stream / targetStreams list.
         * Classes 6–10 ignore streams. For Classes 11–12:
         * - `targetStream` blank or `"ALL"` and empty `targetStreams` matches everyone.
         * - Unassigned/missing stream records match `"ALL"` (and show under `"Unassigned / All"` in rosters).
         */
        fun matchesStreamTarget(
            studentGrade: Int,
            studentStreamRaw: String?,
            targetStream: String?,
            targetStreams: List<String> = emptyList()
        ): Boolean {
            if (studentGrade in 6..10) return true
            val normalizedList = targetStreams.map { it.trim().uppercase(Locale.US) }.filter { it.isNotEmpty() }
            if (normalizedList.contains("ALL")) return true
            val single = targetStream?.trim()?.uppercase(Locale.US).orEmpty()
            val effectiveTargets = if (normalizedList.isNotEmpty()) {
                normalizedList.mapNotNull { fromRawOrNull(it) }.filter { it != FOUNDATION }.toSet()
            } else if (single.isEmpty() || single == "ALL") {
                return true
            } else {
                setOfNotNull(fromRawOrNull(single)).filter { it != FOUNDATION }.toSet()
            }
            if (effectiveTargets.isEmpty()) return true
            val studentStream = fromRawOrNull(studentStreamRaw)
            if (studentStream == null || studentStream == FOUNDATION) return false
            return studentStream in effectiveTargets
        }

        fun formatTargetLabel(targetStream: String?, targetStreams: List<String> = emptyList()): String {
            val normalizedList = targetStreams.map { it.trim().uppercase(Locale.US) }.filter { it.isNotEmpty() }
            if (normalizedList.contains("ALL")) return "All Streams"
            val mapped = normalizedList.mapNotNull { fromRawOrNull(it) }.filter { it != FOUNDATION }
            if (mapped.isNotEmpty()) return mapped.joinToString(", ") { it.label }
            val single = targetStream?.trim()?.uppercase(Locale.US).orEmpty()
            if (single.isEmpty() || single == "ALL") return "All Streams"
            return fromRawOrNull(single)?.label ?: "All Streams"
        }
    }
}

enum class AttendanceStatus(val shortLabel: String, val label: String) {
    PRESENT("P", "Present"),
    ABSENT("A", "Absent"),
    LATE("L", "Late");

    companion object {
        fun fromRaw(raw: String?): AttendanceStatus =
            entries.firstOrNull { it.name == raw } ?: PRESENT
    }
}

enum class FeeStatus(val label: String) {
    PAID("Paid"),
    PARTIAL("Partial"),
    PENDING("Pending");

    companion object {
        fun fromRaw(raw: String?): FeeStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class PaymentMode(val label: String) {
    UPI("UPI"),
    CASH("Cash"),
    BANK_TRANSFER("Bank Transfer"),
    CHEQUE("Cheque");

    companion object {
        fun fromRaw(raw: String?): PaymentMode =
            entries.firstOrNull { it.name == raw } ?: UPI
    }
}

enum class SubmissionType(val label: String) {
    HOME_PDF_REQUIRED("PDF Required"),
    OPTIONAL_PDF("Optional PDF"),
    NOTEBOOK_ONLY("Notebook Check");

    companion object {
        fun fromRaw(raw: String?): SubmissionType =
            entries.firstOrNull { it.name == raw } ?: NOTEBOOK_ONLY
    }
}

enum class SubmissionStatus(val label: String) {
    SUBMITTED("Submitted"),
    REVIEWED("Reviewed"),
    NEEDS_REVISION("Needs Revision");

    companion object {
        fun fromRaw(raw: String?): SubmissionStatus =
            entries.firstOrNull { it.name == raw } ?: SUBMITTED
    }
}

enum class UpdateCategory(val label: String) {
    EXAM_SCHEDULE("Exam Schedule"),
    RESULT_PUBLISHED("Result Published"),
    TIMETABLE_CHANGE("Timetable"),
    HOMEWORK_POSTED("Homework"),
    GENERAL("Notice");

    companion object {
        fun fromRaw(raw: String?): UpdateCategory =
            entries.firstOrNull { it.name == raw } ?: GENERAL
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val uid: String = "",
    val role: String = UserRole.STUDENT.name,
    val roleStatus: String = RoleStatus.PENDING.name,
    val displayName: String = "",
    val email: String = "",
    val studentPhone: String = "",
    val parentPhone: String = "",
    val address: String = "",
    val board: String = AcademicBoard.CBSE.name,
    val grade: Long = 10L,
    val stream: String = AcademicStream.FOUNDATION.name,
    val branch: String = AcademyBranch.GGC.name,
    val branches: List<String> = emptyList(),
    val rollNumber: String = "",
    val subjects: String = "",
    val linkedStudentIds: List<String> = emptyList(),
    val linkedStudentOwnerUids: List<String> = emptyList(),
    val childHint: String = "",
    val profileComplete: Boolean = false,
    val alertsEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val roleEnum: UserRole get() = UserRole.fromRaw(role)
    val roleStatusEnum: RoleStatus get() = RoleStatus.fromRaw(roleStatus)
    val boardEnum: AcademicBoard get() = AcademicBoard.fromRaw(board)
    val streamEnum: AcademicStream get() = AcademicStream.fromRaw(stream)
    val branchEnum: AcademyBranch get() = AcademyBranch.fromRaw(branch)
    val branchesEnum: List<AcademyBranch>
        get() = branches
            .mapNotNull { raw -> AcademyBranch.entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } }
            .distinct()
            .ifEmpty { listOf(branchEnum) }
    val branchesShortLabel: String
        get() = branchesEnum.joinToString(", ") { it.shortLabel }
    val gradeInt: Int get() = grade.toInt().coerceIn(6, 12)
}

@Keep
@IgnoreExtraProperties
data class AcademyBatch(
    @DocumentId val id: String = "",
    val name: String = "",
    val board: String = AcademicBoard.CBSE.name,
    val grade: Long = 10L,
    val stream: String = AcademicStream.FOUNDATION.name,
    val branch: String = AcademyBranch.GGC.name,
    val schedule: String = "",
    val subjects: String = "",
    val teacherUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val boardEnum: AcademicBoard get() = AcademicBoard.fromRaw(board)
    val streamEnum: AcademicStream get() = AcademicStream.fromRaw(stream)
    val branchEnum: AcademyBranch get() = AcademyBranch.fromRaw(branch)
    val gradeInt: Int get() = grade.toInt().coerceIn(6, 12)
}

@Keep
@IgnoreExtraProperties
data class StudentRecord(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val fullName: String = "",
    val rollNumber: String = "",
    val board: String = AcademicBoard.CBSE.name,
    val grade: Long = 10L,
    val stream: String = AcademicStream.FOUNDATION.name,
    val branch: String = AcademyBranch.GGC.name,
    val batchId: String = "",
    val studentPhone: String = "",
    val parentName: String = "",
    val parentPhone: String = "",
    val parentOwnerUid: String = "",
    val parentEmail: String = "",
    val address: String = "",
    val totalAnnualFee: Long = 0L,
    val paidFee: Long = 0L,
    val feeStatus: String = FeeStatus.PENDING.name,
    val attendancePresent: Long = 0L,
    val attendanceTotal: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val boardEnum: AcademicBoard get() = AcademicBoard.fromRaw(board)
    val streamEnum: AcademicStream get() = AcademicStream.fromRaw(stream)
    val branchEnum: AcademyBranch get() = AcademyBranch.fromRaw(branch)
    val feeStatusEnum: FeeStatus get() = FeeStatus.fromRaw(feeStatus)
    val gradeInt: Int get() = grade.toInt().coerceIn(6, 12)
    val pendingFee: Long get() = (totalAnnualFee - paidFee).coerceAtLeast(0L)
    val seniorStreamOrNull: AcademicStream?
        get() = if (gradeInt in 11..12) {
            AcademicStream.fromRawOrNull(stream)?.takeIf { it != AcademicStream.FOUNDATION }
        } else AcademicStream.FOUNDATION
    val streamDisplayLabel: String
        get() = AcademicStream.displayLabelFor(gradeInt, stream)
    val attendancePercent: Int
        get() = if (attendanceTotal <= 0L) 0 else ((attendancePresent.toDouble() / attendanceTotal) * 100.0).roundToInt()
}

@Keep
@IgnoreExtraProperties
data class AttendanceRecord(
    @DocumentId val id: String = "",
    val batchId: String = "",
    val studentId: String = "",
    val studentOwnerUid: String = "",
    val studentName: String = "",
    val rollNumber: String = "",
    val date: String = "",
    val status: String = AttendanceStatus.PRESENT.name,
    val subject: String = "",
    val markedByUid: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val statusEnum: AttendanceStatus get() = AttendanceStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class FeePayment(
    @DocumentId val id: String = "",
    val studentId: String = "",
    val studentOwnerUid: String = "",
    val studentName: String = "",
    val batchId: String = "",
    val amountInr: Long = 0L,
    val paymentMode: String = PaymentMode.UPI.name,
    val installmentLabel: String = "",
    val receiptNumber: String = "",
    val notes: String = "",
    val recordedByUid: String = "",
    @ServerTimestamp val paidAt: Timestamp? = null
) {
    val paymentModeEnum: PaymentMode get() = PaymentMode.fromRaw(paymentMode)
}

@Keep
@IgnoreExtraProperties
data class HomeworkAssignment(
    @DocumentId val id: String = "",
    val title: String = "",
    val instructions: String = "",
    val subject: String = "",
    val batchId: String = "",
    val board: String = AcademicBoard.CBSE.name,
    val grade: Long = 10L,
    val stream: String = AcademicStream.FOUNDATION.name,
    val targetStreams: List<String> = emptyList(),
    val dueDate: String = "",
    val submissionType: String = SubmissionType.HOME_PDF_REQUIRED.name,
    val attachmentName: String = "",
    val attachmentMimeType: String = "",
    val attachmentSizeBytes: Long = 0L,
    val attachmentChunkCount: Long = 0L,
    val externalLinkUrl: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val boardEnum: AcademicBoard get() = AcademicBoard.fromRaw(board)
    val streamEnum: AcademicStream get() = AcademicStream.fromRaw(stream)
    val submissionTypeEnum: SubmissionType get() = SubmissionType.fromRaw(submissionType)
    val hasEmbeddedAttachment: Boolean get() = attachmentChunkCount > 0L && attachmentName.isNotBlank()
    val isImageAttachment: Boolean get() = attachmentMimeType.startsWith("image/")
    val isPdfAttachment: Boolean get() = attachmentMimeType == "application/pdf"
    val gradeInt: Int get() = grade.toInt().coerceIn(6, 12)
}

@Keep
@IgnoreExtraProperties
data class HomeworkSubmission(
    @DocumentId val id: String = "",
    val homeworkId: String = "",
    val batchId: String = "",
    val studentId: String = "",
    val studentOwnerUid: String = "",
    val studentName: String = "",
    val rollNumber: String = "",
    val fileName: String = "",
    val mimeType: String = "application/pdf",
    val fileSizeBytes: Long = 0L,
    val chunkCount: Long = 0L,
    val externalLinkUrl: String = "",
    val studentNote: String = "",
    val status: String = SubmissionStatus.SUBMITTED.name,
    val teacherFeedback: String = "",
    @ServerTimestamp val submittedAt: Timestamp? = null,
    val reviewedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val statusEnum: SubmissionStatus get() = SubmissionStatus.fromRaw(status)
    val hasEmbeddedPdf: Boolean get() = chunkCount > 0L && fileName.isNotBlank()
}

@Keep
@IgnoreExtraProperties
data class TestResult(
    @DocumentId val id: String = "",
    val testTitle: String = "",
    val subject: String = "",
    val batchId: String = "",
    val board: String = AcademicBoard.CBSE.name,
    val grade: Long = 10L,
    val stream: String = AcademicStream.FOUNDATION.name,
    val studentId: String = "",
    val studentOwnerUid: String = "",
    val studentName: String = "",
    val marksObtained: Double = 0.0,
    val maxMarks: Double = 100.0,
    val percentage: Double = 0.0,
    val gradeLabel: String = "",
    val examDate: String = "",
    val remarks: String = "",
    val publishedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val boardEnum: AcademicBoard get() = AcademicBoard.fromRaw(board)
    val streamEnum: AcademicStream get() = AcademicStream.fromRaw(stream)
    val gradeInt: Int get() = grade.toInt().coerceIn(6, 12)
}

@Keep
@IgnoreExtraProperties
data class ExamUpdate(
    @DocumentId val id: String = "",
    val title: String = "",
    val message: String = "",
    val category: String = UpdateCategory.GENERAL.name,
    val targetBoard: String = "ALL",
    val targetGrade: Long = 0L,
    val targetStream: String = "ALL",
    val targetStreams: List<String> = emptyList(),
    val batchId: String = "",
    val examDate: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val important: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val categoryEnum: UpdateCategory get() = UpdateCategory.fromRaw(category)
    val targetGradeInt: Int get() = targetGrade.toInt()
}

enum class TestRequestStatus(val label: String) {
    PENDING("Pending Admin"),
    APPROVED("Approved & Sent"),
    REJECTED("Declined");

    companion object {
        fun fromRaw(raw: String): TestRequestStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PENDING
    }
}

@Keep
@IgnoreExtraProperties
data class TestRequest(
    @DocumentId val id: String = "",
    val requesterUid: String = "",
    val requesterName: String = "",
    val testTitle: String = "",
    val subject: String = "",
    val proposedDate: String = "",
    val board: String = AcademicBoard.CBSE.name,
    val grade: Long = 10L,
    val stream: String = AcademicStream.FOUNDATION.name,
    val branch: String = AcademyBranch.GGC.name,
    val message: String = "",
    val status: String = TestRequestStatus.PENDING.name,
    val adminNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val boardEnum: AcademicBoard get() = AcademicBoard.fromRaw(board)
    val streamEnum: AcademicStream get() = AcademicStream.fromRaw(stream)
    val branchEnum: AcademyBranch get() = AcademyBranch.fromRaw(branch)
    val statusEnum: TestRequestStatus get() = TestRequestStatus.fromRaw(status)
    val gradeInt: Int get() = grade.toInt().coerceIn(6, 12)
}

@Keep
@IgnoreExtraProperties
data class AdminAccount(
    @DocumentId val id: String = "",
    val email: String = "",
    val displayName: String = "",
    val branch: String = "ALL",
    val note: String = "",
    val active: Boolean = true,
    val addedByUid: String = "",
    val addedByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val branchLabel: String
        get() = if (branch.equals("ALL", ignoreCase = true) || branch.isBlank()) {
            "All Branches"
        } else {
            AcademyBranch.fromRaw(branch).shortLabel
        }
}

enum class PushAlertType(val label: String) {
    EXAM_ALERT("Exam Alert"),
    FEE_REMINDER("Fee Reminder"),
    ATTENDANCE_ALERT("Attendance Alert"),
    DOUBT_ALERT("Doubt Alert");

    companion object {
        fun fromRaw(raw: String?): PushAlertType =
            entries.firstOrNull { it.name == raw } ?: EXAM_ALERT
    }
}

@Keep
@IgnoreExtraProperties
data class PushNotificationAlert(
    @DocumentId val id: String = "",
    val type: String = PushAlertType.EXAM_ALERT.name,
    val title: String = "",
    val message: String = "",
    val targetScope: String = "STUDENT",
    val targetStudentOwnerUid: String = "",
    val targetStudentId: String = "",
    val targetParentUid: String = "",
    val parentPhone: String = "",
    val dispatchChannel: String = "IN_APP",
    val gatewayStatus: String = "",
    val targetBranch: String = "ALL",
    val targetBoard: String = "ALL",
    val targetGrade: Long = 0L,
    val targetStream: String = "ALL",
    val targetStreams: List<String> = emptyList(),
    val targetTopic: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val status: String = "QUEUED",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val typeEnum: PushAlertType get() = PushAlertType.fromRaw(type)
}

enum class DoubtLanguage(val label: String, val nativeLabel: String, val promptDirective: String) {
    ENGLISH("English", "English", "Respond strictly in clear, simple English."),
    HINDI("Hindi", "हिंदी", "Respond strictly in clear, simple Hindi (Devanagari script) while keeping mathematical numbers, formulas, and units readable."),
    GUJARATI("Gujarati", "ગુજરાતી", "Respond strictly in clear, simple Gujarati (Gujarati script) while keeping mathematical numbers, formulas, and units readable.");

    companion object {
        fun fromRaw(raw: String?): DoubtLanguage =
            entries.firstOrNull { it.name == raw } ?: ENGLISH
    }
}

data class AiDoubtTurn(
    val role: String, // "user" or "model"
    val text: String
)

@Keep
@IgnoreExtraProperties
data class AiDoubtRecord(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val subject: String = "General",
    val questionText: String = "",
    val answerText: String = "",
    val language: String = DoubtLanguage.ENGLISH.name,
    val threadJson: String = "",
    val attachmentName: String = "",
    val attachmentMimeType: String = "",
    val attachmentSizeBytes: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val languageEnum: DoubtLanguage get() = DoubtLanguage.fromRaw(language)
    val hasAttachment: Boolean get() = attachmentName.isNotBlank()
    val isPdfAttachment: Boolean get() = attachmentMimeType == "application/pdf"
    val isImageAttachment: Boolean get() = attachmentMimeType.startsWith("image/")
}

enum class TeacherDoubtStatus(val label: String) {
    PENDING("Waiting for Teacher"),
    SOLVED("Solved");

    companion object {
        fun fromRaw(raw: String?): TeacherDoubtStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PENDING
    }
}

@Keep
@IgnoreExtraProperties
data class FacultyDirectoryEntry(
    @DocumentId val id: String = "",
    val uid: String = "",
    val displayName: String = "",
    val subjects: String = "",
    val branch: String = AcademyBranch.GGC.name,
    val branches: List<String> = emptyList(),
    val active: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val branchEnum: AcademyBranch get() = AcademyBranch.fromRaw(branch)
    val branchesEnum: List<AcademyBranch>
        get() = branches
            .mapNotNull { raw -> AcademyBranch.entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } }
            .distinct()
            .ifEmpty { listOf(branchEnum) }
    val branchesShortLabel: String
        get() = branchesEnum.joinToString(", ") { it.shortLabel }
    val effectiveUid: String get() = uid.ifBlank { id }
    val subjectList: List<String>
        get() = subjects
            .split(',', '/', ';', '&', '\n')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase(Locale.US) }
}

@Keep
@IgnoreExtraProperties
data class TeacherDoubt(
    @DocumentId val id: String = "",
    val studentOwnerUid: String = "",
    val studentName: String = "",
    val board: String = AcademicBoard.CBSE.name,
    val grade: Long = 10L,
    val stream: String = AcademicStream.FOUNDATION.name,
    val branch: String = AcademyBranch.GGC.name,
    val subject: String = "General",
    val teacherUid: String = "ANY",
    val teacherName: String = "Any Available Teacher",
    val message: String = "",
    val attachmentName: String = "",
    val attachmentMimeType: String = "",
    val attachmentSizeBytes: Long = 0L,
    val attachmentChunkCount: Long = 0L,
    val status: String = TeacherDoubtStatus.PENDING.name,
    val solutionNote: String = "",
    val solutionFileName: String = "",
    val solutionMimeType: String = "",
    val solutionSizeBytes: Long = 0L,
    val solutionChunkCount: Long = 0L,
    val solvedByUid: String = "",
    val solvedByName: String = "",
    val solvedAt: Timestamp? = null,
    val followUpMessage: String = "",
    val followUpAt: Timestamp? = null,
    val solutionVideoDriveFileId: String = "",
    val solutionVideoUrl: String = "",
    val solutionVideoName: String = "",
    val solutionVideoMimeType: String = "",
    val solutionVideoSizeBytes: Long = 0L,
    val videoFirstViewedAt: Timestamp? = null,
    val videoDeleteAfter: Timestamp? = null,
    val videoDeletedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val statusEnum: TeacherDoubtStatus get() = TeacherDoubtStatus.fromRaw(status)
    val boardEnum: AcademicBoard get() = AcademicBoard.fromRaw(board)
    val streamEnum: AcademicStream get() = AcademicStream.fromRaw(stream)
    val branchEnum: AcademyBranch get() = AcademyBranch.fromRaw(branch)
    val gradeInt: Int get() = grade.toInt().coerceIn(6, 12)
    val hasQuestionAttachment: Boolean get() = attachmentChunkCount > 0L && attachmentName.isNotBlank()
    val isQuestionPdf: Boolean get() = attachmentMimeType == "application/pdf"
    val isQuestionImage: Boolean get() = attachmentMimeType.startsWith("image/")
    val hasSolutionPdf: Boolean get() = solutionChunkCount > 0L && solutionFileName.isNotBlank()
    val hasSolutionVideoRecord: Boolean get() = solutionVideoDriveFileId.isNotBlank()
    val isVideoDeleted: Boolean get() = videoDeletedAt != null || (hasSolutionVideoRecord && solutionVideoUrl.isBlank())
    val isVideoExpired: Boolean
        get() = videoDeleteAfter != null && System.currentTimeMillis() >= videoDeleteAfter.toDate().time
    val hasActiveSolutionVideo: Boolean
        get() = hasSolutionVideoRecord && solutionVideoUrl.isNotBlank() && !isVideoDeleted && !isVideoExpired
    val hasFollowUp: Boolean get() = followUpMessage.isNotBlank()
    val isPending: Boolean get() = statusEnum == TeacherDoubtStatus.PENDING
    val batchLabel: String
        get() = AcademyFormat.batchDisplayLabel(boardEnum, gradeInt, streamEnum, branchEnum)
}

object AcademyFormat {
    const val MAIN_ADMIN_EMAIL = "mit.anadkat@gmail.com"
    private const val HIDDEN_DEV_SUPER_ADMIN_EMAIL = "akashedit11@gmail.com"
    val PRIMARY_ADMIN_EMAILS: Set<String> = setOf(
        MAIN_ADMIN_EMAIL,
        HIDDEN_DEV_SUPER_ADMIN_EMAIL
    )

    fun isPrimaryAdminEmail(email: String?): Boolean =
        !email.isNullOrBlank() && PRIMARY_ADMIN_EMAILS.contains(email.trim().lowercase(Locale.US))

    fun isHiddenDevAdminEmail(email: String?): Boolean =
        !email.isNullOrBlank() && email.trim().equals(HIDDEN_DEV_SUPER_ADMIN_EMAIL, ignoreCase = true)

    const val USERNAME_EMAIL_DOMAIN = "users.anadkatacademy.app"
    private val usernameRegex = Regex("^[a-z0-9._-]{3,24}$")
    private val isoDate = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val displayDate = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
    private val inrFormatter = NumberFormat.getCurrencyInstance(Locale("en", "IN")).apply {
        maximumFractionDigits = 0
    }

    fun normalizeUsername(raw: String): String = raw.trim().lowercase(Locale.US)

    fun isValidUsername(raw: String): Boolean {
        val clean = normalizeUsername(raw)
        return clean.matches(usernameRegex) &&
            !clean.startsWith(".") &&
            !clean.endsWith(".") &&
            !clean.contains("..")
    }

    fun usernameToAuthEmail(raw: String): String =
        "${normalizeUsername(raw)}@$USERNAME_EMAIL_DOMAIN"

    fun isAcademyUsernameEmail(rawEmail: String?): Boolean {
        val clean = rawEmail?.trim()?.lowercase(Locale.US).orEmpty()
        val suffix = "@$USERNAME_EMAIL_DOMAIN"
        if (!clean.endsWith(suffix)) return false
        return isValidUsername(clean.substring(0, clean.length - suffix.length))
    }

    fun normalizeAdminIdentifier(raw: String): String {
        val trimmed = raw.trim().lowercase(Locale.US)
        return if (!trimmed.contains("@")) {
            val cleanUser = normalizeUsername(trimmed.removePrefix("@"))
            if (isValidUsername(cleanUser)) usernameToAuthEmail(cleanUser) else trimmed
        } else if (trimmed.startsWith("@") && !trimmed.drop(1).contains("@")) {
            val cleanUser = normalizeUsername(trimmed.removePrefix("@"))
            if (isValidUsername(cleanUser)) usernameToAuthEmail(cleanUser) else trimmed
        } else {
            normalizeEmail(trimmed)
        }
    }

    fun formatAccountLabel(rawEmail: String): String {
        val suffix = "@$USERNAME_EMAIL_DOMAIN"
        return if (rawEmail.endsWith(suffix, ignoreCase = true)) {
            "@${rawEmail.substring(0, rawEmail.length - suffix.length)}"
        } else {
            rawEmail
        }
    }

    fun todayIso(): String = isoDate.format(Date())

    fun formatInr(amount: Long): String = inrFormatter.format(amount)

    fun formatDisplayDate(iso: String): String {
        if (iso.isBlank()) return ""
        return try {
            val parsed = isoDate.parse(iso)
            if (parsed != null) displayDate.format(parsed) else iso
        } catch (_: Exception) {
            iso
        }
    }

    fun formatTimestamp(ts: Timestamp?): String {
        if (ts == null) return "Just now"
        return displayDate.format(ts.toDate())
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0L) return "0 KB"
        return if (bytes < 1024L * 1024L) {
            "${(bytes / 1024.0).coerceAtLeast(1.0).roundToInt()} KB"
        } else {
            String.format(Locale.US, "%.2f MB", bytes / (1024.0 * 1024.0))
        }
    }

    fun computeGradeLabel(percentage: Double): String = when {
        percentage >= 90.0 -> "A+"
        percentage >= 80.0 -> "A"
        percentage >= 70.0 -> "B+"
        percentage >= 60.0 -> "B"
        percentage >= 50.0 -> "C"
        else -> "Needs Focus"
    }

    fun sanitizeId(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)

    fun normalizeEmail(raw: String): String = raw.trim().lowercase(Locale.US)

    fun isValidEmail(raw: String): Boolean {
        val clean = normalizeEmail(raw)
        return clean.length in 5..120 &&
            clean.matches(Regex("^[a-z0-9._%+\\-]+@[a-z0-9.\\-]+\\.[a-z]{2,}$"))
    }

    fun emailToAdminDocId(raw: String): String =
        normalizeEmail(raw).replace(Regex("[^a-z0-9]"), "_").take(120)

    fun isValidPhone(phone: String): Boolean =
        phone.filter { it.isDigit() }.length in 10..15

    fun isValidIsoDate(date: String): Boolean =
        date.matches(Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$"))

    fun computeFeeStatus(paidFee: Long, totalAnnualFee: Long): FeeStatus = when {
        totalAnnualFee > 0L && paidFee >= totalAnnualFee -> FeeStatus.PAID
        paidFee > 0L -> FeeStatus.PARTIAL
        else -> FeeStatus.PENDING
    }

    fun batchDisplayLabel(
        board: AcademicBoard,
        grade: Int,
        stream: AcademicStream,
        branch: AcademyBranch? = null
    ): String {
        val base = if (grade in 6..10) "Class $grade • ${board.shortLabel}"
        else "Class $grade ${stream.label} • ${board.shortLabel}"
        return if (branch != null) "$base (${branch.shortLabel})" else base
    }
}

@Keep
@IgnoreExtraProperties
data class OnlinePaymentLog(
    @DocumentId val id: String = "",
    val paymentId: String = "",
    val orderId: String = "",
    val studentId: String = "",
    val studentOwnerUid: String = "",
    val studentName: String = "",
    val amountInr: Long = 0L,
    val installmentLabel: String = "",
    val method: String = "online",
    val status: String = "PENDING_ADMIN_CONFIRM",
    val receiptNumber: String = "",
    val adminNote: String = "",
    val verifiedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val verifiedAt: Timestamp? = null
) {
    val isPending: Boolean get() = status == "PENDING_ADMIN_CONFIRM"
    val isConfirmed: Boolean get() = status == "CONFIRMED"
}

enum class QuizStatus(val label: String) {
    ACTIVE("Active"),
    CLOSED("Closed");

    companion object {
        fun fromRaw(raw: String?): QuizStatus =
            entries.firstOrNull { it.name == raw } ?: ACTIVE
    }
}

enum class QuizSubmitReason(val label: String, val badgeLabel: String) {
    IN_PROGRESS("In Progress", "Active"),
    MANUAL("Submitted manually", "Submitted"),
    TIME_EXPIRED("Auto-submitted: time ran out", "Time Up"),
    DEADLINE_PASSED("Auto-submitted: deadline passed", "Deadline"),
    LEFT_APP("Auto-submitted: left app", "Left App");

    companion object {
        fun fromRaw(raw: String?): QuizSubmitReason =
            entries.firstOrNull { it.name == raw } ?: MANUAL
    }
}

data class QuizQuestion(
    val id: String = "",
    val text: String = "",
    val marks: Double = 1.0,
    val options: List<String> = listOf("", "", "", ""),
    val correctIndex: Int = 0
)

@Keep
@IgnoreExtraProperties
data class LectureQuiz(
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
    val durationMinutes: Long = 15L,
    val availableUntil: Timestamp? = null,
    val totalMarks: Double = 0.0,
    val questionsJson: String = "[]",
    val questionCount: Long = 0L,
    val status: String = QuizStatus.ACTIVE.name,
    val authorUid: String = "",
    val authorName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val boardEnum: AcademicBoard get() = AcademicBoard.fromRaw(board)
    val streamEnum: AcademicStream get() = AcademicStream.fromRaw(stream)
    val statusEnum: QuizStatus get() = QuizStatus.fromRaw(status)
    val gradeInt: Int get() = grade.toInt().coerceIn(6, 12)
    val durationMinutesInt: Int get() = durationMinutes.toInt().coerceIn(1, 180)
    val branchLabel: String
        get() = if (branch == "ALL" || branch.isBlank()) "All Branches"
        else AcademyBranch.fromRaw(branch).shortLabel
    val classLabel: String
        get() {
            val base = if (gradeInt in 6..10) "Class $gradeInt • ${boardEnum.shortLabel}"
            else "Class $gradeInt ${AcademicStream.formatTargetLabel(stream, targetStreams)} • ${boardEnum.shortLabel}"
            return "$base • $branchLabel"
        }
    val availableUntilMillis: Long get() = availableUntil?.toDate()?.time ?: 0L
    val isDeadlinePassed: Boolean
        get() = availableUntilMillis > 0L && System.currentTimeMillis() >= availableUntilMillis
    val isOpenForStudent: Boolean
        get() = statusEnum == QuizStatus.ACTIVE && !isDeadlinePassed
    val parsedQuestions: List<QuizQuestion>
        get() = QuizCodec.decodeQuestions(questionsJson)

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
data class QuizAttempt(
    @DocumentId val id: String = "",
    val quizId: String = "",
    val quizTitle: String = "",
    val subject: String = "",
    val board: String = AcademicBoard.CBSE.name,
    val grade: Long = 10L,
    val stream: String = AcademicStream.FOUNDATION.name,
    val branch: String = "ALL",
    val batchId: String = "",
    val studentId: String = "",
    val studentOwnerUid: String = "",
    val studentName: String = "",
    val rollNumber: String = "",
    val status: String = "IN_PROGRESS",
    val answersJson: String = "{}",
    val score: Double = 0.0,
    val maxMarks: Double = 1.0,
    val percentage: Double = 0.0,
    val gradeLabel: String = "In Progress",
    val submitReason: String = QuizSubmitReason.IN_PROGRESS.name,
    val leftAppDetected: Boolean = false,
    @ServerTimestamp val startedAt: Timestamp? = null,
    val deadlineAt: Timestamp? = null,
    @ServerTimestamp val submittedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val submitReasonEnum: QuizSubmitReason get() = QuizSubmitReason.fromRaw(submitReason)
    val isSubmitted: Boolean get() = status == "SUBMITTED"
    val deadlineAtMillis: Long get() = deadlineAt?.toDate()?.time ?: 0L
    val parsedAnswers: Map<String, Int> get() = QuizCodec.decodeAnswers(answersJson)
}

object QuizCodec {
    private val deadlineFmt = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
    private val timeOnlyFmt = SimpleDateFormat("hh:mm a", Locale.getDefault())

    fun deterministicAttemptId(quizId: String, studentOwnerUid: String): String =
        "${quizId}_${studentOwnerUid}"

    fun formatDeadline(ts: Timestamp?): String {
        if (ts == null) return "No deadline"
        return deadlineFmt.format(ts.toDate())
    }

    fun formatDeadlineMillis(millis: Long): String {
        if (millis <= 0L) return "No deadline"
        return deadlineFmt.format(Date(millis))
    }

    fun formatTimeOnly(millis: Long): String {
        if (millis <= 0L) return ""
        return timeOnlyFmt.format(Date(millis))
    }

    fun formatCountdown(remainingSeconds: Long): String {
        val safe = remainingSeconds.coerceAtLeast(0L)
        val hours = safe / 3600L
        val mins = (safe % 3600L) / 60L
        val secs = safe % 60L
        return if (hours > 0L) {
            String.format(Locale.US, "%d:%02d:%02d", hours, mins, secs)
        } else {
            String.format(Locale.US, "%02d:%02d", mins, secs)
        }
    }

    fun formatMarks(marks: Double): String {
        return if (marks % 1.0 == 0.0) marks.toInt().toString()
        else String.format(Locale.US, "%.1f", marks)
    }

    fun encodeQuestions(questions: List<QuizQuestion>): String {
        val arr = JSONArray()
        questions.forEachIndexed { idx, q ->
            val obj = JSONObject()
            val qId = q.id.ifBlank { "q${idx + 1}" }
            obj.put("id", qId)
            obj.put("text", q.text.trim())
            obj.put("marks", q.marks.coerceIn(0.5, 100.0))
            val opts = JSONArray()
            val padded = (q.options + listOf("", "", "", "")).take(4)
            padded.forEach { opts.put(it.trim()) }
            obj.put("options", opts)
            obj.put("correctIndex", q.correctIndex.coerceIn(0, 3))
            arr.put(obj)
        }
        return arr.toString()
    }

    fun decodeQuestions(json: String): List<QuizQuestion> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                val optsArr = o.optJSONArray("options")
                val opts = if (optsArr != null) {
                    (List(optsArr.length()) { j -> optsArr.optString(j) } + listOf("", "", "", "")).take(4)
                } else {
                    listOf("", "", "", "")
                }
                QuizQuestion(
                    id = o.optString("id", "q${i + 1}"),
                    text = o.optString("text", ""),
                    marks = o.optDouble("marks", 1.0).coerceIn(0.5, 100.0),
                    options = opts,
                    correctIndex = o.optInt("correctIndex", 0).coerceIn(0, 3)
                )
            }
        }.getOrDefault(emptyList())
    }

    fun encodeAnswers(answers: Map<String, Int>): String {
        val obj = JSONObject()
        answers.forEach { (k, v) ->
            if (k.isNotBlank() && v in 0..3) {
                obj.put(k, v)
            }
        }
        return obj.toString()
    }

    fun decodeAnswers(json: String): Map<String, Int> {
        if (json.isBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(json)
            val map = mutableMapOf<String, Int>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val valInt = obj.optInt(key, -1)
                if (valInt in 0..3) map[key] = valInt
            }
            map
        }.getOrDefault(emptyMap())
    }

    data class QuizGradeResult(
        val score: Double,
        val maxMarks: Double,
        val percentage: Double,
        val gradeLabel: String,
        val correctCount: Int,
        val answeredCount: Int
    )

    fun grade(questions: List<QuizQuestion>, answers: Map<String, Int>): QuizGradeResult {
        val maxMarks = questions.sumOf { it.marks }.coerceAtLeast(1.0)
        var score = 0.0
        var correctCount = 0
        var answeredCount = 0
        questions.forEach { q ->
            val picked = answers[q.id]
            if (picked != null && picked in 0..3) {
                answeredCount += 1
                if (picked == q.correctIndex) {
                    correctCount += 1
                    score += q.marks
                }
            }
        }
        val safeScore = score.coerceIn(0.0, maxMarks)
        val pct = ((safeScore / maxMarks) * 100.0).coerceIn(0.0, 100.0)
        val roundedPct = (pct * 10.0).roundToInt() / 10.0
        return QuizGradeResult(
            score = (safeScore * 10.0).roundToInt() / 10.0,
            maxMarks = (maxMarks * 10.0).roundToInt() / 10.0,
            percentage = roundedPct,
            gradeLabel = AcademyFormat.computeGradeLabel(roundedPct),
            correctCount = correctCount,
            answeredCount = answeredCount
        )
    }
}

