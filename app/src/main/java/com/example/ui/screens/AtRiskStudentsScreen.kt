package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AcademyBranch
import com.example.data.AcademyFormat
import com.example.data.AcademicBoard
import com.example.data.AdminInboxSeverity
import com.example.data.FeeStatus
import com.example.data.QuizAttempt
import com.example.data.StudentRecord
import com.example.data.TestResult
import com.example.ui.components.AcademyCard
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.StatusPill
import com.example.ui.components.academyGlassTopAppBarColors
import com.example.ui.theme.AcademyTheme
import kotlin.math.roundToInt

enum class RiskLevel(val label: String) {
    CRITICAL("Critical"),
    WATCH("Watch"),
    HEALTHY("Healthy")
}

enum class RiskFilter(val label: String) {
    ALL_AT_RISK("At-Risk"),
    CRITICAL("Critical"),
    WATCH("Watch"),
    LOW_PERFORMANCE("Low Score"),
    LOW_ATTENDANCE("Low Attend"),
    PENDING_FEES("Pending Fees"),
    HEALTHY("On Track"),
    ALL("All")
}

data class AtRiskAssessment(
    val student: StudentRecord,
    val level: RiskLevel,
    val riskScore: Int,
    val avgScorePct: Int?,
    val evalCount: Int,
    val attendancePct: Int?,
    val pendingFeeInr: Long,
    val lowPerformanceFlag: Boolean,
    val criticalPerformanceFlag: Boolean,
    val lowAttendanceFlag: Boolean,
    val criticalAttendanceFlag: Boolean,
    val pendingFeeFlag: Boolean,
    val overdueFeeFlag: Boolean,
    val leftAppFlags: Int,
    val reasons: List<String>
) {
    val isAtRisk: Boolean get() = level != RiskLevel.HEALTHY
}

