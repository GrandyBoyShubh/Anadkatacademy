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
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LaptopChromebook
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.QuestionAnswer
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.NotificationPermissionBanner
import com.example.data.AcademyBatch
import com.example.data.AcademyBranch
import com.example.data.AcademyFormat
import com.example.data.AcademicBoard
import com.example.data.AcademicStream
import com.example.data.AttendanceRecord
import com.example.data.AttendanceStatus
import com.example.data.ExamUpdate
import com.example.data.FeePayment
import com.example.data.FeeStatus
import com.example.data.HomeworkAssignment
import com.example.data.HomeworkSubmission
import com.example.data.PushAlertType
import com.example.data.PushNotificationAlert
import com.example.data.StudentRecord
import com.example.data.SubmissionStatus
import com.example.data.SubmissionType
import com.example.data.TestResult
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.notifications.FcmTokenManager
import com.example.ui.components.AcademyCard
import com.example.ui.components.AcademyFloatingDock
import com.example.ui.components.AcademyHeroBanner
import com.example.ui.components.AcademyModernRail
import com.example.ui.components.FloatingDockItem
import com.example.ui.components.HubSubScreenBackBar
import com.example.ui.components.AttachmentPreviewChip
import com.example.ui.components.AttendanceDonutRing
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorNoticeCard
import com.example.ui.components.FeeCollectionProgressBar
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.ScoreTrendLineChart
import com.example.ui.components.StatusPill
import com.example.ui.theme.AcademyTheme
import com.example.ui.theme.LocalThemeController
import com.example.ui.theme.ThemeModeIconButton
import com.example.util.ExamNotificationHelper
import com.example.util.MediaFileHelper
import com.example.util.PdfReportHelper
import com.example.util.PreparedUploadFile
import com.example.data.LeaveCategory
import com.example.data.PracticeStatus
import com.example.data.UserRole
import com.example.viewmodel.AcademyFeaturesViewModel
import com.example.viewmodel.AiDoubtSolverViewModel
import com.example.viewmodel.PracticeLoopViewModel
import com.example.viewmodel.ProfileViewModel
import com.example.viewmodel.StudentViewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

private enum class StudentTab(val label: String, val icon: ImageVector, val navTag: String) {
    HOME("Home", Icons.Rounded.Home, "nav_tab_home"),
    LEARN("Learn", Icons.Rounded.MenuBook, "nav_tab_learn"),
    DOUBTS("Doubts", Icons.Rounded.QuestionAnswer, "nav_tab_doubts"),
    MORE("More", Icons.Rounded.Menu, "nav_tab_more")
}

