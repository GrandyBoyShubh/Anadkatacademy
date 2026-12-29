package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.FolderShared
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LaptopChromebook
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PendingActions
import androidx.compose.material.icons.rounded.QuestionAnswer
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.ScheduleSend
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AcademyBatch
import com.example.data.AcademyBranch
import com.example.data.AcademyFormat
import com.example.data.AcademicBoard
import com.example.data.AdminAccount
import com.example.data.AttendanceRecord
import com.example.data.AttendanceStatus
import com.example.data.ExamUpdate
import com.example.data.FeePayment
import com.example.data.FeeStatus
import com.example.data.HomeworkAssignment
import com.example.data.HomeworkSubmission
import com.example.data.RoleStatus
import com.example.data.StudentRecord
import com.example.data.SubmissionStatus
import com.example.data.SubmissionType
import com.example.data.TestRequest
import com.example.data.TestResult
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.AcademyCard
import com.example.ui.components.AcademyFloatingDock
import com.example.ui.components.AcademyHeroBanner
import com.example.ui.components.AcademyModernRail
import com.example.ui.components.AttachmentPreviewChip
import com.example.ui.components.AttendanceDonutRing
import com.example.ui.components.BarChartDatum
import com.example.ui.components.BarComparisonChart
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorNoticeCard
import com.example.ui.components.FeeCollectionProgressBar
import com.example.ui.components.FloatingDockItem
import com.example.ui.components.HubSubScreenBackBar
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.LoadingCenter
import com.example.ui.components.StatusPill
import com.example.notifications.FcmTokenManager
import com.example.ui.components.NotificationPermissionBanner
import com.example.ui.components.NotificationSettingsDialog
import com.example.ui.theme.AcademyTheme
import com.example.ui.theme.ThemeModeIconButton
import com.example.data.AdminInboxSeverity
import com.example.data.LeaveCategory
import com.example.data.LeaveStatus
import com.example.data.PracticeStatus
import com.example.data.UserRole
import com.example.util.ExamNotificationHelper
import com.example.util.MediaFileHelper
import com.example.util.PdfReportHelper
import com.example.viewmodel.AcademyFeaturesViewModel
import com.example.viewmodel.PracticeLoopViewModel
import com.example.viewmodel.TeacherViewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

private enum class TeacherTab(val label: String, val icon: ImageVector, val navTag: String) {
    HOME("Home", Icons.Rounded.Home, "nav_tab_home"),
    ACADEMICS("Academics", Icons.Rounded.School, "nav_tab_academics"),
    FINANCE("Finance", Icons.Rounded.Payments, "nav_tab_finance"),
    INBOX("Inbox", Icons.Rounded.Inbox, "nav_tab_inbox"),
    CLASSES("Classes", Icons.Rounded.Groups, "nav_tab_classes"),
    TESTS_AI("Tests & AI", Icons.Rounded.AutoAwesome, "nav_tab_tests_ai"),
    MORE("More", Icons.Rounded.Menu, "nav_tab_more")
}

