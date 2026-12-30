package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.layout.layout
import androidx.compose.ui.zIndex
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Assignment
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AcademyFormat
import com.example.data.AcademicStream
import com.example.data.AttendanceRecord
import com.example.data.AttendanceStatus
import com.example.data.CheckedPaper
import com.example.data.DayOfWeekSlot
import com.example.data.ExamUpdate
import com.example.data.FeePayment
import com.example.data.HomeworkAssignment
import com.example.data.HomeworkSubmission
import com.example.data.LeaveRequest
import com.example.data.LeaveStatus
import com.example.data.PushAlertType
import com.example.data.PushNotificationAlert
import com.example.data.StudentRecord
import com.example.data.TestResult
import com.example.data.TimetableSlot
import com.example.data.UiState
import com.example.data.UserProfile
import androidx.compose.foundation.lazy.LazyRow
import com.example.ui.components.AcademyCard
import com.example.ui.components.AcademyFloatingDock
import com.example.ui.components.AcademyGrid12
import com.example.ui.components.AcademyHeroBanner
import com.example.ui.components.AcademyModernRail
import com.example.ui.components.AttendanceDonutRing
import com.example.ui.components.DynamicReveal
import com.example.ui.components.DynamicStatStrip
import com.example.ui.components.ErrorNoticeCard
import com.example.ui.components.FloatingDockItem
import com.example.ui.components.Grid12ItemScope
import com.example.ui.components.HubGroupCard
import com.example.ui.components.HubRowDivider
import com.example.ui.components.HubRowItem
import com.example.ui.components.HubSectionHeader
import com.example.ui.components.HubSubScreenBackBar
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.ScrollProgressBar
import com.example.ui.components.StatMetricItem
import com.example.ui.components.StatusPill
import com.example.ui.components.TimetableCarouselCard
import com.example.ui.components.scrollLinkedHero
import com.example.ui.components.academyGlassDialogContainerColor
import com.example.ui.components.academyGlassFilterChipBorder
import com.example.ui.components.academyGlassFilterChipColors
import com.example.ui.theme.AcademicAmberBright
import com.example.ui.theme.AcademyNavyDeep
import com.example.ui.theme.AcademyTheme
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalThemeController
import com.example.ui.theme.ThemeModeIconButton
import com.example.viewmodel.ParentViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private enum class ParentTab {
    HOME,
    ACADEMICS,
    FINANCE,
    MORE
}

private fun parentTodaySlot(): DayOfWeekSlot = when (Calendar.getInstance().get(Calendar.DAY_OF_WEEK)) {
    Calendar.MONDAY -> DayOfWeekSlot.MON
    Calendar.TUESDAY -> DayOfWeekSlot.TUE
    Calendar.WEDNESDAY -> DayOfWeekSlot.WED
    Calendar.THURSDAY -> DayOfWeekSlot.THU
    Calendar.FRIDAY -> DayOfWeekSlot.FRI
    Calendar.SATURDAY -> DayOfWeekSlot.SAT
    else -> DayOfWeekSlot.SUN
}

private fun TimetableSlot.matchesChild(child: StudentRecord): Boolean {
    if (branchEnum != child.branchEnum) return false
    if (boardEnum != child.boardEnum) return false
    if (gradeInt != child.gradeInt) return false
    return AcademicStream.matchesStreamTarget(child.gradeInt, child.stream, stream, targetStreams)
}

private fun HomeworkAssignment.matchesChild(child: StudentRecord): Boolean {
    if (boardEnum != child.boardEnum) return false
    if (gradeInt != child.gradeInt) return false
    return AcademicStream.matchesStreamTarget(child.gradeInt, child.stream, stream, targetStreams)
}

private fun ExamUpdate.matchesChild(child: StudentRecord): Boolean {
    val boardOk = targetBoard.equals("ALL", ignoreCase = true) || targetBoard == child.board
    val gradeOk = targetGrade == 0L || targetGrade.toInt() == child.gradeInt
    val streamOk = AcademicStream.matchesStreamTarget(child.gradeInt, child.stream, targetStream, targetStreams)
    return boardOk && gradeOk && streamOk
}

/**
 * Separate, strictly read-only 4-tab Parent / Guardian Portal.
 * Shows an "Awaiting Admin Link" view with a one-tap request button until linked by an Admin.
 */
