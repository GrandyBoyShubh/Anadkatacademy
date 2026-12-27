package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AcademyBranch
import com.example.data.AcademyPopup
import com.example.data.AcademicBoard
import com.example.data.AcademicStream
import com.example.data.AdminInboxItem
import com.example.data.AdminInboxSeverity
import com.example.data.CheckedPaper
import com.example.data.DayOfWeekSlot
import com.example.data.FeatureRepository
import com.example.data.FeeInstallment
import com.example.data.LeaveCategory
import com.example.data.LeaveRequest
import com.example.data.LeaveStatus
import com.example.data.OnlineTest
import com.example.data.OnlineTestQuestion
import com.example.data.OnlineTestSubmission
import com.example.data.ParentInviteCode
import com.example.data.PopupAudience
import com.example.data.PopupFrequency
import com.example.data.PopupKind
import com.example.data.PracticeDeadlineRule
import com.example.data.StudentRecord
import com.example.data.TimetableSlot
import com.example.data.UsageLogEntry
import com.example.data.UserProfile
import com.example.data.extractFirestoreErrorMessage
import com.example.util.UsageTracker
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Shared ViewModel for the academy expansion modules across Teacher/Admin & Student portals.
 * Role scoping is enforced both here (only starting privileged listeners for teachers/admins)
 * and server-side in firestore.rules.
 */
