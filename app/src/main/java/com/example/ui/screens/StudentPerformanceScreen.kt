package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AssignmentLate
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AcademyFormat
import com.example.data.HomeworkAssignment
import com.example.data.HomeworkSubmission
import com.example.data.SubmissionType
import com.example.data.TestResult
import com.example.ui.components.AcademyCard
import com.example.ui.components.EmptyStateView
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.StatusPill
import com.example.ui.components.academyGlassTopAppBarColors
import com.example.ui.theme.AcademicAmberBright
import com.example.ui.theme.AcademyNavy
import com.example.ui.theme.AcademyTheme
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Interactive Student Performance Dashboard with:
 * - Tappable performance trend line chart over time
 * - Tappable subject-wise comparison bar chart
 * - Explicit Test Reports & Homework Misses breakdown
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentPerformanceScreen(
    studentName: String,
    results: List<TestResult>,
    homework: List<HomeworkAssignment>,
    submissions: List<HomeworkSubmission>,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val sortedResults = remember(results) { results.sortedBy { it.examDate } }
    val submittedHwIds = remember(submissions) { submissions.map { it.homeworkId }.toSet() }
    val today = remember { AcademyFormat.todayIso() }
    val missedHomework = remember(homework, submittedHwIds, today) {
        homework.filter { hw ->
            hw.submissionTypeEnum == SubmissionType.HOME_PDF_REQUIRED &&
                hw.id !in submittedHwIds &&
                hw.dueDate.isNotBlank() &&
                hw.dueDate < today
        }
    }
    val pendingHomework = remember(homework, submittedHwIds, today) {
        homework.filter { hw ->
            hw.submissionTypeEnum == SubmissionType.HOME_PDF_REQUIRED &&
                hw.id !in submittedHwIds &&
                (hw.dueDate.isBlank() || hw.dueDate >= today)
        }
    }
    val avgPct = remember(sortedResults) {
        if (sortedResults.isEmpty()) 0 else sortedResults.map { it.percentage }.average().roundToInt()
    }
    val subjectStats = remember(sortedResults) {
        sortedResults.groupBy { it.subject.ifBlank { "General" } }
            .map { (subj, list) ->
                subj to list.map { it.percentage }.average().coerceIn(0.0, 100.0)
            }
            .sortedByDescending { it.second }
    }

    var selectedTrendIdx by remember(sortedResults) { mutableIntStateOf((sortedResults.size - 1).coerceAtLeast(0)) }
    var selectedSubjectIdx by remember(subjectStats) { mutableIntStateOf(0) }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        topBar = {
            TopAppBar(
                colors = academyGlassTopAppBarColors(),
                title = { Text("$studentName • Performance") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .widthIn(max = 840.dp)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 28.dp)
        ) {
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiMetricCard("Avg Score", if (sortedResults.isEmpty()) "—" else "$avgPct%", "${sortedResults.size} test(s)", Icons.Rounded.AutoGraph, AcademyTheme.semantic.info, AcademyTheme.semantic.infoContainer, Modifier.weight(1f))
                    val hwMissedColor = if (missedHomework.isNotEmpty()) AcademyTheme.semantic.danger else AcademyTheme.semantic.success
                    val hwMissedBg = if (missedHomework.isNotEmpty()) AcademyTheme.semantic.dangerContainer else AcademyTheme.semantic.successContainer
                    KpiMetricCard("HW Missed", "${missedHomework.size}", "${pendingHomework.size} due soon", Icons.Rounded.AssignmentLate, hwMissedColor, hwMissedBg, Modifier.weight(1f))
                    KpiMetricCard("Submitted", "${submissions.size}", "of ${homework.size} total", Icons.Rounded.TaskAlt, AcademyTheme.semantic.success, AcademyTheme.semantic.successContainer, Modifier.weight(1f))
                }
            }

            item {
                AcademyCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Performance Trend Over Time", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        if (sortedResults.isEmpty()) {
                            EmptyStateView(
                                title = "No test data yet",
                                subtitle = "Tap points on this chart once your teacher publishes test results.",
                                icon = Icons.Rounded.AutoGraph
                            )
                        } else {
                            val active = sortedResults.getOrNull(selectedTrendIdx) ?: sortedResults.last()
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(active.testTitle.ifBlank { active.subject }, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${active.subject} • ${AcademyFormat.formatDisplayDate(active.examDate)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    StatusPill(
                                        "${active.percentage.roundToInt()}% (${active.gradeLabel})",
                                        AcademyTheme.semantic.info,
                                        AcademyTheme.semantic.infoContainer
                                    )
                                }
                            }
                            InteractiveTrendChart(
                                values = sortedResults.map { it.percentage.toFloat().coerceIn(0f, 100f) },
                                selectedIndex = selectedTrendIdx,
                                onSelectIndex = { selectedTrendIdx = it }
                            )
                        }
                    }
                }
            }

            if (subjectStats.isNotEmpty()) {
                item {
                    AcademyCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Subject-wise Comparison", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            val activeSub = subjectStats.getOrNull(selectedSubjectIdx) ?: subjectStats.first()
                            Text(
                                "${activeSub.first}: ${activeSub.second.roundToInt()}% average (tap a bar to inspect)",
                                style = MaterialTheme.typography.labelMedium,
                                color = AcademyTheme.semantic.goldAccent,
                                fontWeight = FontWeight.SemiBold
                            )
                            InteractiveSubjectBarChart(
                                data = subjectStats,
                                selectedIndex = selectedSubjectIdx,
                                onSelectIndex = { selectedSubjectIdx = it }
                            )
                        }
                    }
                }
            }

            item {
                Text(
                    "Homework Misses (${missedHomework.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            if (missedHomework.isEmpty()) {
                item {
                    AcademyCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "Zero missed homework PDFs! Keep up the consistent streak.",
                            style = MaterialTheme.typography.bodySmall,
                            color = AcademyTheme.semantic.success,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            } else {
                items(missedHomework, key = { it.id }) { hw ->
                    AcademyCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(hw.title, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${hw.subject} • Due ${AcademyFormat.formatDisplayDate(hw.dueDate)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            StatusPill("Missed", AcademyTheme.semantic.danger, AcademyTheme.semantic.dangerContainer)
                        }
                    }
                }
            }

            item {
                Text("Test Reports (${sortedResults.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            items(sortedResults.reversed(), key = { it.id }) { res ->
                AcademyCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(res.testTitle.ifBlank { res.subject }, fontWeight = FontWeight.SemiBold)
                            Text("${res.subject} • ${AcademyFormat.formatDisplayDate(res.examDate)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        StatusPill("${res.percentage.roundToInt()}%", AcademyTheme.semantic.info, AcademyTheme.semantic.infoContainer)
                    }
                }
            }
        }
    }
}