@Composable
fun ParentPortal(
    profile: UserProfile,
    viewModel: ParentViewModel,
    onToggleAlerts: (Boolean) -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val childrenState by viewModel.childrenState.collectAsStateWithLifecycle()
    val selectedChild by viewModel.selectedChild.collectAsStateWithLifecycle()
    val attendance by viewModel.attendanceState.collectAsStateWithLifecycle()
    val payments by viewModel.paymentsState.collectAsStateWithLifecycle()
    val feeInstallments by viewModel.feeInstallmentsState.collectAsStateWithLifecycle()
    val results by viewModel.resultsState.collectAsStateWithLifecycle()
    val submissions by viewModel.submissionsState.collectAsStateWithLifecycle()
    val checkedPapers by viewModel.checkedPapersState.collectAsStateWithLifecycle()
    val homework by viewModel.homeworkState.collectAsStateWithLifecycle()
    val updates by viewModel.updatesState.collectAsStateWithLifecycle()
    val timetableSlots by viewModel.timetableSlotsState.collectAsStateWithLifecycle()
    val leaveRequests by viewModel.leaveRequestsState.collectAsStateWithLifecycle()
    val pushAlerts by viewModel.pushAlertsState.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(message) {
        if (!message.isNullOrBlank()) {
            snackbarHostState.showSnackbar(message!!)
            viewModel.clearMessage()
        }
    }

    var activeTab by rememberSaveable { mutableStateOf(ParentTab.HOME) }
    var academicsSubView by rememberSaveable { mutableStateOf<String?>(null) }
    var moreSubView by rememberSaveable { mutableStateOf<String?>(null) }
    var showAbout by remember { mutableStateOf(false) }
    var showLeaveDialog by remember { mutableStateOf(false) }

    val absentAlerts = remember(pushAlerts) {
        pushAlerts
            .filter { it.typeEnum == PushAlertType.ATTENDANCE_ALERT }
            .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
    }

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        when (val state = childrenState) {
            is UiState.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator()
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "Loading Parent Portal...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            }
            is UiState.Error -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    ErrorNoticeCard(state.message)
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = onSignOut, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("Sign Out")
                    }
                }
            }
            is UiState.Success -> {
                val children = state.data
                if (children.isEmpty() || selectedChild == null) {
                    ParentAwaitingLinkScreen(
                        profile = profile,
                        busy = busy,
                        onCopyText = { label, text ->
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(ClipData.newPlainText(label, text))
                        },
                        onSendRequest = { hint -> viewModel.sendLinkRequest(profile, hint) },
                        onRedeemCode = { code -> viewModel.redeemInviteCode(profile, code) },
                        onSignOut = onSignOut,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    )
                } else {
                    val child = selectedChild!!
                    val childHomework = remember(homework, child) { homework.filter { it.matchesChild(child) } }
                    val childUpdates = remember(updates, child) { updates.filter { it.matchesChild(child) } }
                    val dockItems = remember(absentAlerts.size, leaveRequests.size) {
                        listOf(
                            FloatingDockItem("HOME", "Home", Icons.Rounded.Home, badgeCount = absentAlerts.take(3).size, testTag = "nav_tab_home"),
                            FloatingDockItem("ACADEMICS", "Academics", Icons.Rounded.School, testTag = "nav_tab_academics"),
                            FloatingDockItem("FINANCE", "Finance", Icons.Rounded.Payments, testTag = "nav_tab_finance"),
                            FloatingDockItem("MORE", "More", Icons.Rounded.GridView, testTag = "nav_tab_more")
                        )
                    }
                    val onDockSelect: (String) -> Unit = { id ->
                        val next = runCatching { ParentTab.valueOf(id) }.getOrDefault(ParentTab.HOME)
                        if (next == activeTab) {
                            academicsSubView = null
                            moreSubView = null
                        } else {
                            activeTab = next
                            academicsSubView = null
                            moreSubView = null
                        }
                    }

                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        val isWide = maxWidth >= 700.dp
                        Box(modifier = Modifier.fillMaxSize()) {
                            Row(modifier = Modifier.fillMaxSize()) {
                                if (isWide) {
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
                                    when (activeTab) {
                                        ParentTab.HOME -> ParentHomeTab(
                                            profile = profile,
                                            children = children,
                                            selectedChild = child,
                                            onSelectChild = viewModel::selectChild,
                                            results = results,
                                            absentAlerts = absentAlerts,
                                            updates = childUpdates,
                                            timetableSlots = timetableSlots,
                                            onOpenAttendance = { activeTab = ParentTab.ACADEMICS; academicsSubView = "ATTENDANCE" },
                                            onOpenTimetable = { activeTab = ParentTab.ACADEMICS; academicsSubView = "TIMETABLE" },
                                            onOpenFinance = { activeTab = ParentTab.FINANCE },
                                            onOpenAlerts = { activeTab = ParentTab.MORE; moreSubView = "ALERTS" },
                                            modifier = contentMod
                                        )
                                        ParentTab.ACADEMICS -> ParentAcademicsTab(
                                            child = child,
                                            subView = academicsSubView,
                                            onSubViewChange = { academicsSubView = it },
                                            attendance = attendance,
                                            absentAlerts = absentAlerts,
                                            results = results,
                                            checkedPapers = checkedPapers,
                                            homework = childHomework,
                                            submissions = submissions,
                                            timetableSlots = timetableSlots,
                                            modifier = contentMod
                                        )
                                        ParentTab.FINANCE -> ParentFinanceTab(
                                            child = child,
                                            payments = payments,
                                            installments = feeInstallments,
                                            modifier = contentMod
                                        )
                                        ParentTab.MORE -> ParentMoreTab(
                                            profile = profile,
                                            child = child,
                                            busy = busy,
                                            subView = moreSubView,
                                            onSubViewChange = { moreSubView = it },
                                            leaveRequests = leaveRequests,
                                            updates = childUpdates,
                                            pushAlerts = pushAlerts,
                                            onRedeemInviteCode = { code -> viewModel.redeemInviteCode(profile, code) },
                                            onOpenLeaveDialog = { showLeaveDialog = true },
                                            onToggleAlerts = onToggleAlerts,
                                            onOpenAbout = { showAbout = true },
                                            onSignOut = onSignOut,
                                            modifier = contentMod
                                        )
                                    }
                                }
                            }
                            if (!isWide) {
                                AcademyFloatingDock(
                                    items = dockItems,
                                    selectedId = activeTab.name,
                                    onSelect = onDockSelect,
                                    modifier = Modifier.align(Alignment.BottomCenter)
                                )
                            }
                        }
                    }

                    if (showLeaveDialog) {
                        ParentLeaveRequestDialog(
                            child = child,
                            busy = busy,
                            onDismiss = { showLeaveDialog = false },
                            onSubmit = { start, end, reason ->
                                viewModel.submitChildLeaveRequest(profile, child, start, end, reason) {
                                    showLeaveDialog = false
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    if (showAbout) {
        AboutAcademyDialog(onDismiss = { showAbout = false })
    }
}

@Composable
private fun ParentAwaitingLinkScreen(
    profile: UserProfile,
    busy: Boolean,
    onCopyText: (String, String) -> Unit,
    onSendRequest: (String) -> Unit,
    onRedeemCode: (String) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    var childHint by remember(profile.childHint) { mutableStateOf(profile.childHint) }
    var inviteCode by remember { mutableStateOf("") }
    var sentFeedback by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Column(modifier = Modifier.widthIn(max = 560.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                AcademyHeroBanner(
                    eyebrow = "Parent / Guardian Portal",
                    title = "Awaiting Admin Link",
                    subtitle = "Your account is approved. An academy admin will link your child's student profile shortly.",
                    trailing = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ThemeModeIconButton(tint = Color.White)
                            IconButton(onClick = onSignOut) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                                    contentDescription = "Sign out",
                                    tint = Color.White
                                )
                            }
                        }
                    }
                )

                AcademyCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.Key,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Instant Link with Invite Code",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                        Text(
                            text = "Have a 6-character code from the academy? Enter it below to link your child immediately.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = inviteCode,
                            onValueChange = { inviteCode = it.uppercase().filter { ch -> ch.isLetterOrDigit() }.take(10) },
                            label = { Text("6-Character Invite Code") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("parent_invite_code_input")
                        )
                        Button(
                            onClick = { onRedeemCode(inviteCode) },
                            enabled = !busy && inviteCode.length >= 6,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AcademicAmberBright,
                                contentColor = AcademyNavyDeep
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("parent_redeem_invite_btn")
                        ) {
                            Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Link Child Instantly", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                AcademyCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.FamilyRestroom,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Share With Academy Office",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                        if (profile.email.isNotBlank()) {
                            CopyableIdentifierRow(
                                label = "Parent Email",
                                value = profile.email,
                                onCopy = { onCopyText("Parent Email", profile.email) }
                            )
                        }
                        CopyableIdentifierRow(
                            label = "Parent Account ID",
                            value = profile.uid,
                            onCopy = { onCopyText("Parent UID", profile.uid) }
                        )
                    }
                }

                AcademyCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Send Link Request to Admin",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "Enter your child's full name, roll number, or registered student email so the Admin Inbox can verify and link you.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = childHint,
                            onValueChange = { childHint = it },
                            label = { Text("Child Name / Roll No. / Email *") },
                            singleLine = false,
                            maxLines = 2,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("parent_child_hint_input")
                        )
                        Button(
                            onClick = {
                                onSendRequest(childHint)
                                sentFeedback = true
                            },
                            enabled = !busy && childHint.trim().length >= 2,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AcademicAmberBright,
                                contentColor = AcademyNavyDeep
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("parent_send_link_request_btn")
                        ) {
                            if (busy) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = AcademyNavyDeep)
                            } else {
                                Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (sentFeedback) "Send Another Request" else "Send Link Request to Admin",
                                    fontWeight = FontWeight.Bold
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
private fun CopyableIdentifierRow(label: String, value: String, onCopy: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    value,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onCopy) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy $label", modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun ChildSwitcherRow(
    children: List<StudentRecord>,
    selectedChild: StudentRecord,
    onSelectChild: (String) -> Unit
) {
    if (children.size <= 1) return
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        children.forEach { child ->
            val selected = child.id == selectedChild.id
            FilterChip(
                selected = selected,
                onClick = { onSelectChild(child.id) },
                label = { Text("${child.fullName} (Std ${child.gradeInt})") },
                colors = academyGlassFilterChipColors(),
                border = academyGlassFilterChipBorder(selected),
                modifier = Modifier.heightIn(min = 48.dp)
            )
        }
    }
}