object AtRiskEvaluator {
    fun evaluateAll(
        students: List<StudentRecord>,
        results: List<TestResult>,
        quizAttempts: List<QuizAttempt>,
        includeFees: Boolean,
        performanceThreshold: Int = 60,
        attendanceThreshold: Int = 75
    ): List<AtRiskAssessment> {
        val criticalPerfCutoff = (performanceThreshold - 20).coerceAtLeast(20)
        val criticalAttCutoff = (attendanceThreshold - 15).coerceAtLeast(35)

        val resultsById = results.groupBy { it.studentId }
        val resultsByUid = results.filter { it.studentOwnerUid.isNotBlank() }.groupBy { it.studentOwnerUid }
        val submittedQuizzes = quizAttempts.filter { it.isSubmitted }
        val quizzesById = submittedQuizzes.groupBy { it.studentId }
        val quizzesByUid = submittedQuizzes.filter { it.studentOwnerUid.isNotBlank() }.groupBy { it.studentOwnerUid }

        return students.map { st ->
            val stResults = (resultsById[st.id].orEmpty() + if (st.ownerUid.isNotBlank()) resultsByUid[st.ownerUid].orEmpty() else emptyList())
                .distinctBy { it.id.ifBlank { "${it.testTitle}_${it.examDate}_${it.marksObtained}" } }
            val stQuizzes = (quizzesById[st.id].orEmpty() + if (st.ownerUid.isNotBlank()) quizzesByUid[st.ownerUid].orEmpty() else emptyList())
                .distinctBy { it.id }

            val allScores = stResults.map { it.percentage } + stQuizzes.map { it.percentage }
            val avgScore = if (allScores.isNotEmpty()) allScores.average().roundToInt() else null
            val evalCount = allScores.size
            val leftAppFlags = stQuizzes.count { it.leftAppDetected }

            val hasAttendance = st.attendanceTotal > 0L
            val attPct = if (hasAttendance) st.attendancePercent else null

            val lowPerf = avgScore != null && avgScore < performanceThreshold
            val critPerf = avgScore != null && avgScore < criticalPerfCutoff
            val lowAtt = attPct != null && attPct < attendanceThreshold
            val critAtt = attPct != null && attPct < criticalAttCutoff

            val pendingFee = if (includeFees) st.pendingFee.coerceAtLeast(0L) else 0L
            val hasPendingFee = includeFees && pendingFee > 0L
            val isOverdueFee = includeFees && pendingFee > 0L &&
                (st.feeStatusEnum == FeeStatus.PENDING || st.paidFee == 0L)

            val reasons = mutableListOf<String>()
            var score = 0

            if (critPerf && avgScore != null) {
                score += 45
                reasons += "Critical score: $avgScore% avg ($evalCount eval${if (evalCount == 1) "" else "s"})"
            } else if (lowPerf && avgScore != null) {
                score += 25
                reasons += "Low performance: $avgScore% avg ($evalCount eval${if (evalCount == 1) "" else "s"})"
            }

            if (critAtt && attPct != null) {
                score += 40
                reasons += "Critical attendance: $attPct% (${st.attendancePresent}/${st.attendanceTotal})"
            } else if (lowAtt && attPct != null) {
                score += 25
                reasons += "Low attendance: $attPct% (${st.attendancePresent}/${st.attendanceTotal})"
            }

            if (isOverdueFee) {
                score += 35
                reasons += "Fee unpaid/overdue: ${AcademyFormat.formatInr(pendingFee)}"
            } else if (hasPendingFee) {
                score += 20
                reasons += "Pending fee balance: ${AcademyFormat.formatInr(pendingFee)}"
            }

            if (leftAppFlags > 0) {
                score += (leftAppFlags * 10).coerceAtMost(20)
                reasons += "$leftAppFlags quiz${if (leftAppFlags == 1) "" else "zes"} auto-submitted (left app)"
            }

            val finalScore = score.coerceIn(0, 100)
            val flagCount = listOf(lowPerf, lowAtt, hasPendingFee).count { it }
            val level = when {
                critPerf || critAtt || isOverdueFee || flagCount >= 2 || finalScore >= 60 -> RiskLevel.CRITICAL
                flagCount == 1 || leftAppFlags > 0 || finalScore >= 20 -> RiskLevel.WATCH
                else -> RiskLevel.HEALTHY
            }

            AtRiskAssessment(
                student = st,
                level = level,
                riskScore = finalScore,
                avgScorePct = avgScore,
                evalCount = evalCount,
                attendancePct = attPct,
                pendingFeeInr = pendingFee,
                lowPerformanceFlag = lowPerf,
                criticalPerformanceFlag = critPerf,
                lowAttendanceFlag = lowAtt,
                criticalAttendanceFlag = critAtt,
                pendingFeeFlag = hasPendingFee,
                overdueFeeFlag = isOverdueFee,
                leftAppFlags = leftAppFlags,
                reasons = reasons
            )
        }.sortedWith(
            compareBy<AtRiskAssessment> {
                when (it.level) {
                    RiskLevel.CRITICAL -> 0
                    RiskLevel.WATCH -> 1
                    RiskLevel.HEALTHY -> 2
                }
            }.thenByDescending { it.riskScore }
                .thenBy { it.student.fullName.lowercase() }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AtRiskStudentsScreen(
    isMainAdmin: Boolean,
    students: List<StudentRecord>,
    results: List<TestResult>,
    quizAttempts: List<QuizAttempt>,
    busy: Boolean,
    onOpenStudent: (StudentRecord) -> Unit,
    onSendFeeReminders: (List<StudentRecord>) -> Unit,
    onSurfaceToInbox: ((List<Triple<StudentRecord, AdminInboxSeverity, String>>) -> Unit)? = null,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current

    var searchQuery by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf(RiskFilter.ALL_AT_RISK) }
    var branchFilter by remember { mutableStateOf<AcademyBranch?>(null) }
    var boardFilter by remember { mutableStateOf<AcademicBoard?>(null) }
    var gradeFilter by remember { mutableStateOf<Int?>(null) }
    var showSettings by remember { mutableStateOf(false) }
    var perfThreshold by remember { mutableIntStateOf(60) }
    var attThreshold by remember { mutableIntStateOf(75) }

    val allAssessments = remember(students, results, quizAttempts, isMainAdmin, perfThreshold, attThreshold) {
        AtRiskEvaluator.evaluateAll(
            students = students,
            results = results,
            quizAttempts = quizAttempts,
            includeFees = isMainAdmin,
            performanceThreshold = perfThreshold,
            attendanceThreshold = attThreshold
        )
    }

    val scopedAssessments = remember(allAssessments, branchFilter, boardFilter, gradeFilter, searchQuery) {
        val q = searchQuery.trim().lowercase()
        allAssessments.filter { item ->
            val st = item.student
            val branchOk = branchFilter == null || st.branchEnum == branchFilter
            val boardOk = boardFilter == null || st.boardEnum == boardFilter
            val gradeOk = gradeFilter == null || st.gradeInt == gradeFilter
            val searchOk = q.isEmpty() ||
                st.fullName.lowercase().contains(q) ||
                st.rollNumber.lowercase().contains(q) ||
                st.parentName.lowercase().contains(q)
            branchOk && boardOk && gradeOk && searchOk
        }
    }

    val criticalCount = remember(scopedAssessments) { scopedAssessments.count { it.level == RiskLevel.CRITICAL } }
    val watchCount = remember(scopedAssessments) { scopedAssessments.count { it.level == RiskLevel.WATCH } }
    val healthyCount = remember(scopedAssessments) { scopedAssessments.count { it.level == RiskLevel.HEALTHY } }
    val lowPerfCount = remember(scopedAssessments) { scopedAssessments.count { it.lowPerformanceFlag } }
    val lowAttCount = remember(scopedAssessments) { scopedAssessments.count { it.lowAttendanceFlag } }
    val pendingFeeList = remember(scopedAssessments) { scopedAssessments.filter { it.pendingFeeFlag }.map { it.student } }
    val totalFlaggedDues = remember(scopedAssessments) { scopedAssessments.sumOf { it.pendingFeeInr } }

    val filteredList = remember(scopedAssessments, activeFilter) {
        when (activeFilter) {
            RiskFilter.ALL_AT_RISK -> scopedAssessments.filter { it.isAtRisk }
            RiskFilter.CRITICAL -> scopedAssessments.filter { it.level == RiskLevel.CRITICAL }
            RiskFilter.WATCH -> scopedAssessments.filter { it.level == RiskLevel.WATCH }
            RiskFilter.LOW_PERFORMANCE -> scopedAssessments.filter { it.lowPerformanceFlag }
            RiskFilter.LOW_ATTENDANCE -> scopedAssessments.filter { it.lowAttendanceFlag }
            RiskFilter.PENDING_FEES -> scopedAssessments.filter { it.pendingFeeFlag }
            RiskFilter.HEALTHY -> scopedAssessments.filter { it.level == RiskLevel.HEALTHY }
            RiskFilter.ALL -> scopedAssessments
        }
    }

    val availableFilters = remember(isMainAdmin) {
        if (isMainAdmin) RiskFilter.entries.toList()
        else RiskFilter.entries.filter { it != RiskFilter.PENDING_FEES }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                colors = academyGlassTopAppBarColors(),
                title = {
                    Column {
                        Text(
                            "At-Risk Students",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "${criticalCount + watchCount} flagged out of ${scopedAssessments.size} students",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("at_risk_back_btn")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (onSurfaceToInbox != null) {
                        val flagged = scopedAssessments.filter { it.isAtRisk }
                        IconButton(
                            onClick = {
                                val alerts = flagged.map { a ->
                                    val sev = if (a.level == RiskLevel.CRITICAL) AdminInboxSeverity.CRITICAL else AdminInboxSeverity.WARNING
                                    val summary = a.reasons.joinToString(" • ").ifBlank { "Score ${a.avgScorePct ?: 0}% • Attendance ${a.attendancePct ?: 0}%" }
                                    Triple(a.student, sev, summary)
                                }
                                onSurfaceToInbox(alerts)
                            },
                            enabled = !busy && flagged.isNotEmpty(),
                            modifier = Modifier.testTag("at_risk_sync_inbox_btn")
                        ) {
                            Icon(
                                Icons.Rounded.Inbox,
                                contentDescription = "Send flagged at-risk students to Admin Inbox"
                            )
                        }
                    }
                    IconButton(
                        onClick = { showSettings = !showSettings },
                        modifier = Modifier.testTag("at_risk_thresholds_btn")
                    ) {
                        Icon(
                            Icons.Rounded.Tune,
                            contentDescription = "Adjust risk thresholds and filters",
                            tint = if (showSettings) AcademyTheme.semantic.goldAccent else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().widthIn(max = 900.dp),
                contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // KPI Strip
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            KpiMetricCard(
                                label = "Critical",
                                value = "$criticalCount",
                                caption = "Needs urgent follow-up",
                                icon = Icons.Rounded.Warning,
                                accent = AcademyTheme.semantic.danger,
                                accentContainer = AcademyTheme.semantic.dangerContainer,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { activeFilter = RiskFilter.CRITICAL }
                                    .testTag("at_risk_kpi_critical")
                            )
                            KpiMetricCard(
                                label = "Watchlist",
                                value = "$watchCount",
                                caption = "1 warning indicator",
                                icon = Icons.Rounded.AutoGraph,
                                accent = AcademyTheme.semantic.warning,
                                accentContainer = AcademyTheme.semantic.warningContainer,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { activeFilter = RiskFilter.WATCH }
                                    .testTag("at_risk_kpi_watch")
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            KpiMetricCard(
                                label = "On Track",
                                value = "$healthyCount",
                                caption = "Meeting all targets",
                                icon = Icons.Rounded.CheckCircle,
                                accent = AcademyTheme.semantic.success,
                                accentContainer = AcademyTheme.semantic.successContainer,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { activeFilter = RiskFilter.HEALTHY }
                            )
                            if (isMainAdmin) {
                                KpiMetricCard(
                                    label = "Flagged Dues",
                                    value = AcademyFormat.formatInr(totalFlaggedDues),
                                    caption = "${pendingFeeList.size} student${if (pendingFeeList.size == 1) "" else "s"} pending",
                                    icon = Icons.Rounded.Payments,
                                    accent = AcademyTheme.semantic.goldAccent,
                                    accentContainer = AcademyTheme.semantic.goldContainer,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { activeFilter = RiskFilter.PENDING_FEES }
                                )
                            } else {
                                KpiMetricCard(
                                    label = "Low Score",
                                    value = "$lowPerfCount",
                                    caption = "Below $perfThreshold% avg",
                                    icon = Icons.Rounded.AutoGraph,
                                    accent = AcademyTheme.semantic.goldAccent,
                                    accentContainer = AcademyTheme.semantic.goldContainer,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { activeFilter = RiskFilter.LOW_PERFORMANCE }
                                )
                            }
                        }
                    }
                }

                // Collapsible Thresholds & Class Filter Panel
                item {
                    AnimatedVisibility(visible = showSettings) {
                        AcademyCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Risk Thresholds & Scope", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    IconButton(onClick = { showSettings = false }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Hide filters", modifier = Modifier.size(18.dp))
                                    }
                                }
                                Text("Performance cutoff (flag below %)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(50, 60, 70).forEach { pct ->
                                        FilterChip(
                                            selected = perfThreshold == pct,
                                            onClick = { perfThreshold = pct },
                                            label = { Text("< $pct%") },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        )
                                    }
                                }
                                Text("Attendance cutoff (flag below %)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(65, 75, 80).forEach { pct ->
                                        FilterChip(
                                            selected = attThreshold == pct,
                                            onClick = { attThreshold = pct },
                                            label = { Text("< $pct%") },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        )
                                    }
                                }
                                Text("Branch", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilterChip(
                                        selected = branchFilter == null,
                                        onClick = { branchFilter = null },
                                        label = { Text("All") },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                    AcademyBranch.entries.forEach { br ->
                                        FilterChip(
                                            selected = branchFilter == br,
                                            onClick = { branchFilter = if (branchFilter == br) null else br },
                                            label = { Text(br.shortLabel) },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        )
                                    }
                                }
                                Text("Board & Class", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilterChip(
                                        selected = boardFilter == null,
                                        onClick = { boardFilter = null },
                                        label = { Text("All Boards") },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                    AcademicBoard.entries.forEach { bd ->
                                        FilterChip(
                                            selected = boardFilter == bd,
                                            onClick = { boardFilter = if (boardFilter == bd) null else bd },
                                            label = { Text(bd.shortLabel) },
                                            modifier = Modifier.heightIn(min = 48.dp)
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
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                    (6..12).forEach { gr ->
                                        FilterChip(
                                            selected = gradeFilter == gr,
                                            onClick = { gradeFilter = if (gradeFilter == gr) null else gr },
                                            label = { Text("${gr}th") },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Search Bar + Bulk Fee Reminder Action
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search student, roll #, or parent…") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().testTag("at_risk_search_input")
                    )
                }

                // Filterable Status Indicator Chips
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        availableFilters.forEach { f ->
                            val count = when (f) {
                                RiskFilter.ALL_AT_RISK -> criticalCount + watchCount
                                RiskFilter.CRITICAL -> criticalCount
                                RiskFilter.WATCH -> watchCount
                                RiskFilter.LOW_PERFORMANCE -> lowPerfCount
                                RiskFilter.LOW_ATTENDANCE -> lowAttCount
                                RiskFilter.PENDING_FEES -> pendingFeeList.size
                                RiskFilter.HEALTHY -> healthyCount
                                RiskFilter.ALL -> scopedAssessments.size
                            }
                            FilterChip(
                                selected = activeFilter == f,
                                onClick = { activeFilter = f },
                                label = { Text("${f.label} ($count)") },
                                modifier = Modifier.heightIn(min = 48.dp).testTag("at_risk_filter_${f.name.lowercase()}")
                            )
                        }
                    }
                }

                if (isMainAdmin && activeFilter == RiskFilter.PENDING_FEES && pendingFeeList.isNotEmpty()) {
                    item {
                        Button(
                            onClick = { onSendFeeReminders(pendingFeeList) },
                            enabled = !busy,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("at_risk_bulk_fee_remind_btn")
                        ) {
                            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Send Fee Reminders (${pendingFeeList.size})")
                        }
                    }
                }

                if (filteredList.isEmpty()) {
                    item {
                        AcademyCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(28.dp).fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = AcademyTheme.semantic.success,
                                    modifier = Modifier.size(36.dp)
                                )
                                Text(
                                    if (scopedAssessments.isEmpty()) "No matching students" else "No students in this filter",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    if (activeFilter == RiskFilter.ALL_AT_RISK) {
                                        "All students are meeting performance, attendance, and fee targets."
                                    } else {
                                        "Try switching status indicators or adjusting thresholds."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(filteredList, key = { it.student.id }) { assessment ->
                        AtRiskStudentCard(
                            assessment = assessment,
                            isMainAdmin = isMainAdmin,
                            busy = busy,
                            onCallPhone = { phone ->
                                if (phone.isNotBlank()) {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")))
                                    }
                                }
                            },
                            onOpenProfile = { onOpenStudent(assessment.student) },
                            onSendSingleFeeReminder = { onSendFeeReminders(listOf(assessment.student)) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AtRiskStudentCard(
    assessment: AtRiskAssessment,
    isMainAdmin: Boolean,
    busy: Boolean,
    onCallPhone: (String) -> Unit,
    onOpenProfile: () -> Unit,
    onSendSingleFeeReminder: () -> Unit
) {
    val st = assessment.student
    val badgeColor = when (assessment.level) {
        RiskLevel.CRITICAL -> AcademyTheme.semantic.danger
        RiskLevel.WATCH -> AcademyTheme.semantic.warning
        RiskLevel.HEALTHY -> AcademyTheme.semantic.success
    }
    val badgeBg = when (assessment.level) {
        RiskLevel.CRITICAL -> AcademyTheme.semantic.dangerContainer
        RiskLevel.WATCH -> AcademyTheme.semantic.warningContainer
        RiskLevel.HEALTHY -> AcademyTheme.semantic.successContainer
    }
    val callablePhone = st.parentPhone.ifBlank { st.studentPhone }

    AcademyCard(
        onClick = if (isMainAdmin) onOpenProfile else null,
        modifier = Modifier.fillMaxWidth().testTag("at_risk_card_${st.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        st.fullName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        buildString {
                            if (st.rollNumber.isNotBlank()) append("#${st.rollNumber} • ")
                            append(AcademyFormat.batchDisplayLabel(st.boardEnum, st.gradeInt, st.streamEnum, st.branchEnum))
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
                StatusPill(
                    text = "${assessment.level.label.uppercase()} • ${assessment.riskScore}",
                    color = badgeColor,
                    containerColor = badgeBg
                )
            }

            // Visual risk meter
            if (assessment.isAtRisk) {
                LinearProgressIndicator(
                    progress = { (assessment.riskScore / 100f).coerceIn(0.05f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(50)),
                    color = badgeColor,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            }

            // 3-Pillar Metric Strip
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RiskMetricBadge(
                    icon = Icons.Rounded.AutoGraph,
                    label = if (assessment.avgScorePct != null) "Score ${assessment.avgScorePct}%" else "No Scores",
                    flagged = assessment.lowPerformanceFlag,
                    critical = assessment.criticalPerformanceFlag
                )
                RiskMetricBadge(
                    icon = Icons.Rounded.EventBusy,
                    label = if (assessment.attendancePct != null) "Attend ${assessment.attendancePct}%" else "No Attend",
                    flagged = assessment.lowAttendanceFlag,
                    critical = assessment.criticalAttendanceFlag
                )
                if (isMainAdmin) {
                    RiskMetricBadge(
                        icon = Icons.Rounded.Payments,
                        label = if (assessment.pendingFeeFlag) "Due ${AcademyFormat.formatInr(assessment.pendingFeeInr)}" else "Fees Clear",
                        flagged = assessment.pendingFeeFlag,
                        critical = assessment.overdueFeeFlag
                    )
                }
                if (assessment.leftAppFlags > 0) {
                    RiskMetricBadge(
                        icon = Icons.Rounded.Security,
                        label = "${assessment.leftAppFlags} Left App",
                        flagged = true,
                        critical = true
                    )
                }
            }

            // Concrete Risk Reasons
            if (assessment.reasons.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = badgeBg.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        assessment.reasons.forEach { r ->
                            Text(
                                "• $r",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Action Row
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (callablePhone.isNotBlank()) {
                    OutlinedButton(
                        onClick = { onCallPhone(callablePhone) },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (st.parentPhone.isNotBlank()) "Call Parent" else "Call")
                    }
                }
                if (isMainAdmin && assessment.pendingFeeFlag) {
                    OutlinedButton(
                        onClick = onSendSingleFeeReminder,
                        enabled = !busy,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Remind Fee")
                    }
                }
                if (isMainAdmin) {
                    Button(
                        onClick = onOpenProfile,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Profile")
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.Rounded.ChevronRight, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun RiskMetricBadge(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    flagged: Boolean,
    critical: Boolean
) {
    val fg = when {
        critical -> AcademyTheme.semantic.danger
        flagged -> AcademyTheme.semantic.warning
        else -> AcademyTheme.semantic.goldAccent
    }
    val bg = when {
        critical -> AcademyTheme.semantic.dangerContainer
        flagged -> AcademyTheme.semantic.warningContainer
        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
    }
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = if (flagged) 0.3f else 0.18f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(13.dp))
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (flagged) FontWeight.Bold else FontWeight.Medium,
                color = if (flagged) fg else MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}
