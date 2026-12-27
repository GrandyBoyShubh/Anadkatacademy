package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AcademyRepository
import com.example.data.AttendanceRecord
import com.example.data.CheckedPaper
import com.example.data.ExamUpdate
import com.example.data.FeatureRepository
import com.example.data.FeeInstallment
import com.example.data.FeePayment
import com.example.data.HomeworkAssignment
import com.example.data.HomeworkSubmission
import com.example.data.LeaveCategory
import com.example.data.LeaveRequest
import com.example.data.PushNotificationAlert
import com.example.data.StudentRecord
import com.example.data.TestResult
import com.example.data.TimetableSlot
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.extractFirestoreErrorMessage
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Read-only ViewModel powering the separate Parent / Guardian Portal.
 * Supports multi-child switching while isolating all Firestore reads strictly to linked child records.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ParentViewModel(
    private val parentUid: String,
    private val repository: AcademyRepository,
    private val featureRepository: FeatureRepository
) : ViewModel() {

    private fun <T> Flow<T>.toState(fallback: String): StateFlow<UiState<T>> = this
        .map<T, UiState<T>> { UiState.Success(it) }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            emit(UiState.Error(extractFirestoreErrorMessage(fsError ?: error, fallback)))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val childrenState: StateFlow<UiState<List<StudentRecord>>> =
        repository.observeLinkedChildren(parentUid).toState("Failed to load linked students.")

    private val _selectedChildId = MutableStateFlow<String?>(null)
    val selectedChildId: StateFlow<String?> = _selectedChildId.asStateFlow()

    val selectedChild: StateFlow<StudentRecord?> = combine(childrenState, _selectedChildId) { state, id ->
        val list = (state as? UiState.Success)?.data.orEmpty()
        list.firstOrNull { it.id == id } ?: list.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    fun selectChild(childId: String) {
        _selectedChildId.value = childId
    }

    private fun <T> observeForSelectedChild(
        emptyValue: T,
        loader: (StudentRecord) -> Flow<T>
    ): StateFlow<T> = selectedChild.flatMapLatest { child ->
        if (child == null || child.ownerUid.isBlank()) {
            flowOf(emptyValue)
        } else {
            loader(child).catch { emit(emptyValue) }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyValue)

    val attendanceState: StateFlow<List<AttendanceRecord>> =
        observeForSelectedChild(emptyList()) { child ->
            repository.observeOwnAttendance(child.ownerUid)
        }

    val paymentsState: StateFlow<List<FeePayment>> =
        observeForSelectedChild(emptyList()) { child ->
            repository.observeOwnFeePayments(child.ownerUid)
        }

    val feeInstallmentsState: StateFlow<List<FeeInstallment>> =
        observeForSelectedChild(emptyList()) { child ->
            featureRepository.observeOwnFeeInstallments(child.ownerUid)
        }

    val resultsState: StateFlow<List<TestResult>> =
        observeForSelectedChild(emptyList()) { child ->
            repository.observeOwnTestResults(child.ownerUid)
        }

    val submissionsState: StateFlow<List<HomeworkSubmission>> =
        observeForSelectedChild(emptyList()) { child ->
            repository.observeOwnSubmissions(child.ownerUid)
        }

    val checkedPapersState: StateFlow<List<CheckedPaper>> =
        observeForSelectedChild(emptyList()) { child ->
            featureRepository.observeOwnCheckedPapers(child.ownerUid)
        }

    val homeworkState: StateFlow<List<HomeworkAssignment>> =
        repository.observeHomework()
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val updatesState: StateFlow<List<ExamUpdate>> =
        repository.observeExamUpdates()
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val timetableSlotsState: StateFlow<List<TimetableSlot>> =
        featureRepository.observeTimetableSlots()
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val leaveRequestsState: StateFlow<List<LeaveRequest>> =
        featureRepository.observeOwnLeaveRequests(parentUid)
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val pushAlertsState: StateFlow<List<PushNotificationAlert>> =
        repository.observeParentTargetedAlerts(parentUid)
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun clearMessage() {
        _message.value = null
    }

    fun sendLinkRequest(profile: UserProfile, childHint: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _busy.value = true
            repository.submitParentLinkRequest(profile, childHint)
                .onSuccess {
                    _message.value = "Link request sent to the Admin Inbox. You will see your child's portal once linked."
                    onDone()
                }
                .onFailure {
                    _message.value = extractFirestoreErrorMessage(it, "Could not send link request.")
                }
            _busy.value = false
        }
    }

    fun redeemInviteCode(profile: UserProfile, code: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _busy.value = true
            featureRepository.redeemParentInviteCode(profile, code)
                .onSuccess { studentName ->
                    _message.value = "Linked instantly to $studentName! Loading portal…"
                    onDone()
                }
                .onFailure {
                    _message.value = extractFirestoreErrorMessage(it, "Could not redeem invite code.")
                }
            _busy.value = false
        }
    }

    fun submitChildLeaveRequest(
        profile: UserProfile,
        child: StudentRecord,
        startDate: String,
        endDate: String,
        reason: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _busy.value = true
            featureRepository.submitLeaveRequest(
                profile = profile,
                category = LeaveCategory.STUDENT_ADVANCE,
                startDate = startDate,
                endDate = endDate,
                reason = reason,
                childLabel = child.fullName
            ).onSuccess {
                _message.value = "Leave request submitted for ${child.fullName}."
                onDone()
            }.onFailure {
                _message.value = extractFirestoreErrorMessage(it, "Could not submit leave request.")
            }
            _busy.value = false
        }
    }
}
