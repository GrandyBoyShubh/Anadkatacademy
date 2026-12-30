package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.layout.layout
import androidx.compose.ui.zIndex
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.FolderShared
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LaptopChromebook
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.QuestionAnswer
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.ScheduleSend
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.AcademyFormat
import com.example.data.AdminInboxItem
import com.example.data.DayOfWeekSlot
import com.example.data.StudentRecord
import com.example.data.TimetableSlot
import com.example.data.UserProfile
import com.example.ui.components.AcademyGrid12
import com.example.ui.components.AcademyHeroBanner
import com.example.ui.components.DynamicReveal
import com.example.ui.components.DynamicStatGrid
import com.example.ui.components.DynamicStatStrip
import com.example.ui.components.FeaturedHeroTile
import com.example.ui.components.Grid12ItemScope
import com.example.ui.components.HubGroupCard
import com.example.ui.components.HubQuickAction
import com.example.ui.components.HubQuickActionRow
import com.example.ui.components.HubRowDivider
import com.example.ui.components.HubRowItem
import com.example.ui.components.HubSectionHeader
import com.example.ui.components.ScrollProgressBar
import com.example.ui.components.StatMetricItem
import com.example.ui.components.StatusPill
import com.example.ui.components.TimetableCarouselCard
import com.example.ui.components.scrollLinkedHero
import com.example.ui.theme.AcademicAmberBright
import com.example.ui.theme.AcademyTheme
import com.example.ui.theme.LocalThemeController
import com.example.ui.theme.ThemeModeIconButton
import java.util.Calendar
import kotlin.math.roundToInt

private fun currentDayOfWeekSlot(): DayOfWeekSlot = when (Calendar.getInstance().get(Calendar.DAY_OF_WEEK)) {
    Calendar.MONDAY -> DayOfWeekSlot.MON
    Calendar.TUESDAY -> DayOfWeekSlot.TUE
    Calendar.WEDNESDAY -> DayOfWeekSlot.WED
    Calendar.THURSDAY -> DayOfWeekSlot.THU
    Calendar.FRIDAY -> DayOfWeekSlot.FRI
    Calendar.SATURDAY -> DayOfWeekSlot.SAT
    else -> DayOfWeekSlot.SUN
}

/**
 * Dynamic Main Admin Home Dashboard:
 * - Bold Deep Teal command hero
 * - Single 2×2 hairline-divided DynamicStatGrid (replaces 4 stacked boxes)
 * - Pill-shaped quick action capsule strip
 * - Single grouped Needs Attention surface
 */
