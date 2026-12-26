package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ScheduleSend
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AcademyBranch
import com.example.data.AcademyFormat
import com.example.data.AcademicBoard
import com.example.data.AcademicStream
import com.example.data.TestRequest
import com.example.data.TestRequestStatus
import com.example.ui.components.AcademyCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.AcademyTheme
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private fun defaultTomorrowIso(): String {
    val cal = Calendar.getInstance()
    cal.add(Calendar.DAY_OF_MONTH, 2)
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
}

@Composable
fun RequestTestUpdateDialog(
    defaultBranch: AcademyBranch = AcademyBranch.GGC,
    busy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
        testTitle: String,
        subject: String,
        proposedDate: String,
        board: AcademicBoard,
        grade: Int,
        stream: AcademicStream,
        branch: AcademyBranch,
        message: String
    ) -> Unit
) {
    var branch by remember { mutableStateOf(defaultBranch) }
    var board by remember { mutableStateOf(AcademicBoard.CBSE) }
    var grade by remember { mutableIntStateOf(10) }
    var stream by remember { mutableStateOf(AcademicStream.FOUNDATION) }
    var testTitle by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf("") }
    var proposedDate by remember { mutableStateOf(defaultTomorrowIso()) }
    var message by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    val availableStreams = remember(grade) { AcademicStream.availableForGrade(grade) }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text("Request Test Date Update") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Send your planned test date to the Main Admin. Once approved, students will receive the official notice & alert.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text("Branch", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AcademyBranch.entries.forEach { b ->
                        FilterChip(
                            selected = branch == b,
                            onClick = { branch = b },
                            label = { Text(b.shortLabel) },
                            modifier = Modifier.testTag("test_req_branch_${b.name.lowercase()}")
                        )
                    }
                }

                Text("Board", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AcademicBoard.entries.forEach { b ->
                        FilterChip(
                            selected = board == b,
                            onClick = { board = b },
                            label = { Text(b.shortLabel) }
                        )
                    }
                }

                Text("Class", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    (6..12).forEach { g ->
                        FilterChip(
                            selected = grade == g,
                            onClick = {
                                grade = g
                                val allowed = AcademicStream.availableForGrade(g)
                                if (stream !in allowed) stream = allowed.first()
                            },
                            label = { Text("${g}th") }
                        )
                    }
                }

                if (availableStreams.size > 1) {
                    Text("Stream", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        availableStreams.forEach { st ->
                            FilterChip(
                                selected = stream == st,
                                onClick = { stream = st },
                                label = { Text(st.label) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = testTitle,
                    onValueChange = {
                        testTitle = it
                        localError = null
                    },
                    label = { Text("Test Title") },
                    placeholder = { Text("e.g., Chapter 4 Quadratic Equations Test") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("test_req_title_input")
                )

                OutlinedTextField(
                    value = subject,
                    onValueChange = {
                        subject = it
                        localError = null
                    },
                    label = { Text("Subject") },
                    placeholder = { Text("e.g., Mathematics") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("test_req_subject_input")
                )

                OutlinedTextField(
                    value = proposedDate,
                    onValueChange = {
                        proposedDate = it.trim()
                        localError = null
                    },
                    label = { Text("Proposed Test Date (YYYY-MM-DD)") },
                    leadingIcon = { Icon(Icons.Rounded.CalendarMonth, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("test_req_date_input")
                )

                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    label = { Text("Syllabus / Time / Note for Admin (optional)") },
                    placeholder = { Text("e.g., 5:45 PM, Ex 4.1 to 4.4, 30 marks") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("test_req_message_input")
                )

                if (localError != null) {
                    Text(
                        text = localError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = AcademyTheme.semantic.danger
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmedTitle = testTitle.trim()
                    val trimmedSubject = subject.trim()
                    when {
                        trimmedTitle.length < 2 -> localError = "Enter a test title (at least 2 characters)."
                        trimmedSubject.isEmpty() -> localError = "Enter the subject name."
                        !AcademyFormat.isValidIsoDate(proposedDate) -> localError = "Use date format YYYY-MM-DD."
                        else -> onSubmit(
                            trimmedTitle,
                            trimmedSubject,
                            proposedDate,
                            board,
                            grade,
                            stream,
                            branch,
                            message.trim()
                        )
                    }
                },
                enabled = !busy,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("submit_test_request_btn")
            ) {
                Icon(Icons.Rounded.ScheduleSend, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (busy) "Sending..." else "Send Request")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !busy,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun AdminTestRequestsCard(
    requests: List<TestRequest>,
    busy: Boolean,
    onApprove: (request: TestRequest, adminNote: String) -> Unit,
    onDecline: (request: TestRequest, adminNote: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val sorted = remember(requests) {
        requests.sortedByDescending { it.createdAt?.seconds ?: 0L }
    }
    val pendingRequests = remember(sorted) {
        sorted.filter { it.statusEnum == TestRequestStatus.PENDING }
    }
    val recentResolved = remember(sorted) {
        sorted.filter { it.statusEnum != TestRequestStatus.PENDING }.take(4)
    }

    var resolvingTarget by remember { mutableStateOf<Pair<TestRequest, Boolean>?>(null) }
    var adminNoteDraft by remember { mutableStateOf("") }

    AcademyCard(modifier = modifier.fillMaxWidth().testTag("admin_test_requests_card")) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(AcademyTheme.semantic.infoContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Campaign,
                            contentDescription = "Faculty test requests",
                            tint = AcademyTheme.semantic.info,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("Faculty Test Requests", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "${pendingRequests.size} pending • ${sorted.count { it.statusEnum == TestRequestStatus.APPROVED }} approved",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (pendingRequests.isNotEmpty()) {
                    StatusPill(
                        text = "${pendingRequests.size} PENDING",
                        color = AcademyTheme.semantic.warning,
                        containerColor = AcademyTheme.semantic.warningContainer
                    )
                }
            }

            if (pendingRequests.isEmpty() && recentResolved.isEmpty()) {
                Text(
                    text = "No test update requests from faculty yet. When a teacher requests a test date, approve it here to notify students automatically.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            pendingRequests.forEach { req ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = AcademyTheme.semantic.infoContainer.copy(alpha = 0.4f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = req.testTitle,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "${req.subject} • ${AcademyFormat.batchDisplayLabel(req.boardEnum, req.gradeInt, req.streamEnum, req.branchEnum)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Proposed: ${AcademyFormat.formatDisplayDate(req.proposedDate)} • By ${req.requesterName}",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = AcademyTheme.semantic.info
                            )
                            if (req.message.isNotBlank()) {
                                Text(
                                    text = req.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    adminNoteDraft = ""
                                    resolvingTarget = req to true
                                },
                                enabled = !busy,
                                colors = ButtonDefaults.buttonColors(containerColor = AcademyTheme.semantic.success),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("approve_test_req_${req.id}")
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Approve & Send", fontWeight = FontWeight.SemiBold, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    adminNoteDraft = ""
                                    resolvingTarget = req to false
                                },
                                enabled = !busy,
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = AcademyTheme.semantic.danger),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("decline_test_req_${req.id}")
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Decline", fontWeight = FontWeight.SemiBold, maxLines = 1)
                            }
                        }
                    }
                }
            }

            if (recentResolved.isNotEmpty()) {
                Text(
                    text = "Recent Decisions",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                recentResolved.forEach { req ->
                    val approved = req.statusEnum == TestRequestStatus.APPROVED
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(req.testTitle, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
                            Text(
                                text = "${req.subject} • ${AcademyFormat.formatDisplayDate(req.proposedDate)} • ${req.requesterName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (req.adminNote.isNotBlank()) {
                                Text(
                                    text = "Note: ${req.adminNote}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        StatusPill(
                            text = req.statusEnum.label,
                            color = if (approved) AcademyTheme.semantic.success else AcademyTheme.semantic.danger,
                            containerColor = if (approved) AcademyTheme.semantic.successContainer else AcademyTheme.semantic.dangerContainer
                        )
                    }
                }
            }
        }
    }

    if (resolvingTarget != null) {
        val (target, isApprove) = resolvingTarget!!
        AlertDialog(
            onDismissRequest = { resolvingTarget = null },
            title = {
                Text(if (isApprove) "Approve & Broadcast Test?" else "Decline Test Request?")
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (isApprove) {
                            "\"${target.testTitle}\" (${target.subject}) on ${AcademyFormat.formatDisplayDate(target.proposedDate)} will be broadcast immediately to ${AcademyFormat.batchDisplayLabel(target.boardEnum, target.gradeInt, target.streamEnum, target.branchEnum)} students."
                        } else {
                            "Decline \"${target.testTitle}\" requested by ${target.requesterName}. No student alert will be sent."
                        },
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = adminNoteDraft,
                        onValueChange = { adminNoteDraft = it },
                        label = { Text(if (isApprove) "Admin note (optional)" else "Reason / suggested date (optional)") },
                        placeholder = {
                            Text(if (isApprove) "e.g., Bring graph sheet." else "e.g., Move test to Saturday.")
                        },
                        minLines = 2,
                        maxLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_test_req_note_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val note = adminNoteDraft.trim()
                        resolvingTarget = null
                        if (isApprove) {
                            onApprove(target, note)
                        } else {
                            onDecline(target, note)
                        }
                    },
                    enabled = !busy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isApprove) AcademyTheme.semantic.success else AcademyTheme.semantic.danger
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("confirm_resolve_test_req_btn")
                ) {
                    Text(if (isApprove) "Approve & Broadcast" else "Confirm Decline")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { resolvingTarget = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun FacultyTestRequestsCard(
    requests: List<TestRequest>,
    busy: Boolean,
    onCreateRequest: () -> Unit,
    onWithdrawPending: (TestRequest) -> Unit,
    modifier: Modifier = Modifier
) {
    val sorted = remember(requests) {
        requests.sortedByDescending { it.createdAt?.seconds ?: 0L }
    }
    var confirmWithdraw by remember { mutableStateOf<TestRequest?>(null) }

    AcademyCard(modifier = modifier.fillMaxWidth().testTag("faculty_test_requests_card")) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(AcademyTheme.semantic.goldContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ScheduleSend,
                            contentDescription = "My test requests",
                            tint = AcademyTheme.semantic.goldAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("My Test Date Requests", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Admin approves & broadcasts to students",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = onCreateRequest,
                enabled = !busy,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("faculty_request_test_btn")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Request Test Date / Update")
            }

            if (sorted.isEmpty()) {
                Text(
                    text = "No requests sent yet. Homework PDFs go straight to students; use this button to ask Admin to announce a test.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                sorted.forEach { req ->
                    val statusColor = when (req.statusEnum) {
                        TestRequestStatus.PENDING -> AcademyTheme.semantic.warning
                        TestRequestStatus.APPROVED -> AcademyTheme.semantic.success
                        TestRequestStatus.REJECTED -> AcademyTheme.semantic.danger
                    }
                    val statusBg = when (req.statusEnum) {
                        TestRequestStatus.PENDING -> AcademyTheme.semantic.warningContainer
                        TestRequestStatus.APPROVED -> AcademyTheme.semantic.successContainer
                        TestRequestStatus.REJECTED -> AcademyTheme.semantic.dangerContainer
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StatusPill(req.statusEnum.label, statusColor, statusBg)
                                if (req.statusEnum == TestRequestStatus.PENDING) {
                                    IconButton(
                                        onClick = { confirmWithdraw = req },
                                        enabled = !busy,
                                        modifier = Modifier.testTag("withdraw_test_req_${req.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Withdraw pending request",
                                            tint = AcademyTheme.semantic.danger
                                        )
                                    }
                                }
                            }
                            Text(req.testTitle, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Text(
                                text = "${req.subject} • ${AcademyFormat.batchDisplayLabel(req.boardEnum, req.gradeInt, req.streamEnum, req.branchEnum)} • ${AcademyFormat.formatDisplayDate(req.proposedDate)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (req.message.isNotBlank()) {
                                Text(
                                    text = req.message,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            if (req.adminNote.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = statusBg.copy(alpha = 0.6f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Admin note: ${req.adminNote}",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                        color = statusColor,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (confirmWithdraw != null) {
        val target = confirmWithdraw!!
        AlertDialog(
            onDismissRequest = { confirmWithdraw = null },
            title = { Text("Withdraw Test Request?") },
            text = { Text("Remove your pending request for \"${target.testTitle}\"?") },
            confirmButton = {
                Button(
                    onClick = {
                        confirmWithdraw = null
                        onWithdrawPending(target)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AcademyTheme.semantic.danger),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Withdraw")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { confirmWithdraw = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}