@Composable
private fun InteractiveTrendChart(
    values: List<Float>,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit
) {
    val lineColor = AcademicAmberBright
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
    val dotSelected = AcademyNavy
    val dotDefault = MaterialTheme.colorScheme.onSurface

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(170.dp)
            .pointerInput(values) {
                detectTapGestures { tap ->
                    if (values.isEmpty()) return@detectTapGestures
                    val pad = 18.dp.toPx()
                    val usableW = (size.width - pad * 2f).coerceAtLeast(1f)
                    val idx = if (values.size == 1) 0 else {
                        values.indices.minByOrNull { i ->
                            val x = pad + (i.toFloat() / (values.size - 1)) * usableW
                            abs(tap.x - x)
                        } ?: 0
                    }
                    onSelectIndex(idx)
                }
            }
    ) {
        val pad = 18.dp.toPx()
        val usableW = (size.width - pad * 2f).coerceAtLeast(1f)
        val usableH = (size.height - pad * 2f).coerceAtLeast(1f)

        listOf(0f, 50f, 100f).forEach { pct ->
            val y = pad + (1f - pct / 100f) * usableH
            drawLine(gridColor, Offset(pad, y), Offset(size.width - pad, y), strokeWidth = 1.dp.toPx())
        }

        val pts = values.mapIndexed { i, v ->
            val x = if (values.size == 1) size.width / 2f else pad + (i.toFloat() / (values.size - 1)) * usableW
            val y = pad + (1f - v / 100f) * usableH
            Offset(x, y)
        }
        if (pts.size >= 2) {
            val path = Path().apply {
                moveTo(pts.first().x, pts.first().y)
                pts.drop(1).forEach { lineTo(it.x, it.y) }
            }
            drawPath(path, color = lineColor, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
        }
        pts.forEachIndexed { i, p ->
            drawCircle(
                color = if (i == selectedIndex) lineColor else dotDefault,
                radius = if (i == selectedIndex) 7.dp.toPx() else 4.dp.toPx(),
                center = p
            )
            if (i == selectedIndex) {
                drawCircle(color = dotSelected, radius = 3.dp.toPx(), center = p)
            }
        }
    }
}

@Composable
private fun InteractiveSubjectBarChart(
    data: List<Pair<String, Double>>,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit
) {
    val activeColor = AcademicAmberBright
    val idleColor = AcademyNavy.copy(alpha = 0.72f)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .pointerInput(data) {
                    detectTapGestures { tap ->
                        if (data.isEmpty()) return@detectTapGestures
                        val slot = size.width.toFloat() / data.size.toFloat()
                        val idx = (tap.x / slot).toInt().coerceIn(0, data.lastIndex)
                        onSelectIndex(idx)
                    }
                }
        ) {
            if (data.isEmpty()) return@Canvas
            val slotW = size.width / data.size
            val barW = (slotW * 0.56f).coerceAtMost(48.dp.toPx())
            val maxH = size.height - 16.dp.toPx()
            data.forEachIndexed { i, (_, pct) ->
                val barH = ((pct / 100.0) * maxH).toFloat().coerceAtLeast(8.dp.toPx())
                val left = i * slotW + (slotW - barW) / 2f
                drawRoundRect(
                    color = if (i == selectedIndex) activeColor else idleColor,
                    topLeft = Offset(left, size.height - barH),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            data.forEachIndexed { i, (subj, _) ->
                Text(
                    subj.take(6),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (i == selectedIndex) FontWeight.Bold else FontWeight.Normal,
                    maxLines = 1
                )
            }
        }
    }
}
