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
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LaptopChromebook
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.QuestionAnswer
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Schedule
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
import com.example.data.DayOfWeekSlot
import com.example.data.ExamUpdate
import com.example.data.StudentRecord
import com.example.data.TestResult
import com.example.data.TimetableSlot
import com.example.data.UserProfile
import com.example.ui.components.AcademyCard
import com.example.ui.components.AcademyHeroBanner
import com.example.ui.components.AttendanceDonutRing
import com.example.ui.components.HubRowItem
import com.example.ui.components.HubSectionHeader
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.AcademyTheme
import com.example.ui.theme.LocalThemeController
import com.example.ui.theme.ThemeModeIconButton
import java.util.Calendar
import kotlin.math.roundToInt

private fun studentTodaySlot(): DayOfWeekSlot = when (Calendar.getInstance().get(Calendar.DAY_OF_WEEK)) {
    Calendar.MONDAY -> DayOfWeekSlot.MON
    Calendar.TUESDAY -> DayOfWeekSlot.TUE
    Calendar.WEDNESDAY -> DayOfWeekSlot.WED
    Calendar.THURSDAY -> DayOfWeekSlot.THU
    Calendar.FRIDAY -> DayOfWeekSlot.FRI
    Calendar.SATURDAY -> DayOfWeekSlot.SAT
    else -> DayOfWeekSlot.SUN
}

/**
 * Clean, scannable Student Home Dashboard:
 * - Hero banner with attendance donut
 * - Max 3 compact KPI cards (Attendance %, Avg Score, Fee Balance)
 * - Today's Class Timetable preview
 * - Upcoming Deadlines (homework, quizzes, online tests, AI practice loop)
 * - Latest Alerts / Announcements (top 2)
 */