@Composable
fun TeacherPortal(
    profile: UserProfile,
    isMainAdmin: Boolean = false,
    isPrimaryAdmin: Boolean = false,
    viewModel: TeacherViewModel,
    featuresViewModel: AcademyFeaturesViewModel? = null,
    practiceViewModel: PracticeLoopViewModel? = null,
    initialTabKey: String? = null,
    onConsumeInitialTab: () -> Unit = {},
    onToggleAlerts: (Boolean) -> Unit = {},
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val adminAccountsState by viewModel.adminAccountsState.collectAsStateWithLifecycle()
    val teacherRequestsState by viewModel.teacherRequestsState.collectAsStateWithLifecycle()
    val testRequestsState by viewModel.testRequestsState.collectAsStateWithLifecycle()
    val batchesState by viewModel.batchesState.collectAsStateWithLifecycle()
    val studentsState by viewModel.studentsState.collectAsStateWithLifecycle()
    val attendanceState by viewModel.attendanceState.collectAsStateWithLifecycle()
    val paymentsState by viewModel.feePaymentsState.collectAsStateWithLifecycle()
    val homeworkState by viewModel.homeworkState.collectAsStateWithLifecycle()
    val submissionsState by viewModel.submissionsState.collectAsStateWithLifecycle()
    val resultsState by viewModel.resultsState.collectAsStateWithLifecycle()
    val updatesState by viewModel.updatesState.collectAsStateWithLifecycle()
    val teacherDoubtsState by viewModel.teacherDoubtsState.collectAsStateWithLifecycle()
    val lectureQuizzesState by viewModel.lectureQuizzesState.collectAsStateWithLifecycle()
    val quizAttemptsState by viewModel.quizAttemptsState.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()

    LaunchedEffect(profile.uid, profile.displayName, profile.subjects, profile.branch, profile.branches) {
        viewModel.syncOwnFacultyDirectory(profile)
    }

    LaunchedEffect(isMainAdmin, updatesState) {
        val loadedUpdates = (updatesState as? UiState.Success)?.data ?: return@LaunchedEffect
        viewModel.cleanupExpiredTestReminders(loadedUpdates, isMainAdmin)
    }

    val driveBridgeConfig by viewModel.driveBridgeConfig.collectAsStateWithLifecycle()
    val razorpayPublicConfig by viewModel.razorpayPublicConfig.collectAsStateWithLifecycle()
    val razorpayAdminSecret by viewModel.razorpayAdminSecret.collectAsStateWithLifecycle()
    val onlinePaymentLogs by viewModel.onlinePaymentLogsState.collectAsStateWithLifecycle()
    val razorpayAdminConfig = remember(razorpayPublicConfig, razorpayAdminSecret) {
        com.example.util.RazorpayAdminConfig(
            webAppUrl = razorpayPublicConfig.webAppUrl,
            adminSecret = razorpayAdminSecret,
            keyId = razorpayPublicConfig.keyId,
            mode = razorpayPublicConfig.mode
        )
    }

    LaunchedEffect(teacherDoubtsState, driveBridgeConfig) {
        val loadedDoubts = (teacherDoubtsState as? UiState.Success)?.data ?: return@LaunchedEffect
        if (!driveBridgeConfig.isConfigured) return@LaunchedEffect
        viewModel.deleteExpiredDoubtVideos(driveBridgeConfig, loadedDoubts, silent = true)
    }

    LaunchedEffect(message) {
        if (message != null) {
            snackbarHostState.showSnackbar(message!!)
            viewModel.clearMessage()
        }
    }

    val practiceRule by (featuresViewModel?.practiceRule
        ?: kotlinx.coroutines.flow.MutableStateFlow(com.example.data.PracticeDeadlineRule())).collectAsStateWithLifecycle()
    val checkedPapers by (featuresViewModel?.checkedPapers
        ?: kotlinx.coroutines.flow.MutableStateFlow(emptyList())).collectAsStateWithLifecycle()
    val onlineTests by (featuresViewModel?.onlineTests
        ?: kotlinx.coroutines.flow.MutableStateFlow(emptyList())).collectAsStateWithLifecycle()
    val onlineTestSubmissions by (featuresViewModel?.onlineTestSubmissions
        ?: kotlinx.coroutines.flow.MutableStateFlow(emptyList())).collectAsStateWithLifecycle()
    val adminInbox by (featuresViewModel?.adminInbox
        ?: kotlinx.coroutines.flow.MutableStateFlow(emptyList())).collectAsStateWithLifecycle()
    val leaveRequests by (featuresViewModel?.leaveRequests
        ?: kotlinx.coroutines.flow.MutableStateFlow(emptyList())).collectAsStateWithLifecycle()
    val timetableSlots by (featuresViewModel?.timetableSlots
        ?: kotlinx.coroutines.flow.MutableStateFlow(emptyList())).collectAsStateWithLifecycle()
    val academyPopups by (featuresViewModel?.popups
        ?: kotlinx.coroutines.flow.MutableStateFlow(emptyList())).collectAsStateWithLifecycle()
    val usageLogs by (featuresViewModel?.usageLogs
        ?: kotlinx.coroutines.flow.MutableStateFlow(emptyList())).collectAsStateWithLifecycle()
    val feeInstallments by (featuresViewModel?.feeInstallments
        ?: kotlinx.coroutines.flow.MutableStateFlow(emptyList())).collectAsStateWithLifecycle()
    val parentInviteCodes by (featuresViewModel?.parentInviteCodes
        ?: kotlinx.coroutines.flow.MutableStateFlow(emptyList())).collectAsStateWithLifecycle()
    val featuresBusy by (featuresViewModel?.busy
        ?: kotlinx.coroutines.flow.MutableStateFlow(false)).collectAsStateWithLifecycle()
    val featuresFeedback by (featuresViewModel?.feedback
        ?: kotlinx.coroutines.flow.MutableStateFlow<String?>(null)).collectAsStateWithLifecycle()

    LaunchedEffect(featuresFeedback) {
        if (featuresFeedback != null) {
            snackbarHostState.showSnackbar(featuresFeedback!!)
            featuresViewModel?.clearFeedback()
        }
    }

    val visibleTabs = remember(isMainAdmin) {
        if (isMainAdmin) {
            listOf(
                TeacherTab.HOME,
                TeacherTab.ACADEMICS,
                TeacherTab.FINANCE,
                TeacherTab.INBOX,
                TeacherTab.MORE
            )
        } else {
            listOf(
                TeacherTab.HOME,
                TeacherTab.CLASSES,
                TeacherTab.TESTS_AI,
                TeacherTab.MORE
            )
        }
    }

    var activeTab by remember { mutableStateOf(TeacherTab.HOME) }
    var academicsSubView by remember { mutableStateOf<String?>(null) } // null, "ATTENDANCE", "HW_TESTS", "DOUBTS"
    var classesSubView by remember { mutableStateOf<String?>(null) }   // null, "ATTENDANCE", "HW_TESTS"
    var testsAiSubView by remember { mutableStateOf<String?>(null) }   // null, "DOUBTS"
    var moreSubView by remember { mutableStateOf<String?>(null) }      // null, "TEACHER_APPROVALS", "CO_ADMINS"
    LaunchedEffect(isMainAdmin) {
        if (!isMainAdmin && activeTab !in visibleTabs) {
            activeTab = TeacherTab.HOME
        } else if (isMainAdmin && activeTab !in visibleTabs) {
            activeTab = TeacherTab.HOME
        }
    }
    var hubSubTab by remember { mutableIntStateOf(0) } // 0 = HW, 1 = Results, 2 = Updates / Test Requests
    var showAddStudent by remember { mutableStateOf(false) }
    var selectedStudent by remember { mutableStateOf<StudentRecord?>(null) }
    var showCreateHomework by remember { mutableStateOf(false) }
    var reviewingHomework by remember { mutableStateOf<HomeworkAssignment?>(null) }
    var showPublishResults by remember { mutableStateOf(false) }
    var showPostUpdate by remember { mutableStateOf(false) }
    var showRequestTest by remember { mutableStateOf(false) }
    var createAdminPrefill by remember { mutableStateOf<Triple<String, String, String>?>(null) }
    var showAbout by remember { mutableStateOf(false) }
    var showEditProfile by remember { mutableStateOf(false) }
    var showEditTimetables by remember { mutableStateOf(false) }
    var showExportReports by remember { mutableStateOf(false) }
    var showPaperStudio by remember { mutableStateOf(false) }
    var showAiTestChecker by remember { mutableStateOf(false) }
    var showLectureQuizzes by remember { mutableStateOf(false) }
    var showAtRisk by remember { mutableStateOf(false) }
    var showAdminInbox by remember { mutableStateOf(false) }
    var showCheckedPapers by remember { mutableStateOf(false) }
    var showOnlineTests by remember { mutableStateOf(false) }
    var showLeaveManagement by remember { mutableStateOf(false) }
    var showClassTimetable by remember { mutableStateOf(false) }
    var showAdminPopups by remember { mutableStateOf(false) }
    var showUsageMonitoring by remember { mutableStateOf(false) }
    var showTeamOffice by remember { mutableStateOf(false) }
    var playingVideoDoubt by remember { mutableStateOf<com.example.data.TeacherDoubt?>(null) }
    var showDriveSetup by remember { mutableStateOf(false) }
    var showRazorpaySetup by remember { mutableStateOf(false) }
    var showMessagingGateway by remember { mutableStateOf(false) }
    val lastAbsentAlerts by viewModel.lastAbsentAlerts.collectAsStateWithLifecycle()
    var showNotificationSettings by remember { mutableStateOf(false) }
    var hasNotifPermission by remember {
        mutableStateOf(ExamNotificationHelper.hasNotificationPermission(context))
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasNotifPermission = ExamNotificationHelper.hasNotificationPermission(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted || ExamNotificationHelper.hasNotificationPermission(context)
        if (granted) {
            ExamNotificationHelper.ensureChannel(context)
            onToggleAlerts(true)
            scope.launch {
                FcmTokenManager.syncProfileAndTopics(context.applicationContext, profile.copy(alertsEnabled = true))
            }
            Toast.makeText(context, "Notifications enabled!", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "Permission denied. You can enable it in Settings anytime.", Toast.LENGTH_SHORT).show()
        }
    }
    val requestNotifPermission: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !ExamNotificationHelper.hasNotificationPermission(context)
        ) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            ExamNotificationHelper.ensureChannel(context)
            hasNotifPermission = ExamNotificationHelper.hasNotificationPermission(context)
            if (!hasNotifPermission) {
                ExamNotificationHelper.openSystemNotificationSettings(context)
            } else {
                onToggleAlerts(true)
            }
        }
    }
    var studentPendingDelete by remember { mutableStateOf<StudentRecord?>(null) }
    var homeworkPendingDelete by remember { mutableStateOf<HomeworkAssignment?>(null) }
    var updatePendingDelete by remember { mutableStateOf<ExamUpdate?>(null) }
    var studentPendingEdit by remember { mutableStateOf<StudentRecord?>(null) }
    var homeworkPendingEdit by remember { mutableStateOf<HomeworkAssignment?>(null) }
    var updatePendingEdit by remember { mutableStateOf<ExamUpdate?>(null) }
    var resultPendingEdit by remember { mutableStateOf<TestResult?>(null) }

    val adminAccounts = (adminAccountsState as? UiState.Success)?.data.orEmpty()
    val teacherRequests = (teacherRequestsState as? UiState.Success)?.data.orEmpty()
    val testRequests = (testRequestsState as? UiState.Success)?.data.orEmpty()
    val batches = (batchesState as? UiState.Success)?.data.orEmpty()
    val students = (studentsState as? UiState.Success)?.data.orEmpty()
    val attendance = (attendanceState as? UiState.Success)?.data.orEmpty()
    val payments = (paymentsState as? UiState.Success)?.data.orEmpty()
    val homeworkList = (homeworkState as? UiState.Success)?.data.orEmpty()
    val submissions = (submissionsState as? UiState.Success)?.data.orEmpty()
    val results = (resultsState as? UiState.Success)?.data.orEmpty()
    val updates = (updatesState as? UiState.Success)?.data.orEmpty()
    val teacherDoubts = (teacherDoubtsState as? UiState.Success)?.data.orEmpty()
    val lectureQuizzes = (lectureQuizzesState as? UiState.Success)?.data.orEmpty()
    val quizAttempts = (quizAttemptsState as? UiState.Success)?.data.orEmpty()
    val openQuizCount = remember(lectureQuizzes) { lectureQuizzes.count { it.isOpenForStudent } }
    val atRiskAssessments = remember(students, results, quizAttempts, isMainAdmin) {
        AtRiskEvaluator.evaluateAll(
            students = students,
            results = results,
            quizAttempts = quizAttempts,
            includeFees = isMainAdmin
        ).filter { it.isAtRisk }
    }
    val atRiskCount = atRiskAssessments.size
    val openInboxCount = remember(adminInbox) { adminInbox.count { !it.resolved } }
    val pendingLeaveCount = remember(leaveRequests) { leaveRequests.count { it.statusEnum == LeaveStatus.PENDING } }
    val pendingPracticeCount = remember(checkedPapers) { checkedPapers.count { it.practiceStatusEnum != PracticeStatus.COMPLETED } }
    val pendingDoubtsCount = remember(teacherDoubts) { teacherDoubts.count { it.isPending } }

    LaunchedEffect(checkedPapers) {
        if (checkedPapers.isNotEmpty()) {
            featuresViewModel?.checkAndAlertOverduePractice(checkedPapers)
        }
    }

    val buildAtRiskAlerts: () -> List<Triple<StudentRecord, AdminInboxSeverity, String>> = {
        atRiskAssessments.map { a ->
            val sev = if (a.level == RiskLevel.CRITICAL) AdminInboxSeverity.CRITICAL else AdminInboxSeverity.WARNING
            val summary = a.reasons.joinToString(" • ").ifBlank { "Score ${a.avgScorePct ?: 0}% • Attendance ${a.attendancePct ?: 0}%" }
            Triple(a.student, sev, summary)
        }
    }

    // Live OS notifications when a new student doubt or follow-up arrives
    var seenPendingDoubtKeys by remember { mutableStateOf<Set<String>>(emptySet()) }
    var initializedTeacherDoubts by remember { mutableStateOf(false) }

    LaunchedEffect(teacherDoubts, profile.alertsEnabled) {
        if (teacherDoubts.isEmpty()) return@LaunchedEffect
        val currentPendingKeys = teacherDoubts
            .filter { it.isPending }
            .map { "${it.id}_${it.followUpAt?.seconds ?: 0L}" }
            .toSet()
        if (!initializedTeacherDoubts) {
            seenPendingDoubtKeys = currentPendingKeys
            initializedTeacherDoubts = true
        } else {
            val fresh = teacherDoubts.filter {
                it.isPending && "${it.id}_${it.followUpAt?.seconds ?: 0L}" !in seenPendingDoubtKeys
            }
            if (fresh.isNotEmpty()) {
                if (profile.alertsEnabled) {
                    fresh.take(2).forEach { doubt ->
                        val title = if (doubt.hasFollowUp) {
                            "Follow-Up Doubt • ${doubt.subject}"
                        } else {
                            "New Doubt • ${doubt.subject}"
                        }
                        ExamNotificationHelper.showExamUpdateNotification(
                            context = context,
                            notificationId = ("doubt_${doubt.id}").hashCode(),
                            title = title,
                            message = "${doubt.studentName} (${doubt.branchEnum.shortLabel}): ${doubt.followUpMessage.ifBlank { doubt.message.ifBlank { doubt.attachmentName } }}",
                            channelId = ExamNotificationHelper.CHANNEL_DOUBTS_ID,
                            targetTab = ExamNotificationHelper.TAB_DOUBTS
                        )
                    }
                }
                seenPendingDoubtKeys = seenPendingDoubtKeys + currentPendingKeys
            }
        }
    }

    LaunchedEffect(initialTabKey, isMainAdmin) {
        when (initialTabKey) {
            ExamNotificationHelper.TAB_DOUBTS -> {
                if (isMainAdmin) {
                    activeTab = TeacherTab.ACADEMICS
                    academicsSubView = "DOUBTS"
                } else {
                    activeTab = TeacherTab.TESTS_AI
                    testsAiSubView = "DOUBTS"
                }
                onConsumeInitialTab()
            }
            ExamNotificationHelper.TAB_ATTENDANCE -> {
                if (isMainAdmin) {
                    activeTab = TeacherTab.ACADEMICS
                    academicsSubView = "ATTENDANCE"
                } else {
                    activeTab = TeacherTab.CLASSES
                    classesSubView = "ATTENDANCE"
                }
                onConsumeInitialTab()
            }
        }
    }

    // Keep selectedStudent fresh when live updates arrive
    val liveSelectedStudent = if (isMainAdmin) {
        selectedStudent?.let { sel -> students.firstOrNull { it.id == sel.id } ?: sel }
    } else {
        null
    }

    if (showPaperStudio) {
        NcertPaperStudioScreen(
            profile = profile,
            isMainAdmin = isMainAdmin,
            onBack = { showPaperStudio = false }
        )
        return
    }

    if (showAiTestChecker) {
        AiTestCheckerScreen(
            profile = profile,
            students = students,
            busySaving = busy,
            practiceVm = practiceViewModel,
            deadlineRule = practiceRule,
            authorName = profile.displayName,
            onSaveToStudent = { student, title, subj, marks, maxMarks, examDate, remarks, onSuccess ->
                viewModel.publishResults(
                    testTitle = title,
                    subject = subj,
                    batchId = student.batchId,
                    board = student.boardEnum,
                    grade = student.gradeInt,
                    stream = student.streamEnum,
                    maxMarks = maxMarks,
                    examDate = examDate,
                    entries = listOf(Triple(student, marks, remarks)),
                    authorName = profile.displayName,
                    onSuccess = onSuccess
                )
            },
            onBack = { showAiTestChecker = false }
        )
        return
    }

    if (showLectureQuizzes) {
        TeacherLectureQuizScreen(
            profile = profile,
            batches = batches,
            quizzes = lectureQuizzes,
            attempts = quizAttempts,
            busy = busy,
            onCreateQuiz = { title, subject, instructions, board, grade, stream, branch, batchId, duration, deadlineMs, questions, sendAlert, targetStreamOverride, targetStreams, onSuccess ->
                viewModel.createLectureQuiz(
                    title = title,
                    subject = subject,
                    instructions = instructions,
                    board = board,
                    grade = grade,
                    stream = stream,
                    branch = branch,
                    batchId = batchId,
                    durationMinutes = duration,
                    availableUntilMillis = deadlineMs,
                    questions = questions,
                    authorName = profile.displayName,
                    sendAlert = sendAlert,
                    targetStreamOverride = targetStreamOverride,
                    targetStreams = targetStreams,
                    onSuccess = onSuccess
                )
            },
            onUpdateQuiz = { quizId, title, subject, instructions, board, grade, stream, branch, batchId, duration, deadlineMs, questions, status, onSuccess ->
                viewModel.updateLectureQuiz(
                    quizId = quizId,
                    title = title,
                    subject = subject,
                    instructions = instructions,
                    board = board,
                    grade = grade,
                    stream = stream,
                    branch = branch,
                    batchId = batchId,
                    durationMinutes = duration,
                    availableUntilMillis = deadlineMs,
                    questions = questions,
                    status = status,
                    onSuccess = onSuccess
                )
            },
            onSetStatus = { quiz, status -> viewModel.setLectureQuizStatus(quiz, status) },
            onDeleteQuiz = { quiz -> viewModel.deleteLectureQuiz(quiz) },
            onResetAttempt = { att -> viewModel.resetQuizAttempt(att) },
            onBack = { showLectureQuizzes = false }
        )
        return
    }

    if (showAtRisk) {
        AtRiskStudentsScreen(
            isMainAdmin = isMainAdmin,
            students = students,
            results = results,
            quizAttempts = quizAttempts,
            busy = busy || featuresBusy,
            onOpenStudent = { st ->
                if (isMainAdmin) {
                    selectedStudent = st
                    showAtRisk = false
                    activeTab = TeacherTab.FINANCE
                }
            },
            onSendFeeReminders = { list ->
                if (isMainAdmin && list.isNotEmpty()) {
                    viewModel.sendBulkFeeReminders(list, profile.displayName)
                }
            },
            onSurfaceToInbox = if (featuresViewModel != null) { list ->
                featuresViewModel.syncAtRiskToInbox(list)
            } else null,
            onBack = { showAtRisk = false }
        )
        return
    }

    if (showAdminInbox && featuresViewModel != null) {
        AdminInboxScreen(
            items = adminInbox,
            resolverName = profile.displayName,
            busy = featuresBusy,
            onToggleResolved = { itemId, resolved ->
                featuresViewModel.toggleInboxResolved(itemId, resolved, profile.displayName)
            },
            onPostNote = { title, msg, severity, studentName ->
                featuresViewModel.postInboxNote(title, msg, severity, studentName, profile.branchEnum.name)
            },
            onSyncAtRiskNow = {
                featuresViewModel.syncAtRiskToInbox(buildAtRiskAlerts())
            },
            onOpenAtRiskDashboard = {
                showAdminInbox = false
                showAtRisk = true
            },
            onBack = { showAdminInbox = false }
        )
        return
    }

    if (showCheckedPapers && featuresViewModel != null && practiceViewModel != null) {
        CheckedPapersScreen(
            papers = checkedPapers,
            deadlineRule = practiceRule,
            isTeacherView = true,
            isMainAdmin = isMainAdmin,
            adminName = profile.displayName,
            featureRepo = featuresViewModel.featureRepo,
            practiceVm = practiceViewModel,
            onSaveDeadlineRule = { mode, hours, fixedAt, note ->
                featuresViewModel.savePracticeDeadlineRule(mode, hours, fixedAt, note, profile.displayName)
            },
            onCheckOverdue = { list -> featuresViewModel.checkAndAlertOverduePractice(list) },
            onBack = { showCheckedPapers = false }
        )
        return
    }

    if (showOnlineTests && featuresViewModel != null) {
        OnlineTestsScreen(
            profile = profile,
            studentRecord = null,
            tests = onlineTests,
            submissions = onlineTestSubmissions,
            isTeacherView = true,
            busy = featuresBusy,
            onCreateTest = { title, subject, instructions, board, grade, stream, branch, durationMinutes, dueAt, questions, streamOverride, targetStreams ->
                featuresViewModel.createOnlineTest(
                    title, subject, instructions, board, grade, stream, branch,
                    durationMinutes, dueAt, questions, profile.displayName,
                    targetStreamOverride = streamOverride,
                    targetStreams = targetStreams
                )
            },
            onToggleTestStatus = { testId, active ->
                featuresViewModel.toggleOnlineTestStatus(testId, active)
            },
            onSubmitTest = { _, _, _ -> },
            onGradeSubmission = { submissionId, score, maxMarks, feedback ->
                featuresViewModel.gradeOnlineTestSubmission(submissionId, score, maxMarks, feedback)
            },
            onBack = { showOnlineTests = false }
        )
        return
    }

    if (showLeaveManagement && featuresViewModel != null) {
        LeaveManagementScreen(
            profile = profile,
            requests = leaveRequests,
            busy = featuresBusy,
            onSubmitOwnLeave = { category, startDate, endDate, reason ->
                featuresViewModel.submitLeaveRequest(profile, category, startDate, endDate, reason)
            },
            onReviewRequest = { requestId, status, note, category ->
                featuresViewModel.reviewLeaveRequest(requestId, status, note, profile.displayName, category)
            },
            onBack = { showLeaveManagement = false }
        )
        return
    }

    if (showClassTimetable && featuresViewModel != null) {
        ClassTimetableScreen(
            profile = profile,
            studentRecord = null,
            slots = timetableSlots,
            canEdit = isMainAdmin,
            onUpsertSlot = { slotId, day, startTime, endTime, subject, teacherName, room, board, grade, stream, branch, notes, streamOverride, targetStreams ->
                featuresViewModel.upsertTimetableSlot(
                    slotId, day, startTime, endTime, subject, teacherName, room, board, grade, stream, branch, notes,
                    targetStreamOverride = streamOverride,
                    targetStreams = targetStreams
                )
            },
            onDeleteSlot = { slotId -> featuresViewModel.deleteTimetableSlot(slotId) },
            onBack = { showClassTimetable = false }
        )
        return
    }

    if (isMainAdmin && showAdminPopups && featuresViewModel != null) {
        AdminPopupsScreen(
            popups = academyPopups,
            onSavePopup = { popupId, kind, title, msg, imageUrl, ctaLabel, ctaUrl, audience, frequency, active, expiresAt, targetGrade, targetStream, targetStreams ->
                featuresViewModel.savePopup(
                    popupId, kind, title, msg, imageUrl, ctaLabel, ctaUrl, audience, frequency, active, expiresAt, profile.displayName,
                    targetGrade = targetGrade,
                    targetStream = targetStream,
                    targetStreams = targetStreams
                )
            },
            onToggleActive = { popupId, active -> featuresViewModel.togglePopupActive(popupId, active) },
            onDeletePopup = { popupId -> featuresViewModel.deletePopup(popupId) },
            onBack = { showAdminPopups = false }
        )
        return
    }

    if (isMainAdmin && showUsageMonitoring) {
        UsageMonitoringScreen(
            logs = usageLogs,
            onBack = { showUsageMonitoring = false }
        )
        return
    }

    if (isMainAdmin && showTeamOffice) {
        TeamOfficeAttachmentsScreen(
            onBack = { showTeamOffice = false }
        )
        return
    }

    if (academyPopups.isNotEmpty()) {
        AcademyPopupHost(
            popups = academyPopups,
            role = UserRole.TEACHER,
            userUid = profile.uid
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp

        val pendingTeacherCount = remember(teacherRequests) {
            teacherRequests.count { it.roleStatusEnum == RoleStatus.PENDING }
        }
        val pendingTestRequestsCount = remember(testRequests) {
            testRequests.count { it.statusEnum == com.example.data.TestRequestStatus.PENDING }
        }
        val pendingOnlinePaymentCount = remember(onlinePaymentLogs) {
            onlinePaymentLogs.count { it.isPending }
        }

        val dockItems = remember(visibleTabs, isMainAdmin, pendingDoubtsCount, openInboxCount, pendingTeacherCount, pendingLeaveCount) {
            visibleTabs.map { tab ->
                val badge = when (tab) {
                    TeacherTab.INBOX -> openInboxCount
                    TeacherTab.TESTS_AI -> pendingDoubtsCount
                    TeacherTab.MORE -> if (isMainAdmin) pendingTeacherCount + pendingLeaveCount else pendingLeaveCount
                    else -> 0
                }
                FloatingDockItem(
                    id = tab.name,
                    label = tab.label,
                    icon = tab.icon,
                    badgeCount = badge,
                    testTag = tab.navTag
                )
            }
        }

        val onDockSelect: (String) -> Unit = { id ->
            val target = TeacherTab.valueOf(id)
            if (target == activeTab) {
                when (target) {
                    TeacherTab.ACADEMICS -> academicsSubView = null
                    TeacherTab.CLASSES -> classesSubView = null
                    TeacherTab.TESTS_AI -> testsAiSubView = null
                    TeacherTab.MORE -> moreSubView = null
                    else -> {}
                }
            } else {
                activeTab = target
            }
        }

        val isInHwTestsSubView = (isMainAdmin && activeTab == TeacherTab.ACADEMICS && academicsSubView == "HW_TESTS") ||
            (!isMainAdmin && activeTab == TeacherTab.CLASSES && classesSubView == "HW_TESTS")

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onBackground,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    AcademyFloatingDock(
                        items = dockItems,
                        selectedId = activeTab.name,
                        onSelect = onDockSelect
                    )
                }
            },
            floatingActionButton = {
                when {
                    activeTab == TeacherTab.FINANCE && isMainAdmin -> {
                        FloatingActionButton(
                            onClick = { showAddStudent = true },
                            shape = RoundedCornerShape(18.dp),
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag("fab_add_student")
                        ) { Icon(Icons.Rounded.Add, contentDescription = "Enroll student") }
                    }
                    isInHwTestsSubView -> {
                        FloatingActionButton(
                            onClick = {
                                when (hubSubTab) {
                                    0 -> showCreateHomework = true
                                    1 -> showPublishResults = true
                                    else -> if (isMainAdmin) showPostUpdate = true else showRequestTest = true
                                }
                            },
                            shape = RoundedCornerShape(18.dp),
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag("fab_teacher_hub")
                        ) {
                            Icon(
                                if (hubSubTab == 2 && !isMainAdmin) Icons.Rounded.ScheduleSend else Icons.Rounded.Add,
                                contentDescription = if (hubSubTab == 2 && !isMainAdmin) "Request test update" else "Create"
                            )
                        }
                    }
                    else -> {}
                }
            }
        ) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                if (useRail) {
                    AcademyModernRail(
                        items = dockItems,
                        selectedId = activeTab.name,
                        onSelect = onDockSelect
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val contentMod = Modifier.fillMaxSize().widthIn(max = 840.dp)

                    @Composable
                    fun EmbeddedAttendance(backLabel: String, onBackToHub: () -> Unit) {
                        BackHandler(onBack = onBackToHub)
                        Column(modifier = contentMod) {
                            HubSubScreenBackBar(
                                title = "Attendance",
                                parentLabel = backLabel,
                                onBack = onBackToHub
                            )
                            TeacherAttendanceSection(
                                batches = batches,
                                students = students,
                                attendance = attendance,
                                busy = busy,
                                onSave = { batchId, date, subject, marks ->
                                    viewModel.saveAttendance(batchId, date, subject, marks)
                                },
                                modifier = Modifier.weight(1f).fillMaxWidth()
                            )
                        }
                    }

                    @Composable
                    fun EmbeddedHwExams(backLabel: String, title: String, onBackToHub: () -> Unit) {
                        BackHandler(onBack = onBackToHub)
                        Column(modifier = contentMod) {
                            HubSubScreenBackBar(
                                title = title,
                                parentLabel = backLabel,
                                onBack = onBackToHub
                            )
                            TeacherHomeworkAndExamsTab(
                                isMainAdmin = isMainAdmin,
                                subTab = hubSubTab,
                                onSubTabChange = { hubSubTab = it },
                                homeworkList = homeworkList,
                                submissions = submissions,
                                results = results,
                                students = students,
                                updates = updates,
                                testRequests = testRequests,
                                busy = busy,
                                onCreateHomework = { showCreateHomework = true },
                                onReviewHomework = { reviewingHomework = it },
                                onEditHomework = { homeworkPendingEdit = it },
                                onDeleteHomework = { homeworkPendingDelete = it },
                                onOpenHomeworkAttachment = { hw ->
                                    scope.launch {
                                        Toast.makeText(context, "Opening ${hw.attachmentName}...", Toast.LENGTH_SHORT).show()
                                        viewModel.loadHomeworkChunks(hw.id)
                                            .onSuccess { chunks ->
                                                val bytes = MediaFileHelper.decodeChunksToBytes(chunks)
                                                MediaFileHelper.openBytesWithSystemViewer(context, bytes, hw.attachmentName, hw.attachmentMimeType)
                                                    .onFailure { Toast.makeText(context, "No viewer app found", Toast.LENGTH_SHORT).show() }
                                            }
                                            .onFailure { Toast.makeText(context, "Failed to download attachment", Toast.LENGTH_SHORT).show() }
                                    }
                                },
                                onPublishResults = { showPublishResults = true },
                                onEditResult = { resultPendingEdit = it },
                                onPostUpdate = { if (isMainAdmin) showPostUpdate = true },
                                onEditUpdate = { if (isMainAdmin) updatePendingEdit = it },
                                onDeleteUpdate = { if (isMainAdmin) updatePendingDelete = it },
                                onRequestTest = { showRequestTest = true },
                                onResolveTestRequest = { req, approve, note ->
                                    viewModel.resolveTestRequest(req, approve, note, profile.displayName)
                                },
                                onWithdrawTestRequest = { req -> viewModel.deleteTestRequest(req.id) },
                                modifier = Modifier.weight(1f).fillMaxWidth()
                            )
                        }
                    }

                    @Composable
                    fun EmbeddedDoubtsInbox(backLabel: String, onBackToHub: () -> Unit) {
                        BackHandler(onBack = onBackToHub)
                        Column(modifier = contentMod) {
                            HubSubScreenBackBar(
                                title = "Student Doubts Inbox",
                                parentLabel = backLabel,
                                onBack = onBackToHub
                            )
                            TeacherDoubtsInboxTab(
                                profile = profile,
                                doubts = teacherDoubts,
                                busy = busy,
                                onOpenQuestionAttachment = { doubt ->
                                    scope.launch {
                                        Toast.makeText(context, "Opening ${doubt.attachmentName}...", Toast.LENGTH_SHORT).show()
                                        viewModel.loadDoubtQuestionChunks(doubt.id)
                                            .onSuccess { chunks ->
                                                val bytes = MediaFileHelper.decodeChunksToBytes(chunks)
                                                MediaFileHelper.openBytesWithSystemViewer(
                                                    context,
                                                    bytes,
                                                    doubt.attachmentName,
                                                    doubt.attachmentMimeType
                                                ).onFailure {
                                                    Toast.makeText(context, "No viewer app found", Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                            .onFailure {
                                                Toast.makeText(context, "Failed to open attachment", Toast.LENGTH_SHORT).show()
                                            }
                                    }
                                },
                                onOpenSolutionPdf = { doubt ->
                                    scope.launch {
                                        Toast.makeText(context, "Opening ${doubt.solutionFileName}...", Toast.LENGTH_SHORT).show()
                                        viewModel.loadDoubtSolutionChunks(doubt.id)
                                            .onSuccess { chunks ->
                                                val bytes = MediaFileHelper.decodeChunksToBytes(chunks)
                                                MediaFileHelper.openBytesWithSystemViewer(
                                                    context,
                                                    bytes,
                                                    doubt.solutionFileName,
                                                    "application/pdf"
                                                ).onFailure {
                                                    Toast.makeText(context, "Install a PDF viewer app", Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                            .onFailure {
                                                Toast.makeText(context, "Failed to open solution PDF", Toast.LENGTH_SHORT).show()
                                            }
                                    }
                                },
                                onOpenSolutionVideo = { doubt -> playingVideoDoubt = doubt },
                                isMainAdmin = isMainAdmin,
                                driveBridgeConfig = driveBridgeConfig,
                                onOpenDriveSetup = { if (isMainAdmin) showDriveSetup = true },
                                onCleanupExpiredVideos = { cfg, list ->
                                    viewModel.deleteExpiredDoubtVideos(cfg, list, silent = false)
                                },
                                onSolveDoubt = { doubt, note, attachedPdf, solutionVideo, autoGen, onSuccess ->
                                    viewModel.solveTeacherDoubt(
                                        doubt = doubt,
                                        solutionNote = note,
                                        attachedPdf = attachedPdf,
                                        solutionVideo = solutionVideo,
                                        autoGeneratePdf = autoGen,
                                        solverName = profile.displayName,
                                        onSuccess = onSuccess
                                    )
                                },
                                modifier = Modifier.weight(1f).fillMaxWidth()
                            )
                        }
                    }

                    when (activeTab) {
                        TeacherTab.HOME -> if (isMainAdmin) {
                            AdminHomeDashboard(
                                profile = profile,
                                isPrimaryAdmin = isPrimaryAdmin,
                                students = students,
                                batchesCount = batches.size,
                                atRiskCount = atRiskCount,
                                openInboxCount = openInboxCount,
                                recentInbox = adminInbox,
                                pendingTeacherRequests = pendingTeacherCount,
                                pendingOnlinePayments = pendingOnlinePaymentCount,
                                pendingTestRequests = pendingTestRequestsCount,
                                pendingDoubtsCount = pendingDoubtsCount,
                                onMarkAttendance = {
                                    activeTab = TeacherTab.ACADEMICS
                                    academicsSubView = "ATTENDANCE"
                                },
                                onPostUpdate = { showPostUpdate = true },
                                onCollectFee = { activeTab = TeacherTab.FINANCE },
                                onOpenInbox = {
                                    featuresViewModel?.track(profile, "ADMIN_INBOX", "Opened admin inbox")
                                    activeTab = TeacherTab.INBOX
                                },
                                onOpenAtRisk = {
                                    featuresViewModel?.track(profile, "AT_RISK", "Opened at-risk dashboard")
                                    showAtRisk = true
                                },
                                onOpenTeacherApprovals = {
                                    activeTab = TeacherTab.MORE
                                    moreSubView = "TEACHER_APPROVALS"
                                },
                                onOpenTestRequests = {
                                    activeTab = TeacherTab.ACADEMICS
                                    academicsSubView = "HW_TESTS"
                                    hubSubTab = 2
                                },
                                onOpenDoubts = {
                                    activeTab = TeacherTab.ACADEMICS
                                    academicsSubView = "DOUBTS"
                                },
                                onOpenNotifSettings = { showNotificationSettings = true },
                                onOpenAbout = { showAbout = true },
                                modifier = contentMod
                            )
                        } else {
                            TeacherHomeDashboard(
                                profile = profile,
                                studentsCount = students.size,
                                pendingDoubtsCount = pendingDoubtsCount,
                                pendingSubmissionsCount = submissions.count { it.statusEnum == SubmissionStatus.SUBMITTED },
                                pendingTestRequestsCount = pendingTestRequestsCount,
                                timetableSlots = timetableSlots,
                                onMarkAttendance = {
                                    activeTab = TeacherTab.CLASSES
                                    classesSubView = "ATTENDANCE"
                                },
                                onCreateHomework = { showCreateHomework = true },
                                onStartLectureQuiz = {
                                    featuresViewModel?.track(profile, "LECTURE_QUIZ", "Opened teacher lecture quizzes")
                                    showLectureQuizzes = true
                                },
                                onOpenTimetable = {
                                    featuresViewModel?.track(profile, "TIMETABLE", "Opened class timetable")
                                    showClassTimetable = true
                                },
                                onOpenDoubts = {
                                    activeTab = TeacherTab.TESTS_AI
                                    testsAiSubView = "DOUBTS"
                                },
                                onOpenSubmissions = {
                                    activeTab = TeacherTab.CLASSES
                                    classesSubView = "HW_TESTS"
                                    hubSubTab = 0
                                },
                                onOpenTestRequests = {
                                    activeTab = TeacherTab.CLASSES
                                    classesSubView = "HW_TESTS"
                                    hubSubTab = 2
                                },
                                modifier = contentMod
                            )
                        }

                        TeacherTab.ACADEMICS -> when (academicsSubView) {
                            "ATTENDANCE" -> EmbeddedAttendance("Back to Academics") { academicsSubView = null }
                            "HW_TESTS" -> EmbeddedHwExams("Back to Academics", "HW, Tests & Updates") { academicsSubView = null }
                            "DOUBTS" -> EmbeddedDoubtsInbox("Back to Academics") { academicsSubView = null }
                            else -> AdminAcademicsHub(
                                openQuizCount = openQuizCount,
                                openOnlineTestCount = onlineTests.count { it.active },
                                checkedPapersCount = checkedPapers.size,
                                pendingTestRequests = pendingTestRequestsCount,
                                pendingDoubtsCount = pendingDoubtsCount,
                                onOpenAttendance = { academicsSubView = "ATTENDANCE" },
                                onOpenClassTimetable = {
                                    featuresViewModel?.track(profile, "TIMETABLE", "Opened class timetable")
                                    showClassTimetable = true
                                },
                                onOpenDirectoryBatches = { activeTab = TeacherTab.FINANCE },
                                onOpenHomework = {
                                    hubSubTab = 0
                                    academicsSubView = "HW_TESTS"
                                },
                                onOpenTestRequests = {
                                    hubSubTab = 2
                                    academicsSubView = "HW_TESTS"
                                },
                                onOpenExamUpdates = {
                                    hubSubTab = 2
                                    academicsSubView = "HW_TESTS"
                                },
                                onOpenPaperStudio = { showPaperStudio = true },
                                onOpenLectureQuizzes = {
                                    featuresViewModel?.track(profile, "LECTURE_QUIZ", "Opened teacher lecture quizzes")
                                    showLectureQuizzes = true
                                },
                                onOpenOnlineTests = {
                                    featuresViewModel?.track(profile, "ONLINE_TESTS", "Opened online tests")
                                    showOnlineTests = true
                                },
                                onOpenCheckedPapers = {
                                    featuresViewModel?.track(profile, "CHECKED_PAPERS", "Opened checked papers")
                                    showCheckedPapers = true
                                },
                                onOpenDoubts = { academicsSubView = "DOUBTS" },
                                modifier = contentMod
                            )
                        }

                        TeacherTab.FINANCE -> if (isMainAdmin) {
                            val dueInsts = feeInstallments.filter { it.isOverdueNow || it.isDueSoon }
                            Column(modifier = contentMod) {
                                if (dueInsts.isNotEmpty() && featuresViewModel != null) {
                                    AcademyCard(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    "${dueInsts.size} Scheduled Installment Alert${if (dueInsts.size == 1) "" else "s"}",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    "${dueInsts.count { it.isOverdueNow }} overdue • ${dueInsts.count { it.isDueSoon }} due soon",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Button(
                                                onClick = {
                                                    featuresViewModel.sendBulkDueReminders(feeInstallments, students, profile.displayName)
                                                },
                                                enabled = !featuresBusy,
                                                modifier = Modifier.heightIn(min = 48.dp).testTag("send_scheduled_fee_reminders_btn")
                                            ) {
                                                Text("Send All")
                                            }
                                        }
                                    }
                                }
                                AdminStudentDirectoryTab(
                                    students = students,
                                    busy = busy,
                                    onSelectStudent = { selectedStudent = it },
                                    onAddStudent = { showAddStudent = true },
                                    onRemindPendingFees = { pendingList ->
                                        viewModel.sendBulkFeeReminders(pendingList, profile.displayName)
                                    },
                                    razorpayConfigured = razorpayAdminConfig.isConfigured,
                                    razorpayMode = razorpayPublicConfig.mode,
                                    pendingOnlinePayments = onlinePaymentLogs.filter { it.isPending },
                                    onOpenRazorpaySetup = { showRazorpaySetup = true },
                                    onVerifyOnlinePayment = { log, st ->
                                        viewModel.verifyAndConfirmOnlinePayment(log, st, razorpayAdminConfig)
                                    },
                                    onDeclineOnlinePayment = { log ->
                                        viewModel.declineOnlinePayment(log)
                                    },
                                    modifier = Modifier.weight(1f).fillMaxWidth()
                                )
                            }
                        }

                        TeacherTab.INBOX -> if (featuresViewModel != null) {
                            AdminInboxScreen(
                                items = adminInbox,
                                resolverName = profile.displayName,
                                busy = featuresBusy,
                                onToggleResolved = { itemId, resolved ->
                                    featuresViewModel.toggleInboxResolved(itemId, resolved, profile.displayName)
                                },
                                onPostNote = { title, msg, severity, studentName ->
                                    featuresViewModel.postInboxNote(title, msg, severity, studentName, profile.branchEnum.name)
                                },
                                onSyncAtRiskNow = {
                                    featuresViewModel.syncAtRiskToInbox(buildAtRiskAlerts())
                                },
                                onOpenAtRiskDashboard = {
                                    featuresViewModel.track(profile, "AT_RISK", "Opened at-risk dashboard")
                                    showAtRisk = true
                                },
                                onBack = { activeTab = TeacherTab.HOME }
                            )
                        } else {
                            Box(modifier = contentMod, contentAlignment = Alignment.Center) {
                                Text("Admin Inbox is unavailable right now.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }

                        TeacherTab.CLASSES -> when (classesSubView) {
                            "ATTENDANCE" -> EmbeddedAttendance("Back to Classes") { classesSubView = null }
                            "HW_TESTS" -> EmbeddedHwExams("Back to Classes", "HW, Results & Requests") { classesSubView = null }
                            else -> TeacherClassesHub(
                                atRiskCount = atRiskCount,
                                pendingSubmissionsCount = submissions.count { it.statusEnum == SubmissionStatus.SUBMITTED },
                                pendingTestRequestsCount = pendingTestRequestsCount,
                                onOpenAttendance = { classesSubView = "ATTENDANCE" },
                                onOpenTimetable = {
                                    featuresViewModel?.track(profile, "TIMETABLE", "Opened class timetable")
                                    showClassTimetable = true
                                },
                                onOpenHomework = {
                                    hubSubTab = 0
                                    classesSubView = "HW_TESTS"
                                },
                                onOpenAtRisk = {
                                    featuresViewModel?.track(profile, "AT_RISK", "Opened at-risk dashboard")
                                    showAtRisk = true
                                },
                                onOpenResultsAndRequests = {
                                    hubSubTab = 1
                                    classesSubView = "HW_TESTS"
                                },
                                modifier = contentMod
                            )
                        }

                        TeacherTab.TESTS_AI -> when (testsAiSubView) {
                            "DOUBTS" -> EmbeddedDoubtsInbox("Back to Tests & AI") { testsAiSubView = null }
                            else -> TeacherTestsAiHub(
                                openQuizCount = openQuizCount,
                                openOnlineTestCount = onlineTests.count { it.active },
                                checkedPapersCount = checkedPapers.size,
                                pendingDoubtsCount = pendingDoubtsCount,
                                onOpenAiTestChecker = { showAiTestChecker = true },
                                onOpenPaperStudio = { showPaperStudio = true },
                                onOpenLectureQuizzes = {
                                    featuresViewModel?.track(profile, "LECTURE_QUIZ", "Opened teacher lecture quizzes")
                                    showLectureQuizzes = true
                                },
                                onOpenOnlineTests = {
                                    featuresViewModel?.track(profile, "ONLINE_TESTS", "Opened online tests")
                                    showOnlineTests = true
                                },
                                onOpenCheckedPapers = {
                                    featuresViewModel?.track(profile, "CHECKED_PAPERS", "Opened checked papers")
                                    showCheckedPapers = true
                                },
                                onOpenDoubtsInbox = { testsAiSubView = "DOUBTS" },
                                modifier = contentMod
                            )
                        }

                        TeacherTab.MORE -> if (isMainAdmin) {
                            val otherTeachers = remember(teacherRequests, profile.uid) {
                                teacherRequests.filter {
                                    it.uid != profile.uid && !AcademyFormat.isHiddenDevAdminEmail(it.email)
                                }
                            }
                            val pendingTeachers = remember(otherTeachers) {
                                otherTeachers.filter { it.roleStatusEnum == RoleStatus.PENDING }
                            }
                            val approvedTeachers = remember(otherTeachers) {
                                otherTeachers.filter { it.roleStatusEnum == RoleStatus.APPROVED }
                            }
                            val activeAdminEmails = remember(adminAccounts) {
                                adminAccounts.filter { it.active }.map { AcademyFormat.normalizeEmail(it.email) }.toSet()
                            }
                            when (moreSubView) {
                                "TEACHER_APPROVALS" -> {
                                    BackHandler { moreSubView = null }
                                    Column(modifier = contentMod) {
                                        HubSubScreenBackBar(
                                            title = "Approvals & Accounts",
                                            parentLabel = "Back to More",
                                            onBack = { moreSubView = null }
                                        )
                                        LazyColumn(
                                            modifier = Modifier.weight(1f).fillMaxWidth(),
                                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
                                            verticalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            item {
                                                MainAdminApprovalCard(
                                                    pendingTeachers = pendingTeachers,
                                                    approvedTeachers = approvedTeachers,
                                                    isPrimaryAdmin = isPrimaryAdmin,
                                                    activeAdminEmails = activeAdminEmails,
                                                    busy = busy,
                                                    onApprove = { t -> viewModel.updateTeacherStatus(t.uid, t.displayName.ifBlank { "Teacher" }, RoleStatus.APPROVED) },
                                                    onReject = { t -> viewModel.updateTeacherStatus(t.uid, t.displayName.ifBlank { "Teacher" }, RoleStatus.REJECTED) },
                                                    onPromoteToAdmin = { teacher ->
                                                        createAdminPrefill = Triple(
                                                            teacher.displayName.ifBlank { "" },
                                                            teacher.email,
                                                            teacher.branchEnum.name
                                                        )
                                                    }
                                                )
                                            }
                                            item {
                                                AdminTestRequestsCard(
                                                    requests = testRequests,
                                                    busy = busy,
                                                    onApprove = { req, note -> viewModel.resolveTestRequest(req, true, note, profile.displayName) },
                                                    onDecline = { req, note -> viewModel.resolveTestRequest(req, false, note, profile.displayName) }
                                                )
                                            }
                                            item {
                                                MainAdminStudentAccountsCard(
                                                    students = students,
                                                    busy = busy,
                                                    onDeleteStudent = { studentPendingDelete = it }
                                                )
                                            }
                                        }
                                    }
                                }
                                "CO_ADMINS" -> {
                                    BackHandler { moreSubView = null }
                                    Column(modifier = contentMod) {
                                        HubSubScreenBackBar(
                                            title = "Co-Admin Management",
                                            parentLabel = "Back to More",
                                            onBack = { moreSubView = null }
                                        )
                                        LazyColumn(
                                            modifier = Modifier.weight(1f).fillMaxWidth(),
                                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
                                            verticalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            item {
                                                if (isPrimaryAdmin) {
                                                    AdminAccountsCard(
                                                        adminAccounts = adminAccounts,
                                                        busy = busy,
                                                        onCreateAdmin = { createAdminPrefill = Triple("", "", "ALL") },
                                                        onToggleActive = { acc, active -> viewModel.setAdminAccountActive(acc, active) },
                                                        onDeleteAdmin = { acc -> viewModel.deleteAdminAccount(acc) }
                                                    )
                                                } else {
                                                    AcademyCard(modifier = Modifier.fillMaxWidth()) {
                                                        Text(
                                                            text = "Only the primary owner admin can add, deactivate, or remove co-admin accounts.",
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            modifier = Modifier.padding(16.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                else -> AdminMoreHub(
                                    profile = profile,
                                    isPrimaryAdmin = isPrimaryAdmin,
                                    pendingTeacherRequests = pendingTeacherCount,
                                    coAdminCount = adminAccounts.count { it.active },
                                    pendingLeaveCount = pendingLeaveCount,
                                    atRiskCount = atRiskCount,
                                    activePopupsCount = academyPopups.count { it.active },
                                    onOpenTeacherApprovals = { moreSubView = "TEACHER_APPROVALS" },
                                    onOpenCoAdmins = { moreSubView = "CO_ADMINS" },
                                    onOpenLeaveManagement = {
                                        featuresViewModel?.track(profile, "LEAVE_MGMT", "Opened leave management")
                                        showLeaveManagement = true
                                    },
                                    onOpenAtRisk = {
                                        featuresViewModel?.track(profile, "AT_RISK", "Opened at-risk dashboard")
                                        showAtRisk = true
                                    },
                                    onOpenPopups = {
                                        featuresViewModel?.track(profile, "POPUPS", "Opened popups manager")
                                        showAdminPopups = true
                                    },
                                    onOpenUsageMonitoring = {
                                        featuresViewModel?.track(profile, "USAGE_MONITOR", "Opened usage monitor")
                                        showUsageMonitoring = true
                                    },
                                    onOpenDoubtsPrivacy = {
                                        activeTab = TeacherTab.ACADEMICS
                                        academicsSubView = "DOUBTS"
                                    },
                                    onOpenTeamOffice = {
                                        featuresViewModel?.track(profile, "TEAM_OFFICE", "Opened Team Office API")
                                        showTeamOffice = true
                                    },
                                    onOpenDriveBridge = { showDriveSetup = true },
                                    onOpenRazorpaySettings = { showRazorpaySetup = true },
                                    onOpenMessagingGateway = { showMessagingGateway = true },
                                    onOpenNotificationSettings = { showNotificationSettings = true },
                                    onOpenExportReports = { showExportReports = true },
                                    onOpenEditProfile = { showEditProfile = true },
                                    onOpenAbout = { showAbout = true },
                                    onSignOut = onSignOut,
                                    modifier = contentMod
                                )
                            }
                        } else {
                            TeacherMoreHub(
                                profile = profile,
                                pendingLeaveCount = pendingLeaveCount,
                                openInboxCount = openInboxCount,
                                onOpenLeaveManagement = {
                                    featuresViewModel?.track(profile, "LEAVE_MGMT", "Opened leave management")
                                    showLeaveManagement = true
                                },
                                onOpenAdminInbox = {
                                    featuresViewModel?.track(profile, "ADMIN_INBOX", "Opened admin inbox")
                                    showAdminInbox = true
                                },
                                onOpenAnnouncements = {
                                    activeTab = TeacherTab.CLASSES
                                    classesSubView = "HW_TESTS"
                                    hubSubTab = 2
                                },
                                onOpenEditProfile = { showEditProfile = true },
                                onOpenNotificationSettings = { showNotificationSettings = true },
                                onOpenAbout = { showAbout = true },
                                onSignOut = onSignOut,
                                modifier = contentMod
                            )
                        }
                    }
                }
            }
        }
    }

    playingVideoDoubt?.let { vDoubt ->
        DoubtVideoPlayerDialog(
            doubt = vDoubt,
            onDismiss = { playingVideoDoubt = null }
        )
    }

    if (isMainAdmin && showDriveSetup) {
        DriveBridgeSettingsDialog(
            initial = driveBridgeConfig,
            onDismiss = { showDriveSetup = false },
            onSave = { cfg ->
                viewModel.saveDriveBridgeConfig(cfg) { showDriveSetup = false }
            }
        )
    }

    if (isMainAdmin && showRazorpaySetup) {
        RazorpaySettingsDialog(
            initial = razorpayAdminConfig,
            onDismiss = { showRazorpaySetup = false },
            onSave = { cfg ->
                viewModel.saveRazorpayConfig(cfg) { showRazorpaySetup = false }
            }
        )
    }

    if (isMainAdmin && showMessagingGateway) {
        com.example.ui.components.MessagingGatewaySettingsDialog(
            onDismiss = { showMessagingGateway = false }
        )
    }

    if (lastAbsentAlerts.isNotEmpty()) {
        com.example.ui.components.AbsentAlertsSummaryDialog(
            alerts = lastAbsentAlerts,
            onDismiss = { viewModel.clearLastAbsentAlerts() }
        )
    }

    if (isMainAdmin && showAddStudent) {
        AddStudentDialog(
            batches = batches,
            busy = busy,
            onDismiss = { showAddStudent = false },
            onSave = { name, roll, b, g, st, br, bId, sPhone, pName, pPhone, addr, fee ->
                viewModel.addStudent(name, roll, b, g, st, br, bId, sPhone, pName, pPhone, addr, fee) {
                    showAddStudent = false
                }
            }
        )
    }

    if (isMainAdmin && liveSelectedStudent != null) {
        StudentDetailAndFeeDialog(
            student = liveSelectedStudent,
            payments = payments.filter { it.studentId == liveSelectedStudent.id },
            busy = busy,
            onDismiss = { selectedStudent = null },
            onUpdateAnnualFee = { fee -> viewModel.updateAnnualFee(liveSelectedStudent.id, fee) },
            onSendFeeReminder = { viewModel.sendFeeReminder(liveSelectedStudent, profile.displayName) },
            onEditDetails = { studentPendingEdit = liveSelectedStudent },
            onShareReportCard = {
                scope.launch {
                    val studentResults = results.filter { it.studentId == liveSelectedStudent.id }
                    PdfReportHelper.shareReportCardPdf(
                        context = context,
                        studentName = liveSelectedStudent.fullName,
                        student = liveSelectedStudent,
                        results = studentResults
                    ).onFailure {
                        Toast.makeText(context, "Could not generate report card PDF", Toast.LENGTH_SHORT).show()
                    }
                }
            },
            onDeleteStudent = {
                viewModel.deleteStudent(liveSelectedStudent) { selectedStudent = null }
            },
            onRecordPayment = { amt, mode, label, notes ->
                viewModel.recordPayment(liveSelectedStudent, amt, mode, label, notes) { }
            },
            installments = feeInstallments.filter { it.studentId == liveSelectedStudent.id },
            activeInviteCode = parentInviteCodes.firstOrNull {
                it.studentId == liveSelectedStudent.id && !it.used && !it.isExpired
            },
            onGenerateParentCode = featuresViewModel?.let { fvm ->
                { fvm.generateParentInviteCode(liveSelectedStudent) }
            },
            onCreateInstallmentPlan = featuresViewModel?.let { fvm ->
                { count, firstDue, interval, remindDays ->
                    fvm.createInstallmentPlan(liveSelectedStudent, count, firstDue, interval, remindDays)
                }
            },
            onMarkInstallmentPaid = featuresViewModel?.let { fvm ->
                { inst -> fvm.markInstallmentPaid(inst) }
            },
            onSendInstallmentReminder = featuresViewModel?.let { fvm ->
                { inst -> fvm.sendInstallmentReminder(inst, profile.displayName, liveSelectedStudent.parentOwnerUid) }
            },
            onDeleteInstallment = featuresViewModel?.let { fvm ->
                { id -> fvm.deleteFeeInstallment(id) }
            }
        )
    }

    if (showCreateHomework) {
        CreateHomeworkDialog(
            batches = batches,
            busy = busy,
            onDismiss = { showCreateHomework = false },
            onPost = { title, instr, subj, bId, b, g, st, due, type, file, link, streamOverride, targetStreams ->
                viewModel.createHomework(
                    title, instr, subj, bId, b, g, st, due, type, file, link, profile.displayName,
                    targetStreamOverride = streamOverride,
                    targetStreams = targetStreams
                ) { showCreateHomework = false }
            }
        )
    }

    if (reviewingHomework != null) {
        val hw = reviewingHomework!!
        ReviewSubmissionsDialog(
            homework = hw,
            submissions = submissions.filter { it.homeworkId == hw.id },
            busy = busy,
            onDismiss = { reviewingHomework = null },
            onOpenPdf = { sub ->
                scope.launch {
                    Toast.makeText(context, "Downloading ${sub.fileName}...", Toast.LENGTH_SHORT).show()
                    viewModel.loadSubmissionChunks(sub.id, sub.studentOwnerUid)
                        .onSuccess { chunks ->
                            val bytes = MediaFileHelper.decodeChunksToBytes(chunks)
                            MediaFileHelper.openBytesWithSystemViewer(context, bytes, sub.fileName, sub.mimeType)
                                .onFailure { Toast.makeText(context, "Install a PDF viewer to open", Toast.LENGTH_SHORT).show() }
                        }
                        .onFailure { Toast.makeText(context, "Failed to download PDF", Toast.LENGTH_SHORT).show() }
                }
            },
            onReview = { subId, status, fb -> viewModel.reviewSubmission(subId, status, fb) }
        )
    }

    if (showPublishResults) {
        PublishTestResultsDialog(
            students = students,
            batches = batches,
            busy = busy,
            onDismiss = { showPublishResults = false },
            onPublish = { title, subj, bId, b, g, st, max, date, entries ->
                viewModel.publishResults(title, subj, bId, b, g, st, max, date, entries, profile.displayName) {
                    showPublishResults = false
                }
            }
        )
    }

    if (isMainAdmin && showPostUpdate) {
        PostExamUpdateDialog(
            busy = busy,
            onDismiss = { showPostUpdate = false },
            onPost = { title, msg, cat, board, grade, stream, date, imp, targetStreams ->
                viewModel.postUpdate(
                    title, msg, cat, board, grade, stream, "", date, profile.displayName, imp,
                    targetStreams = targetStreams
                ) {
                    showPostUpdate = false
                }
            }
        )
    }

    if (showRequestTest) {
        RequestTestUpdateDialog(
            defaultBranch = profile.branchEnum,
            busy = busy,
            onDismiss = { showRequestTest = false },
            onSubmit = { testTitle, subject, proposedDate, board, grade, stream, branch, msg ->
                viewModel.submitTestRequest(
                    requesterName = profile.displayName.ifBlank { "Faculty" },
                    testTitle = testTitle,
                    subject = subject,
                    proposedDate = proposedDate,
                    board = board,
                    grade = grade,
                    stream = stream,
                    branch = branch,
                    message = msg
                ) { showRequestTest = false }
            }
        )
    }

    if (showAbout) {
        AboutAcademyDialog(onDismiss = { showAbout = false })
    }

    if (showEditProfile) {
        EditTeacherProfileDialog(
            profile = profile,
            busy = busy,
            onDismiss = { showEditProfile = false },
            onSave = { name, phone, subjects, branches ->
                viewModel.updateOwnTeacherProfile(name, phone, subjects, branches) {
                    showEditProfile = false
                }
            }
        )
    }

    if (showEditTimetables) {
        BatchTimetableEditorDialog(
            batches = batches,
            defaultBranch = profile.branchEnum,
            busy = busy,
            onDismiss = { showEditTimetables = false },
            onSaveBatch = { id, name, board, grade, stream, branch, schedule, subjects, onDone ->
                viewModel.updateBatch(id, name, board, grade, stream, branch, schedule, subjects, onDone)
            }
        )
    }

    if (showExportReports) {
        ExportReportsDialog(
            isMainAdmin = isMainAdmin,
            defaultBranch = profile.branchEnum,
            students = students,
            onDismiss = { showExportReports = false }
        )
    }

    if (showNotificationSettings) {
        NotificationSettingsDialog(
            profile = profile,
            isTeacher = true,
            hasPermission = hasNotifPermission,
            onDismiss = { showNotificationSettings = false },
            onRequestPermission = requestNotifPermission,
            onToggleAlerts = { enabled ->
                if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPermission) {
                    requestNotifPermission()
                } else {
                    onToggleAlerts(enabled)
                }
            }
        )
    }

    if (isMainAdmin && studentPendingDelete != null) {
        val target = studentPendingDelete!!
        AlertDialog(
            onDismissRequest = { studentPendingDelete = null },
            title = { Text("Delete Student Account?") },
            text = {
                Text(
                    "Remove ${target.fullName} (${AcademyFormat.batchDisplayLabel(target.boardEnum, target.gradeInt, target.streamEnum, target.branchEnum)}) from the academy roster and profile list? This cannot be undone."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteStudent(target) {
                            if (selectedStudent?.id == target.id) selectedStudent = null
                        }
                        studentPendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AcademyTheme.semantic.danger),
                    modifier = Modifier.testTag("confirm_admin_delete_student_btn")
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { studentPendingDelete = null }) { Text("Cancel") }
            }
        )
    }

    if (homeworkPendingDelete != null) {
        val target = homeworkPendingDelete!!
        AlertDialog(
            onDismissRequest = { homeworkPendingDelete = null },
            title = { Text("Delete Homework?") },
            text = {
                Text("Delete \"${target.title}\" and any attached files? Students will no longer see it.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteHomework(target)
                        homeworkPendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AcademyTheme.semantic.danger),
                    modifier = Modifier.testTag("confirm_delete_homework_btn")
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { homeworkPendingDelete = null }) { Text("Cancel") }
            }
        )
    }

    if (isMainAdmin && updatePendingDelete != null) {
        val target = updatePendingDelete!!
        AlertDialog(
            onDismissRequest = { updatePendingDelete = null },
            title = { Text("Delete Update?") },
            text = {
                Text("Delete announcement \"${target.title}\"? Students will no longer see it in their Updates tab.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteExamUpdate(target)
                        updatePendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AcademyTheme.semantic.danger),
                    modifier = Modifier.testTag("confirm_delete_update_btn")
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { updatePendingDelete = null }) { Text("Cancel") }
            }
        )
    }

    if (isMainAdmin && studentPendingEdit != null) {
        val target = studentPendingEdit!!
        EditStudentDetailsDialog(
            student = target,
            batches = batches,
            busy = busy,
            onDismiss = { studentPendingEdit = null },
            onSave = { name, roll, b, g, st, br, bId, sPhone, pName, pPhone, addr ->
                viewModel.updateStudentDetails(
                    studentId = target.id,
                    fullName = name,
                    rollNumber = roll,
                    board = b,
                    grade = g,
                    stream = st,
                    branch = br,
                    batchId = bId,
                    studentPhone = sPhone,
                    parentName = pName,
                    parentPhone = pPhone,
                    address = addr
                ) { studentPendingEdit = null }
            },
            onLinkParent = { parentEmailOrUid ->
                viewModel.linkParentToStudent(target, parentEmailOrUid) {
                    studentPendingEdit = null
                }
            },
            onUnlinkParent = {
                viewModel.unlinkParentFromStudent(target) {
                    studentPendingEdit = null
                }
            }
        )
    }

    if (homeworkPendingEdit != null) {
        val target = homeworkPendingEdit!!
        EditHomeworkDialog(
            homework = target,
            busy = busy,
            onDismiss = { homeworkPendingEdit = null },
            onSave = { title, instr, subj, bId, b, g, st, due, type, link ->
                viewModel.updateHomework(
                    homeworkId = target.id,
                    title = title,
                    instructions = instr,
                    subject = subj,
                    batchId = bId,
                    board = b,
                    grade = g,
                    stream = st,
                    dueDate = due,
                    submissionType = type,
                    externalLinkUrl = link
                ) { homeworkPendingEdit = null }
            }
        )
    }

    if (isMainAdmin && updatePendingEdit != null) {
        val target = updatePendingEdit!!
        EditExamUpdateDialog(
            update = target,
            busy = busy,
            onDismiss = { updatePendingEdit = null },
            onSave = { title, msg, cat, board, grade, stream, bId, examDate, imp ->
                viewModel.updateExamUpdate(
                    updateId = target.id,
                    title = title,
                    message = msg,
                    category = cat,
                    targetBoard = board,
                    targetGrade = grade,
                    targetStream = stream,
                    batchId = bId,
                    examDate = examDate,
                    important = imp
                ) { updatePendingEdit = null }
            }
        )
    }

    if (resultPendingEdit != null) {
        val target = resultPendingEdit!!
        EditTestResultDialog(
            result = target,
            busy = busy,
            onDismiss = { resultPendingEdit = null },
            onSave = { testTitle, subj, marks, maxMarks, examDate, remarks ->
                viewModel.updateTestResult(
                    resultId = target.id,
                    testTitle = testTitle,
                    subject = subj,
                    marksObtained = marks,
                    maxMarks = maxMarks,
                    examDate = examDate,
                    remarks = remarks
                ) { resultPendingEdit = null }
            }
        )
    }
    if (isPrimaryAdmin && createAdminPrefill != null) {
        val (prefillName, prefillEmail, prefillBranch) = createAdminPrefill!!
        CreateAdminAccountDialog(
            prefillName = prefillName,
            prefillEmail = prefillEmail,
            prefillBranch = prefillBranch,
            busy = busy,
            onDismiss = { createAdminPrefill = null },
            onSubmit = { email, name, branchScope, note ->
                viewModel.createAdminAccount(
                    email = email,
                    displayName = name,
                    branchScope = branchScope,
                    note = note,
                    addedByName = profile.displayName.ifBlank { "Owner Admin" }
                ) { createAdminPrefill = null }
            }
        )
    }
}

@Composable
private fun TeacherAnalyticsTab(
    profile: UserProfile,
    isMainAdmin: Boolean,
    isPrimaryAdmin: Boolean,
    adminAccounts: List<AdminAccount>,
    teacherRequests: List<UserProfile>,
    testRequests: List<TestRequest>,
    batches: List<AcademyBatch>,
    students: List<StudentRecord>,
    results: List<TestResult>,
    submissions: List<HomeworkSubmission>,
    pendingDoubtsCount: Int,
    busy: Boolean,
    errorMessage: String?,
    loading: Boolean,
    onSeedBatches: () -> Unit,
    onEnrollStudent: () -> Unit,
    onSendHomeworkPdf: () -> Unit,
    onRequestTest: () -> Unit,
    onOpenDoubts: () -> Unit,
    onResolveTestRequest: (request: TestRequest, approve: Boolean, adminNote: String) -> Unit,
    onWithdrawTestRequest: (TestRequest) -> Unit,
    onCreateAdmin: () -> Unit,
    onPromoteTeacherToAdmin: (UserProfile) -> Unit,
    onToggleAdminActive: (AdminAccount, Boolean) -> Unit,
    onDeleteAdmin: (AdminAccount) -> Unit,
    onOpenStudent: (StudentRecord) -> Unit,
    onUpdateTeacherStatus: (uid: String, name: String, status: RoleStatus) -> Unit,
    onDeleteStudentAccount: (StudentRecord) -> Unit,
    onOpenAbout: () -> Unit,
    onOpenNotifications: () -> Unit,
    showNotificationBanner: Boolean,
    onRequestNotifPermission: () -> Unit,
    onOpenNotifSettings: () -> Unit,
    onEditProfile: () -> Unit,
    onEditTimetables: () -> Unit,
    onExportReports: () -> Unit,
    onOpenPaperStudio: () -> Unit,
    onOpenAiTestChecker: () -> Unit,
    openQuizCount: Int,
    onOpenLectureQuizzes: () -> Unit,
    atRiskCount: Int,
    onOpenAtRisk: () -> Unit,
    openInboxCount: Int = 0,
    pendingPracticeCount: Int = 0,
    pendingLeaveCount: Int = 0,
    onOpenAdminInbox: () -> Unit = {},
    onOpenCheckedPapers: () -> Unit = {},
    onOpenOnlineTests: () -> Unit = {},
    onOpenLeaveManagement: () -> Unit = {},
    onOpenClassTimetable: () -> Unit = {},
    onOpenPopups: () -> Unit = {},
    onOpenUsageMonitor: () -> Unit = {},
    onOpenTeamOffice: () -> Unit = {},
    onOpenHomework: () -> Unit,
    onOpenRequests: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    var branchFilter by remember { mutableStateOf<AcademyBranch?>(null) }
    var boardFilter by remember { mutableStateOf<AcademicBoard?>(null) }
    var gradeFilter by remember { mutableStateOf<Int?>(null) }
    var showFilters by remember { mutableStateOf(false) }

    val otherTeachers = remember(teacherRequests, profile.uid) {
        teacherRequests.filter {
            it.uid != profile.uid && !AcademyFormat.isHiddenDevAdminEmail(it.email)
        }
    }
    val pendingTeachers = remember(otherTeachers) {
        otherTeachers.filter { it.roleStatusEnum == RoleStatus.PENDING }
    }
    val approvedTeachers = remember(otherTeachers) {
        otherTeachers.filter { it.roleStatusEnum == RoleStatus.APPROVED }
    }
    val pendingTestReqCount = remember(testRequests) {
        testRequests.count { it.status == "PENDING" }
    }
    val totalPendingApprovals = pendingTeachers.size + pendingTestReqCount
    var showManagement by remember(totalPendingApprovals) {
        mutableStateOf(totalPendingApprovals > 0)
    }

    val branchStudents = remember(students, branchFilter) {
        if (branchFilter == null) students else students.filter { it.branchEnum == branchFilter }
    }
    val branchAndGradeStudents = remember(branchStudents, gradeFilter) {
        if (gradeFilter == null) branchStudents else branchStudents.filter { it.gradeInt == gradeFilter }
    }
    val branchStudentIds = remember(branchStudents) { branchStudents.map { it.id }.toSet() }
    val filteredStudents = remember(branchAndGradeStudents, boardFilter) {
        if (boardFilter == null) branchAndGradeStudents else branchAndGradeStudents.filter { it.boardEnum == boardFilter }
    }
    val filteredResults = remember(results, branchFilter, branchStudentIds, boardFilter, gradeFilter) {
        results.filter { res ->
            val branchOk = branchFilter == null ||
                res.studentId in branchStudentIds ||
                res.batchId.endsWith("_${branchFilter!!.name.lowercase()}")
            val boardOk = boardFilter == null || res.boardEnum == boardFilter
            val gradeOk = gradeFilter == null || res.gradeInt == gradeFilter
            branchOk && boardOk && gradeOk
        }
    }

    val totalPresent = filteredStudents.sumOf { it.attendancePresent }
    val totalClasses = filteredStudents.sumOf { it.attendanceTotal }
    val avgAttendance = if (totalClasses > 0L) ((totalPresent.toDouble() / totalClasses) * 100).roundToInt() else 0
    val totalFeeExpected = filteredStudents.sumOf { it.totalAnnualFee }
    val totalFeePaid = filteredStudents.sumOf { it.paidFee }
    val totalFeePending = (totalFeeExpected - totalFeePaid).coerceAtLeast(0L)
    val pendingReviews = submissions.count { it.statusEnum == SubmissionStatus.SUBMITTED }
    val avgTestScore = if (filteredResults.isEmpty()) 0 else filteredResults.map { it.percentage }.average().roundToInt()
    val activeFilterCount = listOfNotNull(branchFilter, boardFilter, gradeFilter).size

    val boardChartData = AcademicBoard.entries.map { board ->
        val bResults = filteredResults.filter { it.boardEnum == board }
        val bStudents = branchAndGradeStudents.filter { it.boardEnum == board }
        val metric = if (bResults.isNotEmpty()) bResults.map { it.percentage }.average().toFloat()
        else if (bStudents.isNotEmpty()) bStudents.map { it.attendancePercent }.average().toFloat()
        else 0f
        val barColor = when (board) {
            AcademicBoard.CBSE -> MaterialTheme.colorScheme.primary
            AcademicBoard.ICSE_ISC -> MaterialTheme.colorScheme.secondary
            AcademicBoard.GSEB -> MaterialTheme.colorScheme.tertiary
            AcademicBoard.IB -> AcademyTheme.semantic.info
        }
        BarChartDatum(board.shortLabel, metric, 100f, barColor)
    }

    val attentionStudents = filteredStudents.filter {
        val lowAttendance = it.attendanceTotal > 0L && it.attendancePercent < 75
        if (isMainAdmin) lowAttendance || it.pendingFee > 0L else lowAttendance
    }.take(5)

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            AcademyHeroBanner(
                eyebrow = when {
                    isPrimaryAdmin -> "Owner Admin • Control Center"
                    isMainAdmin -> "Co-Admin • Control Center"
                    else -> "Faculty Portal • Teaching Hub"
                },
                title = "Welcome, ${profile.displayName.substringBefore(" ").ifBlank { "Faculty" }}",
                subtitle = "${batches.size} batches • ${students.size} students across Grades 6–12",
                trailing = {
                    val heroIconTint = Color.White
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onOpenNotifications,
                            modifier = Modifier.testTag("teacher_notifications_button")
                        ) {
                            Icon(Icons.Rounded.NotificationsActive, "Push notification settings", tint = heroIconTint)
                        }
                        IconButton(
                            onClick = onOpenAbout,
                            modifier = Modifier.testTag("teacher_about_button")
                        ) {
                            Icon(Icons.Rounded.Info, "About Anadkat Academy", tint = heroIconTint)
                        }
                        ThemeModeIconButton(tint = heroIconTint)
                        IconButton(onClick = onSignOut) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, "Sign out", tint = heroIconTint)
                        }
                    }
                }
            )
        }

        if (showNotificationBanner) {
            item {
                NotificationPermissionBanner(
                    title = "Enable Instant Doubt & Branch Alerts",
                    subtitle = "Turn on notification permission so you don't miss new student doubts or follow-ups.",
                    onEnableClick = onRequestNotifPermission,
                    onOpenSettingsClick = onOpenNotifSettings
                )
            }
        }

        // 1. Calm Action Desk — Today's Pending Items
        item {
            val pendingReqCount = if (isMainAdmin) totalPendingApprovals else pendingTestReqCount
            TodayOverviewActionCard(
                isMainAdmin = isMainAdmin,
                pendingDoubtsCount = pendingDoubtsCount,
                pendingReviewsCount = pendingReviews,
                pendingRequestsCount = pendingReqCount,
                onOpenDoubts = onOpenDoubts,
                onOpenHomework = onOpenHomework,
                onOpenRequests = onOpenRequests,
                onEditProfile = onEditProfile,
                onEditTimetables = onEditTimetables,
                onExportReports = onExportReports
            )
        }

        if (errorMessage != null) {
            item { ErrorNoticeCard(errorMessage) }
        }
        if (loading) {
            item { LoadingCenter() }
        }

        // 2. Clean 2x2 Key Metrics
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Overview", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    KpiMetricCard(
                        label = "Students",
                        value = "${filteredStudents.size}",
                        caption = "Avg Score $avgTestScore%",
                        icon = Icons.Rounded.Groups,
                        accent = AcademyTheme.semantic.info,
                        accentContainer = AcademyTheme.semantic.infoContainer,
                        modifier = Modifier.weight(1f)
                    )
                    KpiMetricCard(
                        label = "Attendance",
                        value = "$avgAttendance%",
                        caption = "$pendingReviews HW to review",
                        icon = Icons.Rounded.EventAvailable,
                        accent = AcademyTheme.semantic.goldAccent,
                        accentContainer = AcademyTheme.semantic.goldContainer,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (isMainAdmin) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                        KpiMetricCard(
                            label = "Collected",
                            value = AcademyFormat.formatInr(totalFeePaid),
                            caption = "Annual tuition",
                            icon = Icons.Rounded.CheckCircle,
                            accent = AcademyTheme.semantic.success,
                            accentContainer = AcademyTheme.semantic.successContainer,
                            modifier = Modifier.weight(1f)
                        )
                        KpiMetricCard(
                            label = "Pending Dues",
                            value = AcademyFormat.formatInr(totalFeePending),
                            caption = "Target ${AcademyFormat.formatInr(totalFeeExpected)}",
                            icon = Icons.Rounded.Payments,
                            accent = AcademyTheme.semantic.danger,
                            accentContainer = AcademyTheme.semantic.dangerContainer,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    AcademyCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val pct = if (totalFeeExpected > 0L) {
                                ((totalFeePaid.toDouble() / totalFeeExpected) * 100).roundToInt()
                            } else 0
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Fee Collection Progress", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                StatusPill(
                                    text = "$pct%",
                                    color = AcademyTheme.semantic.success,
                                    containerColor = AcademyTheme.semantic.successContainer
                                )
                            }
                            FeeCollectionProgressBar(collected = totalFeePaid, total = totalFeeExpected)
                        }
                    }
                }
            }
        }

        // 3. Compact 2x2 Teaching Tools & Studios (replaces giant stacked banners)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Tools & Studios", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    DashboardToolTile(
                        title = "Paper Studio",
                        subtitle = "NCERT sets A–E & OMR",
                        icon = Icons.Rounded.Description,
                        highlighted = true,
                        onClick = onOpenPaperStudio,
                        modifier = Modifier.weight(1f).testTag("open_ncert_paper_studio_card")
                    )
                    DashboardToolTile(
                        title = "AI Checker",
                        subtitle = "Grade handwritten tests",
                        icon = Icons.Rounded.AutoAwesome,
                        highlighted = false,
                        onClick = onOpenAiTestChecker,
                        modifier = Modifier.weight(1f).testTag("open_ai_test_checker_card")
                    )
                }
                if (isMainAdmin) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                        DashboardToolTile(
                            title = "Batches",
                            subtitle = "${batches.size} schedules",
                            icon = Icons.Rounded.Schedule,
                            highlighted = false,
                            onClick = onEditTimetables,
                            modifier = Modifier.weight(1f)
                        )
                        DashboardToolTile(
                            title = "Export Reports",
                            subtitle = "PDF & CSV summaries",
                            icon = Icons.Rounded.Download,
                            highlighted = false,
                            onClick = onExportReports,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                        DashboardToolTile(
                            title = "Send HW PDF",
                            subtitle = "Assign to batch",
                            icon = Icons.Rounded.UploadFile,
                            highlighted = false,
                            onClick = onSendHomeworkPdf,
                            modifier = Modifier.weight(1f).testTag("faculty_quick_send_hw_btn")
                        )
                        DashboardToolTile(
                            title = "Request Test",
                            subtitle = "Send for approval",
                            icon = Icons.Rounded.ScheduleSend,
                            highlighted = false,
                            onClick = onRequestTest,
                            modifier = Modifier.weight(1f).testTag("faculty_quick_request_test_btn")
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    DashboardToolTile(
                        title = "Lecture Quiz",
                        subtitle = if (openQuizCount > 0) "$openQuizCount live • timed lock" else "Timed exit quizzes",
                        icon = Icons.Rounded.Quiz,
                        highlighted = false,
                        onClick = onOpenLectureQuizzes,
                        modifier = Modifier.weight(1f).testTag("open_lecture_quiz_card")
                    )
                    DashboardToolTile(
                        title = "At-Risk Monitor",
                        subtitle = if (atRiskCount > 0) "$atRiskCount student${if (atRiskCount == 1) "" else "s"} flagged" else "All on track",
                        icon = Icons.Rounded.WarningAmber,
                        highlighted = atRiskCount > 0,
                        onClick = onOpenAtRisk,
                        modifier = Modifier.weight(1f).testTag("open_at_risk_card")
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    DashboardToolTile(
                        title = "Admin Inbox",
                        subtitle = if (openInboxCount > 0) "$openInboxCount open alerts" else "All caught up",
                        icon = Icons.Rounded.Inbox,
                        highlighted = openInboxCount > 0,
                        onClick = onOpenAdminInbox,
                        modifier = Modifier.weight(1f).testTag("open_admin_inbox_card")
                    )
                    DashboardToolTile(
                        title = "Checked Papers",
                        subtitle = if (pendingPracticeCount > 0) "$pendingPracticeCount practice active" else "AI practice loop",
                        icon = Icons.Rounded.FactCheck,
                        highlighted = false,
                        onClick = onOpenCheckedPapers,
                        modifier = Modifier.weight(1f).testTag("open_checked_papers_card")
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    DashboardToolTile(
                        title = "Online Tests",
                        subtitle = "Remote home portal",
                        icon = Icons.Rounded.LaptopChromebook,
                        highlighted = false,
                        onClick = onOpenOnlineTests,
                        modifier = Modifier.weight(1f).testTag("open_online_tests_card")
                    )
                    DashboardToolTile(
                        title = "Leave Manager",
                        subtitle = if (pendingLeaveCount > 0) "$pendingLeaveCount pending review" else "Casual & approved",
                        icon = Icons.Rounded.EventBusy,
                        highlighted = pendingLeaveCount > 0,
                        onClick = onOpenLeaveManagement,
                        modifier = Modifier.weight(1f).testTag("open_leave_mgmt_card")
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    DashboardToolTile(
                        title = "Class Timetable",
                        subtitle = if (isMainAdmin) "Manage slots & rooms" else "View schedule",
                        icon = Icons.Rounded.Schedule,
                        highlighted = false,
                        onClick = onOpenClassTimetable,
                        modifier = Modifier.weight(1f).testTag("open_class_timetable_card")
                    )
                    if (isMainAdmin) {
                        DashboardToolTile(
                            title = "Popups",
                            subtitle = "Events & promos",
                            icon = Icons.Rounded.Campaign,
                            highlighted = false,
                            onClick = onOpenPopups,
                            modifier = Modifier.weight(1f).testTag("open_popups_card")
                        )
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                }
                if (isMainAdmin) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                        DashboardToolTile(
                            title = "Usage Monitor",
                            subtitle = "Active users & logs",
                            icon = Icons.Rounded.MonitorHeart,
                            highlighted = false,
                            onClick = onOpenUsageMonitor,
                            modifier = Modifier.weight(1f).testTag("open_usage_monitor_card")
                        )
                        DashboardToolTile(
                            title = "Team Office API",
                            subtitle = "Attachment scaffold",
                            icon = Icons.Rounded.FolderShared,
                            highlighted = false,
                            onClick = onOpenTeamOffice,
                            modifier = Modifier.weight(1f).testTag("open_team_office_card")
                        )
                    }
                }
            }
        }

        // 4. Branch Batch Initialization (only when missing)
        val hasBranchBatches = AcademyBranch.entries.all { br -> batches.any { it.id.endsWith("_${br.name.lowercase()}") } }
        if (isMainAdmin && (!hasBranchBatches) && !loading) {
            item {
                AcademyCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            if (batches.isEmpty()) "Initialize Academy Batches" else "Load Branch-Specific Batches",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            "Load 57 separate Grades 6–12 batches across GGC, Gota & New Ranip.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onSeedBatches,
                            enabled = !busy,
                            modifier = Modifier.heightIn(min = 48.dp).testTag("seed_batches_button")
                        ) {
                            Icon(Icons.Rounded.School, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Load Branch Batches")
                        }
                    }
                }
            }
        }

        // 5. Calm Board-wise Performance Card with collapsible filter bar
        item {
            AcademyCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Board Performance", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                text = buildString {
                                    append(branchFilter?.shortLabel ?: "All Branches")
                                    if (boardFilter != null) append(" • ${boardFilter!!.shortLabel}")
                                    if (gradeFilter != null) append(" • ${gradeFilter}th")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(
                            onClick = { showFilters = !showFilters },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, AcademyTheme.semantic.cardBorder),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("analytics_toggle_filters_btn")
                        ) {
                            Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (activeFilterCount > 0) "Filter ($activeFilterCount)" else "Filter")
                        }
                    }

                    if (showFilters) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = branchFilter == null,
                                    onClick = { branchFilter = null },
                                    label = { Text("All Branches") },
                                    modifier = Modifier.testTag("analytics_branch_all")
                                )
                                AcademyBranch.entries.forEach { branch ->
                                    FilterChip(
                                        selected = branchFilter == branch,
                                        onClick = { branchFilter = branch },
                                        label = { Text(branch.shortLabel) },
                                        modifier = Modifier.testTag("analytics_branch_${branch.name.lowercase()}")
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(selected = boardFilter == null, onClick = { boardFilter = null }, label = { Text("All Boards") })
                                AcademicBoard.entries.forEach { board ->
                                    FilterChip(
                                        selected = boardFilter == board,
                                        onClick = { boardFilter = board },
                                        label = { Text(board.shortLabel) }
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = gradeFilter == null,
                                    onClick = { gradeFilter = null },
                                    label = { Text("All Classes") },
                                    modifier = Modifier.testTag("analytics_grade_all")
                                )
                                (6..12).forEach { grade ->
                                    FilterChip(
                                        selected = gradeFilter == grade,
                                        onClick = { gradeFilter = grade },
                                        label = { Text("${grade}th") },
                                        modifier = Modifier.testTag("analytics_grade_$grade")
                                    )
                                }
                            }
                        }
                    }

                    BarComparisonChart(data = boardChartData)
                }
            }
        }

        // 6. Collapsible Administration & Approvals Drawer (keeps Home super clean!)
        if (isMainAdmin) {
            item {
                AcademyCard(
                    onClick = { showManagement = !showManagement },
                    modifier = Modifier.fillMaxWidth().testTag("toggle_admin_management_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Access, Approvals & Accounts",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${pendingTeachers.size} teacher req • ${pendingTestReqCount} test req • ${adminAccounts.size} co-admins",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (totalPendingApprovals > 0) {
                            StatusPill(
                                text = "$totalPendingApprovals Pending",
                                color = AcademyTheme.semantic.goldAccent,
                                containerColor = AcademyTheme.semantic.goldContainer
                            )
                            Spacer(Modifier.width(6.dp))
                        }
                        Icon(
                            imageVector = if (showManagement) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = if (showManagement) "Collapse management" else "Expand management",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            if (showManagement) {
                val activeAdminEmails = adminAccounts
                    .filter { it.active }
                    .map { AcademyFormat.normalizeEmail(it.email) }
                    .toSet()
                if (isPrimaryAdmin) {
                    item {
                        AdminAccountsCard(
                            adminAccounts = adminAccounts,
                            busy = busy,
                            onCreateAdmin = onCreateAdmin,
                            onToggleActive = onToggleAdminActive,
                            onDeleteAdmin = onDeleteAdmin
                        )
                    }
                }
                item {
                    MainAdminApprovalCard(
                        pendingTeachers = pendingTeachers,
                        approvedTeachers = approvedTeachers,
                        isPrimaryAdmin = isPrimaryAdmin,
                        activeAdminEmails = activeAdminEmails,
                        busy = busy,
                        onApprove = { t -> onUpdateTeacherStatus(t.uid, t.displayName.ifBlank { "Teacher" }, RoleStatus.APPROVED) },
                        onReject = { t -> onUpdateTeacherStatus(t.uid, t.displayName.ifBlank { "Teacher" }, RoleStatus.REJECTED) },
                        onPromoteToAdmin = onPromoteTeacherToAdmin
                    )
                }
                item {
                    AdminTestRequestsCard(
                        requests = testRequests,
                        busy = busy,
                        onApprove = { req, note -> onResolveTestRequest(req, true, note) },
                        onDecline = { req, note -> onResolveTestRequest(req, false, note) }
                    )
                }
                item {
                    MainAdminStudentAccountsCard(
                        students = students,
                        busy = busy,
                        onDeleteStudent = onDeleteStudentAccount
                    )
                }
            }
        } else {
            item {
                FacultyTestRequestsCard(
                    requests = testRequests,
                    busy = busy,
                    onCreateRequest = onRequestTest,
                    onWithdrawPending = onWithdrawTestRequest
                )
            }
        }

        // 7. Students Needing Attention
        if (students.isEmpty() && !loading) {
            item {
                EmptyStateView(
                    title = "No students enrolled yet",
                    subtitle = if (isMainAdmin) {
                        "Enroll students from Fees & List or wait for students to register via Google Sign-In."
                    } else {
                        "Students will appear here once enrolled by Admin or registered via Google Sign-In."
                    },
                    icon = Icons.Rounded.Groups,
                    actionLabel = if (isMainAdmin) "Enroll First Student" else "Send Homework PDF",
                    onAction = if (isMainAdmin) onEnrollStudent else onSendHomeworkPdf
                )
            }
        } else if (attentionStudents.isNotEmpty()) {
            item {
                Text(
                    if (isMainAdmin) "Needs Attention" else "Low Attendance Alerts",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            items(attentionStudents, key = { it.id }) { student ->
                val detailLine = if (isMainAdmin) {
                    "${student.branchEnum.shortLabel} • ${student.boardEnum.shortLabel} ${student.gradeInt}th • Att ${student.attendancePercent}% • Due ${AcademyFormat.formatInr(student.pendingFee)}"
                } else {
                    "${student.branchEnum.shortLabel} • ${student.boardEnum.shortLabel} ${student.gradeInt}th • Attendance ${student.attendancePercent}%"
                }
                AcademyCard(
                    onClick = if (isMainAdmin) ({ onOpenStudent(student) }) else null,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(AcademyTheme.semantic.warningContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.WarningAmber, "Alert", tint = AcademyTheme.semantic.warning)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(student.fullName, style = MaterialTheme.typography.titleSmall)
                            Text(
                                detailLine,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardToolTile(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    highlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .heightIn(min = 96.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = if (highlighted) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            if (highlighted) 1.5.dp else 1.dp,
            if (highlighted) MaterialTheme.colorScheme.primary else AcademyTheme.semantic.cardBorder
        ),
        shadowElevation = if (highlighted) 2.dp else 1.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(
                        if (highlighted) MaterialTheme.colorScheme.primary
                        else AcademyTheme.semantic.infoContainer
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = if (highlighted) MaterialTheme.colorScheme.onPrimary else AcademyTheme.semantic.info,
                    modifier = Modifier.size(19.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (highlighted) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (highlighted) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}





@Composable
private fun TeacherHomeworkAndExamsTab(
    isMainAdmin: Boolean,
    subTab: Int,
    onSubTabChange: (Int) -> Unit,
    homeworkList: List<HomeworkAssignment>,
    submissions: List<HomeworkSubmission>,
    results: List<TestResult>,
    students: List<StudentRecord>,
    updates: List<ExamUpdate>,
    testRequests: List<TestRequest>,
    busy: Boolean,
    onCreateHomework: () -> Unit,
    onReviewHomework: (HomeworkAssignment) -> Unit,
    onEditHomework: (HomeworkAssignment) -> Unit,
    onDeleteHomework: (HomeworkAssignment) -> Unit,
    onOpenHomeworkAttachment: (HomeworkAssignment) -> Unit,
    onPublishResults: () -> Unit,
    onEditResult: (TestResult) -> Unit,
    onPostUpdate: () -> Unit,
    onEditUpdate: (ExamUpdate) -> Unit,
    onDeleteUpdate: (ExamUpdate) -> Unit,
    onRequestTest: () -> Unit,
    onResolveTestRequest: (request: TestRequest, approve: Boolean, adminNote: String) -> Unit,
    onWithdrawTestRequest: (TestRequest) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var testBranchFilter by remember { mutableStateOf<AcademyBranch?>(null) }
    var testBoardFilter by remember { mutableStateOf<AcademicBoard?>(null) }
    var testGradeFilter by remember { mutableStateOf<Int?>(null) }

    val studentBranchById = remember(students) { students.associate { it.id to it.branchEnum } }
    val filteredResults = remember(results, testBranchFilter, testBoardFilter, testGradeFilter, studentBranchById) {
        results.filter { res ->
            val resBranch = studentBranchById[res.studentId] ?: when {
                res.batchId.endsWith("_gota") -> AcademyBranch.GOTA
                res.batchId.endsWith("_new_ranip") -> AcademyBranch.NEW_RANIP
                res.batchId.endsWith("_ggc") -> AcademyBranch.GGC
                else -> null
            }
            val branchOk = testBranchFilter == null || resBranch == testBranchFilter
            val boardOk = testBoardFilter == null || res.boardEnum == testBoardFilter
            val gradeOk = testGradeFilter == null || res.gradeInt == testGradeFilter
            branchOk && boardOk && gradeOk
        }.sortedByDescending { it.examDate }
    }

    val subTabLabels = if (isMainAdmin) {
        listOf("Homework", "Tests", "Updates")
    } else {
        listOf("Homework", "Tests", "Test Requests")
    }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                if (isMainAdmin) "Homework & Exam Hub" else "Homework & Tests",
                style = MaterialTheme.typography.headlineLarge
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                subTabLabels.forEachIndexed { idx, label ->
                    FilterChip(
                        selected = subTab == idx,
                        onClick = { onSubTabChange(idx) },
                        label = { Text(label) }
                    )
                }
            }
        }

        when (subTab) {
            0 -> {
                if (homeworkList.isEmpty()) {
                    item {
                        EmptyStateView(
                            title = "No homework posted yet",
                            subtitle = "Upload worksheet photos or PDFs and ask students to submit PDFs from home.",
                            icon = Icons.Rounded.Assignment,
                            actionLabel = "Send Homework",
                            onAction = onCreateHomework
                        )
                    }
                } else {
                    items(homeworkList.sortedByDescending { it.createdAt?.seconds ?: 0L }, key = { it.id }) { hw ->
                        val hwSubs = submissions.filter { it.homeworkId == hw.id }
                        AcademyCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(hw.title, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            "${hw.subject} • ${AcademyFormat.batchDisplayLabel(hw.boardEnum, hw.gradeInt, hw.streamEnum)} • Due ${AcademyFormat.formatDisplayDate(hw.dueDate)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        StatusPill(
                                            hw.submissionTypeEnum.label,
                                            if (hw.submissionTypeEnum == SubmissionType.HOME_PDF_REQUIRED) AcademyTheme.semantic.danger else AcademyTheme.semantic.info,
                                            if (hw.submissionTypeEnum == SubmissionType.HOME_PDF_REQUIRED) AcademyTheme.semantic.dangerContainer else AcademyTheme.semantic.infoContainer
                                        )
                                        IconButton(
                                            onClick = { onEditHomework(hw) },
                                            modifier = Modifier.testTag("edit_hw_${hw.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Edit,
                                                contentDescription = "Edit homework",
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        IconButton(
                                            onClick = { onDeleteHomework(hw) },
                                            modifier = Modifier.testTag("delete_hw_${hw.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = "Delete homework",
                                                tint = AcademyTheme.semantic.danger
                                            )
                                        }
                                    }
                                }
                                Text(hw.instructions, style = MaterialTheme.typography.bodySmall)
                                if (hw.hasEmbeddedAttachment) {
                                    AttachmentPreviewChip(
                                        fileName = hw.attachmentName,
                                        mimeType = hw.attachmentMimeType,
                                        sizeLabel = AcademyFormat.formatFileSize(hw.attachmentSizeBytes),
                                        onClick = { onOpenHomeworkAttachment(hw) }
                                    )
                                }
                                if (hw.externalLinkUrl.isNotBlank()) {
                                    OutlinedButton(onClick = {
                                        try { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(hw.externalLinkUrl))) }
                                        catch (_: Exception) { Toast.makeText(context, "Unable to open link", Toast.LENGTH_SHORT).show() }
                                    }) { Text("Open Attached Link") }
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        "${hwSubs.size} PDF submission(s)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = AcademyTheme.semantic.goldAccent
                                    )
                                    Button(onClick = { onReviewHomework(hw) }) {
                                        Text("Review PDFs")
                                    }
                                }
                            }
                        }
                    }
                }
            }
            1 -> {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(
                            onClick = onPublishResults,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("hub_publish_marks_btn")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Enter Marks by Batch")
                        }
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(selected = testBranchFilter == null, onClick = { testBranchFilter = null }, label = { Text("All Branches") })
                            AcademyBranch.entries.forEach { br ->
                                FilterChip(selected = testBranchFilter == br, onClick = { testBranchFilter = br }, label = { Text(br.shortLabel) })
                            }
                        }
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(selected = testBoardFilter == null, onClick = { testBoardFilter = null }, label = { Text("All Boards") })
                            AcademicBoard.entries.forEach { b ->
                                FilterChip(selected = testBoardFilter == b, onClick = { testBoardFilter = b }, label = { Text(b.shortLabel) })
                            }
                        }
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(selected = testGradeFilter == null, onClick = { testGradeFilter = null }, label = { Text("All Classes") })
                            (6..12).forEach { g ->
                                FilterChip(selected = testGradeFilter == g, onClick = { testGradeFilter = g }, label = { Text("${g}th") })
                            }
                        }
                    }
                }
                if (filteredResults.isEmpty()) {
                    item {
                        EmptyStateView(
                            title = if (results.isEmpty()) "No test results published" else "No matching test results",
                            subtitle = if (results.isEmpty()) "Enter student marks by branch, board, and class to calculate grades." else "Try changing the branch, board, or class filter.",
                            icon = Icons.Rounded.Analytics,
                            actionLabel = "Publish Marks",
                            onAction = onPublishResults
                        )
                    }
                } else {
                    items(filteredResults, key = { it.id }) { res ->
                        AcademyCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${res.testTitle} • ${res.studentName}", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "${res.subject} • ${AcademyFormat.batchDisplayLabel(res.boardEnum, res.gradeInt, res.streamEnum, studentBranchById[res.studentId])} • ${AcademyFormat.formatDisplayDate(res.examDate)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (res.remarks.isNotBlank()) {
                                        Text("Remark: ${res.remarks}", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        "${res.marksObtained.toInt()}/${res.maxMarks.toInt()}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    StatusPill(
                                        "${res.percentage.toInt()}% • ${res.gradeLabel}",
                                        AcademyTheme.semantic.success,
                                        AcademyTheme.semantic.successContainer
                                    )
                                }
                                IconButton(
                                    onClick = { onEditResult(res) },
                                    modifier = Modifier.testTag("edit_result_${res.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = "Edit test result",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
            else -> {
                if (isMainAdmin) {
                    item {
                        AdminTestRequestsCard(
                            requests = testRequests,
                            busy = busy,
                            onApprove = { req, note -> onResolveTestRequest(req, true, note) },
                            onDecline = { req, note -> onResolveTestRequest(req, false, note) }
                        )
                    }
                    if (updates.isEmpty()) {
                        item {
                            EmptyStateView(
                                title = "No exam updates sent yet",
                                subtitle = "Broadcast exam schedules or timetable changes to push instant alerts to students.",
                                icon = Icons.Rounded.Campaign,
                                actionLabel = "Post Update",
                                onAction = onPostUpdate
                            )
                        }
                    } else {
                        items(updates.sortedByDescending { it.createdAt?.seconds ?: 0L }, key = { it.id }) { upd ->
                            AcademyCard(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        StatusPill(
                                            upd.categoryEnum.label,
                                            if (upd.important) AcademyTheme.semantic.danger else AcademyTheme.semantic.info,
                                            if (upd.important) AcademyTheme.semantic.dangerContainer else AcademyTheme.semantic.infoContainer
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                AcademyFormat.formatTimestamp(upd.createdAt),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            IconButton(
                                                onClick = { onEditUpdate(upd) },
                                                modifier = Modifier.testTag("edit_update_${upd.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Edit,
                                                    contentDescription = "Edit update",
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            IconButton(
                                                onClick = { onDeleteUpdate(upd) },
                                                modifier = Modifier.testTag("delete_update_${upd.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.DeleteOutline,
                                                    contentDescription = "Delete update",
                                                    tint = AcademyTheme.semantic.danger
                                                )
                                            }
                                        }
                                    }
                                    Text(upd.title, style = MaterialTheme.typography.titleMedium)
                                    Text(upd.message, style = MaterialTheme.typography.bodySmall)
                                    Text(
                                        "Target: ${upd.targetBoard} • ${if (upd.targetGradeInt == 0) "All Classes" else "Class ${upd.targetGradeInt}"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                } else {
                    item {
                        FacultyTestRequestsCard(
                            requests = testRequests,
                            busy = busy,
                            onCreateRequest = onRequestTest,
                            onWithdrawPending = onWithdrawTestRequest
                        )
                    }
                    item {
                        Text(
                            text = "Published Notices (Read-Only)",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    if (updates.isEmpty()) {
                        item {
                            Text(
                                text = "No official notices have been broadcast by Admin yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(updates.sortedByDescending { it.createdAt?.seconds ?: 0L }, key = { it.id }) { upd ->
                            AcademyCard(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        StatusPill(
                                            upd.categoryEnum.label,
                                            if (upd.important) AcademyTheme.semantic.danger else AcademyTheme.semantic.info,
                                            if (upd.important) AcademyTheme.semantic.dangerContainer else AcademyTheme.semantic.infoContainer
                                        )
                                        Text(
                                            AcademyFormat.formatTimestamp(upd.createdAt),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(upd.title, style = MaterialTheme.typography.titleMedium)
                                    Text(upd.message, style = MaterialTheme.typography.bodySmall)
                                    Text(
                                        "Target: ${upd.targetBoard} • ${if (upd.targetGradeInt == 0) "All Classes" else "Class ${upd.targetGradeInt}"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MainAdminApprovalCard(
    pendingTeachers: List<UserProfile>,
    approvedTeachers: List<UserProfile>,
    isPrimaryAdmin: Boolean,
    activeAdminEmails: Set<String>,
    busy: Boolean,
    onApprove: (UserProfile) -> Unit,
    onReject: (UserProfile) -> Unit,
    onPromoteToAdmin: (UserProfile) -> Unit
) {
    AcademyCard(modifier = Modifier.fillMaxWidth().testTag("admin_approval_card")) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(AcademyTheme.semantic.goldContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AdminPanelSettings,
                            contentDescription = "Main Admin permissions",
                            tint = AcademyTheme.semantic.goldAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("Teacher Access Requests", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "${pendingTeachers.size} pending • ${approvedTeachers.size} approved faculty",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (pendingTeachers.isNotEmpty()) {
                    StatusPill(
                        text = "${pendingTeachers.size} NEW",
                        color = AcademyTheme.semantic.warning,
                        containerColor = AcademyTheme.semantic.warningContainer
                    )
                }
            }

            if (pendingTeachers.isEmpty() && approvedTeachers.isEmpty()) {
                Text(
                    text = "No faculty access requests yet. Any new teacher who signs in will be held here until you approve them.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            pendingTeachers.forEach { teacher ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = AcademyTheme.semantic.warningContainer.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column {
                            Text(
                                text = teacher.displayName.ifBlank { "Faculty Applicant" },
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            if (teacher.email.isNotBlank()) {
                                Text(
                                    text = AcademyFormat.formatAccountLabel(teacher.email),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (teacher.subjects.isNotBlank()) {
                                Text(
                                    text = "Subjects: ${teacher.subjects}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "${if (teacher.branchesEnum.size > 1) "Branches" else "Branch"}: ${teacher.branchesShortLabel}",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = AcademyTheme.semantic.goldAccent
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { onApprove(teacher) },
                                enabled = !busy,
                                colors = ButtonDefaults.buttonColors(containerColor = AcademyTheme.semantic.success),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("approve_teacher_${teacher.uid}")
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Approve", fontWeight = FontWeight.SemiBold)
                            }
                            OutlinedButton(
                                onClick = { onReject(teacher) },
                                enabled = !busy,
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = AcademyTheme.semantic.danger),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("reject_teacher_${teacher.uid}")
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Decline", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            if (approvedTeachers.isNotEmpty()) {
                Text(
                    text = "Approved Faculty",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                approvedTeachers.forEach { teacher ->
                    val normalizedEmail = AcademyFormat.normalizeEmail(teacher.email)
                    val isAlreadyAdmin = normalizedEmail.isNotBlank() && normalizedEmail in activeAdminEmails
                    val canPromote = isPrimaryAdmin &&
                        !isAlreadyAdmin &&
                        AcademyFormat.isValidEmail(normalizedEmail) &&
                        !normalizedEmail.endsWith("@${AcademyFormat.USERNAME_EMAIL_DOMAIN}", ignoreCase = true) &&
                        !AcademyFormat.isPrimaryAdminEmail(normalizedEmail)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = teacher.displayName.ifBlank { "Faculty Member" },
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                                )
                                if (teacher.email.isNotBlank()) {
                                    Text(
                                        text = AcademyFormat.formatAccountLabel(teacher.email),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "${if (teacher.branchesEnum.size > 1) "Branches" else "Branch"}: ${teacher.branchesShortLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AcademyTheme.semantic.goldAccent
                                )
                            }
                            if (isAlreadyAdmin) {
                                StatusPill(
                                    text = "Admin",
                                    color = AcademyTheme.semantic.goldAccent,
                                    containerColor = MaterialTheme.colorScheme.primaryContainer
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (canPromote) {
                                OutlinedButton(
                                    onClick = { onPromoteToAdmin(teacher) },
                                    enabled = !busy,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("make_admin_${teacher.uid}")
                                ) {
                                    Text("Make Admin", maxLines = 1)
                                }
                            }
                            OutlinedButton(
                                onClick = { onReject(teacher) },
                                enabled = !busy,
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = AcademyTheme.semantic.danger),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("revoke_teacher_${teacher.uid}")
                            ) {
                                Text("Revoke", maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MainAdminStudentAccountsCard(
    students: List<StudentRecord>,
    busy: Boolean,
    onDeleteStudent: (StudentRecord) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }
    val matching = remember(students, search) {
        if (search.isBlank()) students
        else students.filter {
            it.fullName.contains(search, ignoreCase = true) ||
                it.branchEnum.shortLabel.contains(search, ignoreCase = true) ||
                it.boardEnum.shortLabel.contains(search, ignoreCase = true) ||
                "${it.gradeInt}".contains(search)
        }
    }.sortedBy { it.fullName.lowercase() }

    AcademyCard(modifier = Modifier.fillMaxWidth().testTag("admin_student_accounts_card")) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(AcademyTheme.semantic.dangerContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Groups,
                            contentDescription = "Manage student accounts",
                            tint = AcademyTheme.semantic.danger,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("Student Accounts", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "${students.size} registered account(s) • Tap to ${if (expanded) "collapse" else "manage & delete"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ChevronLeft else Icons.Rounded.ChevronRight,
                    contentDescription = if (expanded) "Collapse" else "Expand",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (expanded) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    label = { Text("Search student, branch, board, class") },
                    leadingIcon = { Icon(Icons.Rounded.Search, null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (matching.isEmpty()) {
                    Text(
                        text = "No matching student accounts.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    matching.forEach { student ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = student.fullName,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                                )
                                Text(
                                    text = AcademyFormat.batchDisplayLabel(
                                        student.boardEnum,
                                        student.gradeInt,
                                        student.streamEnum,
                                        student.branchEnum
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = { onDeleteStudent(student) },
                                enabled = !busy,
                                modifier = Modifier.testTag("admin_delete_student_${student.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete ${student.fullName}",
                                    tint = AcademyTheme.semantic.danger
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}


