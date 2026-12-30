package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AcademyBatch
import com.example.data.AcademyBranch
import com.example.data.AcademyFormat
import com.example.data.AcademyRepository
import com.example.data.AcademicBoard
import com.example.data.AcademicStream
import com.example.data.AdminAccount
import com.example.data.AttendanceRecord
import com.example.data.AttendanceStatus
import com.example.data.ExamUpdate
import com.example.data.FacultyDirectoryEntry
import com.example.data.FeePayment
import com.example.data.HomeworkAssignment
import com.example.data.HomeworkSubmission
import com.example.data.LectureQuiz
import com.example.data.OnlinePaymentLog
import com.example.data.PaymentMode
import com.example.data.PushNotificationAlert
import com.example.data.QuizAttempt
import com.example.data.QuizQuestion
import com.example.data.QuizStatus
import com.example.data.QuizSubmitReason
import com.example.data.RoleStatus
import com.example.data.StudentRecord
import com.example.data.SubmissionStatus
import com.example.data.SubmissionType
import com.example.data.TeacherDoubt
import com.example.data.TestRequest
import com.example.data.TestResult
import com.example.data.UiState
import com.example.data.UpdateCategory
import com.example.data.UserProfile
import com.example.data.extractFirestoreErrorMessage
import com.example.util.PdfReportHelper
import com.example.util.PreparedUploadFile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private fun <T> Flow<T>.toUiStateFlow(
    scope: kotlinx.coroutines.CoroutineScope,
    fallbackError: String
): StateFlow<UiState<T>> = this
    .map<T, UiState<T>> { UiState.Success(it) }
    .catch { error ->
        val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsError == null && error is CancellationException) throw error
        emit(UiState.Error(extractFirestoreErrorMessage(fsError ?: error, fallbackError)))
    }
    .stateIn(
        scope = scope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = UiState.Loading
    )

class ProfileViewModel(
    private val uid: String,
    private val repository: AcademyRepository,
    email: String = "",
    isCoAdminEligible: Boolean = false
) : ViewModel() {

    val profileState: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(uid).toUiStateFlow(viewModelScope, "Failed to load profile.")

    val batchesState: StateFlow<UiState<List<AcademyBatch>>> =
        repository.observeBatches().toUiStateFlow(viewModelScope, "Failed to load batches.")

    val isCoAdminState: StateFlow<Boolean?> =
        if (isCoAdminEligible && email.isNotBlank()) {
            repository.observeIsCoAdmin(email)
                .map<Boolean, Boolean?> { it }
                .catch { emit(false) }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5000L),
                    initialValue = null
                )
        } else {
            MutableStateFlow<Boolean?>(false).asStateFlow()
        }

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _feedback = MutableStateFlow<String?>(null)
    val feedback: StateFlow<String?> = _feedback.asStateFlow()

    fun clearFeedback() {
        _feedback.value = null
    }

    fun saveTeacher(
        fullName: String,
        phone: String,
        subjects: String,
        branches: List<AcademyBranch> = listOf(AcademyBranch.GGC),
        isUpdate: Boolean,
        isApprovedAdmin: Boolean = false,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _busy.value = true
            val result = repository.saveTeacherProfile(fullName, phone, subjects, branches, isUpdate, isApprovedAdmin)
            _busy.value = false
            result.onSuccess {
                _feedback.value = if (isUpdate) "Profile updated." else "Request submitted."
                onDone()
            }.onFailure {
                _feedback.value = extractFirestoreErrorMessage(it, "Could not save teacher profile.")
            }
        }
    }

    fun saveStudent(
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
        isUpdate: Boolean,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _busy.value = true
            val result = repository.saveStudentProfileAndEnrollment(
                fullName = fullName,
                studentPhone = studentPhone,
                parentPhone = parentPhone,
                parentName = parentName,
                address = address,
                board = board,
                grade = grade,
                stream = stream,
                branch = branch,
                rollNumber = rollNumber,
                batchId = batchId,
                isUpdate = isUpdate
            )
            _busy.value = false
            result.onSuccess {
                _feedback.value = if (isUpdate) "Student profile saved." else "Registration complete!"
                onDone()
            }.onFailure {
                _feedback.value = extractFirestoreErrorMessage(it, "Could not save student profile.")
            }
        }
    }

    fun saveParent(
        fullName: String,
        phone: String,
        branch: AcademyBranch = AcademyBranch.GGC,
        childHint: String = "",
        isUpdate: Boolean = false,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _busy.value = true
            val result = repository.saveParentProfile(fullName, phone, branch, childHint, isUpdate)
            _busy.value = false
            result.onSuccess {
                _feedback.value = if (isUpdate) "Parent profile updated." else "Parent account ready!"
                onDone()
            }.onFailure {
                _feedback.value = extractFirestoreErrorMessage(it, "Could not save parent profile.")
            }
        }
    }

    fun toggleAlerts(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateAlertsEnabled(enabled).onFailure {
                _feedback.value = extractFirestoreErrorMessage(it, "Failed to update notification setting.")
            }
        }
    }
}

data class AbsentAlertSummaryItem(
    val student: StudentRecord,
    val status: AttendanceStatus,
    val date: String,
    val subject: String,
    val inAppQueued: Boolean = true,
    val gatewayStatus: String = "GATEWAY_NOT_CONFIGURED"
)

