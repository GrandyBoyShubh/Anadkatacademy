package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.AssignmentTurnedIn
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ManageAccounts
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.QuestionAnswer
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AcademyBatch
import com.example.data.AcademyBranch
import com.example.data.AcademicBoard
import com.example.data.AcademicStream
import com.example.data.StudentRecord
import com.example.data.UserProfile
import com.example.ui.components.AcademyCard
import com.example.ui.theme.AcademyTheme
import com.example.util.PdfReportHelper
import kotlinx.coroutines.launch

@Composable
fun TodayOverviewActionCard(
    isMainAdmin: Boolean,
    pendingDoubtsCount: Int,
    pendingReviewsCount: Int,
    pendingRequestsCount: Int,
    onOpenDoubts: () -> Unit,
    onOpenHomework: () -> Unit,
    onOpenRequests: () -> Unit,
    onEditProfile: () -> Unit,
    onEditTimetables: () -> Unit,
    onExportReports: () -> Unit,
    modifier: Modifier = Modifier
) {
    AcademyCard(modifier = modifier.fillMaxWidth().testTag("today_overview_action_card")) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "TODAY'S DESK",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
                Text(
                    text = if (isMainAdmin) "Admin Live" else "Faculty Live",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = AcademyTheme.semantic.goldAccent,
                        fontWeight = FontWeight.Bold
                    )
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ActionCountTile(
                    count = pendingDoubtsCount,
                    label = "Doubts",
                    icon = Icons.Rounded.QuestionAnswer,
                    accent = if (pendingDoubtsCount > 0) AcademyTheme.semantic.warning else AcademyTheme.semantic.success,
                    accentBg = if (pendingDoubtsCount > 0) AcademyTheme.semantic.warningContainer else AcademyTheme.semantic.successContainer,
                    onClick = onOpenDoubts,
                    modifier = Modifier.weight(1f).testTag("today_tile_doubts")
                )
                ActionCountTile(
                    count = pendingReviewsCount,
                    label = "HW Review",
                    icon = Icons.Rounded.AssignmentTurnedIn,
                    accent = if (pendingReviewsCount > 0) AcademyTheme.semantic.info else AcademyTheme.semantic.success,
                    accentBg = if (pendingReviewsCount > 0) AcademyTheme.semantic.infoContainer else AcademyTheme.semantic.successContainer,
                    onClick = onOpenHomework,
                    modifier = Modifier.weight(1f).testTag("today_tile_hw")
                )
                ActionCountTile(
                    count = pendingRequestsCount,
                    label = if (isMainAdmin) "Approvals" else "Requests",
                    icon = Icons.Rounded.TaskAlt,
                    accent = if (pendingRequestsCount > 0) AcademyTheme.semantic.danger else AcademyTheme.semantic.success,
                    accentBg = if (pendingRequestsCount > 0) AcademyTheme.semantic.dangerContainer else AcademyTheme.semantic.successContainer,
                    onClick = onOpenRequests,
                    modifier = Modifier.weight(1f).testTag("today_tile_requests")
                )
            }

            HorizontalDivider(color = AcademyTheme.semantic.cardBorder)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onEditProfile,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, AcademyTheme.semantic.cardBorder),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("quick_edit_profile_btn")
                ) {
                    Icon(Icons.Rounded.ManageAccounts, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Profile", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onEditTimetables,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, AcademyTheme.semantic.cardBorder),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("quick_edit_timetables_btn")
                ) {
                    Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Batches", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onExportReports,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, AcademyTheme.semantic.cardBorder),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("quick_export_reports_btn")
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Export", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun ActionCountTile(
    count: Int,
    label: String,
    icon: ImageVector,
    accent: Color,
    accentBg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .heightIn(min = 82.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = accentBg.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(18.dp))
            Text(
                text = "$count",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditTeacherProfileDialog(
    profile: UserProfile,
    busy: Boolean,
    onDismiss: () -> Unit,
    onSave: (displayName: String, phone: String, subjects: String, branches: List<AcademyBranch>) -> Unit
) {
    var name by remember(profile.uid) { mutableStateOf(profile.displayName) }
    var phone by remember(profile.uid) { mutableStateOf(profile.studentPhone) }
    var subjects by remember(profile.uid) { mutableStateOf(profile.subjects) }
    var selectedBranches by remember(profile.uid, profile.branch, profile.branches) {
        mutableStateOf(profile.branchesEnum.toSet())
    }

    val quickSubjects = listOf(
        "Mathematics", "Physics", "Chemistry", "Biology", "Science",
        "English", "Accountancy", "Economics", "Business Studies", "Social Studies"
    )

    fun toggleSubject(subj: String) {
        val current = subjects.split(',', '/', ';', '\n')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toMutableList()
        val existingIdx = current.indexOfFirst { it.equals(subj, ignoreCase = true) }
        if (existingIdx >= 0) {
            current.removeAt(existingIdx)
        } else {
            current.add(subj)
        }
        subjects = current.joinToString(", ")
    }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text("Edit Faculty Profile", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Students use your assigned branches and subjects to send doubts straight to you.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Display Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("edit_teacher_name_input")
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it.filter { c -> c.isDigit() || c == '+' || c == ' ' }.take(16) },
                    label = { Text("Mobile Number (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("edit_teacher_phone_input")
                )
                Text("Branches (select 1 or more)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AcademyBranch.entries.forEach { b ->
                        val isSelected = b in selectedBranches
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                selectedBranches = if (isSelected) {
                                    if (selectedBranches.size > 1) selectedBranches - b else selectedBranches
                                } else {
                                    selectedBranches + b
                                }
                            },
                            leadingIcon = if (isSelected) {
                                {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else null,
                            label = { Text(b.shortLabel) },
                            modifier = Modifier.testTag("edit_teacher_branch_${b.name.lowercase()}")
                        )
                    }
                }
                val orderedSelection = AcademyBranch.entries.filter { it in selectedBranches }
                Text(
                    text = if (orderedSelection.size == 1) {
                        "Active: ${orderedSelection.first().label} (select more if you teach at multiple branches)"
                    } else {
                        "Active (${orderedSelection.size}): ${orderedSelection.joinToString(", ") { it.shortLabel }}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = subjects,
                    onValueChange = { if (it.length <= 200) subjects = it },
                    label = { Text("Subjects Taught (comma separated)") },
                    placeholder = { Text("e.g., Mathematics, Physics") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("edit_teacher_subjects_input")
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val activeList = subjects.split(',', '/', ';', '\n').map { it.trim().lowercase() }
                    quickSubjects.forEach { subj ->
                        FilterChip(
                            selected = subj.lowercase() in activeList,
                            onClick = { toggleSubject(subj) },
                            label = { Text(subj, maxLines = 1) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val orderedBranches = AcademyBranch.entries.filter { it in selectedBranches }
                        .ifEmpty { listOf(profile.branchEnum) }
                    onSave(name.trim(), phone.trim(), subjects.trim(), orderedBranches)
                },
                enabled = !busy && name.trim().length >= 2 && selectedBranches.isNotEmpty(),
                modifier = Modifier.heightIn(min = 48.dp).testTag("save_teacher_profile_btn")
            ) {
                if (busy) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                    Spacer(Modifier.width(6.dp))
                }
                Text("Save Profile")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !busy) { Text("Cancel") }
        }
    )
}

@Composable
fun BatchTimetableEditorDialog(
    batches: List<AcademyBatch>,
    defaultBranch: AcademyBranch,
    busy: Boolean,
    onDismiss: () -> Unit,
    onSaveBatch: (
        batchId: String,
        name: String,
        board: AcademicBoard,
        grade: Int,
        stream: AcademicStream,
        branch: AcademyBranch,
        schedule: String,
        subjects: String,
        onDone: () -> Unit
    ) -> Unit
) {
    var branchFilter by remember { mutableStateOf<AcademyBranch?>(defaultBranch) }
    var editingBatch by remember { mutableStateOf<AcademyBatch?>(null) }

    val filtered = remember(batches, branchFilter) {
        val list = if (branchFilter == null) batches else batches.filter { it.branchEnum == branchFilter }
        list.sortedWith(compareBy({ it.branchEnum.name }, { it.gradeInt }, { it.boardEnum.name }, { it.name }))
    }

    if (editingBatch != null) {
        val batch = editingBatch!!
        var name by remember(batch.id) { mutableStateOf(batch.name) }
        var schedule by remember(batch.id) { mutableStateOf(batch.schedule) }
        var subjects by remember(batch.id) { mutableStateOf(batch.subjects) }
        var branch by remember(batch.id) { mutableStateOf(batch.branchEnum) }
        var board by remember(batch.id) { mutableStateOf(batch.boardEnum) }
        var grade by remember(batch.id) { mutableIntStateOf(batch.gradeInt) }
        var stream by remember(batch.id) { mutableStateOf(batch.streamEnum) }

        AlertDialog(
            onDismissRequest = { if (!busy) editingBatch = null },
            title = { Text("Edit Batch Timetable", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { if (it.length <= 80) name = it },
                        label = { Text("Batch Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("edit_batch_name_input")
                    )
                    OutlinedTextField(
                        value = schedule,
                        onValueChange = { if (it.length <= 100) schedule = it },
                        label = { Text("Timetable / Schedule") },
                        placeholder = { Text("Mon–Sat • 5:15 PM – 7:15 PM") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("edit_batch_schedule_input")
                    )
                    OutlinedTextField(
                        value = subjects,
                        onValueChange = { if (it.length <= 200) subjects = it },
                        label = { Text("Subjects") },
                        minLines = 2,
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth().testTag("edit_batch_subjects_input")
                    )
                    Text("Branch", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AcademyBranch.entries.forEach { b ->
                            FilterChip(selected = branch == b, onClick = { branch = b }, label = { Text(b.shortLabel) })
                        }
                    }
                    Text("Board & Class", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AcademicBoard.entries.forEach { bd ->
                            FilterChip(selected = board == bd, onClick = { board = bd }, label = { Text(bd.shortLabel) })
                        }
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        (6..12).forEach { g ->
                            FilterChip(
                                selected = grade == g,
                                onClick = {
                                    grade = g
                                    val available = AcademicStream.availableForGrade(g)
                                    if (stream !in available) stream = available.first()
                                },
                                label = { Text("${g}th") }
                            )
                        }
                    }
                    val availableStreams = AcademicStream.availableForGrade(grade)
                    if (availableStreams.size > 1) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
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
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveBatch(batch.id, name.trim(), board, grade, stream, branch, schedule.trim(), subjects.trim()) {
                            editingBatch = null
                        }
                    },
                    enabled = !busy && name.trim().length >= 2,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("save_batch_btn")
                ) {
                    Text("Save Batch")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingBatch = null }, enabled = !busy) { Text("Back") }
            }
        )
    } else {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("Manage Batch Timetables", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = branchFilter == null,
                            onClick = { branchFilter = null },
                            label = { Text("All (${batches.size})") }
                        )
                        AcademyBranch.entries.forEach { b ->
                            val cnt = batches.count { it.branchEnum == b }
                            FilterChip(
                                selected = branchFilter == b,
                                onClick = { branchFilter = b },
                                label = { Text("${b.shortLabel} ($cnt)") }
                            )
                        }
                    }

                    if (filtered.isEmpty()) {
                        Text(
                            "No batches found in this branch yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Column(
                            modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            filtered.forEach { batch ->
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { editingBatch = batch },
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    border = BorderStroke(1.dp, AcademyTheme.semantic.cardBorder)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(batch.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(
                                                batch.schedule.ifBlank { "No timetable set" },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = AcademyTheme.semantic.goldAccent
                                            )
                                            if (batch.subjects.isNotBlank()) {
                                                Text(
                                                    batch.subjects,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        Icon(Icons.Rounded.Edit, contentDescription = "Edit batch", tint = AcademyTheme.semantic.goldAccent, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = onDismiss) { Text("Close") }
            }
        )
    }
}

@Composable
fun ExportReportsDialog(
    isMainAdmin: Boolean,
    defaultBranch: AcademyBranch,
    students: List<StudentRecord>,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var branchFilter by remember { mutableStateOf<AcademyBranch?>(if (isMainAdmin) null else defaultBranch) }
    var exporting by remember { mutableStateOf(false) }

    val targetStudents = remember(students, branchFilter) {
        if (branchFilter == null) students else students.filter { it.branchEnum == branchFilter }
    }
    val scopeLabel = branchFilter?.shortLabel ?: "All Branches"

    fun runExport(label: String, block: suspend () -> Result<Unit>) {
        scope.launch {
            exporting = true
            block()
                .onFailure {
                    Toast.makeText(context, it.message ?: "Failed to export $label.", Toast.LENGTH_LONG).show()
                }
            exporting = false
        }
    }

    AlertDialog(
        onDismissRequest = { if (!exporting) onDismiss() },
        title = { Text("Export Reports (PDF / CSV)", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "Choose a branch and download/share clean office summaries.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = branchFilter == null,
                        onClick = { branchFilter = null },
                        label = { Text("All (${students.size})") }
                    )
                    AcademyBranch.entries.forEach { b ->
                        val cnt = students.count { it.branchEnum == b }
                        FilterChip(
                            selected = branchFilter == b,
                            onClick = { branchFilter = b },
                            label = { Text("${b.shortLabel} ($cnt)") }
                        )
                    }
                }

                Text(
                    "Selected: ${targetStudents.size} student(s) in $scopeLabel",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )

                Button(
                    onClick = {
                        runExport("Attendance PDF") {
                            PdfReportHelper.shareAttendanceSummaryPdf(context, scopeLabel, targetStudents)
                        }
                    },
                    enabled = !exporting && targetStudents.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("export_attendance_pdf_btn")
                ) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Attendance Summary (PDF)")
                }

                OutlinedButton(
                    onClick = {
                        runExport("Attendance CSV") {
                            PdfReportHelper.shareAttendanceCsv(context, scopeLabel, targetStudents)
                        }
                    },
                    enabled = !exporting && targetStudents.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("export_attendance_csv_btn")
                ) {
                    Icon(Icons.Rounded.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Attendance Sheet (CSV / Excel)")
                }

                if (isMainAdmin) {
                    HorizontalDivider()
                    Button(
                        onClick = {
                            runExport("Fee Register PDF") {
                                PdfReportHelper.shareFeeSummaryPdf(context, scopeLabel, targetStudents)
                            }
                        },
                        enabled = !exporting && targetStudents.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("export_fees_pdf_btn")
                    ) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Fee Register Summary (PDF)")
                    }
                    OutlinedButton(
                        onClick = {
                            runExport("Fee Register CSV") {
                                PdfReportHelper.shareFeesCsv(context, scopeLabel, targetStudents)
                            }
                        },
                        enabled = !exporting && targetStudents.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("export_fees_csv_btn")
                    ) {
                        Icon(Icons.Rounded.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Fee Register (CSV / Excel)")
                    }
                }

                if (exporting) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Text("Generating file...", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, enabled = !exporting) { Text("Close") }
        }
    )
}