@Composable
fun AdminHomeDashboard(
    profile: UserProfile,
    isPrimaryAdmin: Boolean,
    students: List<StudentRecord>,
    batchesCount: Int,
    atRiskCount: Int,
    openInboxCount: Int,
    recentInbox: List<AdminInboxItem>,
    pendingTeacherRequests: Int,
    pendingOnlinePayments: Int,
    pendingTestRequests: Int,
    pendingDoubtsCount: Int,
    onMarkAttendance: () -> Unit,
    onPostUpdate: () -> Unit,
    onCollectFee: () -> Unit,
    onOpenInbox: () -> Unit,
    onOpenAtRisk: () -> Unit,
    onOpenTeacherApprovals: () -> Unit,
    onOpenTestRequests: () -> Unit,
    onOpenDoubts: () -> Unit,
    onOpenNotifSettings: () -> Unit,
    onOpenAbout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeStudents = students.size
    val avgAtt = remember(students) {
        if (students.isEmpty()) 0 else students.map { it.attendancePercent }.average().roundToInt()
    }
    val pendingFees = remember(students) {
        students.sumOf { (it.totalAnnualFee - it.paidFee).coerceAtLeast(0L) }
    }
    val roleEyebrow = if (isPrimaryAdmin) "Owner Admin • Command Center" else "Co-Admin • Command Center"
    val listState = rememberLazyListState()
    val semantic = AcademyTheme.semantic

    Box(modifier = modifier) {
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            val feeTotal = remember(students) { students.sumOf { it.totalAnnualFee }.coerceAtLeast(1L) }
            val feeCollectedRatio = remember(students, pendingFees, feeTotal) {
                if (students.isEmpty()) 0.15f else ((feeTotal - pendingFees).toFloat() / feeTotal.toFloat()).coerceIn(0.08f, 1f)
            }
            val riskRatio = if (activeStudents <= 0) 0.10f else (atRiskCount.toFloat() / activeStudents.toFloat()).coerceIn(0.08f, 1f)
            Column(modifier = Modifier.fillMaxWidth()) {
                AcademyHeroBanner(
                    eyebrow = roleEyebrow,
                    title = "Welcome, ${profile.displayName.substringBefore(" ").ifBlank { "Admin" }}",
                    subtitle = "$activeStudents active students • $batchesCount batches • Grades 6–12",
                    extraBottomPadding = 28.dp,
                    modifier = Modifier.scrollLinkedHero(listState),
                    trailing = {
                        ThemeModeIconButton(tint = Color.White)
                    }
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .zIndex(2f)
                        .padding(horizontal = 10.dp)
                        .layout { measurable, constraints ->
                            val placeable = measurable.measure(constraints)
                            val overlapPx = 28.dp.roundToPx()
                            layout(placeable.width, (placeable.height - overlapPx).coerceAtLeast(0)) {
                                placeable.placeRelative(0, -overlapPx)
                            }
                        }
                ) {
                    DynamicReveal(index = 1) {
                        DynamicStatGrid(
                            items = listOf(
                                StatMetricItem(
                                    label = "Students",
                                    value = "$activeStudents",
                                    caption = "$batchesCount active batches",
                                    accent = semantic.accentSecondary,
                                    progress = if (activeStudents > 0) 0.85f else 0.12f
                                ),
                                StatMetricItem(
                                    label = "Attendance",
                                    value = if (students.isEmpty()) "—" else "$avgAtt%",
                                    caption = "Academy avg",
                                    accent = semantic.accentPrimary,
                                    progress = if (students.isEmpty()) 0.12f else avgAtt / 100f,
                                    onClick = onMarkAttendance
                                ),
                                StatMetricItem(
                                    label = "Pending Fees",
                                    value = AcademyFormat.formatInr(pendingFees),
                                    caption = if (pendingOnlinePayments > 0) "$pendingOnlinePayments Razorpay pending" else "Across all batches",
                                    accent = semantic.accentTertiary,
                                    progress = feeCollectedRatio,
                                    onClick = onCollectFee
                                ),
                                StatMetricItem(
                                    label = "At-Risk",
                                    value = "$atRiskCount",
                                    caption = if (atRiskCount == 0) "All on track" else "Needs follow-up",
                                    accent = if (atRiskCount > 0) semantic.danger else semantic.accentPrimary,
                                    progress = if (atRiskCount == 0) 1f else riskRatio,
                                    onClick = onOpenAtRisk
                                )
                            )
                        )
                    }
                }
            }
        }

        // Pill-shaped Quick Action capsule strip
        item {
            DynamicReveal(index = 2) {
                HubQuickActionRow(
                    actions = listOf(
                        HubQuickAction(
                            label = "Attendance",
                            icon = Icons.Rounded.EventAvailable,
                            primary = true,
                            testTag = "admin_qa_attendance",
                            onClick = onMarkAttendance
                        ),
                        HubQuickAction(
                            label = "Post Update",
                            icon = Icons.Rounded.Campaign,
                            testTag = "admin_qa_post_update",
                            onClick = onPostUpdate
                        ),
                        HubQuickAction(
                            label = "Collect Fee",
                            icon = Icons.Rounded.Payments,
                            testTag = "admin_qa_collect_fee",
                            onClick = onCollectFee
                        )
                    )
                )
            }
        }

        // Prioritized Needs Attention inside ONE sleek grouped card
        item {
            DynamicReveal(index = 3) {
                HubSectionHeader(
                    title = "Needs Attention",
                    subtitle = "Prioritized alerts and approvals",
                    eyebrow = "Action Queue",
                    accentColor = semantic.accentTertiary
                )
            }
        }

        item {
            val entries = buildList {
                add("INBOX")
                if (pendingTeacherRequests > 0) add("TEACHERS")
                if (pendingOnlinePayments > 0) add("RZP")
                if (pendingTestRequests > 0) add("TESTS")
                if (atRiskCount > 0) add("RISK")
                if (pendingDoubtsCount > 0) add("DOUBTS")
                recentInbox.take(2).forEachIndexed { idx, _ -> add("ALERT_$idx") }
            }
            HubGroupCard {
                entries.forEachIndexed { idx, key ->
                    when {
                        key == "INBOX" -> HubRowItem(
                            icon = Icons.Rounded.Inbox,
                            title = "Admin Inbox",
                            subtitle = if (openInboxCount > 0) "$openInboxCount open alerts awaiting action" else "Inbox is all clear",
                            badgeCount = openInboxCount,
                            highlightAccent = openInboxCount > 0,
                            grouped = true,
                            testTag = "admin_home_inbox_strip",
                            onClick = onOpenInbox
                        )
                        key == "TEACHERS" -> HubRowItem(
                            icon = Icons.Rounded.PersonAdd,
                            title = "Teacher Approvals",
                            subtitle = "$pendingTeacherRequests faculty signup${if (pendingTeacherRequests == 1) "" else "s"} pending review",
                            badgeCount = pendingTeacherRequests,
                            highlightAccent = true,
                            grouped = true,
                            onClick = onOpenTeacherApprovals
                        )
                        key == "RZP" -> HubRowItem(
                            icon = Icons.Rounded.Payments,
                            title = "Razorpay Verifications",
                            subtitle = "$pendingOnlinePayments online payment${if (pendingOnlinePayments == 1) "" else "s"} to verify",
                            badgeCount = pendingOnlinePayments,
                            highlightAccent = true,
                            grouped = true,
                            onClick = onCollectFee
                        )
                        key == "TESTS" -> HubRowItem(
                            icon = Icons.Rounded.ScheduleSend,
                            title = "Test Requests",
                            subtitle = "$pendingTestRequests faculty test request${if (pendingTestRequests == 1) "" else "s"} waiting",
                            badgeCount = pendingTestRequests,
                            grouped = true,
                            onClick = onOpenTestRequests
                        )
                        key == "RISK" -> HubRowItem(
                            icon = Icons.Rounded.WarningAmber,
                            title = "At-Risk Students Monitor",
                            subtitle = "$atRiskCount student${if (atRiskCount == 1) "" else "s"} flagged for low score, attendance, or fees",
                            badgeCount = atRiskCount,
                            grouped = true,
                            iconTintOverride = AcademyTheme.semantic.danger,
                            iconBgOverride = AcademyTheme.semantic.dangerContainer,
                            onClick = onOpenAtRisk
                        )
                        key == "DOUBTS" -> HubRowItem(
                            icon = Icons.Rounded.QuestionAnswer,
                            title = "Pending Student Doubts",
                            subtitle = "$pendingDoubtsCount doubt thread${if (pendingDoubtsCount == 1) "" else "s"} waiting for reply",
                            badgeCount = pendingDoubtsCount,
                            grouped = true,
                            onClick = onOpenDoubts
                        )
                        key.startsWith("ALERT_") -> {
                            val alert = recentInbox.getOrNull(key.removePrefix("ALERT_").toInt())
                            if (alert != null) {
                                HubRowItem(
                                    icon = Icons.Rounded.NotificationsActive,
                                    title = alert.title,
                                    subtitle = alert.message,
                                    grouped = true,
                                    onClick = onOpenInbox,
                                    trailing = {
                                        StatusPill(
                                            text = alert.severityEnum.label,
                                            color = AcademyTheme.semantic.warning,
                                            containerColor = AcademyTheme.semantic.warningContainer
                                        )
                                    }
                                )
                            }
                        }
                    }
                    if (idx < entries.lastIndex) HubRowDivider()
                }
            }
        }
    }
    ScrollProgressBar(
        listState = listState,
        modifier = Modifier.align(Alignment.TopCenter)
    )
    }
}