class TeacherViewModel(
    private val repository: AcademyRepository,
    private val isMainAdmin: Boolean = false,
    private val isPrimaryAdmin: Boolean = false,
    private val currentUid: String = ""
) : ViewModel() {

    val adminAccountsState: StateFlow<UiState<List<AdminAccount>>> =
        if (isPrimaryAdmin) {
            repository.observeAdminAccounts().toUiStateFlow(viewModelScope, "Failed to load admin accounts.")
        } else {
            MutableStateFlow<UiState<List<AdminAccount>>>(UiState.Success(emptyList())).asStateFlow()
        }

    val teacherRequestsState: StateFlow<UiState<List<UserProfile>>> =
        if (isMainAdmin) {
            repository.observeTeacherRequests().toUiStateFlow(viewModelScope, "Failed to load teacher access requests.")
        } else {
            MutableStateFlow<UiState<List<UserProfile>>>(UiState.Success(emptyList())).asStateFlow()
        }

    val testRequestsState: StateFlow<UiState<List<TestRequest>>> =
        if (isMainAdmin) {
            repository.observeAllTestRequests().toUiStateFlow(viewModelScope, "Failed to load test requests.")
        } else {
            repository.observeOwnTestRequests(currentUid).toUiStateFlow(viewModelScope, "Failed to load your test requests.")
        }

    val batchesState: StateFlow<UiState<List<AcademyBatch>>> =
        repository.observeBatches().toUiStateFlow(viewModelScope, "Failed to load batches.")

    val studentsState: StateFlow<UiState<List<StudentRecord>>> =
        repository.observeAllStudents().toUiStateFlow(viewModelScope, "Failed to load students.")

    val attendanceState: StateFlow<UiState<List<AttendanceRecord>>> =
        repository.observeAllAttendance().toUiStateFlow(viewModelScope, "Failed to load attendance.")

    val feePaymentsState: StateFlow<UiState<List<FeePayment>>> =
        if (isMainAdmin) {
            repository.observeAllFeePayments().toUiStateFlow(viewModelScope, "Failed to load fee receipts.")
        } else {
            MutableStateFlow<UiState<List<FeePayment>>>(UiState.Success(emptyList())).asStateFlow()
        }

    val homeworkState: StateFlow<UiState<List<HomeworkAssignment>>> =
        repository.observeHomework().toUiStateFlow(viewModelScope, "Failed to load homework.")

    val submissionsState: StateFlow<UiState<List<HomeworkSubmission>>> =
        repository.observeAllSubmissions().toUiStateFlow(viewModelScope, "Failed to load submissions.")

    val resultsState: StateFlow<UiState<List<TestResult>>> =
        repository.observeAllTestResults().toUiStateFlow(viewModelScope, "Failed to load test results.")

    val updatesState: StateFlow<UiState<List<ExamUpdate>>> =
        repository.observeExamUpdates().toUiStateFlow(viewModelScope, "Failed to load exam updates.")

    val teacherDoubtsState: StateFlow<UiState<List<TeacherDoubt>>> =
        repository.observeAllTeacherDoubts().toUiStateFlow(viewModelScope, "Failed to load student doubts.")

    val lectureQuizzesState: StateFlow<UiState<List<LectureQuiz>>> =
        repository.observeLectureQuizzes().toUiStateFlow(viewModelScope, "Failed to load lecture quizzes.")

    val quizAttemptsState: StateFlow<UiState<List<QuizAttempt>>> =
        repository.observeAllQuizAttempts().toUiStateFlow(viewModelScope, "Failed to load quiz attempts.")

    val driveBridgeConfig: StateFlow<com.example.util.DriveBridgeConfig> =
        repository.observeDriveBridgeConfig()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), com.example.util.DriveBridgeConfig())

    val razorpayPublicConfig: StateFlow<com.example.util.RazorpayPublicConfig> =
        if (isMainAdmin) {
            repository.observeRazorpayPublicConfig()
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), com.example.util.RazorpayPublicConfig())
        } else {
            MutableStateFlow(com.example.util.RazorpayPublicConfig()).asStateFlow()
        }

    val razorpayAdminSecret: StateFlow<String> =
        if (isMainAdmin) {
            repository.observeRazorpayAdminSecret()
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")
        } else {
            MutableStateFlow("").asStateFlow()
        }

    val onlinePaymentLogsState: StateFlow<List<OnlinePaymentLog>> =
        if (isMainAdmin) {
            repository.observeAllOnlinePaymentLogs()
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
        } else {
            MutableStateFlow<List<OnlinePaymentLog>>(emptyList()).asStateFlow()
        }

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private val _lastAbsentAlerts = MutableStateFlow<List<AbsentAlertSummaryItem>>(emptyList())
    val lastAbsentAlerts: StateFlow<List<AbsentAlertSummaryItem>> = _lastAbsentAlerts.asStateFlow()

    fun clearLastAbsentAlerts() {
        _lastAbsentAlerts.value = emptyList()
    }

    fun updateTeacherStatus(targetUid: String, teacherName: String, status: RoleStatus) {
        if (!isMainAdmin) return
        viewModelScope.launch {
            _busy.value = true
            repository.updateTeacherRoleStatus(targetUid, status)
                .onSuccess {
                    val label = when (status) {
                        RoleStatus.APPROVED -> "approved"
                        RoleStatus.REJECTED -> "declined"
                        RoleStatus.PENDING -> "moved to pending"
                    }
                    _message.value = "$teacherName $label."
                }
                .onFailure { _message.value = extractFirestoreErrorMessage(it, "Could not update teacher access.") }
            _busy.value = false
        }
    }

    fun createAdminAccount(
        email: String,
        displayName: String,
        branchScope: String,
        note: String,
        addedByName: String,
        onSuccess: () -> Unit = {}
    ) {
        if (!isPrimaryAdmin) return
        viewModelScope.launch {
            _busy.value = true
            repository.upsertAdminAccount(email, displayName, branchScope, note, addedByName)
                .onSuccess {
                    _message.value = "$displayName now has Admin access via ${email.trim().lowercase()}."
                    onSuccess()
                }
                .onFailure { _message.value = extractFirestoreErrorMessage(it, "Could not create admin account.") }
            _busy.value = false
        }
    }

    fun setAdminAccountActive(account: AdminAccount, active: Boolean) {
        if (!isPrimaryAdmin) return
        viewModelScope.launch {
            _busy.value = true
            repository.setAdminAccountActive(account, active)
                .onSuccess {
                    _message.value = if (active) {
                        "Re-enabled Admin access for ${account.displayName}."
                    } else {
                        "Revoked Admin access for ${account.displayName}."
                    }
                }
                .onFailure { _message.value = extractFirestoreErrorMessage(it, "Could not update admin access.") }
            _busy.value = false
        }
    }

    fun deleteAdminAccount(account: AdminAccount) {
        if (!isPrimaryAdmin) return
        viewModelScope.launch {
            _busy.value = true
            repository.deleteAdminAccount(account.id)
                .onSuccess { _message.value = "Removed admin account for ${account.displayName}." }
                .onFailure { _message.value = extractFirestoreErrorMessage(it, "Could not remove admin account.") }
            _busy.value = false
        }
    }

    fun clearMessage() {
        _message.value = null
    }

    fun seedDefaultBatches() {
        viewModelScope.launch {
            _busy.value = true
            repository.seedAcademyBatches()
                .onSuccess { count -> _message.value = "Loaded $count branch-specific batches across GGC, Gota & New Ranip." }
                .onFailure { _message.value = extractFirestoreErrorMessage(it, "Could not load batches.") }
            _busy.value = false
        }
    }

    fun createBatch(
        name: String,
        board: AcademicBoard,
        grade: Int,
        stream: AcademicStream,
        branch: AcademyBranch = AcademyBranch.GGC,
        schedule: String,
        subjects: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _busy.value = true
            repository.createBatch(name, board, grade, stream, branch, schedule, subjects)
                .onSuccess {
                    _message.value = "Batch created."
                    onSuccess()
                }
                .onFailure { _message.value = extractFirestoreErrorMessage(it, "Could not create batch.") }
            _busy.value = false
        }
    }

    fun updateBatch(
        batchId: String,
        name: String,
        board: AcademicBoard,
        grade: Int,
        stream: AcademicStream,
        branch: AcademyBranch,
        schedule: String,
        subjects: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _busy.value = true
            repository.updateBatch(batchId, name, board, grade, stream, branch, schedule, subjects)
                .onSuccess {
                    _message.value = "Updated batch timetable & subjects."
                    onSuccess()
                }
                .onFailure { _message.value = extractFirestoreErrorMessage(it, "Could not update batch.") }
            _busy.value = false
        }
    }

    fun updateOwnTeacherProfile(
        displayName: String,
        phone: String,
        subjects: String,
        branches: List<AcademyBranch>,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _busy.value = true
            repository.saveTeacherProfile(
                fullName = displayName,
                phone = phone,
                subjects = subjects,
                branches = branches,
                isUpdate = true,
                isApprovedAdmin = isMainAdmin
            ).onSuccess {
                _message.value = "Profile saved & faculty directory updated."
                onSuccess()
            }.onFailure {
                _message.value = extractFirestoreErrorMessage(it, "Could not update profile.")
            }
            _busy.value = false
        }
    }

    fun addStudent(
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
        totalAnnualFee: Long,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _busy.value = true
            repository.addStudentByTeacher(
                fullName, rollNumber, board, grade, stream, branch, batchId,
                studentPhone, parentName, parentPhone, address, totalAnnualFee
            ).onSuccess {
                _message.value = "Student enrolled."
                onSuccess()
            }.onFailure { _message.value = extractFirestoreErrorMessage(it, "Could not enroll student.") }
            _busy.value = false
        }
    }

    fun saveAttendance(
        batchId: String,
        date: String,
        subject: String,
        marks: List<Pair<StudentRecord, AttendanceStatus>>
    ) {
        viewModelScope.launch {
            _busy.value = true
            repository.saveAttendanceMarks(batchId, date, subject, marks)
                .onSuccess { alertMarks ->
                    val suffix = if (alertMarks.isNotEmpty()) {
                        " • ${alertMarks.size} absent/late alert${if (alertMarks.size == 1) "" else "s"} queued."
                    } else ""
                    _message.value = "Attendance saved for ${marks.size} students$suffix"
                    _lastAbsentAlerts.value = alertMarks.map { (student, status) ->
                        AbsentAlertSummaryItem(
                            student = student,
                            status = status,
                            date = date,
                            subject = subject
                        )
                    }
                }
                .onFailure { _message.value = extractFirestoreErrorMessage(it, "Failed to save attendance.") }
            _busy.value = false
        }
    }

    fun linkParentToStudent(
        student: StudentRecord,
        parentEmailOrUid: String,
        onSuccess: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            _busy.value = true
            repository.linkParentToStudent(student, parentEmailOrUid)
                .onSuccess { parentLabel ->
                    _message.value = "Linked parent \"$parentLabel\" to ${student.fullName}."
                    onSuccess(parentLabel)
                }
                .onFailure { _message.value = extractFirestoreErrorMessage(it, "Could not link parent account.") }
            _busy.value = false
        }
    }

    fun unlinkParentFromStudent(student: StudentRecord, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _busy.value = true
            repository.unlinkParentFromStudent(student)
                .onSuccess {
                    _message.value = "Unlinked parent account from ${student.fullName}."
                    onSuccess()
                }
                .onFailure { _message.value = extractFirestoreErrorMessage(it, "Could not unlink parent account.") }
            _busy.value = false
        }
    }

    fun recordPayment(
        student: StudentRecord,
        amountInr: Long,
        paymentMode: PaymentMode,
        installmentLabel: String,
        notes: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _busy.value = true
            repository.recordFeePayment(student, amountInr, paymentMode, installmentLabel, notes)
                .onSuccess { receipt ->
                    _message.value = "Payment recorded • Receipt $receipt"
                    onSuccess()
                }
                .onFailure { _message.value = extractFirestoreErrorMessage(it, "Failed to record fee payment.") }
            _busy.value = false
        }
    }

    fun updateAnnualFee(studentId: String, totalFee: Long) {
        viewModelScope.launch {
            _busy.value = true
            repository.updateStudentAnnualFee(studentId, totalFee)
                .onSuccess { _message.value = "Annual fee updated." }
                .onFailure { _message.value = extractFirestoreErrorMessage(it, "Failed to update annual fee.") }
            _busy.value = false
        }
    }

    fun createHomework(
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
        targetStreamOverride: String? = null,
        targetStreams: List<String> = emptyList(),
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _busy.value = true
            repository.createHomework(
                title, instructions, subject, batchId, board, grade, stream,
                dueDate, submissionType, attachment, externalLinkUrl, authorName,
                alsoNotifyStudents = isMainAdmin,
                targetStreamOverride = targetStreamOverride,
                targetStreams = targetStreams
            ).onSuccess {
                _message.value = if (isMainAdmin) "Homework sent & students notified!" else "Homework PDF sent directly to students!"
                onSuccess()
            }.onFailure { _message.value = extractFirestoreErrorMessage(it, "Failed to send homework.") }
            _busy.value = false
        }
    }

    fun reviewSubmission(submissionId: String, status: SubmissionStatus, feedback: String) {
        viewModelScope.launch {
            _busy.value = true
            repository.reviewSubmission(submissionId, status, feedback)
                .onSuccess { _message.value = "Submission marked ${status.label}." }
                .onFailure { _message.value = extractFirestoreErrorMessage(it, "Failed to save review.") }
            _busy.value = false
        }
    }

    fun publishResults(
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
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _busy.value = true
            repository.publishTestResults(
                testTitle, subject, batchId, board, grade, stream,
                maxMarks, examDate, entries, authorName,
                alsoNotifyStudents = isMainAdmin
            ).onSuccess {
                _message.value = "Results published for ${entries.size} students."
                onSuccess()
            }.onFailure { _message.value = extractFirestoreErrorMessage(it, "Failed to publish results.") }
            _busy.value = false
        }
    }

    fun postUpdate(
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
        targetStreams: List<String> = emptyList(),
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _busy.value = true
            repository.postExamUpdate(
                title, message, category, targetBoard, targetGrade,
                targetStream, batchId, examDate, authorName, important,
                targetStreams = targetStreams
            ).onSuccess {
                _message.value = "Exam update broadcast live!"
                onSuccess()
            }.onFailure { _message.value = extractFirestoreErrorMessage(it, "Failed to post update.") }
            _busy.value = false
        }
    }

    fun submitTestRequest(
        requesterName: String,
        testTitle: String,
        subject: String,
        proposedDate: String,
        board: AcademicBoard,
        grade: Int,
        stream: AcademicStream,
        branch: AcademyBranch,
        message: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _busy.value = true
            repository.createTestRequest(
                requesterName, testTitle, subject, proposedDate, board, grade, stream, branch, message
            ).onSuccess {
                _message.value = "Test update request sent to Admin for approval."
                onSuccess()
            }.onFailure { _message.value = extractFirestoreErrorMessage(it, "Failed to send test request.") }
            _busy.value = false
        }
    }

    fun resolveTestRequest(
        request: TestRequest,
        approve: Boolean,
        adminNote: String,
        adminName: String,
        onSuccess: () -> Unit = {}
    ) {
        if (!isMainAdmin) return
        viewModelScope.launch {
            _busy.value = true
            repository.resolveTestRequest(request, approve, adminNote, adminName)
                .onSuccess {
                    _message.value = if (approve) {
                        "Approved & broadcast \"${request.testTitle}\" to students!"
                    } else {
                        "Declined test request \"${request.testTitle}\"."
                    }
                    onSuccess()
                }
                .onFailure { _message.value = extractFirestoreErrorMessage(it, "Failed to process test request.") }
            _busy.value = false
        }
    }

    fun deleteTestRequest(requestId: String) {
        viewModelScope.launch {
            _busy.value = true
            repository.deleteTestRequest(requestId)
                .onSuccess { _message.value = "Test request removed." }
                .onFailure { _message.value = extractFirestoreErrorMessage(it, "Failed to remove request.") }
            _busy.value = false
        }
    }

    fun sendFeeReminder(student: StudentRecord, senderName: String) {
        viewModelScope.launch {
            _busy.value = true
            repository.sendFeeReminder(student, senderName)
                .onSuccess { _message.value = "Fee reminder alert sent to ${student.fullName}!" }
                .onFailure { _message.value = extractFirestoreErrorMessage(it, "Failed to send fee reminder.") }
            _busy.value = false
        }
    }

    fun sendBulkFeeReminders(students: List<StudentRecord>, senderName: String) {
        viewModelScope.launch {
            _busy.value = true
            repository.sendBulkFeeReminders(students, senderName)
                .onSuccess { count ->
                    _message.value = if (count > 0) "Sent fee reminders to $count student(s)." else "No students with pending dues in this filter."
                }
                .onFailure { _message.value = extractFirestoreErrorMessage(it, "Failed to send fee reminders.") }
            _busy.value = false
        }
    }

    fun deleteStudent(student: StudentRecord, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _busy.value = true
            repository.deleteStudentAccount(student, deleteUserProfile = isMainAdmin)
                .onSuccess {
                    _message.value = "Deleted ${student.fullName}'s account."
                    onSuccess()
                }
                .onFailure { _message.value = extractFirestoreErrorMessage(it, "Failed to delete student account.") }
            _busy.value = false
        }
    }

    fun deleteHomework(homework: HomeworkAssignment, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _busy.value = true
            repository.deleteHomework(homework.id)
                .onSuccess {
                    _message.value = "Deleted homework \"${homework.title}\"."
                    onSuccess()
                }
                .onFailure { _message.value = extractFirestoreErrorMessage(it, "Failed to delete homework.") }
            _busy.value = false
        }
    }

    fun deleteExamUpdate(update: ExamUpdate, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _busy.value = true
            repository.deleteExamUpdate(update.id)
                .onSuccess {
                    _message.value = "Deleted update \"${update.title}\"."
                    onSuccess()
                }
                .onFailure { _message.value = extractFirestoreErrorMessage(it, "Failed to delete update.") }
            _busy.value = false
        }
    }

    private val cleanedExpiredUpdateIds = mutableSetOf<String>()

    /**
     * Automatically deletes expired test reminders (EXAM_SCHEDULE with examDate before today in IST)
     * whenever an authorized admin loads the portal. Deletions sync immediately to all users
     * without requiring students or teachers to update their app.
     */
    fun cleanupExpiredTestReminders(updates: List<ExamUpdate>, isMainAdmin: Boolean) {
        if (!isMainAdmin || updates.isEmpty()) return
        val istFormat = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).apply {
            timeZone = java.util.TimeZone.getTimeZone("Asia/Kolkata")
        }
        val todayIst = istFormat.format(java.util.Date())
        val expired = updates.filter { upd ->
            upd.id.isNotBlank() &&
                upd.id !in cleanedExpiredUpdateIds &&
                upd.categoryEnum == UpdateCategory.EXAM_SCHEDULE &&
                AcademyFormat.isValidIsoDate(upd.examDate.trim()) &&
                upd.examDate.trim() < todayIst
        }
        if (expired.isEmpty()) return
        expired.forEach { cleanedExpiredUpdateIds.add(it.id) }
        viewModelScope.launch {
            expired.forEach { upd ->
                repository.deleteExamUpdate(upd.id)
            }
        }
    }

    fun updateStudentDetails(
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
        address: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _busy.value = true
            repository.updateStudentDetailsByTeacher(
                studentId, fullName, rollNumber, board, grade, stream, branch, batchId,
                studentPhone, parentName, parentPhone, address
            ).onSuccess {
                _message.value = "Updated details for $fullName."
                onSuccess()
            }.onFailure { _message.value = extractFirestoreErrorMessage(it, "Failed to update student details.") }
            _busy.value = false
        }
    }

    fun updateHomework(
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
        externalLinkUrl: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _busy.value = true
            repository.updateHomework(
                homeworkId, title, instructions, subject, batchId, board, grade, stream,
                dueDate, submissionType, externalLinkUrl
            ).onSuccess {
                _message.value = "Homework updated."
                onSuccess()
            }.onFailure { _message.value = extractFirestoreErrorMessage(it, "Failed to update homework.") }
            _busy.value = false
        }
    }

    fun updateExamUpdate(
        updateId: String,
        title: String,
        message: String,
        category: UpdateCategory,
        targetBoard: String,
        targetGrade: Int,
        targetStream: String,
        batchId: String,
        examDate: String,
        important: Boolean,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _busy.value = true
            repository.updateExamUpdate(
                updateId, title, message, category, targetBoard, targetGrade, targetStream,
                batchId, examDate, important
            ).onSuccess {
                _message.value = "Notice updated."
                onSuccess()
            }.onFailure { _message.value = extractFirestoreErrorMessage(it, "Failed to update notice.") }
            _busy.value = false
        }
    }

    fun updateTestResult(
        resultId: String,
        testTitle: String,
        subject: String,
        marksObtained: Double,
        maxMarks: Double,
        examDate: String,
        remarks: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _busy.value = true
            repository.updateTestResult(
                resultId, testTitle, subject, marksObtained, maxMarks, examDate, remarks
            ).onSuccess {
                _message.value = "Test result updated."
                onSuccess()
            }.onFailure { _message.value = extractFirestoreErrorMessage(it, "Failed to update test result.") }
            _busy.value = false
        }
    }

    suspend fun loadHomeworkChunks(homeworkId: String): Result<List<String>> =
        repository.downloadHomeworkChunks(homeworkId)

    suspend fun loadSubmissionChunks(submissionId: String, ownerUid: String): Result<List<String>> =
        repository.downloadSubmissionChunks(submissionId, ownerUid, isTeacher = true)

    fun syncOwnFacultyDirectory(profile: UserProfile) {
        if (profile.uid.isBlank() || profile.displayName.trim().length < 2) return
        viewModelScope.launch {
            repository.syncFacultyDirectoryEntry(
                uid = profile.uid,
                displayName = profile.displayName,
                subjects = profile.subjects,
                branches = profile.branchesEnum,
                active = true
            )
        }
    }

    fun solveTeacherDoubt(
        doubt: TeacherDoubt,
        solutionNote: String,
        attachedPdf: PreparedUploadFile?,
        solutionVideo: com.example.util.UploadedDriveVideo? = null,
        autoGeneratePdf: Boolean,
        solverName: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _busy.value = true
            val pdfToUploadResult: Result<PreparedUploadFile?> = when {
                attachedPdf != null -> Result.success(attachedPdf)
                autoGeneratePdf && solutionNote.trim().isNotEmpty() -> {
                    PdfReportHelper.buildSolutionPdfUpload(doubt, solverName, solutionNote)
                        .map { it }
                }
                else -> Result.success(null)
            }
            pdfToUploadResult
                .onSuccess { pdfFile ->
                    repository.solveTeacherDoubt(
                        doubtId = doubt.id,
                        solutionNote = solutionNote,
                        solutionPdf = pdfFile,
                        solutionVideo = solutionVideo,
                        solverName = solverName
                    ).onSuccess {
                        _message.value = when {
                            solutionVideo != null && pdfFile != null -> "Video & PDF solution sent to ${doubt.studentName}."
                            solutionVideo != null -> "Video explanation sent to ${doubt.studentName}."
                            pdfFile != null -> "Solution PDF sent to ${doubt.studentName}."
                            else -> "Solution sent to ${doubt.studentName}."
                        }
                        onSuccess()
                    }.onFailure {
                        _message.value = extractFirestoreErrorMessage(it, "Could not send solution.")
                    }
                }
                .onFailure {
                    _message.value = extractFirestoreErrorMessage(it, "Could not generate solution PDF.")
                }
            _busy.value = false
        }
    }

    private val cleanedExpiredVideoIds = mutableSetOf<String>()

    fun saveDriveBridgeConfig(config: com.example.util.DriveBridgeConfig, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _busy.value = true
            repository.saveDriveBridgeConfig(config)
                .onSuccess {
                    _message.value = "Shared 5 TB Google Drive connected for all teachers!"
                    onSuccess()
                }
                .onFailure {
                    _message.value = extractFirestoreErrorMessage(it, "Could not save Google Drive config.")
                }
            _busy.value = false
        }
    }

    fun saveRazorpayConfig(config: com.example.util.RazorpayAdminConfig, onSuccess: () -> Unit = {}) {
        if (!isMainAdmin) return
        viewModelScope.launch {
            _busy.value = true
            repository.saveRazorpayConfig(config)
                .onSuccess {
                    _message.value = "Razorpay online tuition checkout enabled!"
                    onSuccess()
                }
                .onFailure {
                    _message.value = extractFirestoreErrorMessage(it, "Could not save Razorpay settings.")
                }
            _busy.value = false
        }
    }

    fun verifyAndConfirmOnlinePayment(
        log: OnlinePaymentLog,
        student: StudentRecord,
        adminConfig: com.example.util.RazorpayAdminConfig
    ) {
        if (!isMainAdmin) return
        viewModelScope.launch {
            _busy.value = true
            val verifyRes = com.example.util.RazorpayFeeHelper.adminVerifyPayment(
                config = adminConfig,
                paymentId = log.paymentId,
                orderId = log.orderId,
                expectedAmountInr = log.amountInr
            )
            verifyRes.onSuccess { verified ->
                repository.confirmOnlinePaymentAndIssueReceipt(
                    log = log.copy(method = verified.method),
                    student = student,
                    adminNote = "Verified ${verified.status} via Razorpay"
                ).onSuccess { receiptNo ->
                    _message.value = "Verified & issued receipt $receiptNo for ${student.fullName}!"
                }.onFailure { err ->
                    _message.value = extractFirestoreErrorMessage(err, "Could not record official receipt.")
                }
            }.onFailure { err ->
                _message.value = "Verification failed: ${err.message ?: "Check Razorpay Dashboard."}"
            }
            _busy.value = false
        }
    }

    fun declineOnlinePayment(log: OnlinePaymentLog, note: String = "Not captured on Razorpay") {
        if (!isMainAdmin) return
        viewModelScope.launch {
            _busy.value = true
            repository.markOnlinePaymentFailed(log.paymentId, note)
                .onSuccess { _message.value = "Marked ${log.paymentId} as failed." }
                .onFailure { _message.value = extractFirestoreErrorMessage(it, "Could not update payment log.") }
            _busy.value = false
        }
    }

    fun deleteExpiredDoubtVideos(
        config: com.example.util.DriveBridgeConfig,
        doubts: List<TeacherDoubt>,
        silent: Boolean = false
    ) {
        if (!config.isConfigured) return
        val expired = doubts.filter { d ->
            d.hasSolutionVideoRecord &&
                !d.isVideoDeleted &&
                d.isVideoExpired &&
                d.id !in cleanedExpiredVideoIds
        }
        if (expired.isEmpty()) return
        expired.forEach { cleanedExpiredVideoIds.add(it.id) }
        viewModelScope.launch {
            var deletedCount = 0
            expired.forEach { d ->
                val res = com.example.util.GoogleDriveVideoHelper.deleteVideoViaBridge(
                    config = config,
                    fileId = d.solutionVideoDriveFileId
                )
                if (res.isSuccess) {
                    repository.markDoubtVideoDeleted(d.id)
                    deletedCount += 1
                } else {
                    cleanedExpiredVideoIds.remove(d.id)
                }
            }
            if (!silent && deletedCount > 0) {
                _message.value = "Deleted $deletedCount expired doubt video(s) from Academy Drive."
            }
        }
    }

    suspend fun loadDoubtQuestionChunks(doubtId: String): Result<List<String>> =
        repository.downloadDoubtQuestionChunks(doubtId, isTeacher = true)

    suspend fun loadDoubtSolutionChunks(doubtId: String): Result<List<String>> =
        repository.downloadDoubtSolutionChunks(doubtId)

    fun createLectureQuiz(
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
        sendAlert: Boolean,
        targetStreamOverride: String? = null,
        targetStreams: List<String> = emptyList(),
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _busy.value = true
            repository.createLectureQuiz(
                title = title,
                subject = subject,
                instructions = instructions,
                board = board,
                grade = grade,
                stream = stream,
                branch = branch,
                batchId = batchId,
                durationMinutes = durationMinutes,
                availableUntilMillis = availableUntilMillis,
                questions = questions,
                authorName = authorName,
                sendAlert = sendAlert,
                targetStreamOverride = targetStreamOverride,
                targetStreams = targetStreams
            ).onSuccess {
                _message.value = "Lecture quiz published!"
                onSuccess()
            }.onFailure {
                _message.value = extractFirestoreErrorMessage(it, "Could not publish lecture quiz.")
            }
            _busy.value = false
        }
    }

    fun updateLectureQuiz(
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
        status: QuizStatus,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _busy.value = true
            repository.updateLectureQuiz(
                quizId = quizId,
                title = title,
                subject = subject,
                instructions = instructions,
                board = board,
                grade = grade,
                stream = stream,
                branch = branch,
                batchId = batchId,
                durationMinutes = durationMinutes,
                availableUntilMillis = availableUntilMillis,
                questions = questions,
                status = status
            ).onSuccess {
                _message.value = "Lecture quiz updated!"
                onSuccess()
            }.onFailure {
                _message.value = extractFirestoreErrorMessage(it, "Could not update lecture quiz.")
            }
            _busy.value = false
        }
    }

    fun setLectureQuizStatus(quiz: LectureQuiz, status: QuizStatus) {
        viewModelScope.launch {
            _busy.value = true
            repository.setLectureQuizStatus(quiz.id, status)
                .onSuccess {
                    _message.value = if (status == QuizStatus.CLOSED) "Quiz closed." else "Quiz reopened."
                }
                .onFailure { _message.value = extractFirestoreErrorMessage(it, "Could not update quiz status.") }
            _busy.value = false
        }
    }

    fun deleteLectureQuiz(quiz: LectureQuiz) {
        viewModelScope.launch {
            _busy.value = true
            repository.deleteLectureQuiz(quiz.id)
                .onSuccess { _message.value = "Quiz deleted." }
                .onFailure { _message.value = extractFirestoreErrorMessage(it, "Could not delete quiz.") }
            _busy.value = false
        }
    }

    fun resetQuizAttempt(attempt: QuizAttempt) {
        viewModelScope.launch {
            _busy.value = true
            repository.resetQuizAttempt(attempt.id)
                .onSuccess { _message.value = "Reset attempt for ${attempt.studentName}. They can retake the quiz." }
                .onFailure { _message.value = extractFirestoreErrorMessage(it, "Could not reset attempt.") }
            _busy.value = false
        }
    }
}

