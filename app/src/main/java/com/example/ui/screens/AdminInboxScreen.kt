package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AssignmentLate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.PriorityHigh
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AdminInboxItem
import com.example.data.AdminInboxSeverity
import com.example.data.AdminInboxType
import com.example.data.FeatureFormat
import com.example.ui.components.AcademyCard
import com.example.ui.components.EmptyStateView
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.StatusPill
import com.example.ui.components.academyGlassTopAppBarColors
import com.example.ui.theme.AcademyTheme

/**
 * Centralized Admin Inbox surfacing student updates, missed AI practice deadlines,
 * leave requests, AI-verified completions, and auto-synced At-Risk student alerts.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminInboxScreen(
    items: List<AdminInboxItem>,
    resolverName: String,
    busy: Boolean,
    onToggleResolved: (itemId: String, resolved: Boolean) -> Unit,
    onPostNote: (title: String, message: String, severity: AdminInboxSeverity, studentName: String) -> Unit,
    onSyncAtRiskNow: () -> Unit,
    onOpenAtRiskDashboard: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    var typeFilter by remember { mutableStateOf<AdminInboxType?>(null) }
    var showResolved by remember { mutableStateOf(false) }
    var showAddDialog by remember { mutableStateOf(false) }

    val openCount = remember(items) { items.count { !it.resolved } }
    val criticalCount = remember(items) { items.count { !it.resolved && it.severityEnum == AdminInboxSeverity.CRITICAL } }
    val atRiskCount = remember(items) { items.count { !it.resolved && it.typeEnum == AdminInboxType.AT_RISK_STUDENT } }
    val missedPracticeCount = remember(items) { items.count { !it.resolved && it.typeEnum == AdminInboxType.MISSED_PRACTICE_DEADLINE } }

    val filtered = remember(items, typeFilter, showResolved) {
        items.filter { item ->
            (showResolved || !item.resolved) && (typeFilter == null || item.typeEnum == typeFilter)
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text("Admin Inbox ($openCount open)") },
                colors = academyGlassTopAppBarColors(),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = onSyncAtRiskNow,
                        enabled = !busy,
                        modifier = Modifier.testTag("admin_inbox_sync_at_risk_btn")
                    ) {
                        Icon(Icons.Rounded.Sync, contentDescription = "Sync At-Risk Alerts")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                modifier = Modifier.testTag("admin_inbox_add_btn")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add alert note")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .widthIn(max = 840.dp)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiMetricCard("Critical", "$criticalCount", "Needs action", Icons.Rounded.PriorityHigh, AcademyTheme.semantic.danger, AcademyTheme.semantic.dangerContainer, Modifier.weight(1f))
                KpiMetricCard("At-Risk", "$atRiskCount", "Auto-flagged", Icons.Rounded.WarningAmber, AcademyTheme.semantic.warning, AcademyTheme.semantic.warningContainer, Modifier.weight(1f))
                KpiMetricCard("Missed Prac.", "$missedPracticeCount", "Past deadline", Icons.Rounded.AssignmentLate, AcademyTheme.semantic.info, AcademyTheme.semantic.infoContainer, Modifier.weight(1f))
            }

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(selected = typeFilter == null, onClick = { typeFilter = null }, label = { Text("All") })
                FilterChip(
                    selected = typeFilter == AdminInboxType.AT_RISK_STUDENT,
                    onClick = { typeFilter = if (typeFilter == AdminInboxType.AT_RISK_STUDENT) null else AdminInboxType.AT_RISK_STUDENT },
                    label = { Text("At-Risk") }
                )
                FilterChip(
                    selected = typeFilter == AdminInboxType.MISSED_PRACTICE_DEADLINE,
                    onClick = { typeFilter = if (typeFilter == AdminInboxType.MISSED_PRACTICE_DEADLINE) null else AdminInboxType.MISSED_PRACTICE_DEADLINE },
                    label = { Text("Missed Practice") }
                )
                FilterChip(
                    selected = typeFilter == AdminInboxType.LEAVE_REQUEST,
                    onClick = { typeFilter = if (typeFilter == AdminInboxType.LEAVE_REQUEST) null else AdminInboxType.LEAVE_REQUEST },
                    label = { Text("Leaves") }
                )
                FilterChip(
                    selected = typeFilter == AdminInboxType.PRACTICE_COMPLETED,
                    onClick = { typeFilter = if (typeFilter == AdminInboxType.PRACTICE_COMPLETED) null else AdminInboxType.PRACTICE_COMPLETED },
                    label = { Text("Verified") }
                )
                FilterChip(
                    selected = showResolved,
                    onClick = { showResolved = !showResolved },
                    label = { Text(if (showResolved) "Showing Resolved" else "Open Only") }
                )
            }

            if (filtered.isEmpty()) {
                EmptyStateView(
                    title = "Inbox is all caught up",
                    subtitle = "Missed practice deadlines, at-risk student flags, leave requests, and verified completions appear here automatically.",
                    icon = Icons.Rounded.Inbox,
                    actionLabel = "Open At-Risk Dashboard",
                    onAction = onOpenAtRiskDashboard
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 88.dp)
                ) {
                    items(filtered, key = { it.id }) { item ->
                        val (sevColor, sevBg) = when (item.severityEnum) {
                            AdminInboxSeverity.CRITICAL -> AcademyTheme.semantic.danger to AcademyTheme.semantic.dangerContainer
                            AdminInboxSeverity.WARNING -> AcademyTheme.semantic.warning to AcademyTheme.semantic.warningContainer
                            AdminInboxSeverity.INFO -> AcademyTheme.semantic.info to AcademyTheme.semantic.infoContainer
                        }
                        AcademyCard(modifier = Modifier.fillMaxWidth().testTag("inbox_item_${item.id}")) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    StatusPill(item.typeEnum.label, sevColor, sevBg)
                                    Text(
                                        FeatureFormat.formatTimeAgo(item.createdAt),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(item.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    item.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (item.typeEnum == AdminInboxType.AT_RISK_STUDENT) {
                                        TextButton(onClick = onOpenAtRiskDashboard) { Text("Inspect Risk") }
                                    }
                                    OutlinedButton(
                                        onClick = { onToggleResolved(item.id, !item.resolved) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Rounded.CheckCircle, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(if (item.resolved) "Re-open" else "Mark Resolved")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var title by remember { mutableStateOf("") }
        var msg by remember { mutableStateOf("") }
        var studentName by remember { mutableStateOf("") }
        var severity by remember { mutableStateOf(AdminInboxSeverity.INFO) }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("New Admin Inbox Alert") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(title, { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(studentName, { studentName = it }, label = { Text("Student Name (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(msg, { msg = it }, label = { Text("Details") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AdminInboxSeverity.entries.forEach { s ->
                            FilterChip(selected = severity == s, onClick = { severity = s }, label = { Text(s.label) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = title.trim().length >= 2 && msg.trim().length >= 2,
                    onClick = {
                        showAddDialog = false
                        onPostNote(title, msg, severity, studentName)
                    }
                ) { Text("Post Alert") }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("Cancel") } }
        )
    }
}
