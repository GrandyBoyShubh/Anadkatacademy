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
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.DarkMode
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
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.example.ui.components.DynamicReveal
import com.example.ui.components.DynamicStatStrip
import com.example.ui.components.FeaturedHeroTile
import com.example.ui.components.HubGroupCard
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
 * Dynamic, open Student Home Dashboard:
 * - Bold Deep Teal hero banner with white-contrast Attendance Donut
 * - Single hairline-divided stat strip (Attendance | Avg Score | Fee Due)
 * - Horizontal swipeable Today's Timetable carousel
 * - Grouped inset cards with hairline dividers (no stacked rectangle clutter)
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
            .take(6)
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

    val listState = rememberLazyListState()
    Box(modifier = modifier) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                val totalFee = (student?.totalAnnualFee ?: 0L).coerceAtLeast(1L)
                val paidFee = (student?.paidFee ?: 0L).coerceAtLeast(0L)
                val feeClearRatio = if ((student?.totalAnnualFee ?: 0L) <= 0L) 1f else (paidFee.toFloat() / totalFee.toFloat()).coerceIn(0.08f, 1f)
                Column(modifier = Modifier.fillMaxWidth()) {
                    AcademyHeroBanner(
                        eyebrow = classLabel,
                        title = "Hello, ${profile.displayName.substringBefore(" ").ifBlank { "Student" }}",
                        subtitle = if (profile.rollNumber.isNotBlank()) "Roll #${profile.rollNumber} • Today is ${todaySlot.fullLabel}" else "Today is ${todaySlot.fullLabel}",
                        extraBottomPadding = 26.dp,
                        modifier = Modifier.scrollLinkedHero(listState),
                        trailing = {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                ThemeModeIconButton(tint = Color.White)
                                AttendanceDonutRing(
                                    percentage = attPct,
                                    size = 54.dp,
                                    trackColor = Color.White.copy(alpha = 0.22f),
                                    textColor = Color.White
                                )
                            }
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
                            DynamicStatStrip(
                                items = listOf(
                                    StatMetricItem(
                                        label = "Attendance",
                                        value = if ((student?.attendanceTotal ?: 0L) == 0L) "—" else "$attPct%",
                                        caption = "${student?.attendancePresent ?: 0}/${student?.attendanceTotal ?: 0}",
                                        accent = AcademyTheme.semantic.accentPrimary,
                                        progress = if ((student?.attendanceTotal ?: 0L) == 0L) 0.12f else attPct / 100f
                                    ),
                                    StatMetricItem(
                                        label = "Avg Score",
                                        value = if (results.isEmpty()) "—" else "$avgScore%",
                                        caption = "${results.size} test${if (results.size == 1) "" else "s"}",
                                        accent = AcademyTheme.semantic.accentSecondary,
                                        progress = if (results.isEmpty()) 0.12f else avgScore / 100f
                                    ),
                                    StatMetricItem(
                                        label = "Fee Due",
                                        value = AcademyFormat.formatInr(pendingFee),
                                        caption = if (pendingFee <= 0L) "Clear" else "Pending",
                                        accent = if (pendingFee > 0L) AcademyTheme.semantic.accentTertiary else AcademyTheme.semantic.success,
                                        progress = feeClearRatio,
                                        onClick = onOpenFees
                                    )
                                )
                            )
                        }
                    }
                }
            }

            // Horizontal swipeable Today's Timetable carousel
            item {
                DynamicReveal(index = 2) {
                    HubSectionHeader(
                        eyebrow = "Schedule",
                        title = "Today's Classes (${todaySlot.shortLabel})",
                        subtitle = if (todayClasses.isEmpty()) "No classes today" else "Swipe for your full schedule",
                        accentColor = AcademyTheme.semantic.accentSecondary
                    )
                }
            }
        item {
            DynamicReveal(index = 3) {
                if (todayClasses.isEmpty()) {
                    HubGroupCard {
                        HubRowItem(
                            icon = Icons.Rounded.Schedule,
                            title = "No classes scheduled today",
                            subtitle = "Tap to view full weekly timetable",
                            grouped = true,
                            testTag = "student_home_timetable_preview",
                            onClick = onOpenTimetable
                        )
                    }
                } else {
                    val slotAccents = listOf(
                        AcademicAmberBright,
                        AcademyTheme.semantic.info,
                        AcademyTheme.semantic.success,
                        AcademyTheme.semantic.warning
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        itemsIndexed(todayClasses) { idx, slot ->
                            val metaParts = listOfNotNull(
                                slot.teacherName.takeIf { it.isNotBlank() },
                                slot.room.takeIf { it.isNotBlank() }?.let { "Room $it" }
                            )
                            TimetableCarouselCard(
                                subject = slot.subject,
                                timeLabel = "${slot.startTime} – ${slot.endTime}",
                                meta = if (metaParts.isEmpty()) "Scheduled lecture" else metaParts.joinToString(" • "),
                                accentColor = slotAccents[idx % slotAccents.size],
                                isNext = idx == 0,
                                onClick = onOpenTimetable
                            )
                        }
                    }
                }
            }
        }

        // Upcoming Deadlines in ONE sleek grouped surface
        item {
            DynamicReveal(index = 4) {
                HubSectionHeader(
                    eyebrow = "Action Required",
                    title = "Upcoming Deadlines",
                    subtitle = "Homework, quizzes, online tests & practice",
                    accentColor = AcademyTheme.semantic.accentTertiary
                )
            }
        }
        item {
            val deadlineEntries = buildList {
                if (pendingPdfCount > 0) add("HW")
                if (openQuizCount > 0) add("QUIZ")
                if (openOnlineTestCount > 0) add("TEST")
                if (pendingPracticeCount > 0) add("PRACTICE")
            }
            if (deadlineEntries.isEmpty()) {
                AcademyCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 16.dp),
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
                        Spacer(Modifier.height(4.dp))
                        StatusPill("Clear", AcademyTheme.semantic.success, AcademyTheme.semantic.successContainer)
                    }
                }
            } else {
                HubGroupCard {
                    deadlineEntries.forEachIndexed { idx, key ->
                        when (key) {
                            "HW" -> HubRowItem(
                                icon = Icons.Rounded.Assignment,
                                title = "Homework PDFs Due",
                                subtitle = "$pendingPdfCount assignment${if (pendingPdfCount == 1) "" else "s"} awaiting upload",
                                badgeCount = pendingPdfCount,
                                highlightAccent = true,
                                grouped = true,
                                onClick = onOpenHomework
                            )
                            "QUIZ" -> HubRowItem(
                                icon = Icons.Rounded.Quiz,
                                title = "Lecture Quizzes Open",
                                subtitle = "$openQuizCount timed quiz${if (openQuizCount == 1) "" else "zes"} ready to attempt",
                                badgeCount = openQuizCount,
                                highlightAccent = true,
                                grouped = true,
                                onClick = onOpenLectureQuizzes
                            )
                            "TEST" -> HubRowItem(
                                icon = Icons.Rounded.LaptopChromebook,
                                title = "Online Home Tests",
                                subtitle = "$openOnlineTestCount remote test${if (openOnlineTestCount == 1) "" else "s"} assigned",
                                badgeCount = openOnlineTestCount,
                                grouped = true,
                                onClick = onOpenOnlineTests
                            )
                            "PRACTICE" -> HubRowItem(
                                icon = Icons.Rounded.FactCheck,
                                title = "AI Practice Loop Pending",
                                subtitle = "$pendingPracticeCount checked paper${if (pendingPracticeCount == 1) "" else "s"} need practice PDF upload",
                                badgeCount = pendingPracticeCount,
                                highlightAccent = true,
                                grouped = true,
                                onClick = onOpenCheckedPapers
                            )
                        }
                        if (idx < deadlineEntries.lastIndex) HubRowDivider()
                    }
                }
            }
        }

        // Latest Alerts / Announcements grouped cleanly
        item {
            HubSectionHeader(
                title = "Latest Announcements",
                subtitle = "Targeted to your class & stream",
                eyebrow = "Updates",
                accentColor = AcademyTheme.semantic.accentPrimary
            )
        }
        item {
            HubGroupCard {
                if (updates.isEmpty()) {
                    HubRowItem(
                        icon = Icons.Rounded.Campaign,
                        title = "No announcements yet",
                        subtitle = "Tap to view alerts & profile",
                        grouped = true,
                        onClick = onOpenUpdates
                    )
                } else {
                    updates.take(2).forEachIndexed { idx, u ->
                        HubRowItem(
                            icon = Icons.Rounded.Campaign,
                            title = u.title,
                            subtitle = u.message,
                            grouped = true,
                            onClick = onOpenUpdates
                        )
                        if (idx < updates.take(2).lastIndex) HubRowDivider()
                    }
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
 * Student Grouped Hub: Learn (Daily Work + Featured AI Self-Check + Assessments).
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
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.padding(horizontal = 4.dp)) {
                Text("Learn", style = MaterialTheme.typography.headlineLarge)
                Text(
                    "Daily coursework, schedule, exams & progress graphs",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item { HubSectionHeader("Daily Work") }
        item {
            HubGroupCard {
                HubRowItem(
                    icon = Icons.Rounded.Assignment,
                    title = "Homework & PDFs",
                    subtitle = "View assignments & submit your homework PDFs",
                    badgeCount = pendingPdfCount,
                    highlightAccent = pendingPdfCount > 0,
                    grouped = true,
                    testTag = "hub_student_homework",
                    onClick = onOpenHomework
                )
                HubRowDivider()
                HubRowItem(
                    icon = Icons.Rounded.CalendarMonth,
                    title = "Attendance History",
                    subtitle = "Review your daily Present/Absent record",
                    grouped = true,
                    testTag = "hub_student_attendance",
                    onClick = onOpenAttendance
                )
                HubRowDivider()
                HubRowItem(
                    icon = Icons.Rounded.Schedule,
                    title = "Class Timetable",
                    subtitle = "View your weekly schedule (read-only)",
                    grouped = true,
                    testTag = "hub_student_timetable",
                    onClick = onOpenTimetable
                )
            }
        }

        item {
            Spacer(Modifier.height(2.dp))
            DynamicReveal(index = 1) {
                FeaturedHeroTile(
                    icon = Icons.Rounded.AutoAwesome,
                    eyebrow = "MIT Sir's AI Checker",
                    badgeText = "Self-Check",
                    title = "AI Paper Self-Check",
                    subtitle = "Get red-ink style feedback & 3 practice Qs • Does NOT change marks",
                    testTag = "student_ai_self_check_btn",
                    onClick = onOpenAiSelfCheck
                )
            }
        }

        item { HubSectionHeader("Assessments & Progress") }
        item {
            HubGroupCard {
                HubRowItem(
                    icon = Icons.Rounded.AutoGraph,
                    title = "Test Results",
                    subtitle = "$resultsCount graded test${if (resultsCount == 1) "" else "s"} with marks & feedback",
                    grouped = true,
                    testTag = "hub_student_results",
                    onClick = onOpenTestResults
                )
                HubRowDivider()
                HubRowItem(
                    icon = Icons.Rounded.LaptopChromebook,
                    title = "Online Home Tests",
                    subtitle = "Take assigned remote tests with timer",
                    badgeCount = openOnlineTestCount,
                    grouped = true,
                    testTag = "hub_student_online_tests",
                    onClick = onOpenOnlineTests
                )
                HubRowDivider()
                HubRowItem(
                    icon = Icons.Rounded.Quiz,
                    title = "Lecture Quizzes",
                    subtitle = "Quick timed end-of-lecture checks",
                    badgeCount = openQuizCount,
                    grouped = true,
                    testTag = "hub_student_lecture_quizzes",
                    onClick = onOpenLectureQuizzes
                )
                HubRowDivider()
                HubRowItem(
                    icon = Icons.Rounded.FactCheck,
                    title = "Checked Papers & AI Practice Loop",
                    subtitle = "View wrong questions, 3× practice & upload PDFs",
                    badgeCount = pendingPracticeCount,
                    highlightAccent = pendingPracticeCount > 0,
                    grouped = true,
                    testTag = "hub_student_checked_papers",
                    onClick = onOpenCheckedPapers
                )
                HubRowDivider()
                HubRowItem(
                    icon = Icons.Rounded.AutoGraph,
                    title = "Performance Graphs",
                    subtitle = "Interactive trends, subject charts & HW misses",
                    grouped = true,
                    testTag = "hub_student_performance",
                    onClick = onOpenPerformance
                )
            }
        }
    }
}

/**
 * Student Doubts Hub: Bold asymmetric AI spotlight + clean teacher thread row.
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
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.padding(horizontal = 4.dp)) {
                Text("Doubts", style = MaterialTheme.typography.headlineLarge)
                Text(
                    "Instant step-by-step AI help or direct faculty threads",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            DynamicReveal(index = 1) {
                FeaturedHeroTile(
                    icon = Icons.Rounded.AutoAwesome,
                    eyebrow = "24/7 Tutor",
                    badgeText = "Instant",
                    title = "Ask AI MIT Sir",
                    subtitle = "Upload a photo, PDF, or type your question for step-by-step solutions",
                    testTag = "hub_student_ask_ai",
                    onClick = onOpenAiDoubtSolver
                )
            }
        }

        item {
            HubGroupCard {
                HubRowItem(
                    icon = Icons.Rounded.QuestionAnswer,
                    title = "Ask a Teacher",
                    subtitle = "$pendingTeacherDoubts pending • $solvedTeacherDoubts solved • Privacy-filtered",
                    badgeCount = unreadSolutionsCount,
                    highlightAccent = unreadSolutionsCount > 0,
                    grouped = true,
                    testTag = "hub_student_ask_teacher",
                    onClick = onOpenAskTeacher
                )
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp)
                )
                Text(
                    "Privacy protection is active. Phone numbers, emails, and addresses are automatically masked inside Ask a Doubt threads.",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * Student Grouped Hub: More (2 crisp grouped cards instead of 7 separate rectangles).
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
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.padding(horizontal = 4.dp)) {
                Text("More", style = MaterialTheme.typography.headlineLarge)
                Text(
                    "${profile.displayName} • Class ${profile.gradeInt} • ${profile.branchEnum.shortLabel}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item { HubSectionHeader("Student Services") }
        item {
            HubGroupCard {
                HubRowItem(
                    icon = Icons.Rounded.Payments,
                    title = "Fees & Online Payment",
                    subtitle = if (pendingFee > 0L) "Balance due: ${AcademyFormat.formatInr(pendingFee)} • Razorpay & receipts" else "All fees paid • View receipts",
                    badgeText = if (pendingFee > 0L) "Due" else null,
                    highlightAccent = pendingFee > 0L,
                    grouped = true,
                    testTag = "hub_student_fees",
                    onClick = onOpenFees
                )
                HubRowDivider()
                HubRowItem(
                    icon = Icons.Rounded.NotificationsActive,
                    title = "Exam Updates & Alerts",
                    subtitle = "Targeted notices & push notifications",
                    badgeCount = unreadAlertsCount,
                    grouped = true,
                    testTag = "hub_student_updates",
                    onClick = onOpenUpdates
                )
                HubRowDivider()
                HubRowItem(
                    icon = Icons.Rounded.EventBusy,
                    title = "Apply for Leave",
                    subtitle = "Submit advance leave request & track approval status",
                    grouped = true,
                    testTag = "hub_student_apply_leave",
                    onClick = onOpenApplyLeave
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
                    icon = Icons.Rounded.Person,
                    title = "My Profile & Alert Preferences",
                    subtitle = "Roll number, branch, stream & notification toggle",
                    grouped = true,
                    testTag = "hub_student_profile",
                    onClick = onOpenProfile
                )
                HubRowDivider()
                HubRowItem(
                    icon = Icons.Rounded.Info,
                    title = "About Anadkat Academy",
                    subtitle = "Branches & academy contact details",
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
                    testTag = "hub_student_sign_out",
                    onClick = onSignOut
                )
            }
        }
    }
}
