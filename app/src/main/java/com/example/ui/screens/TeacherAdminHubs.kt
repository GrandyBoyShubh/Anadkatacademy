package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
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
import androidx.compose.material.icons.rounded.PendingActions
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.QuestionAnswer
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.ScheduleSend
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AcademyFormat
import com.example.data.AdminInboxItem
import com.example.data.DayOfWeekSlot
import com.example.data.StudentRecord
import com.example.data.TimetableSlot
import com.example.data.UserProfile
import com.example.ui.components.AcademyCard
import com.example.ui.components.AcademyHeroBanner
import com.example.ui.components.HubQuickAction
import com.example.ui.components.HubQuickActionRow
import com.example.ui.components.HubRowItem
import com.example.ui.components.HubSectionHeader
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.StatusPill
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
 * Clean, scannable Main Admin Home Dashboard:
 * - Compact hero banner
 * - Max 4 KPI cards (Active Students, Today's Attendance %, Pending Fees, At-Risk Count)
 * - 1 row of Quick Actions (Mark Attendance, Post Update, Collect Fee)
 * - Prioritized Admin Inbox & Attention strip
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

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            AcademyHeroBanner(
                eyebrow = roleEyebrow,
                title = "Welcome, ${profile.displayName.substringBefore(" ").ifBlank { "Admin" }}",
                subtitle = "$activeStudents active students • $batchesCount batches • Grades 6–12",
                trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ThemeModeIconButton()
                    }
                }
            )
        }

        // Max 4 compact KPI cards
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiMetricCard(
                        label = "Students",
                        value = "$activeStudents",
                        caption = "$batchesCount active batches",
                        icon = Icons.Rounded.Groups,
                        accent = AcademyTheme.semantic.info,
                        accentContainer = AcademyTheme.semantic.infoContainer,
                        modifier = Modifier.weight(1f)
                    )
                    KpiMetricCard(
                        label = "Attendance",
                        value = if (students.isEmpty()) "—" else "$avgAtt%",
                        caption = "Academy avg",
                        icon = Icons.Rounded.EventAvailable,
                        accent = AcademyTheme.semantic.success,
                        accentContainer = AcademyTheme.semantic.successContainer,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiMetricCard(
                        label = "Pending Fees",
                        value = AcademyFormat.formatInr(pendingFees),
                        caption = if (pendingOnlinePayments > 0) "$pendingOnlinePayments Razorpay pending" else "Across all batches",
                        icon = Icons.Rounded.Payments,
                        accent = AcademyTheme.semantic.warning,
                        accentContainer = AcademyTheme.semantic.warningContainer,
                        modifier = Modifier.weight(1f)
                    )
                    KpiMetricCard(
                        label = "At-Risk",
                        value = "$atRiskCount",
                        caption = if (atRiskCount == 0) "All on track" else "Needs follow-up",
                        icon = Icons.Rounded.WarningAmber,
                        accent = if (atRiskCount > 0) AcademyTheme.semantic.danger else AcademyTheme.semantic.success,
                        accentContainer = if (atRiskCount > 0) AcademyTheme.semantic.dangerContainer else AcademyTheme.semantic.successContainer,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 1 row of quick actions
        item {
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

        // Prioritized Needs Attention / Admin Inbox alert strip
        item {
            HubSectionHeader(
                title = "Needs Attention",
                subtitle = "Prioritized alerts and approvals"
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                HubRowItem(
                    icon = Icons.Rounded.Inbox,
                    title = "Admin Inbox",
                    subtitle = if (openInboxCount > 0) "$openInboxCount open alerts awaiting action" else "Inbox is all clear",
                    badgeCount = openInboxCount,
                    highlightAccent = openInboxCount > 0,
                    testTag = "admin_home_inbox_strip",
                    onClick = onOpenInbox
                )
                if (pendingTeacherRequests > 0) {
                    HubRowItem(
                        icon = Icons.Rounded.PersonAdd,
                        title = "Teacher Approvals",
                        subtitle = "$pendingTeacherRequests faculty signup${if (pendingTeacherRequests == 1) "" else "s"} pending review",
                        badgeCount = pendingTeacherRequests,
                        highlightAccent = true,
                        onClick = onOpenTeacherApprovals
                    )
                }
                if (pendingOnlinePayments > 0) {
                    HubRowItem(
                        icon = Icons.Rounded.Payments,
                        title = "Razorpay Verifications",
                        subtitle = "$pendingOnlinePayments online payment${if (pendingOnlinePayments == 1) "" else "s"} to verify",
                        badgeCount = pendingOnlinePayments,
                        highlightAccent = true,
                        onClick = onCollectFee
                    )
                }
                if (pendingTestRequests > 0) {
                    HubRowItem(
                        icon = Icons.Rounded.ScheduleSend,
                        title = "Test Requests",
                        subtitle = "$pendingTestRequests faculty test request${if (pendingTestRequests == 1) "" else "s"} waiting",
                        badgeCount = pendingTestRequests,
                        onClick = onOpenTestRequests
                    )
                }
                if (atRiskCount > 0) {
                    HubRowItem(
                        icon = Icons.Rounded.WarningAmber,
                        title = "At-Risk Students Monitor",
                        subtitle = "$atRiskCount student${if (atRiskCount == 1) "" else "s"} flagged for low score, attendance, or fees",
                        badgeCount = atRiskCount,
                        onClick = onOpenAtRisk
                    )
                }
                if (pendingDoubtsCount > 0) {
                    HubRowItem(
                        icon = Icons.Rounded.QuestionAnswer,
                        title = "Pending Student Doubts",
                        subtitle = "$pendingDoubtsCount doubt thread${if (pendingDoubtsCount == 1) "" else "s"} waiting for reply",
                        badgeCount = pendingDoubtsCount,
                        onClick = onOpenDoubts
                    )
                }
                // Show top 2 latest inbox alerts inline for instant triage
                recentInbox.take(2).forEach { alert ->
                    AcademyCard(onClick = onOpenInbox, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = alert.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = alert.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            StatusPill(
                                text = alert.severityEnum.label,
                                color = AcademyTheme.semantic.warning,
                                containerColor = AcademyTheme.semantic.warningContainer
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Main Admin Grouped Hub: Academics (Operations + Exams & Learning).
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
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Academics", style = MaterialTheme.typography.headlineLarge)
                Text(
                    "Classes 6–12 operations, streams, exams & learning tools",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(6.dp))
        }

        item { HubSectionHeader("Operations") }
        item {
            HubRowItem(
                icon = Icons.Rounded.EventAvailable,
                title = "Attendance",
                subtitle = "Standard-wise Present-Only roster & stream filters",
                highlightAccent = true,
                testTag = "hub_admin_attendance",
                onClick = onOpenAttendance
            )
        }
        item {
            HubRowItem(
                icon = Icons.Rounded.Schedule,
                title = "Class Timetable",
                subtitle = "Create, edit, and move slots across classes & streams",
                testTag = "hub_admin_timetable",
                onClick = onOpenClassTimetable
            )
        }
        item {
            HubRowItem(
                icon = Icons.Rounded.Groups,
                title = "Student Directory & Batches",
                subtitle = "Classes 6–12, Science / Commerce / Arts batches & rosters",
                testTag = "hub_admin_batches",
                onClick = onOpenDirectoryBatches
            )
        }
        item {
            HubRowItem(
                icon = Icons.Rounded.Assignment,
                title = "Homework & PDFs",
                subtitle = "Assign homework, review submissions & PDF packets",
                testTag = "hub_admin_homework",
                onClick = onOpenHomework
            )
        }

        item { HubSectionHeader("Exams & Learning") }
        item {
            HubRowItem(
                icon = Icons.Rounded.ScheduleSend,
                title = "Test Requests",
                subtitle = "Approve or schedule teacher test requests",
                badgeCount = pendingTestRequests,
                testTag = "hub_admin_test_requests",
                onClick = onOpenTestRequests
            )
        }
        item {
            HubRowItem(
                icon = Icons.Rounded.Campaign,
                title = "Exam Updates & Announcements",
                subtitle = "Post targeted syllabus & exam notices",
                testTag = "hub_admin_exam_updates",
                onClick = onOpenExamUpdates
            )
        }
        item {
            HubRowItem(
                icon = Icons.Rounded.Description,
                title = "NCERT Paper Studio",
                subtitle = "Question bank & automated exam paper builder",
                testTag = "hub_admin_paper_studio",
                onClick = onOpenPaperStudio
            )
        }
        item {
            HubRowItem(
                icon = Icons.Rounded.Quiz,
                title = "Lecture Quizzes",
                subtitle = "Timed end-of-lecture quizzes with auto-submit",
                badgeCount = openQuizCount,
                testTag = "hub_admin_lecture_quizzes",
                onClick = onOpenLectureQuizzes
            )
        }
        item {
            HubRowItem(
                icon = Icons.Rounded.LaptopChromebook,
                title = "Online Home Tests",
                subtitle = "Remote tests with countdown & grading desk",
                badgeCount = openOnlineTestCount,
                testTag = "hub_admin_online_tests",
                onClick = onOpenOnlineTests
            )
        }
        item {
            HubRowItem(
                icon = Icons.Rounded.FactCheck,
                title = "Checked Papers & AI Practice Loop",
                subtitle = "Evaluated papers, 3× practice questions & deadline rules",
                badgeCount = checkedPapersCount,
                testTag = "hub_admin_checked_papers",
                onClick = onOpenCheckedPapers
            )
        }
        item {
            HubRowItem(
                icon = Icons.Rounded.QuestionAnswer,
                title = "Student Doubts Inbox",
                subtitle = "Review & solve doubt threads with privacy filters",
                badgeCount = pendingDoubtsCount,
                testTag = "hub_admin_doubts",
                onClick = onOpenDoubts
            )
        }
    }
}

/**
 * Main Admin Grouped Hub: More (People & Approvals, Communication & Monitoring, Integrations & Account).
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
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("More & Settings", style = MaterialTheme.typography.headlineLarge)
                Text(
                    "${profile.displayName} • ${if (isPrimaryAdmin) "Primary Owner" else "Co-Admin"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(6.dp))
        }

        item { HubSectionHeader("People & Approvals") }
        item {
            HubRowItem(
                icon = Icons.Rounded.PersonAdd,
                title = "Teacher Approvals",
                subtitle = "Review & approve faculty registrations",
                badgeCount = pendingTeacherRequests,
                highlightAccent = pendingTeacherRequests > 0,
                testTag = "hub_admin_teacher_approvals",
                onClick = onOpenTeacherApprovals
            )
        }
        item {
            HubRowItem(
                icon = Icons.Rounded.AdminPanelSettings,
                title = "Co-Admin Management",
                subtitle = "$coAdminCount co-admin account${if (coAdminCount == 1) "" else "s"} configured",
                testTag = "hub_admin_co_admins",
                onClick = onOpenCoAdmins
            )
        }
        item {
            HubRowItem(
                icon = Icons.Rounded.EventBusy,
                title = "Leave Management",
                subtitle = "Casual & approved leaves, request review workflow",
                badgeCount = pendingLeaveCount,
                testTag = "hub_admin_leave_management",
                onClick = onOpenLeaveManagement
            )
        }
        item {
            HubRowItem(
                icon = Icons.Rounded.WarningAmber,
                title = "At-Risk Monitor",
                subtitle = "Low score, low attendance & fee risk analytics",
                badgeCount = atRiskCount,
                testTag = "hub_admin_at_risk",
                onClick = onOpenAtRisk
            )
        }

        item { HubSectionHeader("Communication & Monitoring") }
        item {
            HubRowItem(
                icon = Icons.Rounded.Campaign,
                title = "Academy Popups & Announcements",
                subtitle = "Schedule events, ads & frequency-capped modals",
                badgeCount = activePopupsCount,
                testTag = "hub_admin_popups",
                onClick = onOpenPopups
            )
        }
        item {
            HubRowItem(
                icon = Icons.Rounded.MonitorHeart,
                title = "Usage Monitoring Dashboard",
                subtitle = "Active users, recent activity logs & feature volume",
                testTag = "hub_admin_usage_monitoring",
                onClick = onOpenUsageMonitoring
            )
        }
        item {
            HubRowItem(
                icon = Icons.Rounded.Security,
                title = "Privacy Filter Controls",
                subtitle = "Role-based masking in messaging & Ask a Doubt",
                testTag = "hub_admin_privacy_filters",
                onClick = onOpenDoubtsPrivacy
            )
        }

        item { HubSectionHeader("Integrations & System") }
        item {
            HubRowItem(
                icon = Icons.Rounded.FolderShared,
                title = "Team Office Attachment API",
                subtitle = "Configure endpoint & auth token scaffold",
                testTag = "hub_admin_team_office",
                onClick = onOpenTeamOffice
            )
        }
        item {
            HubRowItem(
                icon = Icons.Rounded.CloudUpload,
                title = "Google Drive Video Bridge",
                subtitle = "Manage doubt video upload integration",
                onClick = onOpenDriveBridge
            )
        }
        item {
            HubRowItem(
                icon = Icons.Rounded.Payments,
                title = "Razorpay Gateway Settings",
                subtitle = "Configure live fee checkout verification",
                onClick = onOpenRazorpaySettings
            )
        }
        item {
            HubRowItem(
                icon = Icons.Rounded.NotificationsActive,
                title = "Messaging Gateway Settings",
                subtitle = "WhatsApp/SMS absent alert setup (Not configured yet)",
                testTag = "hub_admin_messaging_gateway",
                onClick = onOpenMessagingGateway
            )
        }
        item {
            HubRowItem(
                icon = Icons.Rounded.NotificationsActive,
                title = "Notification Settings",
                subtitle = "Push alerts, sound & reminder channels",
                onClick = onOpenNotificationSettings
            )
        }
        item {
            HubRowItem(
                icon = Icons.Rounded.Download,
                title = "Export Reports",
                subtitle = "Download CSV & PDF registers",
                onClick = onOpenExportReports
            )
        }

        item { HubSectionHeader("Account & Appearance") }
        item {
            HubRowItem(
                icon = if (themeController.isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                title = if (themeController.isDark) "Dark Mode Active" else "Light Mode Active",
                subtitle = "Tap switch to toggle theme parity",
                onClick = themeController.onToggle,
                trailing = {
                    Switch(
                        checked = themeController.isDark,
                        onCheckedChange = { themeController.onSetDark(it) }
                    )
                }
            )
        }
        item {
            HubRowItem(
                icon = Icons.Rounded.Edit,
                title = "Edit Profile",
                subtitle = "Update display name, branch & contact info",
                onClick = onOpenEditProfile
            )
        }
        item {
            HubRowItem(
                icon = Icons.Rounded.Info,
                title = "About Anadkat Academy",
                subtitle = "Branches, contact details & academy info",
                onClick = onOpenAbout
            )
        }
        item {
            HubRowItem(
                icon = Icons.AutoMirrored.Rounded.Logout,
                title = "Sign Out",
                subtitle = "Log out safely from this device",
                testTag = "hub_admin_sign_out",
                onClick = onSignOut
            )
        }
    }
}

/**
 * Clean, scannable Teacher Home Dashboard:
 * - Today's Class Timetable preview
 * - Pending doubt / submission counts (max 3 compact KPI cards)
 * - 1 row of Quick Actions (Mark Attendance, Create Homework, Start Lecture Quiz)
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
            .take(4)
    }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            AcademyHeroBanner(
                eyebrow = "Faculty Portal • ${profile.branchEnum.shortLabel}",
                title = "Welcome, ${profile.displayName.substringBefore(" ").ifBlank { "Teacher" }}",
                subtitle = "${todaySlot.fullLabel} • ${todayClasses.size} class${if (todayClasses.size == 1) "" else "es"} scheduled today",
                trailing = { ThemeModeIconButton() }
            )
        }

        // Max 3 compact KPI cards
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                KpiMetricCard(
                    label = "Students",
                    value = "$studentsCount",
                    caption = "Roster",
                    icon = Icons.Rounded.Groups,
                    accent = AcademyTheme.semantic.info,
                    accentContainer = AcademyTheme.semantic.infoContainer,
                    modifier = Modifier.weight(1f)
                )
                KpiMetricCard(
                    label = "Doubts",
                    value = "$pendingDoubtsCount",
                    caption = "Pending",
                    icon = Icons.Rounded.QuestionAnswer,
                    accent = if (pendingDoubtsCount > 0) AcademyTheme.semantic.warning else AcademyTheme.semantic.success,
                    accentContainer = if (pendingDoubtsCount > 0) AcademyTheme.semantic.warningContainer else AcademyTheme.semantic.successContainer,
                    modifier = Modifier.weight(1f)
                )
                KpiMetricCard(
                    label = "Reviews",
                    value = "$pendingSubmissionsCount",
                    caption = "HW PDFs",
                    icon = Icons.Rounded.Assignment,
                    accent = AcademyTheme.semantic.goldAccent,
                    accentContainer = AcademyTheme.semantic.goldContainer,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 1 row of quick actions
        item {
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

        // Today's Class Timetable preview
        item {
            HubSectionHeader(
                title = "Today's Timetable (${todaySlot.shortLabel})",
                subtitle = "Tap any item to open full schedule"
            )
        }
        item {
            if (todayClasses.isEmpty()) {
                HubRowItem(
                    icon = Icons.Rounded.Schedule,
                    title = "No classes scheduled for ${todaySlot.fullLabel}",
                    subtitle = "Tap to view the full weekly timetable",
                    onClick = onOpenTimetable
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    todayClasses.forEach { slot ->
                        HubRowItem(
                            icon = Icons.Rounded.Schedule,
                            title = "${slot.subject} • Class ${slot.gradeInt}",
                            subtitle = "${slot.startTime} – ${slot.endTime}${if (slot.room.isNotBlank()) " • Room ${slot.room}" else ""}",
                            onClick = onOpenTimetable
                        )
                    }
                }
            }
        }

        // Needs Attention
        item {
            HubSectionHeader("Needs Attention")
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                HubRowItem(
                    icon = Icons.Rounded.QuestionAnswer,
                    title = "Student Doubts",
                    subtitle = if (pendingDoubtsCount > 0) "$pendingDoubtsCount unanswered doubts" else "All doubts resolved",
                    badgeCount = pendingDoubtsCount,
                    highlightAccent = pendingDoubtsCount > 0,
                    onClick = onOpenDoubts
                )
                HubRowItem(
                    icon = Icons.Rounded.Assignment,
                    title = "Homework PDF Reviews",
                    subtitle = if (pendingSubmissionsCount > 0) "$pendingSubmissionsCount submission${if (pendingSubmissionsCount == 1) "" else "s"} to check" else "Up to date",
                    badgeCount = pendingSubmissionsCount,
                    onClick = onOpenSubmissions
                )
                if (pendingTestRequestsCount > 0) {
                    HubRowItem(
                        icon = Icons.Rounded.ScheduleSend,
                        title = "Test Requests",
                        subtitle = "$pendingTestRequestsCount pending request${if (pendingTestRequestsCount == 1) "" else "s"}",
                        badgeCount = pendingTestRequestsCount,
                        onClick = onOpenTestRequests
                    )
                }
            }
        }
    }
}

/**
 * Teacher Grouped Hub: Classes (Daily + Tracking).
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
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Classes", style = MaterialTheme.typography.headlineLarge)
                Text(
                    "Daily class operations & student progress tracking",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(6.dp))
        }

        item { HubSectionHeader("Daily") }
        item {
            HubRowItem(
                icon = Icons.Rounded.EventAvailable,
                title = "Attendance",
                subtitle = "Standard-wise Present-Only roster & stream filters",
                highlightAccent = true,
                testTag = "hub_teacher_attendance",
                onClick = onOpenAttendance
            )
        }
        item {
            HubRowItem(
                icon = Icons.Rounded.Schedule,
                title = "Class Timetable",
                subtitle = "View weekly class schedule (read-only)",
                testTag = "hub_teacher_timetable",
                onClick = onOpenTimetable
            )
        }
        item {
            HubRowItem(
                icon = Icons.Rounded.Assignment,
                title = "Homework & PDFs",
                subtitle = "Assign homework packets & review submissions",
                badgeCount = pendingSubmissionsCount,
                testTag = "hub_teacher_homework",
                onClick = onOpenHomework
            )
        }

        item { HubSectionHeader("Tracking") }
        item {
            HubRowItem(
                icon = Icons.Rounded.WarningAmber,
                title = "At-Risk Monitor",
                subtitle = "Students flagged for low score or attendance",
                badgeCount = atRiskCount,
                testTag = "hub_teacher_at_risk",
                onClick = onOpenAtRisk
            )
        }
        item {
            HubRowItem(
                icon = Icons.Rounded.Analytics,
                title = "Test Results & Test Requests",
                subtitle = "Publish marks or submit test schedule requests",
                badgeCount = pendingTestRequestsCount,
                testTag = "hub_teacher_results_requests",
                onClick = onOpenResultsAndRequests
            )
        }
    }
}

/**
 * Teacher Grouped Hub: Tests & AI (Assessments + Doubts).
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
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Tests & AI", style = MaterialTheme.typography.headlineLarge)
                Text(
                    "Assessments, automated checking & doubt resolution",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(6.dp))
        }

        item { HubSectionHeader("Assessments") }
        item {
            HubRowItem(
                icon = Icons.Rounded.AutoAwesome,
                title = "AI Test Checker",
                subtitle = "Grade answer sheets & generate structured feedback",
                highlightAccent = true,
                testTag = "hub_teacher_ai_checker",
                onClick = onOpenAiTestChecker
            )
        }
        item {
            HubRowItem(
                icon = Icons.Rounded.Description,
                title = "NCERT Paper Studio",
                subtitle = "Question bank & automated exam paper builder",
                testTag = "hub_teacher_paper_studio",
                onClick = onOpenPaperStudio
            )
        }
        item {
            HubRowItem(
                icon = Icons.Rounded.Quiz,
                title = "Lecture Quizzes",
                subtitle = "Timed end-of-lecture checks with auto-submit",
                badgeCount = openQuizCount,
                testTag = "hub_teacher_lecture_quizzes",
                onClick = onOpenLectureQuizzes
            )
        }
        item {
            HubRowItem(
                icon = Icons.Rounded.LaptopChromebook,
                title = "Online Home Tests",
                subtitle = "Assign remote tests & grade submissions",
                badgeCount = openOnlineTestCount,
                testTag = "hub_teacher_online_tests",
                onClick = onOpenOnlineTests
            )
        }
        item {
            HubRowItem(
                icon = Icons.Rounded.FactCheck,
                title = "Checked Papers & AI Practice",
                subtitle = "Review evaluated papers & practice loop verification",
                badgeCount = checkedPapersCount,
                testTag = "hub_teacher_checked_papers",
                onClick = onOpenCheckedPapers
            )
        }

        item { HubSectionHeader("Doubts") }
        item {
            HubRowItem(
                icon = Icons.Rounded.QuestionAnswer,
                title = "Ask a Doubt Inbox",
                subtitle = "Solve student doubts with privacy filter controls",
                badgeCount = pendingDoubtsCount,
                highlightAccent = pendingDoubtsCount > 0,
                testTag = "hub_teacher_doubts_inbox",
                onClick = onOpenDoubtsInbox
            )
        }
    }
}

/**
 * Teacher Grouped Hub: More (Leave, Inbox, Announcements, Theme, Account).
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
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("More", style = MaterialTheme.typography.headlineLarge)
                Text(
                    "${profile.displayName} • ${profile.branchEnum.shortLabel} Faculty",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(6.dp))
        }

        item { HubSectionHeader("Workspace") }
        item {
            HubRowItem(
                icon = Icons.Rounded.EventBusy,
                title = "Leave Management",
                subtitle = "Casual & approved leaves, request review workflow",
                badgeCount = pendingLeaveCount,
                testTag = "hub_teacher_leave",
                onClick = onOpenLeaveManagement
            )
        }
        item {
            HubRowItem(
                icon = Icons.Rounded.Inbox,
                title = "Admin Inbox",
                subtitle = "Student alerts & update notices",
                badgeCount = openInboxCount,
                testTag = "hub_teacher_inbox",
                onClick = onOpenAdminInbox
            )
        }
        item {
            HubRowItem(
                icon = Icons.Rounded.Campaign,
                title = "Announcements & Updates",
                subtitle = "View & submit exam announcements",
                testTag = "hub_teacher_announcements",
                onClick = onOpenAnnouncements
            )
        }

        item { HubSectionHeader("Account & Appearance") }
        item {
            HubRowItem(
                icon = if (themeController.isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                title = if (themeController.isDark) "Dark Mode Active" else "Light Mode Active",
                subtitle = "Toggle Light / Dark theme",
                onClick = themeController.onToggle,
                trailing = {
                    Switch(
                        checked = themeController.isDark,
                        onCheckedChange = { themeController.onSetDark(it) }
                    )
                }
            )
        }
        item {
            HubRowItem(
                icon = Icons.Rounded.Edit,
                title = "Edit Profile",
                subtitle = "Update subjects, branch & phone",
                onClick = onOpenEditProfile
            )
        }
        item {
            HubRowItem(
                icon = Icons.Rounded.NotificationsActive,
                title = "Notification Settings",
                subtitle = "Push alerts & reminder preferences",
                onClick = onOpenNotificationSettings
            )
        }
        item {
            HubRowItem(
                icon = Icons.Rounded.Info,
                title = "About Anadkat Academy",
                subtitle = "Branches & contact details",
                onClick = onOpenAbout
            )
        }
        item {
            HubRowItem(
                icon = Icons.AutoMirrored.Rounded.Logout,
                title = "Sign Out",
                subtitle = "Log out safely from this device",
                onClick = onSignOut
            )
        }
    }
}