@Composable
private fun ParentHomeTab(
    profile: UserProfile,
    children: List<StudentRecord>,
    selectedChild: StudentRecord,
    onSelectChild: (String) -> Unit,
    results: List<TestResult>,
    absentAlerts: List<PushNotificationAlert>,
    updates: List<ExamUpdate>,
    timetableSlots: List<TimetableSlot>,
    onOpenAttendance: () -> Unit,
    onOpenTimetable: () -> Unit,
    onOpenFinance: () -> Unit,
    onOpenAlerts: () -> Unit,
    modifier: Modifier = Modifier
) {
    val todaySlot = remember { parentTodaySlot() }
    val todayClasses = remember(timetableSlots, selectedChild, todaySlot) {
        timetableSlots
            .filter { it.dayEnum == todaySlot && it.matchesChild(selectedChild) }
            .sortedBy { it.sortMinutes }
            .take(3)
    }
    val avgScore = remember(results) {
        if (results.isEmpty()) 0 else results.map { it.percentage }.average().roundToInt()
    }
    val pendingFee = selectedChild.pendingFee
    val childLabel = buildString {
        append("${selectedChild.boardEnum.shortLabel} • Class ${selectedChild.gradeInt}")
        if (selectedChild.gradeInt in 11..12) append(" • ${selectedChild.streamDisplayLabel}")
        append(" • ${selectedChild.branchEnum.shortLabel}")
    }

    val listState = rememberLazyListState()
    val semantic = AcademyTheme.semantic

    Box(modifier = modifier) {
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            val totalFee = selectedChild.totalAnnualFee.coerceAtLeast(1L)
            val paidRatio = if (selectedChild.totalAnnualFee <= 0L) 1f else (selectedChild.paidFee.toFloat() / totalFee.toFloat()).coerceIn(0.08f, 1f)
            Column(modifier = Modifier.fillMaxWidth()) {
                AcademyHeroBanner(
                    eyebrow = "Parent View (Read-Only) • $childLabel",
                    title = "Namaste, ${profile.displayName.substringBefore(" ").ifBlank { "Parent" }}",
                    subtitle = "Tracking ${selectedChild.fullName}${if (selectedChild.rollNumber.isNotBlank()) " • Roll #${selectedChild.rollNumber}" else ""}",
                    extraBottomPadding = 26.dp,
                    modifier = Modifier.scrollLinkedHero(listState),
                    trailing = {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            ThemeModeIconButton(tint = Color.White)
                            AttendanceDonutRing(
                                percentage = selectedChild.attendancePercent,
                                size = 54.dp,
                                trackColor = Color.White.copy(alpha = 0.22f),
                                textColor = Color.White
                            )
                        }
                    }
                )
                if (children.size > 1) {
                    Spacer(Modifier.height(10.dp))
                    ChildSwitcherRow(children, selectedChild, onSelectChild)
                    Spacer(Modifier.height(6.dp))
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .zIndex(2f)
                        .padding(horizontal = 10.dp)
                        .then(
                            if (children.size <= 1) {
                                Modifier.layout { measurable, constraints ->
                                    val placeable = measurable.measure(constraints)
                                    val overlapPx = 28.dp.roundToPx()
                                    layout(placeable.width, (placeable.height - overlapPx).coerceAtLeast(0)) {
                                        placeable.placeRelative(0, -overlapPx)
                                    }
                                }
                            } else Modifier
                        )
                ) {
                    DynamicReveal(index = 1) {
                        DynamicStatStrip(
                            items = listOf(
                                StatMetricItem(
                                    label = "Attendance",
                                    value = if (selectedChild.attendanceTotal == 0L) "—" else "${selectedChild.attendancePercent}%",
                                    caption = "${selectedChild.attendancePresent}/${selectedChild.attendanceTotal}",
                                    accent = semantic.accentPrimary,
                                    progress = if (selectedChild.attendanceTotal == 0L) 0.12f else selectedChild.attendancePercent / 100f,
                                    onClick = onOpenAttendance
                                ),
                                StatMetricItem(
                                    label = "Avg Score",
                                    value = if (results.isEmpty()) "—" else "$avgScore%",
                                    caption = "${results.size} test${if (results.size == 1) "" else "s"}",
                                    accent = semantic.accentSecondary,
                                    progress = if (results.isEmpty()) 0.12f else avgScore / 100f
                                ),
                                StatMetricItem(
                                    label = "Fee Due",
                                    value = AcademyFormat.formatInr(pendingFee),
                                    caption = if (pendingFee <= 0L) "Clear" else "Pending",
                                    accent = if (pendingFee > 0L) semantic.accentTertiary else semantic.accentPrimary,
                                    progress = paidRatio,
                                    onClick = onOpenFinance
                                )
                            )
                        )
                    }
                }
            }
        }

        // Responsive 12-column grid pairing Alerts + Schedule (7 cols) and Updates & Fees (5 cols) on wide screens
        item {
            AcademyGrid12(
                gap = 14.dp,
                items = listOf(
                    Grid12ItemScope(span = 7) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            DynamicReveal(index = 2) {
                                HubSectionHeader(
                                    title = "Instant Absent Alerts",
                                    subtitle = "Live attendance notifications",
                                    eyebrow = "Attendance",
                                    accentColor = semantic.accentTertiary
                                )
                            }
                            DynamicReveal(index = 3) {
                                HubGroupCard {
                                    if (absentAlerts.isEmpty()) {
                                        HubRowItem(
                                            icon = Icons.Rounded.CheckCircle,
                                            title = "No recent absent alerts",
                                            subtitle = "Attendance alerts will appear here immediately when saved.",
                                            grouped = true,
                                            onClick = onOpenAttendance
                                        )
                                    } else {
                                        absentAlerts.take(3).forEachIndexed { idx, alert ->
                                            HubRowItem(
                                                icon = Icons.Rounded.WarningAmber,
                                                title = alert.title.ifBlank { "Attendance Alert" },
                                                subtitle = alert.message,
                                                highlightAccent = true,
                                                grouped = true,
                                                onClick = onOpenAlerts
                                            )
                                            if (idx < absentAlerts.take(3).lastIndex) HubRowDivider()
                                        }
                                    }
                                }
                            }
                            DynamicReveal(index = 4) {
                                HubSectionHeader(
                                    title = "Today's Classes (${todaySlot.shortLabel})",
                                    eyebrow = "Schedule",
                                    accentColor = semantic.accentSecondary
                                )
                            }
                            DynamicReveal(index = 5) {
                                if (todayClasses.isEmpty()) {
                                    HubGroupCard {
                                        HubRowItem(
                                            icon = Icons.Rounded.Schedule,
                                            title = "No classes scheduled today",
                                            subtitle = "Tap to view full weekly timetable",
                                            grouped = true,
                                            onClick = onOpenTimetable
                                        )
                                    }
                                } else {
                                    val slotAccents = listOf(
                                        AcademicAmberBright,
                                        semantic.accentSecondary,
                                        semantic.accentTertiary,
                                        semantic.accentPrimary
                                    )
                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        itemsIndexed(todayClasses) { idx, slot ->
                                            TimetableCarouselCard(
                                                subject = slot.subject,
                                                timeLabel = "${slot.startTime} – ${slot.endTime}",
                                                meta = slot.teacherName.ifBlank { "Scheduled lecture" },
                                                accentColor = slotAccents[idx % slotAccents.size],
                                                isNext = idx == 0,
                                                onClick = onOpenTimetable
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    },
                    Grid12ItemScope(span = 5) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            HubSectionHeader(
                                title = "Updates & Fees",
                                eyebrow = "Notices",
                                accentColor = semantic.accentPrimary
                            )
                            val latest = updates.take(2)
                            HubGroupCard {
                                if (latest.isEmpty()) {
                                    HubRowItem(
                                        icon = Icons.Rounded.Campaign,
                                        title = "No announcements right now",
                                        subtitle = "Exam updates & notices appear here.",
                                        grouped = true,
                                        onClick = onOpenAlerts
                                    )
                                } else {
                                    latest.forEach { upd ->
                                        HubRowItem(
                                            icon = Icons.Rounded.Campaign,
                                            title = upd.title,
                                            subtitle = upd.message,
                                            grouped = true,
                                            onClick = onOpenAlerts
                                        )
                                        HubRowDivider()
                                    }
                                }
                                if (latest.isEmpty()) HubRowDivider()
                                HubRowItem(
                                    icon = Icons.Rounded.ReceiptLong,
                                    title = "Fee Balance & Receipts",
                                    subtitle = if (pendingFee <= 0L) "All fees paid" else "Pending balance: ${AcademyFormat.formatInr(pendingFee)}",
                                    highlightAccent = pendingFee > 0L,
                                    grouped = true,
                                    onClick = onOpenFinance
                                )
                            }
                        }
                    }
                )
            )
        }
    }
    ScrollProgressBar(
        listState = listState,
        modifier = Modifier.align(Alignment.TopCenter)
    )
    }
}

