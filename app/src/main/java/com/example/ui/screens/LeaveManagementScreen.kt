package com.example.ui.screens

import android.app.DatePickerDialog
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.PendingActions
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AcademyFormat
import com.example.data.FeatureFormat
import com.example.data.LeaveCategory
import com.example.data.LeaveRequest
import com.example.data.LeaveStatus
import com.example.data.UserProfile
import com.example.ui.components.AcademyCard
import com.example.ui.components.EmptyStateView
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.StatusPill
import com.example.ui.components.academyGlassTopAppBarColors
import com.example.ui.theme.AcademyTheme
import java.util.Calendar
import java.util.Locale

/**
 * ADMIN & TEACHER PANEL ONLY — Full Leave Management Module.
 * Supports Casual Leave & Approved Leave categories, request review, approval/rejection workflow, and status badges.
 * Strictly inaccessible from the student portal.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LeaveManagementScreen(
    profile: UserProfile,
    requests: List<LeaveRequest>,
    busy: Boolean,
    onSubmitOwnLeave: (category: LeaveCategory, startDate: String, endDate: String, reason: String) -> Unit,
    onReviewRequest: (requestId: String, status: LeaveStatus, note: String, category: LeaveCategory?) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    var categoryFilter by remember { mutableStateOf<LeaveCategory?>(null) }
    var showCreateStaffLeave by remember { mutableStateOf(false) }
    var reviewing by remember { mutableStateOf<LeaveRequest?>(null) }

    val casualCount = remember(requests) { requests.count { it.categoryEnum == LeaveCategory.CASUAL } }
    val approvedCount = remember(requests) { requests.count { it.statusEnum == LeaveStatus.APPROVED } }
    val pendingCount = remember(requests) { requests.count { it.statusEnum == LeaveStatus.PENDING } }

    val filtered = remember(requests, categoryFilter) {
        if (categoryFilter == null) requests else requests.filter { it.categoryEnum == categoryFilter }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        topBar = {
            TopAppBar(
                colors = academyGlassTopAppBarColors(),
                title = { Text("Leave Management") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateStaffLeave = true },
                modifier = Modifier.testTag("add_staff_leave_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Apply staff leave")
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
                KpiMetricCard("Pending", "$pendingCount", "Need review", Icons.Rounded.PendingActions, AcademyTheme.semantic.warning, AcademyTheme.semantic.warningContainer, Modifier.weight(1f))
                KpiMetricCard("Casual", "$casualCount", "Staff casual", Icons.Rounded.EventBusy, AcademyTheme.semantic.info, AcademyTheme.semantic.infoContainer, Modifier.weight(1f))
                KpiMetricCard("Approved", "$approvedCount", "All approved", Icons.Rounded.CheckCircle, AcademyTheme.semantic.success, AcademyTheme.semantic.successContainer, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = categoryFilter == null, onClick = { categoryFilter = null }, label = { Text("All") })
                FilterChip(
                    selected = categoryFilter == LeaveCategory.CASUAL,
                    onClick = { categoryFilter = if (categoryFilter == LeaveCategory.CASUAL) null else LeaveCategory.CASUAL },
                    label = { Text("Casual Leave") }
                )
                FilterChip(
                    selected = categoryFilter == LeaveCategory.APPROVED,
                    onClick = { categoryFilter = if (categoryFilter == LeaveCategory.APPROVED) null else LeaveCategory.APPROVED },
                    label = { Text("Approved Leave") }
                )
                FilterChip(
                    selected = categoryFilter == LeaveCategory.STUDENT_ADVANCE,
                    onClick = { categoryFilter = if (categoryFilter == LeaveCategory.STUDENT_ADVANCE) null else LeaveCategory.STUDENT_ADVANCE },
                    label = { Text("Student") }
                )
            }

            if (filtered.isEmpty()) {
                EmptyStateView(
                    title = "No leave requests",
                    subtitle = "Incoming student advance leave requests and staff Casual / Approved leaves appear here.",
                    icon = Icons.Rounded.EventBusy
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 88.dp)
                ) {
                    items(filtered, key = { it.id }) { req ->
                        val (sColor, sBg) = leaveStatusColors(req.statusEnum)
                        AcademyCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(req.applicantName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    StatusPill(req.statusEnum.label, sColor, sBg)
                                }
                                Text(
                                    "${req.categoryEnum.label} • ${req.applicantRole} • ${FeatureFormat.formatShortDate(req.startDate)} → ${FeatureFormat.formatShortDate(req.endDate)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AcademyTheme.semantic.goldAccent,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(req.reason, style = MaterialTheme.typography.bodySmall)
                                if (req.reviewerNote.isNotBlank()) {
                                    Text("Note: ${req.reviewerNote}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (req.statusEnum == LeaveStatus.PENDING) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.align(Alignment.End)) {
                                        OutlinedButton(onClick = { reviewing = req }, modifier = Modifier.heightIn(min = 48.dp)) {
                                            Text("Review")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateStaffLeave) {
        LeaveApplyDialog(
            title = "Apply Staff Leave",
            allowCategoryPick = true,
            onDismiss = { showCreateStaffLeave = false },
            onSubmit = { cat, start, end, reason ->
                showCreateStaffLeave = false
                onSubmitOwnLeave(cat, start, end, reason)
            }
        )
    }

    reviewing?.let { req ->
        var note by remember(req.id) { mutableStateOf("") }
        var assignedCat by remember(req.id) { mutableStateOf(req.categoryEnum) }
        AlertDialog(
            onDismissRequest = { reviewing = null },
            title = { Text("Review Leave: ${req.applicantName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(req.reason, style = MaterialTheme.typography.bodyMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = assignedCat == LeaveCategory.CASUAL, onClick = { assignedCat = LeaveCategory.CASUAL }, label = { Text("Casual") })
                        FilterChip(selected = assignedCat == LeaveCategory.APPROVED, onClick = { assignedCat = LeaveCategory.APPROVED }, label = { Text("Approved") })
                    }
                    OutlinedTextField(note, { note = it }, label = { Text("Reviewer Note") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        onReviewRequest(req.id, LeaveStatus.REJECTED, note, assignedCat)
                        reviewing = null
                    }) { Text("Reject") }
                    Button(enabled = !busy, onClick = {
                        onReviewRequest(req.id, LeaveStatus.APPROVED, note, assignedCat)
                        reviewing = null
                    }) { Text("Approve") }
                }
            },
            dismissButton = { TextButton(onClick = { reviewing = null }) { Text("Close") } }
        )
    }
}

/**
 * STUDENT PANEL ONLY — Separate "Apply for Leave" option.
 * Students request leave in advance (date range + reason) and track their own status.
 * Does NOT expose the Admin/Teacher Leave Management module.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentApplyLeaveScreen(
    ownRequests: List<LeaveRequest>,
    busy: Boolean,
    onSubmitLeave: (startDate: String, endDate: String, reason: String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    var showApplyDialog by remember { mutableStateOf(false) }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        topBar = {
            TopAppBar(
                colors = academyGlassTopAppBarColors(),
                title = { Text("Apply for Leave") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showApplyDialog = true },
                modifier = Modifier.testTag("student_apply_leave_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Request leave")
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
            Text(
                "Submit an advance leave request for any reason. Your request is routed directly to your Teacher / Admin for review.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (ownRequests.isEmpty()) {
                EmptyStateView(
                    title = "No leave requests yet",
                    subtitle = "Tap + to request planned leave in advance.",
                    icon = Icons.Rounded.EventBusy,
                    actionLabel = "Apply for Leave",
                    onAction = { showApplyDialog = true }
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 88.dp)
                ) {
                    items(ownRequests, key = { it.id }) { req ->
                        val (sColor, sBg) = leaveStatusColors(req.statusEnum)
                        AcademyCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "${FeatureFormat.formatShortDate(req.startDate)} → ${FeatureFormat.formatShortDate(req.endDate)}",
                                        fontWeight = FontWeight.Bold
                                    )
                                    StatusPill(req.statusEnum.label, sColor, sBg)
                                }
                                Text(req.reason, style = MaterialTheme.typography.bodySmall)
                                if (req.reviewerNote.isNotBlank()) {
                                    Text(
                                        "Teacher/Admin Note: ${req.reviewerNote}",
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

    if (showApplyDialog) {
        LeaveApplyDialog(
            title = "Request Advance Leave",
            allowCategoryPick = false,
            onDismiss = { showApplyDialog = false },
            onSubmit = { _, start, end, reason ->
                showApplyDialog = false
                onSubmitLeave(start, end, reason)
            }
        )
    }
}

@Composable
private fun leaveStatusColors(status: LeaveStatus) = when (status) {
    LeaveStatus.APPROVED -> AcademyTheme.semantic.success to AcademyTheme.semantic.successContainer
    LeaveStatus.PENDING -> AcademyTheme.semantic.warning to AcademyTheme.semantic.warningContainer
    LeaveStatus.REJECTED -> AcademyTheme.semantic.danger to AcademyTheme.semantic.dangerContainer
}

@Composable
private fun LeaveApplyDialog(
    title: String,
    allowCategoryPick: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (category: LeaveCategory, startDate: String, endDate: String, reason: String) -> Unit
) {
    val context = LocalContext.current
    var category by remember { mutableStateOf(if (allowCategoryPick) LeaveCategory.CASUAL else LeaveCategory.STUDENT_ADVANCE) }
    var startDate by remember { mutableStateOf(AcademyFormat.todayIso()) }
    var endDate by remember { mutableStateOf(AcademyFormat.todayIso()) }
    var reason by remember { mutableStateOf("") }

    fun pickIso(onPicked: (String) -> Unit) {
        val cal = Calendar.getInstance()
        DatePickerDialog(
            context,
            { _, y, m, d -> onPicked(String.format(Locale.US, "%04d-%02d-%02d", y, m + 1, d)) },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (allowCategoryPick) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = category == LeaveCategory.CASUAL, onClick = { category = LeaveCategory.CASUAL }, label = { Text("Casual Leave") })
                        FilterChip(selected = category == LeaveCategory.APPROVED, onClick = { category = LeaveCategory.APPROVED }, label = { Text("Approved Leave") })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { pickIso { startDate = it } }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                        Text("From: ${FeatureFormat.formatShortDate(startDate)}")
                    }
                    OutlinedButton(onClick = { pickIso { endDate = it } }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                        Text("To: ${FeatureFormat.formatShortDate(endDate)}")
                    }
                }
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it.take(1000) },
                    label = { Text("Reason") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                enabled = reason.trim().length >= 3,
                onClick = { onSubmit(category, startDate, endDate, reason) }
            ) { Text("Submit") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
