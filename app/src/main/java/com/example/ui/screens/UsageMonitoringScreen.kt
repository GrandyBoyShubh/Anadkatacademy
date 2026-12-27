package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.FeatureFormat
import com.example.data.UsageLogEntry
import com.example.ui.components.AcademyCard
import com.example.ui.components.BarChartDatum
import com.example.ui.components.BarComparisonChart
import com.example.ui.components.EmptyStateView
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.StatusPill
import com.example.ui.components.academyGlassTopAppBarColors
import com.example.ui.theme.AcademyTheme

/**
 * Admin Usage Monitoring Dashboard:
 * - Active user counts (recent 15-min concurrent window, today, total logged)
 * - Feature usage comparison bar chart
 * - Live recent activity log feed
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UsageMonitoringScreen(
    logs: List<UsageLogEntry>,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val nowMs = remember(logs) { System.currentTimeMillis() }
    val active15m = remember(logs, nowMs) {
        logs.filter { log ->
            val t = log.createdAt?.toDate()?.time ?: 0L
            nowMs - t <= 15 * 60_000L
        }.map { it.userUid }.distinct().size
    }
    val active24h = remember(logs, nowMs) {
        logs.filter { log ->
            val t = log.createdAt?.toDate()?.time ?: 0L
            nowMs - t <= 24 * 3600_000L
        }.map { it.userUid }.distinct().size
    }
    val barPrimary = AcademyTheme.semantic.info
    val barAccent = AcademyTheme.semantic.goldAccent
    val featureBars = remember(logs, barPrimary, barAccent) {
        val grouped = logs.groupBy { it.featureKey.ifBlank { "OTHER" } }
            .map { (k, list) -> k to list.size }
            .sortedByDescending { it.second }
            .take(6)
        val maxCount = (grouped.maxOfOrNull { it.second } ?: 1).toFloat()
        grouped.mapIndexed { idx, (k, count) ->
            BarChartDatum(
                label = k.replace("_", " ").take(10),
                value = count.toFloat(),
                maxValue = maxCount,
                color = if (idx % 2 == 0) barPrimary else barAccent,
                displayValue = "$count"
            )
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        topBar = {
            TopAppBar(
                colors = academyGlassTopAppBarColors(),
                title = { Text("Usage Monitoring") },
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
                    KpiMetricCard("Active Now", "$active15m", "Last 15 min", Icons.Rounded.Bolt, AcademyTheme.semantic.success, AcademyTheme.semantic.successContainer, Modifier.weight(1f))
                    KpiMetricCard("Active 24h", "$active24h", "Unique users", Icons.Rounded.Groups, AcademyTheme.semantic.info, AcademyTheme.semantic.infoContainer, Modifier.weight(1f))
                    KpiMetricCard("Events", "${logs.size}", "Recent logs", Icons.Rounded.Timeline, AcademyTheme.semantic.goldAccent, AcademyTheme.semantic.goldContainer, Modifier.weight(1f))
                }
            }

            if (featureBars.isNotEmpty()) {
                item {
                    AcademyCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Feature Usage Breakdown", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            BarComparisonChart(data = featureBars)
                        }
                    }
                }
            }

            item {
                Text("Recent Activity Logs", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            if (logs.isEmpty()) {
                item {
                    EmptyStateView(
                        title = "No usage events recorded yet",
                        subtitle = "Throttled activity logs appear as students and teachers open academy tools.",
                        icon = Icons.Rounded.MonitorHeart
                    )
                }
            } else {
                items(logs.take(60), key = { it.id }) { log ->
                    AcademyCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(log.userName.ifBlank { "Member" }, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "${log.featureKey.replace("_", " ")} • ${log.actionLabel.ifBlank { "Opened" }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                StatusPill(log.userRole.take(7), AcademyTheme.semantic.info, AcademyTheme.semantic.infoContainer)
                                Text(
                                    FeatureFormat.formatTimeAgo(log.createdAt),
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