class StudentViewModel(
    private val uid: String,
    private val repository: AcademyRepository
) : ViewModel() {

    val batchesState: StateFlow<UiState<List<AcademyBatch>>> =
        repository.observeBatches().toUiStateFlow(viewModelScope, "Failed to load batches.")

    val studentRecordState: StateFlow<UiState<List<StudentRecord>>> =
        repository.observeOwnStudentRecord(uid).toUiStateFlow(viewModelScope, "Failed to load student record.")

    val attendanceState: StateFlow<UiState<List<AttendanceRecord>>> =
        repository.observeOwnAttendance(uid).toUiStateFlow(viewModelScope, "Failed to load attendance.")

    val feePaymentsState: StateFlow<UiState<List<FeePayment>>> =
        repository.observeOwnFeePayments(uid).toUiStateFlow(viewModelScope, "Failed to load receipts.")

    val razorpayConfig: StateFlow<com.example.util.RazorpayPublicConfig> =
        repository.observeRazorpayPublicConfig()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), com.example.util.RazorpayPublicConfig())

    val onlinePaymentLogs: StateFlow<List<OnlinePaymentLog>> =
        repository.observeStudentOnlinePaymentLogs(uid)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val homeworkState: StateFlow<UiState<List<HomeworkAssignment>>> =
        repository.observeHomework().toUiStateFlow(viewModelScope, "Failed to load homework.")

    val submissionsState: StateFlow<UiState<List<HomeworkSubmission>>> =
        repository.observeOwnSubmissions(uid).toUiStateFlow(viewModelScope, "Failed to load submissions.")

    val resultsState: StateFlow<UiState<List<TestResult>>> =
        repository.observeOwnTestResults(uid).toUiStateFlow(viewModelScope, "Failed to load test results.")

    val updatesState: StateFlow<UiState<List<ExamUpdate>>> =
        repository.observeExamUpdates().toUiStateFlow(viewModelScope, "Failed to load exam updates.")

    val pushAlertsState: StateFlow<UiState<List<PushNotificationAlert>>> =
        repository.observeOwnPushAlerts(uid).toUiStateFlow(viewModelScope, "Failed to load push alerts.")

    val facultyDirectoryState: StateFlow<UiState<List<FacultyDirectoryEntry>>> =
        repository.observeFacultyDirectory().toUiStateFlow(viewModelScope, "Failed to load faculty list.")

    val teacherDoubtsState: StateFlow<UiState<List<TeacherDoubt>>> =
        repository.observeOwnTeacherDoubts(uid).toUiStateFlow(viewModelScope, "Failed to load your doubts.")

    val lectureQuizzesState: StateFlow<UiState<List<LectureQuiz>>> =
        repository.observeLectureQuizzes().toUiStateFlow(viewModelScope, "Failed to load lecture quizzes.")

    val quizAttemptsState: StateFlow<UiState<List<QuizAttempt>>> =
        repository.observeOwnQuizAttempts(uid).toUiStateFlow(viewModelScope, "Failed to load quiz attempts.")

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun clearMessage() {
        _message.value = null
    }

    fun submitPdfHomework(
        homework: HomeworkAssignment,
        student: StudentRecord,
        pdfFile: PreparedUploadFile?,
        externalLinkUrl: String,
        studentNote: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _busy.value = true
            repository.submitHomeworkPdf(homework, student, pdfFile, externalLinkUrl, studentNote)
                .onSuccess {
                    _message.value = "Homework PDF submitted!"
                    onSuccess()
                }
                .onFailure { _message.value = extractFirestoreErrorMessage(it, "Could not submit homework PDF.") }
            _busy.value = false
        }
    }

    fun submitTeacherDoubt(
        profile: UserProfile,
        subject: String,
        teacherUid: String,
        teacherName: String,
        message: String,
        attachment: PreparedUploadFile?,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _busy.value = true
            repository.createTeacherDoubt(
                studentName = profile.displayName,
                board = profile.boardEnum,
                grade = profile.gradeInt,
                stream = profile.streamEnum,
                branch = profile.branchEnum,
                subject = subject,
                teacherUid = teacherUid,
                teacherName = teacherName,
                message = message,
                attachment = attachment
            ).onSuccess {
                _message.value = "Doubt sent to ${teacherName.ifBlank { "teacher" }}!"
                onSuccess()
            }.onFailure {
                _message.value = extractFirestoreErrorMessage(it, "Could not send doubt.")
            }
            _busy.value = false
        }
    }

    fun deleteTeacherDoubt(doubt: TeacherDoubt) {
        viewModelScope.launch {
            _busy.value = true
            repository.deleteTeacherDoubt(doubt.id)
                .onSuccess { _message.value = "Pending doubt withdrawn." }
                .onFailure { _message.value = extractFirestoreErrorMessage(it, "Could not withdraw doubt.") }
            _busy.value = false
        }
    }

    fun sendDoubtFollowUp(
        doubt: TeacherDoubt,
        followUpMessage: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _busy.value = true
            repository.sendDoubtFollowUp(doubt.id, followUpMessage)
                .onSuccess {
                    _message.value = "Follow-up sent to ${doubt.solvedByName.ifBlank { doubt.teacherName }}!"
                    onSuccess()
                }
                .onFailure { _message.value = extractFirestoreErrorMessage(it, "Could not send follow-up.") }
            _busy.value = false
        }
    }

    suspend fun loadHomeworkChunks(homeworkId: String): Result<List<String>> =
        repository.downloadHomeworkChunks(homeworkId)

    suspend fun loadOwnSubmissionChunks(submissionId: String): Result<List<String>> =
        repository.downloadSubmissionChunks(submissionId, uid, isTeacher = false)

    fun markDoubtVideoViewed(doubt: TeacherDoubt) {
        if (doubt.videoFirstViewedAt != null) return
        viewModelScope.launch {
            repository.markDoubtVideoViewed(doubt.id)
        }
    }

    suspend fun loadDoubtQuestionChunks(doubtId: String): Result<List<String>> =
        repository.downloadDoubtQuestionChunks(doubtId, isTeacher = false)

    suspend fun loadDoubtSolutionChunks(doubtId: String): Result<List<String>> =
        repository.downloadDoubtSolutionChunks(doubtId)

    fun submitVerifiedOnlinePayment(
        student: StudentRecord,
        paymentId: String,
        orderId: String,
        amountInr: Long,
        installmentLabel: String,
        method: String,
        onDone: (Result<Unit>) -> Unit
    ) {
        viewModelScope.launch {
            _busy.value = true
            val res = repository.submitOnlinePaymentLog(
                student = student,
                paymentId = paymentId,
                orderId = orderId,
                amountInr = amountInr,
                installmentLabel = installmentLabel,
                method = method
            )
            res.onSuccess {
                _message.value = "Payment verified! Receipt confirmation sent to admin."
            }.onFailure {
                _message.value = extractFirestoreErrorMessage(it, "Payment succeeded ($paymentId) — show this ID to admin.")
            }
            _busy.value = false
            onDone(res)
        }
    }

    private val _submittedAttemptIdsInSession = mutableSetOf<String>()

    fun startQuizAttempt(
        quiz: LectureQuiz,
        profile: UserProfile,
        student: StudentRecord?,
        onResult: (Result<QuizAttempt>) -> Unit
    ) {
        viewModelScope.launch {
            _busy.value = true
            val res = repository.startQuizAttempt(quiz, profile, student)
            res.onFailure {
                _message.value = extractFirestoreErrorMessage(it, "Could not start quiz.")
            }
            _busy.value = false
            onResult(res)
        }
    }

    fun saveQuizProgress(attemptId: String, answers: Map<String, Int>) {
        if (attemptId.isBlank() || attemptId in _submittedAttemptIdsInSession) return
        viewModelScope.launch {
            withContext(NonCancellable) {
                repository.saveQuizAttemptProgress(attemptId, answers)
            }
        }
    }

    fun submitQuizAttempt(
        attemptId: String,
        quiz: LectureQuiz,
        answers: Map<String, Int>,
        reason: QuizSubmitReason,
        onDone: (Result<QuizAttempt>) -> Unit = {}
    ) {
        if (attemptId.isBlank()) return
        if (attemptId in _submittedAttemptIdsInSession) return
        _submittedAttemptIdsInSession.add(attemptId)
        viewModelScope.launch {
            val res = withContext(NonCancellable) {
                repository.submitQuizAttempt(attemptId, quiz, answers, reason)
            }
            res.onSuccess {
                _message.value = when (reason) {
                    QuizSubmitReason.LEFT_APP -> "Quiz auto-submitted because you left the app."
                    QuizSubmitReason.TIME_EXPIRED -> "Time is up! Quiz auto-submitted."
                    QuizSubmitReason.DEADLINE_PASSED -> "Deadline passed! Quiz auto-submitted."
                    else -> "Quiz submitted successfully!"
                }
            }.onFailure {
                // Allow retry only if network/write failed and attempt is still open
                _submittedAttemptIdsInSession.remove(attemptId)
                _message.value = extractFirestoreErrorMessage(it, "Could not submit quiz.")
            }
            onDone(res)
        }
    }

    fun clearSubmittedSessionLock(attemptId: String) {
        _submittedAttemptIdsInSession.remove(attemptId)
    }
}