class AcademyFeaturesViewModel(
    val featureRepo: FeatureRepository,
    private val uid: String,
    private val isTeacher: Boolean,
    private val isMainAdmin: Boolean
) : ViewModel() {

    val practiceRule: StateFlow<PracticeDeadlineRule> =
        featureRepo.observePracticeRule()
            .catch { emit(PracticeDeadlineRule()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), PracticeDeadlineRule())

    val checkedPapers: StateFlow<List<CheckedPaper>> =
        (if (isTeacher) featureRepo.observeAllCheckedPapers() else featureRepo.observeOwnCheckedPapers(uid))
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val onlineTests: StateFlow<List<OnlineTest>> =
        featureRepo.observeOnlineTests()
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val onlineTestSubmissions: StateFlow<List<OnlineTestSubmission>> =
        (if (isTeacher) featureRepo.observeAllOnlineTestSubmissions() else featureRepo.observeOwnOnlineTestSubmissions(uid))
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminInbox: StateFlow<List<AdminInboxItem>> =
        if (isTeacher) {
            featureRepo.observeAdminInbox()
                .catch { emit(emptyList()) }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
        } else {
            MutableStateFlow<List<AdminInboxItem>>(emptyList()).asStateFlow()
        }

    val leaveRequests: StateFlow<List<LeaveRequest>> =
        (if (isTeacher) featureRepo.observeAllLeaveRequests() else featureRepo.observeOwnLeaveRequests(uid))
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val timetableSlots: StateFlow<List<TimetableSlot>> =
        featureRepo.observeTimetableSlots()
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val popups: StateFlow<List<AcademyPopup>> =
        featureRepo.observePopups()
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val usageLogs: StateFlow<List<UsageLogEntry>> =
        if (isMainAdmin) {
            featureRepo.observeUsageLogs(250L)
                .catch { emit(emptyList()) }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
        } else {
            MutableStateFlow<List<UsageLogEntry>>(emptyList()).asStateFlow()
        }

    val feeInstallments: StateFlow<List<FeeInstallment>> =
        (if (isTeacher) featureRepo.observeAllFeeInstallments() else featureRepo.observeOwnFeeInstallments(uid))
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val parentInviteCodes: StateFlow<List<ParentInviteCode>> =
        if (isTeacher) {
            featureRepo.observeParentInviteCodes()
                .catch { emit(emptyList()) }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
        } else {
            MutableStateFlow<List<ParentInviteCode>>(emptyList()).asStateFlow()
        }

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _feedback = MutableStateFlow<String?>(null)
    val feedback: StateFlow<String?> = _feedback.asStateFlow()

    fun clearFeedback() {
        _feedback.value = null
    }

    fun track(profile: UserProfile, featureKey: String, actionLabel: String) {
        viewModelScope.launch {
            runCatching { UsageTracker.log(featureRepo, profile, featureKey, actionLabel) }
        }
    }

    private val autoFlagAttemptedIds = mutableSetOf<String>()

    init {
        viewModelScope.launch {
            while (true) {
                kotlinx.coroutines.delay(60_000L)
                val list = checkedPapers.value
                if (list.isNotEmpty()) checkAndAlertOverduePractice(list)
            }
        }
    }

    fun checkAndAlertOverduePractice(papers: List<CheckedPaper>) {
        viewModelScope.launch {
            papers.filter { it.overdueNow && !it.deadlineAlertSent && autoFlagAttemptedIds.add(it.id) }
                .forEach { overduePaper ->
                    featureRepo.flagMissedPracticeDeadline(overduePaper)
                        .onFailure { autoFlagAttemptedIds.remove(overduePaper.id) }
                }
        }
    }

    fun syncAtRiskToInbox(alerts: List<Triple<StudentRecord, AdminInboxSeverity, String>>) {
        if (!isTeacher || alerts.isEmpty()) return
        viewModelScope.launch {
            _busy.value = true
            var count = 0
            alerts.forEach { (student, severity, summary) ->
                featureRepo.surfaceAtRiskAlert(student, severity, summary)
                    .onSuccess { count++ }
            }
            _busy.value = false
            _feedback.value = if (count > 0) "Synced $count at-risk alert(s) to Admin Inbox." else "Alerts already synced today."
        }
    }

    fun savePracticeDeadlineRule(
        mode: String,
        deadlineHours: Long,
        fixedDeadlineAt: Timestamp?,
        note: String,
        updatedByName: String,
        onDone: () -> Unit = {}
    ) = runAction("Deadline rule saved across all students.", onDone) {
        featureRepo.savePracticeRule(mode, deadlineHours, fixedDeadlineAt, note, updatedByName)
    }

    fun createOnlineTest(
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
        targetStreams: List<String> = emptyList(),
        onDone: () -> Unit = {}
    ) = runAction("Online home test published!", onDone) {
        featureRepo.createOnlineTest(
            title, subject, instructions, board, grade, stream, branch,
            durationMinutes, dueAt, questions, authorName,
            targetStreamOverride = targetStreamOverride,
            targetStreams = targetStreams
        )
    }

    fun toggleOnlineTestStatus(testId: String, active: Boolean) =
        runAction(if (active) "Test re-opened." else "Test closed.") {
            featureRepo.setOnlineTestStatus(testId, active)
        }

    fun submitOnlineTest(
        test: OnlineTest,
        student: StudentRecord?,
        profile: UserProfile,
        answers: Map<String, String>,
        submitReason: String,
        onDone: () -> Unit = {}
    ) = runAction("Test submitted successfully!", onDone) {
        featureRepo.submitOnlineTest(test, student, profile, answers, submitReason)
    }

    fun gradeOnlineTestSubmission(
        submissionId: String,
        totalScore: Double,
        maxMarks: Double,
        feedback: String
    ) = runAction("Test grade saved.") {
        featureRepo.gradeOnlineTestSubmission(submissionId, totalScore, maxMarks, feedback)
    }

    fun postInboxNote(
        title: String,
        message: String,
        severity: AdminInboxSeverity,
        studentName: String = "",
        branch: String = "ALL",
        onDone: () -> Unit = {}
    ) = runAction("Alert added to Admin Inbox.", onDone) {
        featureRepo.postAdminInboxNote(title, message, severity, studentName, branch)
    }

    fun toggleInboxResolved(itemId: String, resolved: Boolean, resolverName: String) =
        runAction(if (resolved) "Marked resolved." else "Re-opened alert.") {
            featureRepo.setAdminInboxResolved(itemId, resolved, resolverName)
        }

    fun submitLeaveRequest(
        profile: UserProfile,
        category: LeaveCategory,
        startDate: String,
        endDate: String,
        reason: String,
        onDone: () -> Unit = {}
    ) = runAction("Leave request sent for review.", onDone) {
        featureRepo.submitLeaveRequest(profile, category, startDate, endDate, reason)
    }

    fun reviewLeaveRequest(
        requestId: String,
        status: LeaveStatus,
        reviewerNote: String,
        reviewerName: String,
        category: LeaveCategory? = null
    ) = runAction("Leave ${status.label.lowercase()}.") {
        featureRepo.reviewLeaveRequest(requestId, status, reviewerNote, reviewerName, category)
    }

    fun upsertTimetableSlot(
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
        targetStreams: List<String> = emptyList(),
        onDone: () -> Unit = {}
    ) = runAction(if (slotId == null) "Class slot added." else "Class slot updated.", onDone) {
        featureRepo.upsertTimetableSlot(
            slotId, day, startTime, endTime, subject, teacherName, room, board, grade, stream, branch, notes,
            targetStreamOverride = targetStreamOverride,
            targetStreams = targetStreams
        )
    }

    fun deleteTimetableSlot(slotId: String) = runAction("Class slot removed.") {
        featureRepo.deleteTimetableSlot(slotId)
    }

    fun savePopup(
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
        targetStreams: List<String> = emptyList(),
        onDone: () -> Unit = {}
    ) = runAction(if (popupId == null) "Popup created!" else "Popup updated!", onDone) {
        featureRepo.savePopup(
            popupId, kind, title, message, imageUrl, ctaLabel, ctaUrl, audience, frequency, active, expiresAt, authorName,
            targetGrade = targetGrade,
            targetStream = targetStream,
            targetStreams = targetStreams
        )
    }

    fun togglePopupActive(popupId: String, active: Boolean) =
        runAction(if (active) "Popup activated." else "Popup paused.") {
            featureRepo.setPopupActive(popupId, active)
        }

    fun deletePopup(popupId: String) = runAction("Popup deleted.") {
        featureRepo.deletePopup(popupId)
    }

    fun createInstallmentPlan(
        student: StudentRecord,
        count: Int,
        firstDueDate: String,
        intervalDays: Int = 30,
        reminderDaysBefore: Long = 3L,
        onDone: () -> Unit = {}
    ) = runAction("Installment schedule created!", onDone) {
        featureRepo.createInstallmentPlan(student, count, firstDueDate, intervalDays, reminderDaysBefore)
    }

    fun markInstallmentPaid(installment: FeeInstallment, receiptNumber: String = "") =
        runAction("Installment marked paid.") {
            featureRepo.markInstallmentPaid(installment, receiptNumber)
        }

    fun deleteFeeInstallment(installmentId: String) = runAction("Installment removed.") {
        featureRepo.deleteFeeInstallment(installmentId)
    }

    fun sendInstallmentReminder(installment: FeeInstallment, senderName: String, parentOwnerUid: String = "") =
        runAction("Fee reminder sent!") {
            featureRepo.sendInstallmentReminder(installment, senderName, parentOwnerUid)
        }

    fun sendBulkDueReminders(
        installments: List<FeeInstallment>,
        students: List<StudentRecord>,
        senderName: String
    ) {
        val targets = installments.filter { it.isOverdueNow || it.isDueSoon }
        if (targets.isEmpty()) {
            _feedback.value = "No overdue or due-soon installments right now."
            return
        }
        viewModelScope.launch {
            _busy.value = true
            var sent = 0
            targets.forEach { inst ->
                val parentUid = students.firstOrNull { it.id == inst.studentId }?.parentOwnerUid.orEmpty()
                featureRepo.sendInstallmentReminder(inst, senderName, parentUid)
                    .onSuccess { sent++ }
            }
            _busy.value = false
            _feedback.value = "Sent $sent scheduled fee reminder(s)!"
        }
    }

    fun generateParentInviteCode(student: StudentRecord, onCodeReady: (String) -> Unit = {}) {
        viewModelScope.launch {
            _busy.value = true
            featureRepo.generateParentInviteCode(student)
                .onSuccess { code ->
                    _feedback.value = "Parent invite code generated: $code (valid 7 days)"
                    onCodeReady(code)
                }
                .onFailure { err ->
                    _feedback.value = extractFirestoreErrorMessage(err, "Could not generate invite code.")
                }
            _busy.value = false
        }
    }

    private fun runAction(
        successMsg: String,
        onDone: () -> Unit = {},
        block: suspend () -> Result<*>
    ) {
        viewModelScope.launch {
            _busy.value = true
            val res = block()
            _busy.value = false
            res.onSuccess {
                _feedback.value = successMsg
                onDone()
            }.onFailure { err ->
                _feedback.value = extractFirestoreErrorMessage(err, "Action failed. Please try again.")
            }
        }
    }
}