@Composable
private fun ParentAcademicsTab(
    child: StudentRecord,
    subView: String?,
    onSubViewChange: (String?) -> Unit,
    attendance: List<AttendanceRecord>,
    absentAlerts: List<PushNotificationAlert>,
    results: List<TestResult>,
    checkedPapers: List<CheckedPaper>,
    homework: List<HomeworkAssignment>,
    submissions: List<HomeworkSubmission>,
    timetableSlots: List<TimetableSlot>,
    modifier: Modifier = Modifier
) {
    if (subView != null) {
        BackHandler { onSubViewChange(null) }
        Column(modifier = modifier) {
            val title = when (subView) {
                "ATTENDANCE" -> "Attendance & Absent Alerts"
                "RESULTS" -> "Results & Performance"
                "PAPERS" -> "Checked Papers (Read-Only)"
                "HOMEWORK" -> "Homework Status"
                "TIMETABLE" -> "Class Timetable"
                else -> "Academics"
            }
            HubSubScreenBackBar(title = title, parentLabel = "Academics", onBack = { onSubViewChange(null) })
            when (subView) {
                "ATTENDANCE" -> ParentAttendanceSubView(child, attendance, absentAlerts, Modifier.weight(1f).fillMaxWidth())
                "RESULTS" -> ParentResultsSubView(results, Modifier.weight(1f).fillMaxWidth())
                "PAPERS" -> ParentCheckedPapersSubView(checkedPapers, Modifier.weight(1f).fillMaxWidth())
                "HOMEWORK" -> ParentHomeworkSubView(homework, submissions, Modifier.weight(1f).fillMaxWidth())
                "TIMETABLE" -> ParentTimetableSubView(child, timetableSlots, Modifier.weight(1f).fillMaxWidth())
            }
        }
        return
    }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Academics", style = MaterialTheme.typography.headlineLarge)
                Text(
                    "${child.fullName} • Read-only progress hub",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(6.dp))
        }
        item { HubSectionHeader("Daily Tracking") }
        item {
            HubGroupCard {
                HubRowItem(
                    icon = Icons.Rounded.EventAvailable,
                    title = "Attendance & Absent Alerts",
                    subtitle = "${child.attendancePresent}/${child.attendanceTotal} classes • ${child.attendancePercent}%",
                    badgeCount = absentAlerts.take(9).size,
                    grouped = true,
                    onClick = { onSubViewChange("ATTENDANCE") }
                )
                HubRowDivider()
                HubRowItem(
                    icon = Icons.Rounded.Schedule,
                    title = "Class Timetable",
                    subtitle = "Weekly schedule for Std ${child.gradeInt} (${child.branchEnum.shortLabel})",
                    grouped = true,
                    onClick = { onSubViewChange("TIMETABLE") }
                )
                HubRowDivider()
                HubRowItem(
                    icon = Icons.AutoMirrored.Rounded.Assignment,
                    title = "Homework Status",
                    subtitle = "${submissions.size} submitted of ${homework.size} assigned",
                    grouped = true,
                    onClick = { onSubViewChange("HOMEWORK") }
                )
            }
        }
        item { HubSectionHeader("Tests & Performance") }
        item {
            HubGroupCard {
                HubRowItem(
                    icon = Icons.Rounded.AutoGraph,
                    title = "Test Results & Graphs",
                    subtitle = "${results.size} evaluated test${if (results.size == 1) "" else "s"}",
                    grouped = true,
                    onClick = { onSubViewChange("RESULTS") }
                )
                HubRowDivider()
                HubRowItem(
                    icon = Icons.Rounded.FactCheck,
                    title = "Checked Papers",
                    subtitle = "${checkedPapers.size} paper${if (checkedPapers.size == 1) "" else "s"} with practice status",
                    grouped = true,
                    onClick = { onSubViewChange("PAPERS") }
                )
            }
        }
    }
}