/**
 * Main Admin Grouped Hub: Academics (Featured Attendance + 2 grouped surfaces).
 */
@Composable
fun AdminAcademicsHub(
    openQuizCount: Int,
    openOnlineTestCount: Int,
    checkedPapersCount: Int,
    pendingTestRequests: Int,
    pendingDoubtsCount: Int,
    onOpenAttendance: () -> Unit,
    onOpenClassTimetable: () -> Unit,
    onOpenDirectoryBatches: () -> Unit,
    onOpenHomework: () -> Unit,
    onOpenTestRequests: () -> Unit,
    onOpenExamUpdates: () -> Unit,
    onOpenPaperStudio: () -> Unit,
    onOpenLectureQuizzes: () -> Unit,
    onOpenOnlineTests: () -> Unit,
    onOpenCheckedPapers: () -> Unit,
    onOpenDoubts: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.padding(horizontal = 4.dp)) {
                Text("Academics", style = MaterialTheme.typography.headlineLarge)
                Text(
                    "Classes 6–12 operations, streams, exams & learning tools",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            Spacer(Modifier.height(2.dp))
            DynamicReveal(index = 1) {
                FeaturedHeroTile(
                    icon = Icons.Rounded.EventAvailable,
                    eyebrow = "Daily Roll Call",
                    title = "Attendance Roster",
                    subtitle = "Standard-wise Present-Only roster & stream filters",
                    testTag = "hub_admin_attendance",
                    onClick = onOpenAttendance
                )
            }
        }

        item { HubSectionHeader("Operations") }
        item {
            HubGroupCard {
                HubRowItem(
                    icon = Icons.Rounded.Schedule,
                    title = "Class Timetable",
                    subtitle = "Create, edit, and move slots across classes & streams",
                    grouped = true,
                    testTag = "hub_admin_timetable",
                    onClick = onOpenClassTimetable
                )
                HubRowDivider()
                HubRowItem(
                    icon = Icons.Rounded.Groups,
                    title = "Student Directory & Batches",
                    subtitle = "Classes 6–12, Science / Commerce / Arts batches & rosters",
                    grouped = true,
                    testTag = "hub_admin_batches",
                    onClick = onOpenDirectoryBatches
                )
                HubRowDivider()
                HubRowItem(
                    icon = Icons.Rounded.Assignment,
                    title = "Homework & PDFs",
                    subtitle = "Assign homework, review submissions & PDF packets",
                    grouped = true,
                    testTag = "hub_admin_homework",
                    onClick = onOpenHomework
                )
            }
        }

        item { HubSectionHeader("Exams & Learning") }
        item {
            HubGroupCard {
                HubRowItem(
                    icon = Icons.Rounded.ScheduleSend,
                    title = "Test Requests",
                    subtitle = "Approve or schedule teacher test requests",
                    badgeCount = pendingTestRequests,
                    grouped = true,
                    testTag = "hub_admin_test_requests",
                    onClick = onOpenTestRequests
                )
                HubRowDivider()
                HubRowItem(
                    icon = Icons.Rounded.Campaign,
                    title = "Exam Updates & Announcements",
                    subtitle = "Post targeted syllabus & exam notices",
                    grouped = true,
                    testTag = "hub_admin_exam_updates",
                    onClick = onOpenExamUpdates
                )
                HubRowDivider()
                HubRowItem(
                    icon = Icons.Rounded.Description,
                    title = "NCERT Paper Studio",
                    subtitle = "Question bank & automated exam paper builder",
                    grouped = true,
                    testTag = "hub_admin_paper_studio",
                    onClick = onOpenPaperStudio
                )
                HubRowDivider()
                HubRowItem(
                    icon = Icons.Rounded.Quiz,
                    title = "Lecture Quizzes",
                    subtitle = "Timed end-of-lecture quizzes with auto-submit",
                    badgeCount = openQuizCount,
                    grouped = true,
                    testTag = "hub_admin_lecture_quizzes",
                    onClick = onOpenLectureQuizzes
                )
                HubRowDivider()
                HubRowItem(
                    icon = Icons.Rounded.LaptopChromebook,
                    title = "Online Home Tests",
                    subtitle = "Remote tests with countdown & grading desk",
                    badgeCount = openOnlineTestCount,
                    grouped = true,
                    testTag = "hub_admin_online_tests",
                    onClick = onOpenOnlineTests
                )
                HubRowDivider()
                HubRowItem(
                    icon = Icons.Rounded.FactCheck,
                    title = "Checked Papers & AI Practice Loop",
                    subtitle = "Evaluated papers, 3× practice questions & deadline rules",
                    badgeCount = checkedPapersCount,
                    grouped = true,
                    testTag = "hub_admin_checked_papers",
                    onClick = onOpenCheckedPapers
                )
                HubRowDivider()
                HubRowItem(
                    icon = Icons.Rounded.QuestionAnswer,
                    title = "Student Doubts Inbox",
                    subtitle = "Review & solve doubt threads with privacy filters",
                    badgeCount = pendingDoubtsCount,
                    grouped = true,
                    testTag = "hub_admin_doubts",
                    onClick = onOpenDoubts
                )
            }
        }
    }
}