@Composable
fun StudentPortal(
    profile: UserProfile,
    profileViewModel: ProfileViewModel,
    viewModel: StudentViewModel,
    aiDoubtViewModel: AiDoubtSolverViewModel,
    featuresViewModel: AcademyFeaturesViewModel? = null,
    practiceViewModel: PracticeLoopViewModel? = null,
    initialTabKey: String? = null,
    onConsumeInitialTab: () -> Unit = {},
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val batchesState by viewModel.batchesState.collectAsStateWithLifecycle()
    val studentRecordsState by viewModel.studentRecordState.collectAsStateWithLifecycle()
    val attendanceState by viewModel.attendanceState.collectAsStateWithLifecycle()
    val paymentsState by viewModel.feePaymentsState.collectAsStateWithLifecycle()
    val razorpayConfig by viewModel.razorpayConfig.collectAsStateWithLifecycle()
    val onlinePaymentLogs by viewModel.onlinePaymentLogs.collectAsStateWithLifecycle()
    val homeworkState by viewModel.homeworkState.collectAsStateWithLifecycle()
    val submissionsState by viewModel.submissionsState.collectAsStateWithLifecycle()
    val resultsState by viewModel.resultsState.collectAsStateWithLifecycle()
    val updatesState by viewModel.updatesState.collectAsStateWithLifecycle()
    val pushAlertsState by viewModel.pushAlertsState.collectAsStateWithLifecycle()
    val facultyDirectoryState by viewModel.facultyDirectoryState.collectAsStateWithLifecycle()
    val teacherDoubtsState by viewModel.teacherDoubtsState.collectAsStateWithLifecycle()
    val lectureQuizzesState by viewModel.lectureQuizzesState.collectAsStateWithLifecycle()
    val quizAttemptsState by viewModel.quizAttemptsState.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val profileBusy by profileViewModel.busy.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val profileMessage by profileViewModel.feedback.collectAsStateWithLifecycle()

    LaunchedEffect(message) {
        if (message != null) {
            snackbarHostState.showSnackbar(message!!)
            viewModel.clearMessage()
        }
    }
    LaunchedEffect(profileMessage) {
        if (profileMessage != null) {
            snackbarHostState.showSnackbar(profileMessage!!)
            profileViewModel.clearFeedback()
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
    val myLeaveRequests by (featuresViewModel?.leaveRequests
        ?: kotlinx.coroutines.flow.MutableStateFlow(emptyList())).collectAsStateWithLifecycle()
    val timetableSlots by (featuresViewModel?.timetableSlots
        ?: kotlinx.coroutines.flow.MutableStateFlow(emptyList())).collectAsStateWithLifecycle()
    val academyPopups by (featuresViewModel?.popups
        ?: kotlinx.coroutines.flow.MutableStateFlow(emptyList())).collectAsStateWithLifecycle()
    val feeInstallments by (featuresViewModel?.feeInstallments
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

    LaunchedEffect(checkedPapers) {
        if (checkedPapers.isNotEmpty()) {
            featuresViewModel?.checkAndAlertOverduePractice(checkedPapers)
        }
    }

    val batches = (batchesState as? UiState.Success)?.data.orEmpty()
    val student = (studentRecordsState as? UiState.Success)?.data?.firstOrNull()
    val attendance = (attendanceState as? UiState.Success)?.data.orEmpty()
    val payments = (paymentsState as? UiState.Success)?.data.orEmpty()
    val allHomework = (homeworkState as? UiState.Success)?.data.orEmpty()
    val submissions = (submissionsState as? UiState.Success)?.data.orEmpty()
    val results = (resultsState as? UiState.Success)?.data.orEmpty()
    val allUpdates = (updatesState as? UiState.Success)?.data.orEmpty()
    val allPushAlerts = (pushAlertsState as? UiState.Success)?.data.orEmpty()
    val facultyDirectory = (facultyDirectoryState as? UiState.Success)?.data.orEmpty()
    val myTeacherDoubts = (teacherDoubtsState as? UiState.Success)?.data.orEmpty()
    val allLectureQuizzes = (lectureQuizzesState as? UiState.Success)?.data.orEmpty()
    val myQuizAttempts = (quizAttemptsState as? UiState.Success)?.data.orEmpty()
    val openQuizCount = remember(allLectureQuizzes, myQuizAttempts, profile, student) {
        val submittedQuizIds = myQuizAttempts.filter { it.isSubmitted }.map { it.quizId }.toSet()
        allLectureQuizzes.count { q ->
            q.matchesStudent(profile, student) && q.isOpenForStudent && q.id !in submittedQuizIds
        }
    }
    val pendingPracticeCount = remember(checkedPapers) {
        checkedPapers.count { it.practiceStatusEnum != PracticeStatus.COMPLETED }
    }
    val openOnlineTestCount = remember(onlineTests, onlineTestSubmissions, profile, student) {
        val doneIds = onlineTestSubmissions.map { it.testId }.toSet()
        onlineTests.count { it.active && it.matchesStudent(profile, student) && it.id !in doneIds }
    }
    val pendingTeacherDoubtsCount = remember(myTeacherDoubts) { myTeacherDoubts.count { it.isPending } }
    val solvedTeacherDoubtsCount = remember(myTeacherDoubts) { myTeacherDoubts.count { !it.isPending } }

    // Filter updates targeting this student's board/grade/stream or ALL
    val myUpdates = remember(allUpdates, profile, student) {
        val effectiveStream = student?.stream?.takeIf { it.isNotBlank() } ?: profile.stream
        allUpdates.filter { upd ->
            val boardOk = upd.targetBoard == "ALL" || upd.targetBoard == profile.board
            val gradeOk = upd.targetGradeInt == 0 || upd.targetGradeInt == profile.gradeInt
            val streamOk = AcademicStream.matchesStreamTarget(
                studentGrade = profile.gradeInt,
                studentStreamRaw = effectiveStream,
                targetStream = upd.targetStream,
                targetStreams = upd.targetStreams
            )
            boardOk && gradeOk && streamOk
        }.sortedByDescending { it.createdAt?.seconds ?: 0L }
    }

    // Filter personal fee & attendance alerts addressed directly to this student
    val personalPushAlerts = remember(allPushAlerts, profile.uid) {
        allPushAlerts.filter { alert ->
            alert.targetScope == "STUDENT" &&
                alert.targetStudentOwnerUid == profile.uid &&
                alert.typeEnum != PushAlertType.EXAM_ALERT
        }.sortedByDescending { it.createdAt?.seconds ?: 0L }
    }

    // Track seen update IDs to trigger real local OS notifications for newly arriving updates
    var seenUpdateIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var initializedUpdates by remember { mutableStateOf(false) }
    var seenPushAlertIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var initializedPushAlerts by remember { mutableStateOf(false) }
    var unreadCount by remember { mutableIntStateOf(0) }
    var seenSolvedDoubtKeys by remember { mutableStateOf<Set<String>>(emptySet()) }
    var initializedDoubts by remember { mutableStateOf(false) }
    var unreadSolutionsCount by remember { mutableIntStateOf(0) }

    LaunchedEffect(myUpdates, profile.alertsEnabled) {
        if (myUpdates.isEmpty()) return@LaunchedEffect
        val currentIds = myUpdates.map { it.id }.toSet()
        if (!initializedUpdates) {
            seenUpdateIds = currentIds
            initializedUpdates = true
        } else {
            val fresh = myUpdates.filter { it.id !in seenUpdateIds }
            if (fresh.isNotEmpty()) {
                unreadCount += fresh.size
                if (profile.alertsEnabled) {
                    fresh.take(2).forEach { upd ->
                        ExamNotificationHelper.showExamUpdateNotification(
                            context = context,
                            notificationId = upd.id.hashCode(),
                            title = "Anadkat Academy • ${upd.categoryEnum.label}",
                            message = "${upd.title}: ${upd.message}",
                            channelId = ExamNotificationHelper.CHANNEL_EXAM_ID,
                            targetTab = ExamNotificationHelper.TAB_UPDATES
                        )
                    }
                }
                seenUpdateIds = seenUpdateIds + currentIds
            }
        }
    }

    LaunchedEffect(personalPushAlerts, profile.alertsEnabled) {
        if (personalPushAlerts.isEmpty()) return@LaunchedEffect
        val currentIds = personalPushAlerts.map { it.id }.toSet()
        if (!initializedPushAlerts) {
            seenPushAlertIds = currentIds
            initializedPushAlerts = true
        } else {
            val fresh = personalPushAlerts.filter { it.id !in seenPushAlertIds }
            if (fresh.isNotEmpty()) {
                unreadCount += fresh.size
                if (profile.alertsEnabled) {
                    fresh.take(3).forEach { alert ->
                        ExamNotificationHelper.showExamUpdateNotification(
                            context = context,
                            notificationId = alert.id.hashCode(),
                            title = alert.title.ifBlank { "Anadkat Academy • ${alert.typeEnum.label}" },
                            message = alert.message,
                            channelId = ExamNotificationHelper.channelForAlertType(alert.type),
                            targetTab = ExamNotificationHelper.targetTabForAlertType(alert.type)
                        )
                    }
                }
                seenPushAlertIds = seenPushAlertIds + currentIds
            }
        }
    }

    var activeTab by remember { mutableStateOf(StudentTab.HOME) }
    var learnSubView by remember { mutableStateOf<String?>(null) } // null, "ATTENDANCE", "STUDY"
    var moreSubView by remember { mutableStateOf<String?>(null) }  // null, "FEES", "UPDATES"
    var studySubTab by remember { mutableIntStateOf(0) } // 0 = HW, 1 = Tests
    var updatesSubTab by remember { mutableIntStateOf(0) } // 0 = Updates, 1 = Profile
    var submittingHomework by remember { mutableStateOf<HomeworkAssignment?>(null) }
    var showAbout by remember { mutableStateOf(false) }
    var showAiDoubtSolver by remember { mutableStateOf(false) }
    var showAiSelfCheck by remember { mutableStateOf(false) }
    var showAskTeacher by remember { mutableStateOf(false) }
    var showLectureQuizzes by remember { mutableStateOf(false) }
    var showCheckedPapers by remember { mutableStateOf(false) }
    var showOnlineTests by remember { mutableStateOf(false) }
    var showPerformance by remember { mutableStateOf(false) }
    var showClassTimetable by remember { mutableStateOf(false) }
    var showApplyLeave by remember { mutableStateOf(false) }

    LaunchedEffect(myTeacherDoubts, profile.alertsEnabled) {
        if (myTeacherDoubts.isEmpty()) return@LaunchedEffect
        val currentSolvedKeys = myTeacherDoubts
            .filter { !it.isPending }
            .map { "${it.id}_${it.solvedAt?.seconds ?: 0L}" }
            .toSet()
        if (!initializedDoubts) {
            seenSolvedDoubtKeys = currentSolvedKeys
            initializedDoubts = true
        } else {
            val freshSolved = myTeacherDoubts.filter {
                !it.isPending && "${it.id}_${it.solvedAt?.seconds ?: 0L}" !in seenSolvedDoubtKeys
            }
            if (freshSolved.isNotEmpty()) {
                if (!showAskTeacher) unreadSolutionsCount += freshSolved.size
                if (profile.alertsEnabled) {
                    freshSolved.take(2).forEach { doubt ->
                        ExamNotificationHelper.showExamUpdateNotification(
                            context = context,
                            notificationId = ("sol_${doubt.id}").hashCode(),
                            title = "Doubt Solved • ${doubt.subject}",
                            message = "${doubt.solvedByName.ifBlank { doubt.teacherName }} replied${if (doubt.hasSolutionPdf) " with a Solution PDF" else ""}. Tap to open.",
                            channelId = ExamNotificationHelper.CHANNEL_DOUBTS_ID,
                            targetTab = ExamNotificationHelper.TAB_DOUBTS
                        )
                    }
                }
                seenSolvedDoubtKeys = seenSolvedDoubtKeys + currentSolvedKeys
            }
        }
    }

    LaunchedEffect(initialTabKey) {
        when (initialTabKey) {
            ExamNotificationHelper.TAB_FEES -> {
                activeTab = StudentTab.MORE
                moreSubView = "FEES"
                onConsumeInitialTab()
            }
            ExamNotificationHelper.TAB_ATTENDANCE -> {
                activeTab = StudentTab.LEARN
                learnSubView = "ATTENDANCE"
                onConsumeInitialTab()
            }
            ExamNotificationHelper.TAB_UPDATES -> {
                activeTab = StudentTab.MORE
                moreSubView = "UPDATES"
                updatesSubTab = 0
                unreadCount = 0
                onConsumeInitialTab()
            }
            ExamNotificationHelper.TAB_DOUBTS -> {
                activeTab = StudentTab.DOUBTS
                showAskTeacher = true
                unreadSolutionsCount = 0
                onConsumeInitialTab()
            }
        }
    }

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
            Toast.makeText(context, "Exam alerts enabled!", Toast.LENGTH_SHORT).show()
            profileViewModel.toggleAlerts(true)
            scope.launch {
                FcmTokenManager.syncProfileAndTopics(context.applicationContext, profile.copy(alertsEnabled = true))
            }
        } else {
            Toast.makeText(context, "Notification permission denied. Updates still appear in-app.", Toast.LENGTH_SHORT).show()
        }
    }

    val myHomework = remember(allHomework, profile, student) {
        val exactBatch = student?.batchId.orEmpty()
        val effectiveStream = student?.stream?.takeIf { it.isNotBlank() } ?: profile.stream
        allHomework.filter { hw ->
            val boardGradeMatch = hw.board == profile.board && hw.gradeInt == profile.gradeInt
            val streamMatch = AcademicStream.matchesStreamTarget(
                studentGrade = profile.gradeInt,
                studentStreamRaw = effectiveStream,
                targetStream = hw.stream,
                targetStreams = hw.targetStreams
            )
            val branchMatch = hw.batchId.isBlank() ||
                (exactBatch.isNotBlank() && hw.batchId == exactBatch) ||
                hw.batchId.endsWith("_${profile.branchEnum.name.lowercase()}")
            boardGradeMatch && streamMatch && branchMatch
        }.sortedByDescending { it.createdAt?.seconds ?: 0L }
    }

    val pendingPdfCount = remember(myHomework, submissions) {
        myHomework.count { hw ->
            hw.submissionTypeEnum == SubmissionType.HOME_PDF_REQUIRED &&
                submissions.none { it.homeworkId == hw.id }
        }
    }

    var playingVideoDoubt by remember { mutableStateOf<com.example.data.TeacherDoubt?>(null) }

    if (showAiDoubtSolver) {
        AiDoubtSolverScreen(
            profile = profile,
            viewModel = aiDoubtViewModel,
            onBack = { showAiDoubtSolver = false }
        )
    } else if (showAiSelfCheck) {
        AiTestCheckerScreen(
            profile = profile,
            students = emptyList(),
            busySaving = false,
            studentSelfCheckMode = true,
            onSaveToStudent = { _, _, _, _, _, _, _, _ -> },
            onBack = { showAiSelfCheck = false }
        )
    } else if (showCheckedPapers && featuresViewModel != null && practiceViewModel != null) {
        CheckedPapersScreen(
            papers = checkedPapers,
            deadlineRule = practiceRule,
            isTeacherView = false,
            isMainAdmin = false,
            adminName = profile.displayName,
            featureRepo = featuresViewModel.featureRepo,
            practiceVm = practiceViewModel,
            onSaveDeadlineRule = { _, _, _, _ -> },
            onCheckOverdue = { list -> featuresViewModel.checkAndAlertOverduePractice(list) },
            onBack = { showCheckedPapers = false }
        )
    } else if (showOnlineTests && featuresViewModel != null) {
        OnlineTestsScreen(
            profile = profile,
            studentRecord = student,
            tests = onlineTests,
            submissions = onlineTestSubmissions,
            isTeacherView = false,
            busy = featuresBusy,
            onCreateTest = { _, _, _, _, _, _, _, _, _, _, _, _ -> },
            onToggleTestStatus = { _, _ -> },
            onSubmitTest = { test, answers, submitReason ->
                featuresViewModel.submitOnlineTest(test, student, profile, answers, submitReason)
            },
            onGradeSubmission = { _, _, _, _ -> },
            onBack = { showOnlineTests = false }
        )
    } else if (showPerformance) {
        StudentPerformanceScreen(
            studentName = profile.displayName,
            results = results,
            homework = myHomework,
            submissions = submissions,
            onBack = { showPerformance = false }
        )
    } else if (showClassTimetable && featuresViewModel != null) {
        ClassTimetableScreen(
            profile = profile,
            studentRecord = student,
            slots = timetableSlots,
            canEdit = false, // Read-only for students!
            onUpsertSlot = { _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
            onDeleteSlot = {},
            onBack = { showClassTimetable = false }
        )
    } else if (showApplyLeave && featuresViewModel != null) {
        StudentApplyLeaveScreen(
            ownRequests = myLeaveRequests,
            busy = featuresBusy,
            onSubmitLeave = { startDate, endDate, reason ->
                featuresViewModel.submitLeaveRequest(profile, LeaveCategory.STUDENT_ADVANCE, startDate, endDate, reason)
            },
            onBack = { showApplyLeave = false }
        )
    } else if (showLectureQuizzes) {
        StudentLectureQuizScreen(
            profile = profile,
            student = student,
            quizzes = allLectureQuizzes,
            attempts = myQuizAttempts,
            busy = busy,
            onStartAttempt = { quiz, onResult ->
                viewModel.startQuizAttempt(quiz, profile, student, onResult)
            },
            onSaveProgress = { attemptId, answers ->
                viewModel.saveQuizProgress(attemptId, answers)
            },
            onSubmitAttempt = { attemptId, quiz, answers, reason, onDone ->
                viewModel.submitQuizAttempt(attemptId, quiz, answers, reason, onDone)
            },
            onBack = { showLectureQuizzes = false }
        )
    } else if (showAskTeacher) {
        StudentAskTeacherScreen(
            profile = profile,
            facultyList = facultyDirectory,
            doubts = myTeacherDoubts,
            busy = busy,
            message = message,
            onClearMessage = { viewModel.clearMessage() },
            onSubmitDoubt = { subject, teacherUid, teacherName, doubtMsg, attachment, onSuccess ->
                viewModel.submitTeacherDoubt(
                    profile = profile,
                    subject = subject,
                    teacherUid = teacherUid,
                    teacherName = teacherName,
                    message = doubtMsg,
                    attachment = attachment,
                    onSuccess = onSuccess
                )
            },
            onDeletePendingDoubt = { doubt -> viewModel.deleteTeacherDoubt(doubt) },
            onSendFollowUp = { doubt, text, onSuccess ->
                viewModel.sendDoubtFollowUp(doubt, text, onSuccess)
            },
            onOpenAttachment = { doubt ->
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
                            Toast.makeText(context, "Failed to download solution PDF", Toast.LENGTH_SHORT).show()
                        }
                }
            },
            onOpenSolutionVideo = { doubt ->
                viewModel.markDoubtVideoViewed(doubt)
                playingVideoDoubt = doubt
            },
            onBack = { showAskTeacher = false }
        )
        playingVideoDoubt?.let { vDoubt ->
            DoubtVideoPlayerDialog(
                doubt = vDoubt,
                onDismiss = { playingVideoDoubt = null }
            )
        }
    } else {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp

        val dockItems = remember(unreadCount, unreadSolutionsCount) {
            StudentTab.entries.map { tab ->
                val badge = when (tab) {
                    StudentTab.DOUBTS -> unreadSolutionsCount
                    StudentTab.MORE -> unreadCount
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

        val onStudentDockSelect: (String) -> Unit = { id ->
            val target = StudentTab.valueOf(id)
            if (target == activeTab) {
                when (target) {
                    StudentTab.LEARN -> learnSubView = null
                    StudentTab.MORE -> moreSubView = null
                    else -> {}
                }
            } else {
                activeTab = target
            }
            if (target == StudentTab.MORE && moreSubView == "UPDATES") unreadCount = 0
        }

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onBackground,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            floatingActionButton = {
                if (activeTab == StudentTab.HOME || activeTab == StudentTab.LEARN) {
                    ExtendedFloatingActionButton(
                        onClick = { showAiDoubtSolver = true },
                        shape = RoundedCornerShape(18.dp),
                        icon = {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = "Ask AI MIT Sir"
                            )
                        },
                        text = { Text("Ask AI MIT Sir") },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("ask_ai_mit_sir_fab")
                    )
                }
            },
            bottomBar = {
                if (!useRail) {
                    AcademyFloatingDock(
                        items = dockItems,
                        selectedId = activeTab.name,
                        onSelect = onStudentDockSelect
                    )
                }
            }
        ) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                if (useRail) {
                    AcademyModernRail(
                        items = dockItems,
                        selectedId = activeTab.name,
                        onSelect = onStudentDockSelect
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val contentMod = Modifier.fillMaxSize().widthIn(max = 840.dp)
                    when (activeTab) {
                        StudentTab.HOME -> StudentCleanHomeDashboard(
                            profile = profile,
                            student = student,
                            results = results,
                            updates = myUpdates,
                            timetableSlots = timetableSlots,
                            pendingPdfCount = pendingPdfCount,
                            openQuizCount = openQuizCount,
                            openOnlineTestCount = openOnlineTestCount,
                            pendingPracticeCount = pendingPracticeCount,
                            onOpenTimetable = {
                                featuresViewModel?.track(profile, "TIMETABLE", "Viewed class timetable")
                                showClassTimetable = true
                            },
                            onOpenHomework = {
                                activeTab = StudentTab.LEARN
                                studySubTab = 0
                                learnSubView = "STUDY"
                            },
                            onOpenLectureQuizzes = {
                                featuresViewModel?.track(profile, "LECTURE_QUIZ", "Opened lecture quizzes")
                                showLectureQuizzes = true
                            },
                            onOpenOnlineTests = {
                                featuresViewModel?.track(profile, "ONLINE_TESTS", "Opened online home tests")
                                showOnlineTests = true
                            },
                            onOpenCheckedPapers = {
                                featuresViewModel?.track(profile, "CHECKED_PAPERS", "Opened checked papers")
                                showCheckedPapers = true
                            },
                            onOpenUpdates = {
                                activeTab = StudentTab.MORE
                                updatesSubTab = 0
                                moreSubView = "UPDATES"
                                unreadCount = 0
                            },
                            onOpenFees = {
                                activeTab = StudentTab.MORE
                                moreSubView = "FEES"
                            },
                            modifier = contentMod
                        )

                        StudentTab.LEARN -> when (learnSubView) {
                            "ATTENDANCE" -> {
                                BackHandler { learnSubView = null }
                                Column(modifier = contentMod) {
                                    HubSubScreenBackBar(
                                        title = "Attendance History",
                                        parentLabel = "Back to Learn",
                                        onBack = { learnSubView = null }
                                    )
                                    StudentAttendanceTab(
                                        student = student,
                                        attendance = attendance,
                                        modifier = Modifier.weight(1f).fillMaxWidth()
                                    )
                                }
                            }
                            "STUDY" -> {
                                BackHandler { learnSubView = null }
                                Column(modifier = contentMod) {
                                    HubSubScreenBackBar(
                                        title = if (studySubTab == 0) "Homework & PDFs" else "Test Results",
                                        parentLabel = "Back to Learn",
                                        onBack = { learnSubView = null }
                                    )
                                    StudentHomeworkAndResultsTab(
                                        subTab = studySubTab,
                                        onSubTabChange = { studySubTab = it },
                                        studentName = profile.displayName,
                                        student = student,
                                        homeworkList = myHomework,
                                        submissions = submissions,
                                        results = results,
                                        onSubmitPdf = { hw -> submittingHomework = hw },
                                        onOpenAskTeacher = { showAskTeacher = true },
                                        onOpenHwAttachment = { hw ->
                                            scope.launch {
                                                Toast.makeText(context, "Opening ${hw.attachmentName}...", Toast.LENGTH_SHORT).show()
                                                viewModel.loadHomeworkChunks(hw.id)
                                                    .onSuccess { chunks ->
                                                        val bytes = MediaFileHelper.decodeChunksToBytes(chunks)
                                                        MediaFileHelper.openBytesWithSystemViewer(context, bytes, hw.attachmentName, hw.attachmentMimeType)
                                                            .onFailure { Toast.makeText(context, "No viewer app found", Toast.LENGTH_SHORT).show() }
                                                    }
                                                    .onFailure { Toast.makeText(context, "Failed to open attachment", Toast.LENGTH_SHORT).show() }
                                            }
                                        },
                                        onOpenOwnPdf = { sub ->
                                            scope.launch {
                                                Toast.makeText(context, "Opening ${sub.fileName}...", Toast.LENGTH_SHORT).show()
                                                viewModel.loadOwnSubmissionChunks(sub.id)
                                                    .onSuccess { chunks ->
                                                        val bytes = MediaFileHelper.decodeChunksToBytes(chunks)
                                                        MediaFileHelper.openBytesWithSystemViewer(context, bytes, sub.fileName, sub.mimeType)
                                                            .onFailure { Toast.makeText(context, "Install a PDF viewer app", Toast.LENGTH_SHORT).show() }
                                                    }
                                                    .onFailure { Toast.makeText(context, "Failed to download PDF", Toast.LENGTH_SHORT).show() }
                                            }
                                        },
                                        modifier = Modifier.weight(1f).fillMaxWidth()
                                    )
                                }
                            }
                            else -> StudentLearnHub(
                                pendingPdfCount = pendingPdfCount,
                                openQuizCount = openQuizCount,
                                openOnlineTestCount = openOnlineTestCount,
                                pendingPracticeCount = pendingPracticeCount,
                                resultsCount = results.size,
                                onOpenHomework = {
                                    studySubTab = 0
                                    learnSubView = "STUDY"
                                },
                                onOpenAttendance = { learnSubView = "ATTENDANCE" },
                                onOpenTimetable = {
                                    featuresViewModel?.track(profile, "TIMETABLE", "Viewed class timetable")
                                    showClassTimetable = true
                                },
                                onOpenTestResults = {
                                    studySubTab = 1
                                    learnSubView = "STUDY"
                                },
                                onOpenOnlineTests = {
                                    featuresViewModel?.track(profile, "ONLINE_TESTS", "Opened online home tests")
                                    showOnlineTests = true
                                },
                                onOpenLectureQuizzes = {
                                    featuresViewModel?.track(profile, "LECTURE_QUIZ", "Opened lecture quizzes")
                                    showLectureQuizzes = true
                                },
                                onOpenCheckedPapers = {
                                    featuresViewModel?.track(profile, "CHECKED_PAPERS", "Opened checked papers")
                                    showCheckedPapers = true
                                },
                                onOpenPerformance = {
                                    featuresViewModel?.track(profile, "PERFORMANCE_GRAPHS", "Opened performance graphs")
                                    showPerformance = true
                                },
                                onOpenAiSelfCheck = {
                                    featuresViewModel?.track(profile, "AI_SELF_CHECK", "Opened AI paper self-check")
                                    showAiSelfCheck = true
                                },
                                modifier = contentMod
                            )
                        }

                        StudentTab.DOUBTS -> StudentDoubtsHub(
                            pendingTeacherDoubts = pendingTeacherDoubtsCount,
                            solvedTeacherDoubts = solvedTeacherDoubtsCount,
                            unreadSolutionsCount = unreadSolutionsCount,
                            onOpenAiDoubtSolver = { showAiDoubtSolver = true },
                            onOpenAskTeacher = {
                                showAskTeacher = true
                                unreadSolutionsCount = 0
                            },
                            modifier = contentMod
                        )

                        StudentTab.MORE -> when (moreSubView) {
                            "FEES" -> {
                                BackHandler { moreSubView = null }
                                Column(modifier = contentMod) {
                                    HubSubScreenBackBar(
                                        title = "Fees & Online Payment",
                                        parentLabel = "Back to More",
                                        onBack = { moreSubView = null }
                                    )
                                    StudentFeesTab(
                                        profile = profile,
                                        student = student,
                                        payments = payments,
                                        installments = feeInstallments,
                                        onlineLogs = onlinePaymentLogs,
                                        razorpayConfig = razorpayConfig,
                                        onSubmitVerifiedPayment = { st, payId, ordId, amt, label, method, onDone ->
                                            viewModel.submitVerifiedOnlinePayment(st, payId, ordId, amt, label, method, onDone)
                                        },
                                        modifier = Modifier.weight(1f).fillMaxWidth()
                                    )
                                }
                            }
                            "UPDATES" -> {
                                BackHandler { moreSubView = null }
                                Column(modifier = contentMod) {
                                    HubSubScreenBackBar(
                                        title = if (updatesSubTab == 0) "Exam Updates & Alerts" else "Profile & Preferences",
                                        parentLabel = "Back to More",
                                        onBack = { moreSubView = null }
                                    )
                                    StudentUpdatesAndProfileTab(
                                        subTab = updatesSubTab,
                                        onSubTabChange = { updatesSubTab = it },
                                        profile = profile,
                                        batches = batches,
                                        updates = myUpdates,
                                        personalAlerts = personalPushAlerts,
                                        profileBusy = profileBusy,
                                        onToggleAlerts = { enabled ->
                                            if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                                !ExamNotificationHelper.hasNotificationPermission(context)
                                            ) {
                                                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                            } else {
                                                profileViewModel.toggleAlerts(enabled)
                                            }
                                        },
                                        onSaveProfile = { name, sPhone, pPhone, pName, addr, board, grade, stream, branch, roll, batchId ->
                                            profileViewModel.saveStudent(
                                                name, sPhone, pPhone, pName, addr, board, grade, stream, branch, roll, batchId, isUpdate = true
                                            )
                                        },
                                        onOpenAbout = { showAbout = true },
                                        onSignOut = onSignOut,
                                        modifier = Modifier.weight(1f).fillMaxWidth()
                                    )
                                }
                            }
                            else -> StudentMoreHub(
                                profile = profile,
                                pendingFee = ((student?.totalAnnualFee ?: 0L) - (student?.paidFee ?: 0L)).coerceAtLeast(0L),
                                unreadAlertsCount = unreadCount,
                                onOpenFees = { moreSubView = "FEES" },
                                onOpenUpdates = {
                                    updatesSubTab = 0
                                    unreadCount = 0
                                    moreSubView = "UPDATES"
                                },
                                onOpenApplyLeave = {
                                    featuresViewModel?.track(profile, "STUDENT_LEAVE", "Opened apply for leave")
                                    showApplyLeave = true
                                },
                                onOpenProfile = {
                                    updatesSubTab = 1
                                    moreSubView = "UPDATES"
                                },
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
    }

    if (submittingHomework != null) {
        val hw = submittingHomework!!
        val safeStudent = student ?: StudentRecord(
            id = profile.uid,
            ownerUid = profile.uid,
            fullName = profile.displayName,
            rollNumber = profile.rollNumber,
            board = profile.board,
            grade = profile.grade,
            stream = profile.stream,
            studentPhone = profile.studentPhone,
            parentPhone = profile.parentPhone,
            address = profile.address
        )
        SubmitHomeworkPdfDialog(
            homework = hw,
            busy = busy,
            onDismiss = { submittingHomework = null },
            onSubmit = { pdfFile, link, note ->
                viewModel.submitPdfHomework(hw, safeStudent, pdfFile, link, note) {
                    submittingHomework = null
                }
            }
        )
    }

    if (showAbout) {
        AboutAcademyDialog(onDismiss = { showAbout = false })
    }

    if (academyPopups.isNotEmpty()) {
        AcademyPopupHost(
            popups = academyPopups,
            role = UserRole.STUDENT,
            userUid = profile.uid,
            studentGrade = profile.gradeInt,
            studentStreamRaw = student?.stream?.takeIf { it.isNotBlank() } ?: profile.stream
        )
    }
}

@Composable
private fun StudentHomeTab(
    profile: UserProfile,
    student: StudentRecord?,
    batches: List<AcademyBatch>,
    homeworkList: List<HomeworkAssignment>,
    submissions: List<HomeworkSubmission>,
    pendingPdfCount: Int,
    pendingDoubtsCount: Int,
    solvedDoubtsCount: Int,
    unreadSolutionsCount: Int,
    results: List<TestResult>,
    updates: List<ExamUpdate>,
    onGoToAttendance: () -> Unit,
    onGoToHomework: () -> Unit,
    onGoToResults: () -> Unit,
    onGoToFees: () -> Unit,
    onGoToUpdates: () -> Unit,
    onGoToProfile: () -> Unit,
    onOpenAskTeacher: () -> Unit,
    onOpenAiDoubtSolver: () -> Unit,
    openQuizCount: Int,
    completedQuizCount: Int,
    onOpenLectureQuizzes: () -> Unit,
    pendingPracticeCount: Int = 0,
    openOnlineTestCount: Int = 0,
    onOpenCheckedPapers: () -> Unit = {},
    onOpenOnlineTests: () -> Unit = {},
    onOpenPerformance: () -> Unit = {},
    onOpenClassTimetable: () -> Unit = {},
    onOpenApplyLeave: () -> Unit = {},
    showNotificationBanner: Boolean,
    onRequestNotifPermission: () -> Unit,
    onOpenNotifSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val attPct = student?.attendancePercent ?: 0
    val attPresent = student?.attendancePresent ?: 0L
    val attTotal = student?.attendanceTotal ?: 0L
    val avgScore = if (results.isEmpty()) 0 else results.map { it.percentage }.average().roundToInt()
    val pendingFee = student?.pendingFee ?: 0L
    val latestUpdate = updates.firstOrNull()
    val recentHomework = remember(homeworkList) { homeworkList.take(3) }
    val submittedHwIds = remember(submissions) { submissions.map { it.homeworkId }.toSet() }
    val sortedResults = remember(results) {
        results.sortedByDescending { it.examDate }
    }
    val recentResults = remember(sortedResults) { sortedResults.take(3) }
    val trendPoints = remember(sortedResults) {
        sortedResults.take(6).reversed().map { res ->
            res.subject.take(4).ifBlank { "Test" } to res.percentage
        }
    }
    val myBatch = remember(batches, student, profile) {
        val exactId = student?.batchId.orEmpty()
        batches.firstOrNull { exactId.isNotBlank() && it.id == exactId }
            ?: batches.firstOrNull {
                it.branchEnum == profile.branchEnum &&
                    it.boardEnum == profile.boardEnum &&
                    it.gradeInt == profile.gradeInt &&
                    it.streamEnum == profile.streamEnum
            }
            ?: batches.firstOrNull {
                it.boardEnum == profile.boardEnum && it.gradeInt == profile.gradeInt
            }
    }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            AcademyHeroBanner(
                eyebrow = AcademyFormat.batchDisplayLabel(profile.boardEnum, profile.gradeInt, profile.streamEnum, profile.branchEnum),
                title = "Hello, ${profile.displayName.substringBefore(" ").ifBlank { "Student" }}",
                subtitle = if (profile.rollNumber.isNotBlank()) "Roll #${profile.rollNumber} • ${profile.branchEnum.shortLabel} Branch"
                else "${profile.branchEnum.label} • Anadkat Academy",
                trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ThemeModeIconButton(tint = androidx.compose.ui.graphics.Color.White)
                        AttendanceDonutRing(
                            percentage = attPct,
                            size = 66.dp,
                            trackColor = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.22f),
                            textColor = androidx.compose.ui.graphics.Color.White
                        )
                    }
                }
            )
        }

        if (showNotificationBanner) {
            item {
                NotificationPermissionBanner(
                    title = "Turn On Academy Alerts",
                    subtitle = "Get instant notifications for exam dates, attendance, fee reminders & teacher replies.",
                    onEnableClick = onRequestNotifPermission,
                    onOpenSettingsClick = onOpenNotifSettings
                )
            }
        }

        // 1. Quick Actions 2x2 Bento Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Quick Actions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    StudentQuickTile(
                        title = "Ask AI MIT Sir",
                        subtitle = "Instant step-by-step",
                        icon = Icons.Rounded.AutoAwesome,
                        badge = null,
                        primaryStyle = true,
                        onClick = onOpenAiDoubtSolver,
                        modifier = Modifier.weight(1f).testTag("home_quick_ai_tile")
                    )
                    StudentQuickTile(
                        title = "Ask Teacher",
                        subtitle = when {
                            unreadSolutionsCount > 0 -> "$unreadSolutionsCount new reply"
                            pendingDoubtsCount > 0 -> "$pendingDoubtsCount pending"
                            solvedDoubtsCount > 0 -> "$solvedDoubtsCount solved"
                            else -> "Photo, PDF or text"
                        },
                        icon = Icons.Rounded.QuestionAnswer,
                        badge = if (unreadSolutionsCount > 0) "$unreadSolutionsCount" else null,
                        primaryStyle = false,
                        onClick = onOpenAskTeacher,
                        modifier = Modifier.weight(1f).testTag("student_home_ask_teacher_card")
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    StudentQuickTile(
                        title = "Homework",
                        subtitle = if (pendingPdfCount > 0) "$pendingPdfCount PDF due" else "${homeworkList.size} assigned",
                        icon = Icons.Rounded.UploadFile,
                        badge = if (pendingPdfCount > 0) "$pendingPdfCount" else null,
                        primaryStyle = false,
                        onClick = onGoToHomework,
                        modifier = Modifier.weight(1f).testTag("home_quick_hw_tile")
                    )
                    StudentQuickTile(
                        title = "Pay Fees",
                        subtitle = if (pendingFee > 0L) "Due ${AcademyFormat.formatInr(pendingFee)}" else "All dues clear",
                        icon = Icons.Rounded.Payments,
                        badge = null,
                        primaryStyle = false,
                        onClick = onGoToFees,
                        modifier = Modifier.weight(1f).testTag("home_quick_fees_tile")
                    )
                }
                AcademyCard(
                    onClick = onOpenLectureQuizzes,
                    modifier = Modifier.fillMaxWidth().testTag("student_home_lecture_quiz_card")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (openQuizCount > 0) MaterialTheme.colorScheme.primary else AcademyTheme.semantic.goldContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Quiz,
                                contentDescription = "Lecture Quizzes",
                                tint = if (openQuizCount > 0) MaterialTheme.colorScheme.onPrimary else AcademyTheme.semantic.goldAccent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Lecture Quizzes", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                text = when {
                                    openQuizCount > 0 -> "$openQuizCount timed quiz${if (openQuizCount == 1) "" else "zes"} waiting • Leave-app lock"
                                    completedQuizCount > 0 -> "$completedQuizCount completed • View scores"
                                    else -> "Timed end-of-lecture exit checks"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (openQuizCount > 0) {
                            StatusPill(
                                text = "$openQuizCount LIVE",
                                color = AcademyTheme.semantic.goldAccent,
                                containerColor = AcademyTheme.semantic.goldContainer
                            )
                        } else {
                            Icon(Icons.Rounded.ChevronRight, contentDescription = "Open quizzes", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    StudentQuickTile(
                        title = "Checked Papers",
                        subtitle = if (pendingPracticeCount > 0) "$pendingPracticeCount practice due" else "AI practice loop",
                        icon = Icons.Rounded.FactCheck,
                        badge = if (pendingPracticeCount > 0) "$pendingPracticeCount" else null,
                        primaryStyle = false,
                        onClick = onOpenCheckedPapers,
                        modifier = Modifier.weight(1f).testTag("home_quick_checked_papers_tile")
                    )
                    StudentQuickTile(
                        title = "Home Tests",
                        subtitle = if (openOnlineTestCount > 0) "$openOnlineTestCount active now" else "Take tests remotely",
                        icon = Icons.Rounded.LaptopChromebook,
                        badge = if (openOnlineTestCount > 0) "$openOnlineTestCount" else null,
                        primaryStyle = false,
                        onClick = onOpenOnlineTests,
                        modifier = Modifier.weight(1f).testTag("home_quick_online_tests_tile")
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    StudentQuickTile(
                        title = "Performance",
                        subtitle = "Charts & HW misses",
                        icon = Icons.Rounded.AutoGraph,
                        badge = null,
                        primaryStyle = false,
                        onClick = onOpenPerformance,
                        modifier = Modifier.weight(1f).testTag("home_quick_performance_tile")
                    )
                    StudentQuickTile(
                        title = "Class Timetable",
                        subtitle = "View schedule",
                        icon = Icons.Rounded.Schedule,
                        badge = null,
                        primaryStyle = false,
                        onClick = onOpenClassTimetable,
                        modifier = Modifier.weight(1f).testTag("home_quick_timetable_tile")
                    )
                }
                AcademyCard(
                    onClick = onOpenApplyLeave,
                    modifier = Modifier.fillMaxWidth().testTag("home_apply_leave_card")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(AcademyTheme.semantic.infoContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EventBusy,
                                contentDescription = "Apply for Leave",
                                tint = AcademyTheme.semantic.info,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Apply for Leave", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                "Request advance leave & track approval status",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(Icons.Rounded.ChevronRight, contentDescription = "Open apply for leave", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        // 2. 4-Stat Academic Snapshot
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Your Snapshot", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    KpiMetricCard(
                        label = "Attendance",
                        value = if (attTotal > 0L) "$attPct%" else "—",
                        caption = if (attTotal > 0L) "$attPresent / $attTotal classes" else "No classes yet",
                        icon = Icons.Rounded.CalendarMonth,
                        accent = AcademyTheme.semantic.success,
                        accentContainer = AcademyTheme.semantic.successContainer,
                        modifier = Modifier.weight(1f).clickable(onClick = onGoToAttendance)
                    )
                    KpiMetricCard(
                        label = "Avg Score",
                        value = if (results.isEmpty()) "—" else "$avgScore%",
                        caption = "${results.size} test${if (results.size == 1) "" else "s"} graded",
                        icon = Icons.Rounded.AutoGraph,
                        accent = AcademyTheme.semantic.info,
                        accentContainer = AcademyTheme.semantic.infoContainer,
                        modifier = Modifier.weight(1f).clickable(onClick = onGoToResults).testTag("home_score_card")
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    KpiMetricCard(
                        label = "Fee Balance",
                        value = AcademyFormat.formatInr(pendingFee),
                        caption = student?.feeStatusEnum?.label ?: "Synced",
                        icon = Icons.Rounded.ReceiptLong,
                        accent = if (pendingFee > 0L) AcademyTheme.semantic.danger else AcademyTheme.semantic.success,
                        accentContainer = if (pendingFee > 0L) AcademyTheme.semantic.dangerContainer else AcademyTheme.semantic.successContainer,
                        modifier = Modifier.weight(1f).clickable(onClick = onGoToFees)
                    )
                    KpiMetricCard(
                        label = "Doubts",
                        value = "${solvedDoubtsCount + pendingDoubtsCount}",
                        caption = if (pendingDoubtsCount > 0) "$pendingDoubtsCount awaiting reply" else "$solvedDoubtsCount solved",
                        icon = Icons.Rounded.QuestionAnswer,
                        accent = AcademyTheme.semantic.goldAccent,
                        accentContainer = AcademyTheme.semantic.goldContainer,
                        modifier = Modifier.weight(1f).clickable(onClick = onOpenAskTeacher)
                    )
                }
            }
        }

        // 3. Batch Schedule & Subjects Card
        item {
            AcademyCard(modifier = Modifier.fillMaxWidth().testTag("student_timetable_card")) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(AcademyTheme.semantic.infoContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Schedule, "Class timetable", tint = AcademyTheme.semantic.info, modifier = Modifier.size(20.dp))
                            }
                            Column {
                                Text("My Batch Schedule", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "${profile.boardEnum.shortLabel} • Class ${profile.gradeInt}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        StatusPill(
                            profile.branchEnum.shortLabel,
                            AcademyTheme.semantic.goldAccent,
                            AcademyTheme.semantic.goldContainer
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = myBatch?.schedule?.takeIf { it.isNotBlank() }
                                    ?: "Mon–Sat • Regular ${profile.boardEnum.shortLabel} Class ${profile.gradeInt} Batch",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = myBatch?.subjects?.takeIf { it.isNotBlank() }
                                    ?.let { "Subjects: $it" }
                                    ?: "Check Alerts tab for extra classes or exam schedules.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // 4. Recent Homework Preview
        item {
            AcademyCard(onClick = onGoToHomework, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Recent Homework", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            "View all",
                            style = MaterialTheme.typography.labelMedium,
                            color = AcademyTheme.semantic.goldAccent,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (recentHomework.isEmpty()) {
                        Text(
                            "No homework posted for your batch yet. New worksheets and PDFs will appear here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        recentHomework.forEach { hw ->
                            val isSubmitted = hw.id in submittedHwIds
                            val isPdfDue = hw.submissionTypeEnum == SubmissionType.HOME_PDF_REQUIRED && !isSubmitted
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        hw.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        "${hw.subject}${if (hw.dueDate.isNotBlank()) " • Due ${AcademyFormat.formatDisplayDate(hw.dueDate)}" else ""}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                StatusPill(
                                    text = when {
                                        isSubmitted -> "Submitted"
                                        isPdfDue -> "PDF Due"
                                        else -> "Active"
                                    },
                                    color = if (isSubmitted) AcademyTheme.semantic.success else AcademyTheme.semantic.info,
                                    containerColor = if (isSubmitted) AcademyTheme.semantic.successContainer else AcademyTheme.semantic.infoContainer
                                )
                            }
                        }
                    }
                }
            }
        }

        // 5. Recent Test Results & Trend Sparkline
        item {
            AcademyCard(onClick = onGoToResults, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Test Progress", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            "Report Card",
                            style = MaterialTheme.typography.labelMedium,
                            color = AcademyTheme.semantic.goldAccent,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (recentResults.isEmpty()) {
                        Text(
                            "Your graded test marks and progress graph will appear here as soon as tests are published.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        if (trendPoints.size >= 2) {
                            ScoreTrendLineChart(percentages = trendPoints, chartHeight = 110.dp)
                        }
                        recentResults.forEach { res ->
                            val pct = res.percentage.roundToInt()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        res.testTitle.ifBlank { res.subject },
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        "${res.subject} • ${AcademyFormat.formatDisplayDate(res.examDate)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                StatusPill(
                                    text = "$pct%",
                                    color = if (pct >= 75) AcademyTheme.semantic.success else AcademyTheme.semantic.info,
                                    containerColor = if (pct >= 75) AcademyTheme.semantic.successContainer else AcademyTheme.semantic.infoContainer
                                )
                            }
                        }
                    }
                }
            }
        }

        // 6. Latest Exam Alert / All-Caught-Up Card
        item {
            AcademyCard(onClick = onGoToUpdates, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (latestUpdate != null) {
                        StatusPill(
                            latestUpdate.categoryEnum.label,
                            if (latestUpdate.important) AcademyTheme.semantic.danger else AcademyTheme.semantic.goldAccent,
                            if (latestUpdate.important) AcademyTheme.semantic.dangerContainer else AcademyTheme.semantic.goldContainer
                        )
                        Text(latestUpdate.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            latestUpdate.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.NotificationsActive, "Notices", tint = AcademyTheme.semantic.goldAccent)
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Exam Notices & Circulars", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    "You're all caught up. Tap to view announcements & profile.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(Icons.Rounded.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        // 7. Branch Contact Desk & Registered Profile Strip
        item {
            AcademyCard(onClick = onGoToProfile, modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(AcademyTheme.semantic.goldContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Phone, "Branch helpdesk", tint = AcademyTheme.semantic.goldAccent, modifier = Modifier.size(20.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("${profile.branchEnum.shortLabel} Branch Helpdesk", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            profile.branchEnum.phone,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            profile.branchEnum.timings,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(Icons.Rounded.ChevronRight, "Open profile", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun StudentQuickTile(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    badge: String?,
    primaryStyle: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .heightIn(min = 98.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = if (primaryStyle) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            if (primaryStyle) 1.5.dp else 1.dp,
            if (primaryStyle) MaterialTheme.colorScheme.primary else AcademyTheme.semantic.cardBorder
        ),
        shadowElevation = if (primaryStyle) 2.dp else 1.dp
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(
                            if (primaryStyle) MaterialTheme.colorScheme.primary
                            else AcademyTheme.semantic.infoContainer
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = if (primaryStyle) MaterialTheme.colorScheme.onPrimary else AcademyTheme.semantic.info,
                        modifier = Modifier.size(19.dp)
                    )
                }
                if (badge != null) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primary
                    ) {
                        Text(
                            text = badge,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (primaryStyle) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (primaryStyle) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun StudentAttendanceTab(
    student: StudentRecord?,
    attendance: List<AttendanceRecord>,
    modifier: Modifier = Modifier
) {
    var monthOffset by remember { mutableIntStateOf(0) }
    val cal = remember(monthOffset) {
        Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, monthOffset)
        }
    }
    val monthTitle = SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(cal.time)
    val yearMonthPrefix = SimpleDateFormat("yyyy-MM", Locale.US).format(cal.time)
    val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val firstDayOfWeek = cal.get(Calendar.DAY_OF_WEEK) - 1

    val byDate = remember(attendance) { attendance.associateBy { it.date } }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Attendance Calendar", style = MaterialTheme.typography.headlineLarge)
            Text(
                "${student?.attendancePresent ?: 0} present out of ${student?.attendanceTotal ?: 0} sessions (${student?.attendancePercent ?: 0}%)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            AcademyCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { monthOffset -= 1 }) { Icon(Icons.Rounded.ChevronLeft, "Previous month") }
                        Text(monthTitle, style = MaterialTheme.typography.titleMedium)
                        IconButton(onClick = { monthOffset += 1 }) { Icon(Icons.Rounded.ChevronRight, "Next month") }
                    }
                    Row(modifier = Modifier.fillMaxWidth()) {
                        listOf("S", "M", "T", "W", "T", "F", "S").forEach { d ->
                            Text(
                                d, modifier = Modifier.weight(1f),
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    val totalCells = firstDayOfWeek + daysInMonth
                    val rows = (totalCells + 6) / 7
                    for (r in 0 until rows) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            for (c in 0 until 7) {
                                val cell = r * 7 + c
                                val day = cell - firstDayOfWeek + 1
                                if (day in 1..daysInMonth) {
                                    val iso = String.format(Locale.US, "%s-%02d", yearMonthPrefix, day)
                                    val rec = byDate[iso]
                                    val bg = when (rec?.statusEnum) {
                                        AttendanceStatus.PRESENT -> AcademyTheme.semantic.successContainer
                                        AttendanceStatus.ABSENT -> AcademyTheme.semantic.dangerContainer
                                        AttendanceStatus.LATE -> AcademyTheme.semantic.warningContainer
                                        null -> Color.Transparent
                                    }
                                    val fg = when (rec?.statusEnum) {
                                        AttendanceStatus.PRESENT -> AcademyTheme.semantic.success
                                        AttendanceStatus.ABSENT -> AcademyTheme.semantic.danger
                                        AttendanceStatus.LATE -> AcademyTheme.semantic.warning
                                        null -> MaterialTheme.colorScheme.onSurface
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .padding(3.dp)
                                            .clip(CircleShape)
                                            .background(bg),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            "$day",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                color = fg,
                                                fontWeight = if (rec != null) FontWeight.Bold else FontWeight.Normal
                                            )
                                        )
                                    }
                                } else {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }

        if (attendance.isEmpty()) {
            item {
                EmptyStateView(
                    title = "No attendance marked yet",
                    subtitle = "Your daily presence, late marks, and absences will appear here in real time.",
                    icon = Icons.Rounded.CalendarMonth
                )
            }
        } else {
            items(attendance.sortedByDescending { it.date }, key = { it.id }) { rec ->
                val color = when (rec.statusEnum) {
                    AttendanceStatus.PRESENT -> AcademyTheme.semantic.success
                    AttendanceStatus.ABSENT -> AcademyTheme.semantic.danger
                    AttendanceStatus.LATE -> AcademyTheme.semantic.warning
                }
                val bg = when (rec.statusEnum) {
                    AttendanceStatus.PRESENT -> AcademyTheme.semantic.successContainer
                    AttendanceStatus.ABSENT -> AcademyTheme.semantic.dangerContainer
                    AttendanceStatus.LATE -> AcademyTheme.semantic.warningContainer
                }
                AcademyCard(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(AcademyFormat.formatDisplayDate(rec.date), style = MaterialTheme.typography.titleSmall)
                            Text(rec.subject.ifBlank { "Class Session" }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        StatusPill(rec.statusEnum.label, color, bg)
                    }
                }
            }
        }
    }
}

@Composable
private fun StudentHomeworkAndResultsTab(
    subTab: Int,
    onSubTabChange: (Int) -> Unit,
    studentName: String,
    student: StudentRecord?,
    homeworkList: List<HomeworkAssignment>,
    submissions: List<HomeworkSubmission>,
    results: List<TestResult>,
    onSubmitPdf: (HomeworkAssignment) -> Unit,
    onOpenAskTeacher: () -> Unit,
    onOpenHwAttachment: (HomeworkAssignment) -> Unit,
    onOpenOwnPdf: (HomeworkSubmission) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Homework & Results", style = MaterialTheme.typography.headlineLarge)
                OutlinedButton(
                    onClick = onOpenAskTeacher,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("study_tab_ask_teacher_btn")
                ) {
                    Icon(Icons.Rounded.QuestionAnswer, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Ask Teacher", maxLines = 1)
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = subTab == 0, onClick = { onSubTabChange(0) }, label = { Text("Homework (${homeworkList.size})") })
                FilterChip(selected = subTab == 1, onClick = { onSubTabChange(1) }, label = { Text("Test Results (${results.size})") })
            }
        }

        if (subTab == 0) {
            if (homeworkList.isEmpty()) {
                item {
                    EmptyStateView(
                        title = "No homework assigned yet",
                        subtitle = "Worksheets, photos, and PDF homework from your teachers will appear here.",
                        icon = Icons.Rounded.Assignment
                    )
                }
            } else {
                items(homeworkList, key = { it.id }) { hw ->
                    val mySub = submissions.firstOrNull { it.homeworkId == hw.id }
                    AcademyCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(hw.title, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "${hw.subject} • Due ${AcademyFormat.formatDisplayDate(hw.dueDate)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                StatusPill(
                                    hw.submissionTypeEnum.label,
                                    if (hw.submissionTypeEnum == SubmissionType.HOME_PDF_REQUIRED) AcademyTheme.semantic.danger else AcademyTheme.semantic.info,
                                    if (hw.submissionTypeEnum == SubmissionType.HOME_PDF_REQUIRED) AcademyTheme.semantic.dangerContainer else AcademyTheme.semantic.infoContainer
                                )
                            }
                            Text(hw.instructions, style = MaterialTheme.typography.bodySmall)

                            if (hw.hasEmbeddedAttachment) {
                                AttachmentPreviewChip(
                                    fileName = hw.attachmentName,
                                    mimeType = hw.attachmentMimeType,
                                    sizeLabel = AcademyFormat.formatFileSize(hw.attachmentSizeBytes),
                                    onClick = { onOpenHwAttachment(hw) }
                                )
                            }
                            if (hw.externalLinkUrl.isNotBlank()) {
                                OutlinedButton(onClick = {
                                    try { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(hw.externalLinkUrl))) }
                                    catch (_: Exception) { Toast.makeText(context, "Unable to open link", Toast.LENGTH_SHORT).show() }
                                }) { Text("Open Teacher Resource Link") }
                            }

                            if (mySub != null) {
                                val stColor = when (mySub.statusEnum) {
                                    SubmissionStatus.REVIEWED -> AcademyTheme.semantic.success
                                    SubmissionStatus.NEEDS_REVISION -> AcademyTheme.semantic.danger
                                    SubmissionStatus.SUBMITTED -> AcademyTheme.semantic.warning
                                }
                                val stBg = when (mySub.statusEnum) {
                                    SubmissionStatus.REVIEWED -> AcademyTheme.semantic.successContainer
                                    SubmissionStatus.NEEDS_REVISION -> AcademyTheme.semantic.dangerContainer
                                    SubmissionStatus.SUBMITTED -> AcademyTheme.semantic.warningContainer
                                }
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = stBg.copy(alpha = 0.65f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("Your PDF Submission", style = MaterialTheme.typography.labelMedium)
                                            StatusPill(mySub.statusEnum.label, stColor, stBg)
                                        }
                                        if (mySub.hasEmbeddedPdf) {
                                            TextButton(onClick = { onOpenOwnPdf(mySub) }) {
                                                Icon(Icons.Rounded.Description, null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text(mySub.fileName)
                                            }
                                        }
                                        if (mySub.teacherFeedback.isNotBlank()) {
                                            Text("Teacher feedback: ${mySub.teacherFeedback}", style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                            }

                            if (hw.submissionTypeEnum != SubmissionType.NOTEBOOK_ONLY) {
                                Button(
                                    onClick = { onSubmitPdf(hw) },
                                    modifier = Modifier.fillMaxWidth().testTag("submit_pdf_hw_btn")
                                ) {
                                    Icon(Icons.Rounded.UploadFile, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(if (mySub == null) "Upload PDF Homework" else "Resubmit Updated PDF")
                                }
                            }
                        }
                    }
                }
            }
        } else {
            if (results.isEmpty()) {
                item {
                    EmptyStateView(
                        title = "No test results yet",
                        subtitle = "Your unit test and board mock scores with progress graphs will show up here.",
                        icon = Icons.Rounded.AutoGraph
                    )
                }
            } else {
                val ordered = results.sortedBy { it.examDate }
                item {
                    AcademyCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Performance Trend", style = MaterialTheme.typography.titleMedium)
                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            PdfReportHelper.shareReportCardPdf(
                                                context = context,
                                                studentName = studentName,
                                                student = student,
                                                results = results
                                            ).onFailure {
                                                Toast.makeText(context, "Could not generate report card PDF", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("student_share_report_pdf_btn")
                                ) {
                                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Report PDF")
                                }
                            }
                            ScoreTrendLineChart(
                                percentages = ordered.takeLast(6).map { it.subject.take(5) to it.percentage }
                            )
                        }
                    }
                }
                items(ordered.reversed(), key = { it.id }) { res ->
                    AcademyCard(modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(res.testTitle, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${res.subject} • ${AcademyFormat.formatDisplayDate(res.examDate)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (res.remarks.isNotBlank()) {
                                    Text("Faculty remark: ${res.remarks}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("${res.marksObtained.toInt()}/${res.maxMarks.toInt()}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                StatusPill("${res.percentage.toInt()}% • ${res.gradeLabel}", AcademyTheme.semantic.success, AcademyTheme.semantic.successContainer)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudentFeesTab(
    profile: UserProfile,
    student: StudentRecord?,
    payments: List<FeePayment>,
    installments: List<com.example.data.FeeInstallment> = emptyList(),
    onlineLogs: List<com.example.data.OnlinePaymentLog>,
    razorpayConfig: com.example.util.RazorpayPublicConfig,
    onSubmitVerifiedPayment: (
        student: StudentRecord,
        paymentId: String,
        orderId: String,
        amountInr: Long,
        installmentLabel: String,
        method: String,
        onDone: (Result<Unit>) -> Unit
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val total = student?.totalAnnualFee ?: 0L
    val paid = student?.paidFee ?: 0L
    val pending = student?.pendingFee ?: 0L
    val status = student?.feeStatusEnum ?: FeeStatus.PENDING

    var selectedPayAmount by remember(pending) { mutableStateOf(if (pending > 0L) pending.toString() else "") }
    var installmentLabel by remember { mutableStateOf("Tuition Installment") }
    var checkoutBusy by remember { mutableStateOf(false) }
    var checkoutStatus by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
    var activeOrderAmount by remember { mutableStateOf(0L) }
    var activeOrderId by remember { mutableStateOf("") }

    DisposableEffect(razorpayConfig.webAppUrl, student?.id, installmentLabel) {
        com.example.util.RazorpayCheckoutBus.setListener { event ->
            val st = student ?: return@setListener
            when (event) {
                is com.example.util.RazorpayCheckoutCallbackEvent.Success -> {
                    val ordId = event.orderId.ifBlank { activeOrderId }
                    val amt = activeOrderAmount.coerceAtLeast(1L)
                    checkoutBusy = true
                    checkoutStatus = true to "Verifying payment with Razorpay…"
                    scope.launch {
                        com.example.util.RazorpayFeeHelper.verifyPayment(
                            webAppUrl = razorpayConfig.webAppUrl,
                            orderId = ordId,
                            paymentId = event.paymentId,
                            signature = event.signature,
                            expectedAmountInr = amt
                        ).onSuccess { verified ->
                            onSubmitVerifiedPayment(
                                st,
                                verified.paymentId,
                                verified.orderId,
                                verified.amountInr,
                                installmentLabel.trim().ifBlank { "Online Tuition Fee" },
                                verified.method
                            ) { logRes ->
                                checkoutBusy = false
                                checkoutStatus = if (logRes.isSuccess) {
                                    true to "Paid ₹${verified.amountInr} (${verified.paymentId})! Waiting for official receipt."
                                } else {
                                    false to "Payment received (${verified.paymentId}) — please show this ID to admin."
                                }
                            }
                        }.onFailure { err ->
                            checkoutBusy = false
                            checkoutStatus = false to (err.message ?: "Signature verification failed for ${event.paymentId}.")
                        }
                    }
                }
                is com.example.util.RazorpayCheckoutCallbackEvent.Error -> {
                    checkoutBusy = false
                    checkoutStatus = false to event.description
                }
            }
        }
        onDispose { com.example.util.RazorpayCheckoutBus.setListener(null) }
    }

    val pendingOnlineLogs = remember(onlineLogs) { onlineLogs.filter { it.isPending } }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Fees & Receipts", style = MaterialTheme.typography.headlineLarge)
        }
        item {
            AcademyCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Annual Tuition Ledger", style = MaterialTheme.typography.titleMedium)
                        StatusPill(
                            status.label,
                            when (status) {
                                FeeStatus.PAID -> AcademyTheme.semantic.success
                                FeeStatus.PARTIAL -> AcademyTheme.semantic.warning
                                FeeStatus.PENDING -> AcademyTheme.semantic.danger
                            },
                            when (status) {
                                FeeStatus.PAID -> AcademyTheme.semantic.successContainer
                                FeeStatus.PARTIAL -> AcademyTheme.semantic.warningContainer
                                FeeStatus.PENDING -> AcademyTheme.semantic.dangerContainer
                            }
                        )
                    }
                    FeeCollectionProgressBar(collected = paid, total = total)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("Paid", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(AcademyFormat.formatInr(paid), style = MaterialTheme.typography.titleMedium, color = AcademyTheme.semantic.success)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Balance Due", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(AcademyFormat.formatInr(pending), style = MaterialTheme.typography.titleMedium, color = AcademyTheme.semantic.danger)
                        }
                    }
                }
            }
        }
        if (student != null && pending > 0L) {
            item {
                AcademyCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Pay Fees Online (Razorpay)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            if (razorpayConfig.isConfigured) {
                                StatusPill(
                                    text = if (razorpayConfig.mode == "live") "LIVE" else "TEST MODE",
                                    color = if (razorpayConfig.mode == "live") AcademyTheme.semantic.success else AcademyTheme.semantic.warning,
                                    containerColor = if (razorpayConfig.mode == "live") AcademyTheme.semantic.successContainer else AcademyTheme.semantic.warningContainer
                                )
                            }
                        }
                        if (!razorpayConfig.isConfigured) {
                            Text(
                                "Online fee checkout is being configured by the academy admin. Check back soon or pay at the branch desk.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = selectedPayAmount == pending.toString(),
                                    onClick = { selectedPayAmount = pending.toString() },
                                    label = { Text("Full (${AcademyFormat.formatInr(pending)})") },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                                listOf(2000L, 5000L, 10000L).filter { it < pending }.forEach { preset ->
                                    FilterChip(
                                        selected = selectedPayAmount == preset.toString(),
                                        onClick = { selectedPayAmount = preset.toString() },
                                        label = { Text(AcademyFormat.formatInr(preset)) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(
                                    value = selectedPayAmount,
                                    onValueChange = { selectedPayAmount = it.filter(Char::isDigit).take(6) },
                                    label = { Text("Amount (₹)") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(0.9f)
                                )
                                OutlinedTextField(
                                    value = installmentLabel,
                                    onValueChange = { installmentLabel = it.take(60) },
                                    label = { Text("Note / Term") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1.1f)
                                )
                            }
                            val parsedAmount = selectedPayAmount.toLongOrNull() ?: 0L
                            Button(
                                onClick = {
                                    val activity = context as? android.app.Activity
                                    if (activity == null) {
                                        checkoutStatus = false to "Unable to open checkout from this screen."
                                        return@Button
                                    }
                                    if (parsedAmount !in 1L..500_000L) {
                                        checkoutStatus = false to "Enter an amount between ₹1 and ₹5,00,000."
                                        return@Button
                                    }
                                    checkoutBusy = true
                                    checkoutStatus = true to "Creating secure Razorpay order…"
                                    activeOrderAmount = parsedAmount
                                    scope.launch {
                                        com.example.util.RazorpayFeeHelper.createOrder(
                                            webAppUrl = razorpayConfig.webAppUrl,
                                            amountInr = parsedAmount,
                                            studentId = student.id,
                                            studentOwnerUid = profile.uid,
                                            studentName = student.fullName,
                                            installmentLabel = installmentLabel.trim().ifBlank { "Online Tuition Fee" }
                                        ).onSuccess { order ->
                                            activeOrderId = order.orderId
                                            com.example.util.RazorpayFeeHelper.openCheckout(
                                                activity = activity,
                                                order = order,
                                                studentName = student.fullName,
                                                studentEmail = profile.email,
                                                studentPhone = student.studentPhone.ifBlank { student.parentPhone },
                                                installmentLabel = installmentLabel.trim().ifBlank { "Online Tuition Fee" }
                                            ).onFailure { err ->
                                                checkoutBusy = false
                                                checkoutStatus = false to (err.message ?: "Could not launch Razorpay checkout.")
                                            }
                                        }.onFailure { err ->
                                            checkoutBusy = false
                                            checkoutStatus = false to (err.message ?: "Could not create Razorpay order.")
                                        }
                                    }
                                },
                                enabled = !checkoutBusy && parsedAmount in 1L..500_000L,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("student_pay_razorpay_btn")
                            ) {
                                if (checkoutBusy) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Processing…")
                                } else {
                                    Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Pay ${if (parsedAmount > 0L) AcademyFormat.formatInr(parsedAmount) else ""} via UPI / Card")
                                }
                            }
                            checkoutStatus?.let { (ok, msg) ->
                                Text(
                                    text = msg,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (ok) AcademyTheme.semantic.success else MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
        if (pendingOnlineLogs.isNotEmpty()) {
            item {
                Text("Awaiting Receipt Confirmation", style = MaterialTheme.typography.titleMedium)
            }
            items(pendingOnlineLogs, key = { it.paymentId }) { log ->
                AcademyCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(log.installmentLabel, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${log.paymentId} • ${log.method.uppercase()}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                AcademyFormat.formatInr(log.amountInr),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            StatusPill(
                                text = "Verifying",
                                color = AcademyTheme.semantic.warning,
                                containerColor = AcademyTheme.semantic.warningContainer
                            )
                        }
                    }
                }
            }
        }
        if (installments.isNotEmpty()) {
            item {
                Text("Installment Schedule", style = MaterialTheme.typography.titleMedium)
            }
            items(installments, key = { it.id }) { inst ->
                val pillColor = when {
                    inst.isPaid -> AcademyTheme.semantic.success
                    inst.isOverdueNow -> AcademyTheme.semantic.danger
                    inst.isDueSoon -> AcademyTheme.semantic.warning
                    else -> AcademyTheme.semantic.info
                }
                val pillBg = when {
                    inst.isPaid -> AcademyTheme.semantic.successContainer
                    inst.isOverdueNow -> AcademyTheme.semantic.dangerContainer
                    inst.isDueSoon -> AcademyTheme.semantic.warningContainer
                    else -> AcademyTheme.semantic.infoContainer
                }
                val pillText = when {
                    inst.isPaid -> "Paid"
                    inst.isOverdueNow -> "Overdue"
                    inst.isDueSoon -> "Due Soon"
                    else -> "Upcoming"
                }
                AcademyCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(inst.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                "Due ${AcademyFormat.formatDisplayDate(inst.dueDate)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(AcademyFormat.formatInr(inst.amountInr), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            StatusPill(pillText, pillColor, pillBg)
                        }
                    }
                }
            }
        }
        item {
            Text("Payment Receipts", style = MaterialTheme.typography.titleMedium)
        }
        if (payments.isEmpty()) {
            item {
                EmptyStateView(
                    title = "No payment receipts yet",
                    subtitle = "Once the academy records your tuition installment, your official receipt appears here.",
                    icon = Icons.Rounded.ReceiptLong
                )
            }
        } else {
            items(payments.sortedByDescending { it.paidAt?.seconds ?: 0L }, key = { it.id }) { p ->
                AcademyCard(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(p.installmentLabel, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${p.receiptNumber} • ${p.paymentModeEnum.label} • ${AcademyFormat.formatTimestamp(p.paidAt)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (p.notes.isNotBlank()) {
                                Text(p.notes, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                AcademyFormat.formatInr(p.amountInr),
                                style = MaterialTheme.typography.titleMedium,
                                color = AcademyTheme.semantic.success,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(
                                onClick = {
                                    scope.launch {
                                        PdfReportHelper.shareFeeReceiptPdf(context, student, p)
                                            .onFailure {
                                                Toast.makeText(context, "Could not generate receipt PDF", Toast.LENGTH_SHORT).show()
                                            }
                                    }
                                },
                                modifier = Modifier.testTag("student_share_receipt_${p.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = "Share fee receipt PDF",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudentUpdatesAndProfileTab(
    subTab: Int,
    onSubTabChange: (Int) -> Unit,
    profile: UserProfile,
    batches: List<AcademyBatch>,
    updates: List<ExamUpdate>,
    personalAlerts: List<PushNotificationAlert>,
    profileBusy: Boolean,
    onToggleAlerts: (Boolean) -> Unit,
    onSaveProfile: (
        fullName: String,
        studentPhone: String,
        parentPhone: String,
        parentName: String,
        address: String,
        board: AcademicBoard,
        grade: Int,
        stream: AcademicStream,
        branch: AcademyBranch,
        rollNumber: String,
        batchId: String
    ) -> Unit,
    onOpenAbout: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    @Suppress("DEPRECATION")
    val clipboardManager = LocalClipboardManager.current

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Updates & Profile",
                    style = MaterialTheme.typography.headlineMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onOpenAbout,
                        modifier = Modifier.testTag("student_about_icon_button")
                    ) {
                        Icon(Icons.Rounded.Info, "About Anadkat Academy")
                    }
                    ThemeModeIconButton()
                    IconButton(
                        onClick = onSignOut,
                        modifier = Modifier.testTag("student_sign_out_icon_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, "Sign out")
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = subTab == 0, onClick = { onSubTabChange(0) }, label = { Text("Exam Updates") })
                FilterChip(selected = subTab == 1, onClick = { onSubTabChange(1) }, label = { Text("My Profile") })
            }
        }

        if (subTab == 0) {
            item {
                AcademyCard(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Device Exam, Fee & Attendance Alerts", style = MaterialTheme.typography.titleSmall)
                            Text("Get instant tray alerts for exam dates, fee dues, and attendance.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = profile.alertsEnabled,
                            onCheckedChange = onToggleAlerts,
                            modifier = Modifier.testTag("updates_alerts_switch")
                        )
                    }
                }
            }
            if (personalAlerts.isNotEmpty()) {
                item {
                    Text(
                        text = "Personal Fee & Attendance Alerts",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                items(personalAlerts, key = { "push_${it.id}" }) { alert ->
                    val isFee = alert.typeEnum == PushAlertType.FEE_REMINDER
                    val pillColor = if (isFee) AcademyTheme.semantic.warning else AcademyTheme.semantic.danger
                    val pillBg = if (isFee) AcademyTheme.semantic.warningContainer else AcademyTheme.semantic.dangerContainer
                    AcademyCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                StatusPill(alert.typeEnum.label, pillColor, pillBg)
                                Text(AcademyFormat.formatTimestamp(alert.createdAt), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(alert.title, style = MaterialTheme.typography.titleMedium)
                            Text(alert.message, style = MaterialTheme.typography.bodySmall)
                            if (alert.senderName.isNotBlank()) {
                                Text(
                                    "From ${alert.senderName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
            if (updates.isNotEmpty() && personalAlerts.isNotEmpty()) {
                item {
                    Text(
                        text = "Exam & Batch Updates",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (updates.isEmpty() && personalAlerts.isEmpty()) {
                item {
                    EmptyStateView(
                        title = "You're all caught up",
                        subtitle = "Exam schedules, fee reminders, and attendance alerts will appear live here.",
                        icon = Icons.Rounded.NotificationsActive
                    )
                }
            } else {
                items(updates, key = { it.id }) { upd ->
                    AcademyCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                StatusPill(
                                    upd.categoryEnum.label,
                                    if (upd.important) AcademyTheme.semantic.danger else AcademyTheme.semantic.info,
                                    if (upd.important) AcademyTheme.semantic.dangerContainer else AcademyTheme.semantic.infoContainer
                                )
                                Text(AcademyFormat.formatTimestamp(upd.createdAt), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(upd.title, style = MaterialTheme.typography.titleMedium)
                            Text(upd.message, style = MaterialTheme.typography.bodySmall)
                            if (upd.examDate.isNotBlank()) {
                                Text("Exam / Due Date: ${AcademyFormat.formatDisplayDate(upd.examDate)}", style = MaterialTheme.typography.labelSmall, color = AcademyTheme.semantic.goldAccent)
                            }
                        }
                    }
                }
            }
        } else {
            item {
                val hasPerm = ExamNotificationHelper.hasNotificationPermission(context)
                val fcmActive = profile.alertsEnabled && hasPerm
                val batchTopic = remember(profile.branch, profile.board, profile.grade) {
                    FcmTokenManager.batchTopic(profile.branchEnum, profile.boardEnum, profile.gradeInt)
                }
                AcademyCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("FCM Push Notifications", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Exam alerts, fee reminders & attendance notices",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusPill(
                                text = if (fcmActive) "Active" else if (!profile.alertsEnabled) "Paused" else "Permission Off",
                                color = if (fcmActive) AcademyTheme.semantic.success else AcademyTheme.semantic.warning,
                                containerColor = if (fcmActive) AcademyTheme.semantic.successContainer else AcademyTheme.semantic.warningContainer
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Subscribed Batch Topic", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(batchTopic, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                            }
                            Switch(
                                checked = profile.alertsEnabled,
                                onCheckedChange = onToggleAlerts,
                                modifier = Modifier.testTag("profile_fcm_alerts_switch")
                            )
                        }
                        Button(
                            onClick = {
                                val sent = ExamNotificationHelper.sendTestNotification(context, isTeacher = false)
                                if (sent) {
                                    Toast.makeText(context, "Test alert sent to your status bar!", Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, "Enable notification permission first.", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("student_test_notification_btn")
                        ) {
                            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Send Test Notification")
                        }
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    FcmTokenManager.fetchToken()
                                        .onSuccess { token ->
                                            clipboardManager.setText(AnnotatedString(token))
                                            Toast.makeText(context, "FCM token copied for Firebase Console testing", Toast.LENGTH_SHORT).show()
                                        }
                                        .onFailure {
                                            Toast.makeText(context, "Could not fetch FCM token on this device", Toast.LENGTH_SHORT).show()
                                        }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("copy_fcm_token_btn")
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Copy FCM Token")
                        }
                    }
                }
            }
            item {
                val themeController = LocalThemeController.current
                AcademyCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Dark Mode", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = if (themeController.isDark) "Deep petrol teal night theme active" else "Bright sage & white day theme active",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = themeController.isDark,
                            onCheckedChange = themeController.onSetDark,
                            modifier = Modifier.testTag("profile_dark_mode_switch")
                        )
                    }
                }
            }
            item {
                AcademyCard(
                    onClick = onOpenAbout,
                    modifier = Modifier.fillMaxWidth().testTag("profile_about_academy_card")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = AcademyTheme.semantic.goldAccent,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("About MIT Sir's Anadkat Academy", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "Founded 2010 • Timings, boards, campus address & contact",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = "Open About",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            item {
                var fullName by remember(profile) { mutableStateOf(profile.displayName) }
                var studentPhone by remember(profile) { mutableStateOf(profile.studentPhone) }
                var parentPhone by remember(profile) { mutableStateOf(profile.parentPhone) }
                var address by remember(profile) { mutableStateOf(profile.address) }
                var rollNumber by remember(profile) { mutableStateOf(profile.rollNumber) }
                var branch by remember(profile) { mutableStateOf(profile.branchEnum) }
                var board by remember(profile) { mutableStateOf(profile.boardEnum) }
                var grade by remember(profile) { mutableIntStateOf(profile.gradeInt) }
                var stream by remember(profile) { mutableStateOf(profile.streamEnum) }
                var error by remember { mutableStateOf<String?>(null) }

                val availableStreams = remember(grade) { AcademicStream.availableForGrade(grade) }
                if (stream !in availableStreams) stream = availableStreams.first()
                val matchedBatch = batches.firstOrNull {
                    it.branchEnum == branch && it.boardEnum == board && it.gradeInt == grade && it.streamEnum == stream
                }

                AcademyCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Student Details (All Required)", style = MaterialTheme.typography.titleMedium)
                        OutlinedTextField(
                            value = fullName, onValueChange = { fullName = it; error = null },
                            label = { Text("Full Name *") }, leadingIcon = { Icon(Icons.Rounded.Person, null) },
                            singleLine = true, keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = studentPhone, onValueChange = { studentPhone = it; error = null },
                            label = { Text("Student Mobile Number *") }, leadingIcon = { Icon(Icons.Rounded.Phone, null) },
                            singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = parentPhone, onValueChange = { parentPhone = it; error = null },
                            label = { Text("Parent Mobile Number *") }, leadingIcon = { Icon(Icons.Rounded.Phone, null) },
                            singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = address, onValueChange = { address = it; error = null },
                            label = { Text("Full Residential Address *") }, leadingIcon = { Icon(Icons.Rounded.Home, null) },
                            minLines = 2, maxLines = 4, modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = rollNumber, onValueChange = { rollNumber = it },
                            label = { Text("Roll Number") }, singleLine = true, modifier = Modifier.fillMaxWidth()
                        )
                        Text("Branch *", style = MaterialTheme.typography.labelLarge)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            AcademyBranch.entries.forEach { br ->
                                FilterChip(selected = branch == br, onClick = { branch = br }, label = { Text(br.shortLabel) })
                            }
                        }
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            AcademicBoard.entries.forEach { b ->
                                FilterChip(selected = board == b, onClick = { board = b }, label = { Text(b.shortLabel) })
                            }
                        }
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            (6..12).forEach { g ->
                                FilterChip(selected = grade == g, onClick = { grade = g }, label = { Text("${g}th") })
                            }
                        }
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            availableStreams.forEach { s ->
                                FilterChip(selected = stream == s, onClick = { stream = s }, label = { Text(s.label) })
                            }
                        }
                        if (matchedBatch != null) {
                            Text(
                                text = "Batch: ${matchedBatch.name}",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = AcademyTheme.semantic.goldAccent
                            )
                        }
                        if (error != null) ErrorNoticeCard(error!!)
                        Button(
                            onClick = {
                                when {
                                    fullName.trim().length < 2 -> error = "Enter your full name."
                                    !AcademyFormat.isValidPhone(studentPhone) -> error = "Enter valid 10-digit student mobile."
                                    !AcademyFormat.isValidPhone(parentPhone) -> error = "Enter valid 10-digit parent mobile."
                                    address.trim().length < 10 -> error = "Enter full residential address."
                                    else -> onSaveProfile(
                                        fullName, studentPhone, parentPhone, "", address,
                                        board, grade, stream, branch, rollNumber, matchedBatch?.id ?: ""
                                    )
                                }
                            },
                            enabled = !profileBusy,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (profileBusy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                            else Text("Save Profile Changes")
                        }
                        OutlinedButton(
                            onClick = onSignOut,
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = AcademyTheme.semantic.danger
                            ),
                            border = BorderStroke(1.dp, AcademyTheme.semantic.danger.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("student_profile_sign_out_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Sign Out")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SubmitHomeworkPdfDialog(
    homework: HomeworkAssignment,
    busy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (pdfFile: PreparedUploadFile?, externalLink: String, note: String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var preparedPdf by remember { mutableStateOf<PreparedUploadFile?>(null) }
    var processing by remember { mutableStateOf(false) }
    var externalLink by remember { mutableStateOf("") }
    var studentNote by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    val pdfPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                processing = true
                error = null
                MediaFileHelper.preparePdfFromUri(context, uri)
                    .onSuccess { preparedPdf = it }
                    .onFailure { error = it.message ?: "Could not load PDF file." }
                processing = false
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("Submit Homework PDF", style = MaterialTheme.typography.headlineSmall)
                Text(homework.title, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "Select your completed homework as a PDF file (max 2 MB for direct upload, or paste a Google Drive PDF link for larger scans).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(
                    onClick = { pdfPicker.launch(arrayOf("application/pdf")) },
                    enabled = !processing,
                    modifier = Modifier.fillMaxWidth().testTag("choose_student_pdf_btn")
                ) {
                    Icon(Icons.Rounded.Description, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (preparedPdf == null) "Choose PDF from Device" else "Change PDF File")
                }
                if (processing) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Validating PDF...", style = MaterialTheme.typography.bodySmall)
                    }
                } else if (preparedPdf != null) {
                    AttachmentPreviewChip(
                        fileName = preparedPdf!!.fileName,
                        mimeType = preparedPdf!!.mimeType,
                        sizeLabel = AcademyFormat.formatFileSize(preparedPdf!!.sizeBytes),
                        onClick = { preparedPdf = null }
                    )
                }
                OutlinedTextField(
                    value = externalLink, onValueChange = { externalLink = it; error = null },
                    label = { Text("Or Paste Drive PDF Link") },
                    leadingIcon = { Icon(Icons.Rounded.AttachFile, null) },
                    singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = studentNote, onValueChange = { studentNote = it },
                    label = { Text("Note for Teacher (Optional)") },
                    minLines = 2, maxLines = 3, modifier = Modifier.fillMaxWidth()
                )
                if (error != null) ErrorNoticeCard(error!!)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (preparedPdf == null && externalLink.isBlank()) {
                        error = "Please select a PDF file or provide a Drive PDF link."
                    } else {
                        onSubmit(preparedPdf, externalLink, studentNote)
                    }
                },
                enabled = !busy && !processing,
                modifier = Modifier.testTag("confirm_submit_pdf_btn")
            ) {
                if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                else Text("Submit PDF")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