@Composable
fun StudentCleanHomeDashboard(
    profile: UserProfile,
    student: StudentRecord?,
    results: List<TestResult>,
    updates: List<ExamUpdate>,
    timetableSlots: List<TimetableSlot>,
    pendingPdfCount: Int,
    openQuizCount: Int,
    openOnlineTestCount: Int,
    pendingPracticeCount: Int,
    onOpenTimetable: () -> Unit,
    onOpenHomework: () -> Unit,
    onOpenLectureQuizzes: () -> Unit,
    onOpenOnlineTests: () -> Unit,
    onOpenCheckedPapers: () -> Unit,
    onOpenUpdates: () -> Unit,
    onOpenFees: () -> Unit,
    modifier: Modifier = Modifier
) {
    val todaySlot = remember { studentTodaySlot() }
    val todayClasses = remember(timetableSlots, profile, student, todaySlot) {
        timetableSlots
            .filter { it.dayEnum == todaySlot && it.matchesStudent(profile, student) }
            .sortedBy { it.sortMinutes }
            .take(4)
    }
    val attPct = student?.attendancePercent ?: 0
    val avgScore = remember(results) {
        if (results.isEmpty()) 0 else results.map { it.percentage }.average().roundToInt()
    }
    val pendingFee = ((student?.totalAnnualFee ?: 0L) - (student?.paidFee ?: 0L)).coerceAtLeast(0L)
    val classLabel = buildString {
        append("${profile.boardEnum.shortLabel} • Class ${profile.gradeInt}")
        if (profile.gradeInt in 11..12) {
            append(" • ${student?.streamDisplayLabel ?: profile.streamEnum.label}")
        }
        append(" • ${profile.branchEnum.shortLabel}")
    }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            AcademyHeroBanner(
                eyebrow = classLabel,
                title = "Hello, ${profile.displayName.substringBefore(" ").ifBlank { "Student" }}",
                subtitle = if (profile.rollNumber.isNotBlank()) "Roll #${profile.rollNumber} • Today is ${todaySlot.fullLabel}" else "Today is ${todaySlot.fullLabel}",
                trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        ThemeModeIconButton()
                        AttendanceDonutRing(percentage = attPct, size = 54.dp)
                    }
                }
            )
        }

        // Max 3 compact KPI cards
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                KpiMetricCard(
                    label = "Attendance",
                    value = if ((student?.attendanceTotal ?: 0L) == 0L) "—" else "$attPct%",
                    caption = "${student?.attendancePresent ?: 0}/${student?.attendanceTotal ?: 0}",
                    icon = Icons.Rounded.EventAvailable,
                    accent = AcademyTheme.semantic.success,
                    accentContainer = AcademyTheme.semantic.successContainer,
                    modifier = Modifier.weight(1f)
                )
                KpiMetricCard(
                    label = "Avg Score",
                    value = if (results.isEmpty()) "—" else "$avgScore%",
                    caption = "${results.size} test${if (results.size == 1) "" else "s"}",
                    icon = Icons.Rounded.AutoGraph,
                    accent = AcademyTheme.semantic.info,
                    accentContainer = AcademyTheme.semantic.infoContainer,
                    modifier = Modifier.weight(1f)
                )
                KpiMetricCard(
                    label = "Fee Due",
                    value = AcademyFormat.formatInr(pendingFee),
                    caption = if (pendingFee <= 0L) "Clear" else "Pending",
                    icon = Icons.Rounded.Payments,
                    accent = if (pendingFee > 0L) AcademyTheme.semantic.warning else AcademyTheme.semantic.success,
                    accentContainer = if (pendingFee > 0L) AcademyTheme.semantic.warningContainer else AcademyTheme.semantic.successContainer,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Today's Class Timetable preview
        item {
            HubSectionHeader(
                title = "Today's Timetable (${todaySlot.shortLabel})",
                subtitle = "Your scheduled classes (read-only)"
            )
        }
        item {
            if (todayClasses.isEmpty()) {
                HubRowItem(
                    icon = Icons.Rounded.Schedule,
                    title = "No classes scheduled today",
                    subtitle = "Tap to view full weekly timetable",
                    testTag = "student_home_timetable_preview",
                    onClick = onOpenTimetable
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    todayClasses.forEach { slot ->
                        HubRowItem(
                            icon = Icons.Rounded.Schedule,
                            title = slot.subject,
                            subtitle = "${slot.startTime} – ${slot.endTime}${if (slot.teacherName.isNotBlank()) " • ${slot.teacherName}" else ""}${if (slot.room.isNotBlank()) " • ${slot.room}" else ""}",
                            onClick = onOpenTimetable
                        )
                    }
                }
            }
        }

        // Upcoming Deadlines
        item {
            HubSectionHeader(
                title = "Upcoming Deadlines",
                subtitle = "Homework, quizzes, online tests & practice"
            )
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val nothingPending = pendingPdfCount == 0 && openQuizCount == 0 && openOnlineTestCount == 0 && pendingPracticeCount == 0
                if (nothingPending) {
                    AcademyCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("You're all caught up", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    "No pending homework, quizzes, or practice tasks right now.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusPill("Clear", AcademyTheme.semantic.success, AcademyTheme.semantic.successContainer)
                        }
                    }
                } else {
                    if (pendingPdfCount > 0) {
                        HubRowItem(
                            icon = Icons.Rounded.Assignment,
                            title = "Homework PDFs Due",
                            subtitle = "$pendingPdfCount assignment${if (pendingPdfCount == 1) "" else "s"} awaiting upload",
                            badgeCount = pendingPdfCount,
                            highlightAccent = true,
                            onClick = onOpenHomework
                        )
                    }
                    if (openQuizCount > 0) {
                        HubRowItem(
                            icon = Icons.Rounded.Quiz,
                            title = "Lecture Quizzes Open",
                            subtitle = "$openQuizCount timed quiz${if (openQuizCount == 1) "" else "zes"} ready to attempt",
                            badgeCount = openQuizCount,
                            highlightAccent = true,
                            onClick = onOpenLectureQuizzes
                        )
                    }
                    if (openOnlineTestCount > 0) {
                        HubRowItem(
                            icon = Icons.Rounded.LaptopChromebook,
                            title = "Online Home Tests",
                            subtitle = "$openOnlineTestCount remote test${if (openOnlineTestCount == 1) "" else "s"} assigned",
                            badgeCount = openOnlineTestCount,
                            onClick = onOpenOnlineTests
                        )
                    }
                    if (pendingPracticeCount > 0) {
                        HubRowItem(
                            icon = Icons.Rounded.FactCheck,
                            title = "AI Practice Loop Pending",
                            subtitle = "$pendingPracticeCount checked paper${if (pendingPracticeCount == 1) "" else "s"} need practice PDF upload",
                            badgeCount = pendingPracticeCount,
                            highlightAccent = true,
                            onClick = onOpenCheckedPapers
                        )
                    }
                }
            }
        }

        // Latest Alerts / Announcements
        item {
            HubSectionHeader(
                title = "Latest Alerts & Announcements",
                subtitle = "Targeted to your class & stream"
            )
        }
        item {
            if (updates.isEmpty()) {
                HubRowItem(
                    icon = Icons.Rounded.Campaign,
                    title = "No announcements yet",
                    subtitle = "Tap to view alerts & profile",
                    onClick = onOpenUpdates
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    updates.take(2).forEach { u ->
                        AcademyCard(onClick = onOpenUpdates, modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = u.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = u.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Student Grouped Hub: Learn (Daily Work + Assessments).
 */
@Composable
fun StudentLearnHub(
    pendingPdfCount: Int,
    openQuizCount: Int,
    openOnlineTestCount: Int,
    pendingPracticeCount: Int,
    resultsCount: Int,
    onOpenHomework: () -> Unit,
    onOpenAttendance: () -> Unit,
    onOpenTimetable: () -> Unit,
    onOpenTestResults: () -> Unit,
    onOpenOnlineTests: () -> Unit,
    onOpenLectureQuizzes: () -> Unit,
    onOpenCheckedPapers: () -> Unit,
    onOpenPerformance: () -> Unit,
    onOpenAiSelfCheck: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Learn", style = MaterialTheme.typography.headlineLarge)
                Text(
                    "Daily coursework, schedule, exams & progress graphs",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(6.dp))
        }

        item { HubSectionHeader("Daily Work") }
        item {
            HubRowItem(
                icon = Icons.Rounded.Assignment,
                title = "Homework & PDFs",
                subtitle = "View assignments & submit your homework PDFs",
                badgeCount = pendingPdfCount,
                highlightAccent = pendingPdfCount > 0,
                testTag = "hub_student_homework",
                onClick = onOpenHomework
            )
        }
        item {
            HubRowItem(
                icon = Icons.Rounded.CalendarMonth,
                title = "Attendance History",
                subtitle = "Review your daily Present/Absent record",
                testTag = "hub_student_attendance",
                onClick = onOpenAttendance
            )
        }
        item {
            HubRowItem(
                icon = Icons.Rounded.Schedule,
                title = "Class Timetable",
                subtitle = "View your weekly schedule (read-only)",
                testTag = "hub_student_timetable",
                onClick = onOpenTimetable
            )
        }

        item { HubSectionHeader("Assessments") }
        item {
            HubRowItem(
                icon = Icons.Rounded.AutoGraph,
                title = "Test Results",
                subtitle = "$resultsCount graded test${if (resultsCount == 1) "" else "s"} with marks & feedback",
                testTag = "hub_student_results",
                onClick = onOpenTestResults
            )
        }
        item {
            HubRowItem(
                icon = Icons.Rounded.LaptopChromebook,
                title = "Online Home Tests",
                subtitle = "Take assigned remote tests with timer",
                badgeCount = openOnlineTestCount,
                testTag = "hub_student_online_tests",
                onClick = onOpenOnlineTests
            )
        }
        item {
            HubRowItem(
                icon = Icons.Rounded.Quiz,
                title = "Lecture Quizzes",
                subtitle = "Quick timed end-of-lecture checks",
                badgeCount = openQuizCount,
                testTag = "hub_student_lecture_quizzes",
                onClick = onOpenLectureQuizzes
            )
        }
        item {
            HubRowItem(
                icon = Icons.Rounded.FactCheck,
                title = "Checked Papers & AI Practice Loop",
                subtitle = "View wrong questions, 3× practice & upload PDFs",
                badgeCount = pendingPracticeCount,
                highlightAccent = pendingPracticeCount > 0,
                testTag = "hub_student_checked_papers",
                onClick = onOpenCheckedPapers
            )
        }
        item {
            HubRowItem(
                icon = Icons.Rounded.AutoAwesome,
                title = "AI Paper Self-Check",
                subtitle = "Check paper • Does NOT change marks",
                testTag = "student_ai_self_check_btn",
                onClick = onOpenAiSelfCheck
            )
        }
        item {
            HubRowItem(
                icon = Icons.Rounded.AutoGraph,
                title = "Performance Graphs",
                subtitle = "Interactive trends, subject charts & HW misses",
                testTag = "hub_student_performance",
                onClick = onOpenPerformance
            )
        }
    }
}

/**
 * Student Doubts Hub: Clean tabbed entry to Ask AI MIT Sir and Ask a Teacher.
 */
@Composable
fun StudentDoubtsHub(
    pendingTeacherDoubts: Int,
    solvedTeacherDoubts: Int,
    unreadSolutionsCount: Int,
    onOpenAiDoubtSolver: () -> Unit,
    onOpenAskTeacher: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Doubts", style = MaterialTheme.typography.headlineLarge)
                Text(
                    "Instant step-by-step AI help or direct faculty threads",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(4.dp))
        }

        item {
            HubRowItem(
                icon = Icons.Rounded.AutoAwesome,
                title = "Ask AI MIT Sir",
                subtitle = "Multimodal step-by-step tutor (photo, PDF & text)",
                highlightAccent = true,
                badgeText = "Instant",
                testTag = "hub_student_ask_ai",
                onClick = onOpenAiDoubtSolver
            )
        }

        item {
            HubRowItem(
                icon = Icons.Rounded.QuestionAnswer,
                title = "Ask a Teacher",
                subtitle = "$pendingTeacherDoubts pending • $solvedTeacherDoubts solved • Privacy-filtered",
                badgeCount = unreadSolutionsCount,
                highlightAccent = unreadSolutionsCount > 0,
                testTag = "hub_student_ask_teacher",
                onClick = onOpenAskTeacher
            )
        }

        item {
            AcademyCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        "Privacy Protection Enabled",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        "Personal contact details such as phone numbers, emails, and addresses are automatically masked inside Ask a Doubt threads.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/**
 * Student Grouped Hub: More (Fees, Exam Updates/Alerts, Apply for Leave, Profile, Theme, Sign Out).
 */
@Composable
fun StudentMoreHub(
    profile: UserProfile,
    pendingFee: Long,
    unreadAlertsCount: Int,
    onOpenFees: () -> Unit,
    onOpenUpdates: () -> Unit,
    onOpenApplyLeave: () -> Unit,
    onOpenProfile: () -> Unit,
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
                    "${profile.displayName} • Class ${profile.gradeInt} • ${profile.branchEnum.shortLabel}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(6.dp))
        }

        item { HubSectionHeader("Student Services") }
        item {
            HubRowItem(
                icon = Icons.Rounded.Payments,
                title = "Fees & Online Payment",
                subtitle = if (pendingFee > 0L) "Balance due: ${AcademyFormat.formatInr(pendingFee)} • Razorpay & receipts" else "All fees paid • View receipts",
                badgeText = if (pendingFee > 0L) "Due" else null,
                highlightAccent = pendingFee > 0L,
                testTag = "hub_student_fees",
                onClick = onOpenFees
            )
        }
        item {
            HubRowItem(
                icon = Icons.Rounded.NotificationsActive,
                title = "Exam Updates & Alerts",
                subtitle = "Targeted notices & push notifications",
                badgeCount = unreadAlertsCount,
                testTag = "hub_student_updates",
                onClick = onOpenUpdates
            )
        }
        item {
            HubRowItem(
                icon = Icons.Rounded.EventBusy,
                title = "Apply for Leave",
                subtitle = "Submit advance leave request & track approval status",
                testTag = "hub_student_apply_leave",
                onClick = onOpenApplyLeave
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
                icon = Icons.Rounded.Person,
                title = "My Profile & Alert Preferences",
                subtitle = "Roll number, branch, stream & notification toggle",
                testTag = "hub_student_profile",
                onClick = onOpenProfile
            )
        }
        item {
            HubRowItem(
                icon = Icons.Rounded.Info,
                title = "About Anadkat Academy",
                subtitle = "Branches & academy contact details",
                onClick = onOpenAbout
            )
        }
        item {
            HubRowItem(
                icon = Icons.AutoMirrored.Rounded.Logout,
                title = "Sign Out",
                subtitle = "Log out safely from this device",
                testTag = "hub_student_sign_out",
                onClick = onSignOut
            )
        }
    }
}