/**
 * Main Admin Grouped Hub: More (4 crisp grouped surfaces instead of 16 stacked rectangles).
 */
@Composable
fun AdminMoreHub(
    profile: UserProfile,
    isPrimaryAdmin: Boolean,
    pendingTeacherRequests: Int,
    coAdminCount: Int,
    pendingLeaveCount: Int,
    atRiskCount: Int,
    activePopupsCount: Int,
    onOpenTeacherApprovals: () -> Unit,
    onOpenCoAdmins: () -> Unit,
    onOpenLeaveManagement: () -> Unit,
    onOpenAtRisk: () -> Unit,
    onOpenPopups: () -> Unit,
    onOpenUsageMonitoring: () -> Unit,
    onOpenDoubtsPrivacy: () -> Unit,
    onOpenTeamOffice: () -> Unit,
    onOpenDriveBridge: () -> Unit,
    onOpenRazorpaySettings: () -> Unit,
    onOpenMessagingGateway: () -> Unit = {},
    onOpenNotificationSettings: () -> Unit,
    onOpenExportReports: () -> Unit,
    onOpenEditProfile: () -> Unit,
    onOpenAbout: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val themeController = LocalThemeController.current

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.padding(horizontal = 4.dp)) {
                Text("More & Settings", style = MaterialTheme.typography.headlineLarge)
                Text(
                    "${profile.displayName} • ${if (isPrimaryAdmin) "Primary Owner" else "Co-Admin"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item { HubSectionHeader("People & Approvals") }
        item {
            HubGroupCard {
                HubRowItem(
                    icon = Icons.Rounded.PersonAdd,
                    title = "Teacher Approvals",
                    subtitle = "Review & approve faculty registrations",
                    badgeCount = pendingTeacherRequests,
                    highlightAccent = pendingTeacherRequests > 0,
                    grouped = true,
                    testTag = "hub_admin_teacher_approvals",
                    onClick = onOpenTeacherApprovals
                )
                HubRowDivider()
                HubRowItem(
                    icon = Icons.Rounded.AdminPanelSettings,
                    title = "Co-Admin Management",
                    subtitle = "$coAdminCount co-admin account${if (coAdminCount == 1) "" else "s"} configured",
                    grouped = true,
                    testTag = "hub_admin_co_admins",
                    onClick = onOpenCoAdmins
                )
                HubRowDivider()
                HubRowItem(
                    icon = Icons.Rounded.EventBusy,
                    title = "Leave Management",
                    subtitle = "Casual & approved leaves, request review workflow",
                    badgeCount = pendingLeaveCount,
                    grouped = true,
                    testTag = "hub_admin_leave_management",
                    onClick = onOpenLeaveManagement
                )
                HubRowDivider()
                HubRowItem(
                    icon = Icons.Rounded.WarningAmber,
                    title = "At-Risk Monitor",
                    subtitle = "Low score, low attendance & fee risk analytics",
                    badgeCount = atRiskCount,
                    grouped = true,
                    testTag = "hub_admin_at_risk",
                    onClick = onOpenAtRisk
                )
            }
        }

        item { HubSectionHeader("Communication & Monitoring") }
        item {
            HubGroupCard {
                HubRowItem(
                    icon = Icons.Rounded.Campaign,
                    title = "Academy Popups & Announcements",
                    subtitle = "Schedule events, ads & frequency-capped modals",
                    badgeCount = activePopupsCount,
                    grouped = true,
                    testTag = "hub_admin_popups",
                    onClick = onOpenPopups
                )
                HubRowDivider()
                HubRowItem(
                    icon = Icons.Rounded.MonitorHeart,
                    title = "Usage Monitoring Dashboard",
                    subtitle = "Active users, recent activity logs & feature volume",
                    grouped = true,
                    testTag = "hub_admin_usage_monitoring",
                    onClick = onOpenUsageMonitoring
                )
                HubRowDivider()
                HubRowItem(
                    icon = Icons.Rounded.Security,
                    title = "Privacy Filter Controls",
                    subtitle = "Role-based masking in messaging & Ask a Doubt",
                    grouped = true,
                    testTag = "hub_admin_privacy_filters",
                    onClick = onOpenDoubtsPrivacy
                )
            }
        }

        item { HubSectionHeader("Integrations & System") }
        item {
            HubGroupCard {
                HubRowItem(
                    icon = Icons.Rounded.FolderShared,
                    title = "Team Office Attachment API",
                    subtitle = "Configure endpoint & auth token scaffold",
                    grouped = true,
                    testTag = "hub_admin_team_office",
                    onClick = onOpenTeamOffice
                )
                HubRowDivider()
                HubRowItem(
                    icon = Icons.Rounded.CloudUpload,
                    title = "Google Drive Video Bridge",
                    subtitle = "Manage doubt video upload integration",
                    grouped = true,
                    onClick = onOpenDriveBridge
                )
                HubRowDivider()
                HubRowItem(
                    icon = Icons.Rounded.Payments,
                    title = "Razorpay Gateway Settings",
                    subtitle = "Configure live fee checkout verification",
                    grouped = true,
                    onClick = onOpenRazorpaySettings
                )
                HubRowDivider()
                HubRowItem(
                    icon = Icons.Rounded.NotificationsActive,
                    title = "Messaging Gateway Settings",
                    subtitle = "WhatsApp/SMS absent alert setup (Not configured yet)",
                    grouped = true,
                    testTag = "hub_admin_messaging_gateway",
                    onClick = onOpenMessagingGateway
                )
                HubRowDivider()
                HubRowItem(
                    icon = Icons.Rounded.NotificationsActive,
                    title = "Notification Settings",
                    subtitle = "Push alerts, sound & reminder channels",
                    grouped = true,
                    onClick = onOpenNotificationSettings
                )
                HubRowDivider()
                HubRowItem(
                    icon = Icons.Rounded.Download,
                    title = "Export Reports",
                    subtitle = "Download CSV & PDF registers",
                    grouped = true,
                    onClick = onOpenExportReports
                )
            }
        }

        item { HubSectionHeader("Account & Appearance") }
        item {
            HubGroupCard {
                HubRowItem(
                    icon = if (themeController.isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                    title = if (themeController.isDark) "Dark Mode Active" else "Light Mode Active",
                    subtitle = "Tap switch to toggle theme parity",
                    grouped = true,
                    onClick = themeController.onToggle,
                    trailing = {
                        Switch(
                            checked = themeController.isDark,
                            onCheckedChange = { themeController.onSetDark(it) }
                        )
                    }
                )
                HubRowDivider()
                HubRowItem(
                    icon = Icons.Rounded.Edit,
                    title = "Edit Profile",
                    subtitle = "Update display name, branch & contact info",
                    grouped = true,
                    onClick = onOpenEditProfile
                )
                HubRowDivider()
                HubRowItem(
                    icon = Icons.Rounded.Info,
                    title = "About Anadkat Academy",
                    subtitle = "Branches, contact details & academy info",
                    grouped = true,
                    onClick = onOpenAbout
                )
                HubRowDivider()
                HubRowItem(
                    icon = Icons.AutoMirrored.Rounded.Logout,
                    title = "Sign Out",
                    subtitle = "Log out safely from this device",
                    grouped = true,
                    iconTintOverride = AcademyTheme.semantic.danger,
                    iconBgOverride = AcademyTheme.semantic.dangerContainer,
                    testTag = "hub_admin_sign_out",
                    onClick = onSignOut
                )
            }
        }
    }
}

/**
 * Dynamic Teacher Home Dashboard:
 * - Deep Teal hero
 * - Capsule Quick Action pills
 * - Single hairline-divided 3-col DynamicStatStrip
 * - Swipeable horizontal Today's Timetable carousel
 * - Single grouped Needs Attention surface
 */
@Composable
fun TeacherHomeDashboard(
    profile: UserProfile,
    studentsCount: Int,
    pendingDoubtsCount: Int,
    pendingSubmissionsCount: Int,
    pendingTestRequestsCount: Int,
    timetableSlots: List<TimetableSlot>,
    onMarkAttendance: () -> Unit,
    onCreateHomework: () -> Unit,
    onStartLectureQuiz: () -> Unit,
    onOpenTimetable: () -> Unit,
    onOpenDoubts: () -> Unit,
    onOpenSubmissions: () -> Unit,
    onOpenTestRequests: () -> Unit,
    modifier: Modifier = Modifier
) {
    val todaySlot = remember { currentDayOfWeekSlot() }
    val todayClasses = remember(timetableSlots, todaySlot) {
        timetableSlots
            .filter { it.dayEnum == todaySlot }
            .sortedBy { it.sortMinutes }
            .take(6)
    }

    val listState = rememberLazyListState()
    val semantic = AcademyTheme.semantic

    Box(modifier = modifier) {
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                AcademyHeroBanner(
                    eyebrow = "Faculty Portal • ${profile.branchesShortLabel}",
                    title = "Welcome, ${profile.displayName.substringBefore(" ").ifBlank { "Teacher" }}",
                    subtitle = "${todaySlot.fullLabel} • ${todayClasses.size} class${if (todayClasses.size == 1) "" else "es"} scheduled today",
                    extraBottomPadding = 26.dp,
                    modifier = Modifier.scrollLinkedHero(listState),
                    trailing = { ThemeModeIconButton(tint = Color.White) }
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .zIndex(2f)
                        .padding(horizontal = 10.dp)
                        .layout { measurable, constraints ->
                            val placeable = measurable.measure(constraints)
                            val overlapPx = 28.dp.roundToPx()
                            layout(placeable.width, (placeable.height - overlapPx).coerceAtLeast(0)) {
                                placeable.placeRelative(0, -overlapPx)
                            }
                        }
                ) {
                    DynamicReveal(index = 1) {
                        DynamicStatStrip(
                            items = listOf(
                                StatMetricItem(
                                    label = "Students",
                                    value = "$studentsCount",
                                    caption = "Roster",
                                    accent = semantic.accentSecondary,
                                    progress = if (studentsCount > 0) 0.84f else 0.12f
                                ),
                                StatMetricItem(
                                    label = "Doubts",
                                    value = "$pendingDoubtsCount",
                                    caption = "Pending",
                                    accent = if (pendingDoubtsCount > 0) semantic.accentTertiary else semantic.accentPrimary,
                                    progress = if (pendingDoubtsCount == 0) 1f else (1f - (pendingDoubtsCount / 15f)).coerceIn(0.18f, 0.9f),
                                    onClick = onOpenDoubts
                                ),
                                StatMetricItem(
                                    label = "Reviews",
                                    value = "$pendingSubmissionsCount",
                                    caption = "HW PDFs",
                                    accent = semantic.accentPrimary,
                                    progress = if (pendingSubmissionsCount == 0) 1f else (1f - (pendingSubmissionsCount / 20f)).coerceIn(0.18f, 0.9f),
                                    onClick = onOpenSubmissions
                                )
                            )
                        )
                    }
                }
            }
        }

        // Capsule Quick Actions
        item {
            DynamicReveal(index = 2) {
                HubQuickActionRow(
                    actions = listOf(
                        HubQuickAction(
                            label = "Attendance",
                            icon = Icons.Rounded.EventAvailable,
                            primary = true,
                            testTag = "teacher_qa_attendance",
                            onClick = onMarkAttendance
                        ),
                        HubQuickAction(
                            label = "Homework",
                            icon = Icons.Rounded.Assignment,
                            testTag = "teacher_qa_homework",
                            onClick = onCreateHomework
                        ),
                        HubQuickAction(
                            label = "Lecture Quiz",
                            icon = Icons.Rounded.Quiz,
                            testTag = "teacher_qa_quiz",
                            onClick = onStartLectureQuiz
                        )
                    )
                )
            }
        }

        // Responsive 12-column grid pairing Today's Classes (7 cols) & Needs Attention (5 cols) on tablets
        item {
            AcademyGrid12(
                gap = 14.dp,
                items = listOf(
                    Grid12ItemScope(span = 7) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            DynamicReveal(index = 3) {
                                HubSectionHeader(
                                    title = "Today's Classes (${todaySlot.shortLabel})",
                                    subtitle = "Swipe or tap any slot to open schedule",
                                    eyebrow = "Schedule",
                                    accentColor = semantic.accentSecondary
                                )
                            }
                            DynamicReveal(index = 4) {
                                if (todayClasses.isEmpty()) {
                                    HubGroupCard {
                                        HubRowItem(
                                            icon = Icons.Rounded.Schedule,
                                            title = "No classes scheduled for ${todaySlot.fullLabel}",
                                            subtitle = "Tap to view the full weekly timetable",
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
                                                meta = "Class ${slot.gradeInt}${if (slot.room.isNotBlank()) " • Room ${slot.room}" else ""}",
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
                                title = "Needs Attention",
                                subtitle = "Doubts, PDFs & requests",
                                eyebrow = "Action Queue",
                                accentColor = semantic.accentTertiary
                            )
                            HubGroupCard {
                                HubRowItem(
                                    icon = Icons.Rounded.QuestionAnswer,
                                    title = "Student Doubts",
                                    subtitle = if (pendingDoubtsCount > 0) "$pendingDoubtsCount unanswered doubts" else "All doubts resolved",
                                    badgeCount = pendingDoubtsCount,
                                    highlightAccent = pendingDoubtsCount > 0,
                                    grouped = true,
                                    onClick = onOpenDoubts
                                )
                                HubRowDivider()
                                HubRowItem(
                                    icon = Icons.Rounded.Assignment,
                                    title = "Homework PDF Reviews",
                                    subtitle = if (pendingSubmissionsCount > 0) "$pendingSubmissionsCount submission${if (pendingSubmissionsCount == 1) "" else "s"} to check" else "Up to date",
                                    badgeCount = pendingSubmissionsCount,
                                    grouped = true,
                                    onClick = onOpenSubmissions
                                )
                                if (pendingTestRequestsCount > 0) {
                                    HubRowDivider()
                                    HubRowItem(
                                        icon = Icons.Rounded.ScheduleSend,
                                        title = "Test Requests",
                                        subtitle = "$pendingTestRequestsCount pending request${if (pendingTestRequestsCount == 1) "" else "s"}",
                                        badgeCount = pendingTestRequestsCount,
                                        grouped = true,
                                        onClick = onOpenTestRequests
                                    )
                                }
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

/**
 * Teacher Grouped Hub: Classes (Daily + Tracking in 2 clean grouped cards).
 */
@Composable
fun TeacherClassesHub(
    atRiskCount: Int,
    pendingSubmissionsCount: Int,
    pendingTestRequestsCount: Int,
    onOpenAttendance: () -> Unit,
    onOpenTimetable: () -> Unit,
    onOpenHomework: () -> Unit,
    onOpenAtRisk: () -> Unit,
    onOpenResultsAndRequests: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.padding(horizontal = 4.dp)) {
                Text("Classes", style = MaterialTheme.typography.headlineLarge)
                Text(
                    "Daily class operations & student progress tracking",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item { HubSectionHeader("Daily") }
        item {
            HubGroupCard {
                HubRowItem(
                    icon = Icons.Rounded.EventAvailable,
                    title = "Attendance",
                    subtitle = "Standard-wise Present-Only roster & stream filters",
                    highlightAccent = true,
                    grouped = true,
                    testTag = "hub_teacher_attendance",
                    onClick = onOpenAttendance
                )
                HubRowDivider()
                HubRowItem(
                    icon = Icons.Rounded.Schedule,
                    title = "Class Timetable",
                    subtitle = "View weekly class schedule (read-only)",
                    grouped = true,
                    testTag = "hub_teacher_timetable",
                    onClick = onOpenTimetable
                )
                HubRowDivider()
                HubRowItem(
                    icon = Icons.Rounded.Assignment,
                    title = "Homework & PDFs",
                    subtitle = "Assign homework packets & review submissions",
                    badgeCount = pendingSubmissionsCount,
                    grouped = true,
                    testTag = "hub_teacher_homework",
                    onClick = onOpenHomework
                )
            }
        }

        item { HubSectionHeader("Tracking") }
        item {
            HubGroupCard {
                HubRowItem(
                    icon = Icons.Rounded.WarningAmber,
                    title = "At-Risk Monitor",
                    subtitle = "Students flagged for low score or attendance",
                    badgeCount = atRiskCount,
                    grouped = true,
                    testTag = "hub_teacher_at_risk",
                    onClick = onOpenAtRisk
                )
                HubRowDivider()
                HubRowItem(
                    icon = Icons.Rounded.Analytics,
                    title = "Test Results & Test Requests",
                    subtitle = "Publish marks or submit test schedule requests",
                    badgeCount = pendingTestRequestsCount,
                    grouped = true,
                    testTag = "hub_teacher_results_requests",
                    onClick = onOpenResultsAndRequests
                )
            }
        }
    }
}

/**
 * Teacher Grouped Hub: Tests & AI (Featured AI Test Checker + grouped lists).
 */
@Composable
fun TeacherTestsAiHub(
    openQuizCount: Int,
    openOnlineTestCount: Int,
    checkedPapersCount: Int,
    pendingDoubtsCount: Int,
    onOpenAiTestChecker: () -> Unit,
    onOpenPaperStudio: () -> Unit,
    onOpenLectureQuizzes: () -> Unit,
    onOpenOnlineTests: () -> Unit,
    onOpenCheckedPapers: () -> Unit,
    onOpenDoubtsInbox: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.padding(horizontal = 4.dp)) {
                Text("Tests & AI", style = MaterialTheme.typography.headlineLarge)
                Text(
                    "Assessments, automated checking & doubt resolution",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            Spacer(Modifier.height(2.dp))
            DynamicReveal(index = 1) {
                FeaturedHeroTile(
                    icon = Icons.Rounded.AutoAwesome,
                    eyebrow = "AI Grading Suite",
                    title = "AI Test Checker",
                    subtitle = "Grade answer sheets, mark mistakes in red ink & generate feedback",
                    testTag = "hub_teacher_ai_checker",
                    onClick = onOpenAiTestChecker
                )
            }
        }

        item { HubSectionHeader("Assessments") }
        item {
            HubGroupCard {
                HubRowItem(
                    icon = Icons.Rounded.Description,
                    title = "NCERT Paper Studio",
                    subtitle = "Question bank & automated exam paper builder",
                    grouped = true,
                    testTag = "hub_teacher_paper_studio",
                    onClick = onOpenPaperStudio
                )
                HubRowDivider()
                HubRowItem(
                    icon = Icons.Rounded.Quiz,
                    title = "Lecture Quizzes",
                    subtitle = "Timed end-of-lecture checks with auto-submit",
                    badgeCount = openQuizCount,
                    grouped = true,
                    testTag = "hub_teacher_lecture_quizzes",
                    onClick = onOpenLectureQuizzes
                )
                HubRowDivider()
                HubRowItem(
                    icon = Icons.Rounded.LaptopChromebook,
                    title = "Online Home Tests",
                    subtitle = "Assign remote tests & grade submissions",
                    badgeCount = openOnlineTestCount,
                    grouped = true,
                    testTag = "hub_teacher_online_tests",
                    onClick = onOpenOnlineTests
                )
                HubRowDivider()
                HubRowItem(
                    icon = Icons.Rounded.FactCheck,
                    title = "Checked Papers & AI Practice",
                    subtitle = "Review evaluated papers & practice loop verification",
                    badgeCount = checkedPapersCount,
                    grouped = true,
                    testTag = "hub_teacher_checked_papers",
                    onClick = onOpenCheckedPapers
                )
            }
        }

        item { HubSectionHeader("Doubts") }
        item {
            HubGroupCard {
                HubRowItem(
                    icon = Icons.Rounded.QuestionAnswer,
                    title = "Ask a Doubt Inbox",
                    subtitle = "Solve student doubts with privacy filter controls",
                    badgeCount = pendingDoubtsCount,
                    highlightAccent = pendingDoubtsCount > 0,
                    grouped = true,
                    testTag = "hub_teacher_doubts_inbox",
                    onClick = onOpenDoubtsInbox
                )
            }
        }
    }
}

/**
 * Teacher Grouped Hub: More (2 clean grouped surfaces).
 */
@Composable
fun TeacherMoreHub(
    profile: UserProfile,
    pendingLeaveCount: Int,
    openInboxCount: Int,
    onOpenLeaveManagement: () -> Unit,
    onOpenAdminInbox: () -> Unit,
    onOpenAnnouncements: () -> Unit,
    onOpenEditProfile: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onOpenAbout: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val themeController = LocalThemeController.current
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.padding(horizontal = 4.dp)) {
                Text("More", style = MaterialTheme.typography.headlineLarge)
                Text(
                    "${profile.displayName} • ${profile.branchesShortLabel} Faculty",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item { HubSectionHeader("Workspace") }
        item {
            HubGroupCard {
                HubRowItem(
                    icon = Icons.Rounded.EventBusy,
                    title = "Leave Management",
                    subtitle = "Casual & approved leaves, request review workflow",
                    badgeCount = pendingLeaveCount,
                    grouped = true,
                    testTag = "hub_teacher_leave",
                    onClick = onOpenLeaveManagement
                )
                HubRowDivider()
                HubRowItem(
                    icon = Icons.Rounded.Inbox,
                    title = "Admin Inbox",
                    subtitle = "Student alerts & update notices",
                    badgeCount = openInboxCount,
                    grouped = true,
                    testTag = "hub_teacher_inbox",
                    onClick = onOpenAdminInbox
                )
                HubRowDivider()
                HubRowItem(
                    icon = Icons.Rounded.Campaign,
                    title = "Announcements & Updates",
                    subtitle = "View & submit exam announcements",
                    grouped = true,
                    testTag = "hub_teacher_announcements",
                    onClick = onOpenAnnouncements
                )
            }
        }

        item { HubSectionHeader("Account & Appearance") }
        item {
            HubGroupCard {
                HubRowItem(
                    icon = if (themeController.isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                    title = if (themeController.isDark) "Dark Mode Active" else "Light Mode Active",
                    subtitle = "Toggle Light / Dark theme",
                    grouped = true,
                    onClick = themeController.onToggle,
                    trailing = {
                        Switch(
                            checked = themeController.isDark,
                            onCheckedChange = { themeController.onSetDark(it) }
                        )
                    }
                )
                HubRowDivider()
                HubRowItem(
                    icon = Icons.Rounded.Edit,
                    title = "Edit Profile",
                    subtitle = "Update subjects, branch & phone",
                    grouped = true,
                    onClick = onOpenEditProfile
                )
                HubRowDivider()
                HubRowItem(
                    icon = Icons.Rounded.NotificationsActive,
                    title = "Notification Settings",
                    subtitle = "Push alerts & reminder preferences",
                    grouped = true,
                    onClick = onOpenNotificationSettings
                )
                HubRowDivider()
                HubRowItem(
                    icon = Icons.Rounded.Info,
                    title = "About Anadkat Academy",
                    subtitle = "Branches & contact details",
                    grouped = true,
                    onClick = onOpenAbout
                )
                HubRowDivider()
                HubRowItem(
                    icon = Icons.AutoMirrored.Rounded.Logout,
                    title = "Sign Out",
                    subtitle = "Log out safely from this device",
                    grouped = true,
                    iconTintOverride = AcademyTheme.semantic.danger,
                    iconBgOverride = AcademyTheme.semantic.dangerContainer,
                    onClick = onSignOut
                )
            }
        }
    }
}