@Composable
private fun ParentAttendanceSubView(
    child: StudentRecord,
    attendance: List<AttendanceRecord>,
    absentAlerts: List<PushNotificationAlert>,
    modifier: Modifier = Modifier
) {
    val sorted = remember(attendance) { attendance.sortedByDescending { it.date } }
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            AcademyCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(16.dp).fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Overall Attendance", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Text(
                            "${child.attendancePresent} Present of ${child.attendanceTotal} Sessions",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    AttendanceDonutRing(percentage = child.attendancePercent, size = 56.dp)
                }
            }
        }
        if (absentAlerts.isNotEmpty()) {
            item { HubSectionHeader("Instant Absent Alerts") }
            items(absentAlerts.take(10), key = { it.id }) { alert ->
                AcademyCard(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = AcademyTheme.semantic.warning)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(alert.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                            Text(alert.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
        item { HubSectionHeader("Session History") }
        if (sorted.isEmpty()) {
            item {
                Text("No attendance records yet.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            items(sorted, key = { it.id }) { rec ->
                val isAbsent = rec.statusEnum == AttendanceStatus.ABSENT
                val isLate = rec.statusEnum == AttendanceStatus.LATE
                AcademyCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(AcademyFormat.formatDisplayDate(rec.date), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                            Text(rec.subject.ifBlank { "Regular Class" }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        StatusPill(
                            text = rec.statusEnum.label,
                            color = when {
                                isAbsent -> AcademyTheme.semantic.danger
                                isLate -> AcademyTheme.semantic.warning
                                else -> AcademyTheme.semantic.success
                            },
                            containerColor = when {
                                isAbsent -> AcademyTheme.semantic.dangerContainer
                                isLate -> AcademyTheme.semantic.warningContainer
                                else -> AcademyTheme.semantic.successContainer
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ParentResultsSubView(results: List<TestResult>, modifier: Modifier = Modifier) {
    val chronological = remember(results) { results.sortedBy { it.examDate } }
    val subjectAvg = remember(results) {
        results.groupBy { it.subject.ifBlank { "General" } }
            .mapValues { (_, list) -> list.map { it.percentage }.average().roundToInt() }
    }
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (chronological.size >= 2) {
            item {
                AcademyCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Score Trend (%)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        val lineColor = AcademicAmberBright
                        val gridColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
                        Canvas(modifier = Modifier.fillMaxWidth().height(120.dp)) {
                            val pad = 12f
                            val w = size.width - pad * 2
                            val h = size.height - pad * 2
                            listOf(0f, 0.5f, 1f).forEach { frac ->
                                val y = pad + h * (1f - frac)
                                drawLine(gridColor, Offset(pad, y), Offset(pad + w, y), strokeWidth = 1f)
                            }
                            val step = if (chronological.size > 1) w / (chronological.size - 1) else 0f
                            val path = Path()
                            chronological.forEachIndexed { idx, r ->
                                val x = pad + step * idx
                                val pct = (r.percentage.toFloat().coerceIn(0f, 100f)) / 100f
                                val y = pad + h * (1f - pct)
                                if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                            }
                            drawPath(path, color = lineColor, style = Stroke(width = 5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                            chronological.forEachIndexed { idx, r ->
                                val x = pad + step * idx
                                val pct = (r.percentage.toFloat().coerceIn(0f, 100f)) / 100f
                                val y = pad + h * (1f - pct)
                                drawCircle(lineColor, radius = 7f, center = Offset(x, y))
                            }
                        }
                    }
                }
            }
        }
        if (subjectAvg.isNotEmpty()) {
            item {
                AcademyCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Subject-Wise Average", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        subjectAvg.forEach { (subj, pct) ->
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(subj, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                                    Text("$pct%", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f), RoundedCornerShape(50))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth((pct / 100f).coerceIn(0f, 1f))
                                            .height(8.dp)
                                            .background(AcademicAmberBright, RoundedCornerShape(50))
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        item { HubSectionHeader("Test Results") }
        if (results.isEmpty()) {
            item { Text("No test results published yet.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else {
            items(results.sortedByDescending { it.examDate }, key = { it.id }) { res ->
                AcademyCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(14.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(res.testTitle, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                            Text(
                                "${res.subject} • ${AcademyFormat.formatDisplayDate(res.examDate)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (res.remarks.isNotBlank()) {
                                Text(res.remarks, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("${res.marksObtained}/${res.maxMarks}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Text("${res.percentage.roundToInt()}% (${res.gradeLabel})", style = MaterialTheme.typography.labelSmall, color = AcademyTheme.semantic.goldAccent)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ParentCheckedPapersSubView(papers: List<CheckedPaper>, modifier: Modifier = Modifier) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (papers.isEmpty()) {
            item { Text("No checked exam papers published yet.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else {
            items(papers, key = { it.id }) { paper ->
                AcademyCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(paper.testTitle, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                Text(paper.subject, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text("${paper.marksObtained}/${paper.maxMarks}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        }
                        if (paper.teacherFeedback.isNotBlank()) {
                            Text(paper.teacherFeedback, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        StatusPill(
                            text = "Practice: ${paper.practiceStatus}",
                            color = if (paper.practiceStatus == "COMPLETED") AcademyTheme.semantic.success else AcademyTheme.semantic.warning,
                            containerColor = if (paper.practiceStatus == "COMPLETED") AcademyTheme.semantic.successContainer else AcademyTheme.semantic.warningContainer
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ParentHomeworkSubView(
    homework: List<HomeworkAssignment>,
    submissions: List<HomeworkSubmission>,
    modifier: Modifier = Modifier
) {
    val subByHw = remember(submissions) { submissions.associateBy { it.homeworkId } }
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (homework.isEmpty()) {
            item { Text("No homework assigned yet.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else {
            items(homework.sortedByDescending { it.dueDate }, key = { it.id }) { hw ->
                val sub = subByHw[hw.id]
                AcademyCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(14.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(hw.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                            Text("${hw.subject} • Due ${AcademyFormat.formatDisplayDate(hw.dueDate)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        StatusPill(
                            text = sub?.status ?: "Pending",
                            color = if (sub != null) AcademyTheme.semantic.success else AcademyTheme.semantic.warning,
                            containerColor = if (sub != null) AcademyTheme.semantic.successContainer else AcademyTheme.semantic.warningContainer
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ParentTimetableSubView(
    child: StudentRecord,
    slots: List<TimetableSlot>,
    modifier: Modifier = Modifier
) {
    var selectedDay by remember { mutableStateOf(parentTodaySlot()) }
    val daySlots = remember(slots, child, selectedDay) {
        slots.filter { it.dayEnum == selectedDay && it.matchesChild(child) }.sortedBy { it.sortMinutes }
    }
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                DayOfWeekSlot.entries.forEach { d ->
                    FilterChip(
                        selected = selectedDay == d,
                        onClick = { selectedDay = d },
                        label = { Text(d.shortLabel) },
                        colors = academyGlassFilterChipColors(),
                        border = academyGlassFilterChipBorder(selectedDay == d),
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
        }
        if (daySlots.isEmpty()) {
            item { Text("No classes scheduled for ${selectedDay.fullLabel}.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else {
            items(daySlots, key = { it.id }) { slot ->
                AcademyCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(14.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(slot.subject, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Text(
                                "${slot.teacherName.ifBlank { "Faculty" }}${if (slot.room.isNotBlank()) " • Room ${slot.room}" else ""}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusPill("${slot.startTime}–${slot.endTime}", AcademyTheme.semantic.info, AcademyTheme.semantic.infoContainer)
                    }
                }
            }
        }
    }
}

@Composable
private fun ParentFinanceTab(
    child: StudentRecord,
    payments: List<FeePayment>,
    installments: List<com.example.data.FeeInstallment>,
    modifier: Modifier = Modifier
) {
    val pending = child.pendingFee
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Fees & Receipts", style = MaterialTheme.typography.headlineLarge)
                Text(
                    "${child.fullName} • Read-only payment ledger",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        item {
            AcademyCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Annual Fee Summary", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        StatusPill(
                            text = child.feeStatusEnum.label,
                            color = if (pending <= 0L) AcademyTheme.semantic.success else AcademyTheme.semantic.warning,
                            containerColor = if (pending <= 0L) AcademyTheme.semantic.successContainer else AcademyTheme.semantic.warningContainer
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("Total Fee", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(AcademyFormat.formatInr(child.totalAnnualFee), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        }
                        Column {
                            Text("Paid", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(AcademyFormat.formatInr(child.paidFee), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = AcademyTheme.semantic.success)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Balance", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(AcademyFormat.formatInr(pending), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = if (pending > 0L) AcademyTheme.semantic.warning else AcademyTheme.semantic.success)
                        }
                    }
                }
            }
        }
        if (installments.isNotEmpty()) {
            item { HubSectionHeader("Installment Schedule (${installments.size})") }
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
                val pillLabel = when {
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
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(inst.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Text(
                                "Due ${AcademyFormat.formatDisplayDate(inst.dueDate)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(AcademyFormat.formatInr(inst.amountInr), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            StatusPill(pillLabel, pillColor, pillBg)
                        }
                    }
                }
            }
        }
        item { HubSectionHeader("Paid Installments & Receipts") }
        if (payments.isEmpty()) {
            item { Text("No fee receipts recorded yet.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else {
            items(payments.sortedByDescending { it.paidAt?.toDate()?.time ?: 0L }, key = { it.id }) { pay ->
                AcademyCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(pay.installmentLabel.ifBlank { "Fee Installment" }, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Text(AcademyFormat.formatInr(pay.amountInr), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = AcademyTheme.semantic.success)
                        }
                        Text(
                            "Receipt: ${pay.receiptNumber} • ${pay.paymentModeEnum.label}",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (pay.notes.isNotBlank()) {
                            Text(pay.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ParentMoreTab(
    profile: UserProfile,
    child: StudentRecord,
    busy: Boolean,
    subView: String?,
    onSubViewChange: (String?) -> Unit,
    leaveRequests: List<LeaveRequest>,
    updates: List<ExamUpdate>,
    pushAlerts: List<PushNotificationAlert>,
    onRedeemInviteCode: (String) -> Unit,
    onOpenLeaveDialog: () -> Unit,
    onToggleAlerts: (Boolean) -> Unit,
    onOpenAbout: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val themeController = LocalThemeController.current
    var addCode by remember { mutableStateOf("") }
    if (subView != null) {
        BackHandler { onSubViewChange(null) }
        Column(modifier = modifier) {
            HubSubScreenBackBar(
                title = if (subView == "LEAVE") "Child Leave Requests" else "Alerts & Announcements",
                parentLabel = "More",
                onBack = { onSubViewChange(null) }
            )
            if (subView == "LEAVE") {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        Button(
                            onClick = onOpenLeaveDialog,
                            colors = ButtonDefaults.buttonColors(containerColor = AcademicAmberBright, contentColor = AcademyNavyDeep),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Text("Request Advance Leave for ${child.fullName}", fontWeight = FontWeight.Bold)
                        }
                    }
                    if (leaveRequests.isEmpty()) {
                        item { Text("No leave requests submitted yet.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    } else {
                        items(leaveRequests, key = { it.id }) { req ->
                            AcademyCard(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("${req.startDate} → ${req.endDate}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                        StatusPill(
                                            text = req.statusEnum.label,
                                            color = when (req.statusEnum) {
                                                LeaveStatus.APPROVED -> AcademyTheme.semantic.success
                                                LeaveStatus.REJECTED -> AcademyTheme.semantic.danger
                                                LeaveStatus.PENDING -> AcademyTheme.semantic.warning
                                            },
                                            containerColor = when (req.statusEnum) {
                                                LeaveStatus.APPROVED -> AcademyTheme.semantic.successContainer
                                                LeaveStatus.REJECTED -> AcademyTheme.semantic.dangerContainer
                                                LeaveStatus.PENDING -> AcademyTheme.semantic.warningContainer
                                            }
                                        )
                                    }
                                    Text(req.reason, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    if (req.reviewerNote.isNotBlank()) {
                                        Text("Admin note: ${req.reviewerNote}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (pushAlerts.isNotEmpty()) {
                        item { HubSectionHeader("Personal Alerts") }
                        items(pushAlerts.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }, key = { it.id }) { a ->
                            AcademyCard(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(a.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                    Text(a.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                    item { HubSectionHeader("Announcements") }
                    if (updates.isEmpty()) {
                        item { Text("No announcements yet.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    } else {
                        items(updates, key = { it.id }) { u ->
                            AcademyCard(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(u.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                    Text(u.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
        return
    }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("More & Settings", style = MaterialTheme.typography.headlineLarge)
                Text(
                    "${profile.displayName} • Parent / Guardian (Read-Only)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(6.dp))
        }
        item { HubSectionHeader("Requests & Notices") }
        item {
            HubGroupCard {
                HubRowItem(
                    icon = Icons.Rounded.EventBusy,
                    title = "Child Leave Requests",
                    subtitle = "${leaveRequests.size} request${if (leaveRequests.size == 1) "" else "s"} submitted",
                    grouped = true,
                    onClick = { onSubViewChange("LEAVE") }
                )
                HubRowDivider()
                HubRowItem(
                    icon = Icons.Rounded.NotificationsActive,
                    title = "Alerts & Announcements",
                    subtitle = "${pushAlerts.size} alert${if (pushAlerts.size == 1) "" else "s"} • ${updates.size} notice${if (updates.size == 1) "" else "s"}",
                    grouped = true,
                    onClick = { onSubViewChange("ALERTS") }
                )
            }
        }
        item { HubSectionHeader("Link Another Child") }
        item {
            AcademyCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Have another 6-character invite code?", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = addCode,
                            onValueChange = { addCode = it.uppercase().filter { ch -> ch.isLetterOrDigit() }.take(10) },
                            label = { Text("Invite Code") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("parent_more_invite_code_input")
                        )
                        Button(
                            onClick = { onRedeemInviteCode(addCode); addCode = "" },
                            enabled = !busy && addCode.length >= 6,
                            modifier = Modifier.heightIn(min = 48.dp).testTag("parent_more_redeem_btn")
                        ) { Text("Link") }
                    }
                }
            }
        }
        item { HubSectionHeader("Preferences & Account") }
        item {
            HubGroupCard {
                HubRowItem(
                    icon = if (themeController.isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                    title = if (themeController.isDark) "Dark Mode Active" else "Light Mode Active",
                    subtitle = "Toggle Light / Dark appearance",
                    grouped = true,
                    onClick = themeController.onToggle,
                    trailing = { Switch(checked = themeController.isDark, onCheckedChange = { themeController.onSetDark(it) }) }
                )
                HubRowDivider()
                HubRowItem(
                    icon = Icons.Rounded.NotificationsActive,
                    title = "Push Notifications",
                    subtitle = if (profile.alertsEnabled) "Enabled for absent & fee alerts" else "Muted",
                    grouped = true,
                    onClick = { onToggleAlerts(!profile.alertsEnabled) },
                    trailing = { Switch(checked = profile.alertsEnabled, onCheckedChange = onToggleAlerts) }
                )
                HubRowDivider()
                HubRowItem(
                    icon = Icons.Rounded.Info,
                    title = "About Anadkat Academy",
                    subtitle = "Branches, timings & contact details",
                    grouped = true,
                    onClick = onOpenAbout
                )
                HubRowDivider()
                HubRowItem(
                    icon = Icons.AutoMirrored.Rounded.Logout,
                    title = "Sign Out",
                    subtitle = profile.email.ifBlank { "Parent Account" },
                    grouped = true,
                    iconTintOverride = AcademyTheme.semantic.danger,
                    iconBgOverride = AcademyTheme.semantic.dangerContainer,
                    onClick = onSignOut
                )
            }
        }
    }
}

@Composable
private fun ParentLeaveRequestDialog(
    child: StudentRecord,
    busy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (startDate: String, endDate: String, reason: String) -> Unit
) {
    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    var startDate by remember { mutableStateOf(today) }
    var endDate by remember { mutableStateOf(today) }
    var reason by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = academyGlassDialogContainerColor(),
        title = { Text("Request Leave for ${child.fullName}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = startDate,
                    onValueChange = { startDate = it },
                    label = { Text("Start Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = endDate,
                    onValueChange = { endDate = it },
                    label = { Text("End Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Reason *") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                if (error != null) {
                    Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !busy,
                onClick = {
                    when {
                        !AcademyFormat.isValidIsoDate(startDate) || !AcademyFormat.isValidIsoDate(endDate) ->
                            error = "Use YYYY-MM-DD date format."
                        reason.trim().length < 2 ->
                            error = "Please enter a brief reason."
                        else -> onSubmit(startDate, endDate, reason.trim())
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = AcademicAmberBright, contentColor = AcademyNavyDeep),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Submit", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") }
        }
    )
}
