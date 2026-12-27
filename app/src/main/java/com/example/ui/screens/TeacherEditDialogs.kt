package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AcademyBatch
import com.example.data.AcademyBranch
import com.example.data.AcademicBoard
import com.example.data.AcademicStream
import com.example.data.ExamUpdate
import com.example.data.HomeworkAssignment
import com.example.data.StudentRecord
import com.example.data.SubmissionType
import com.example.data.TestResult
import com.example.data.UpdateCategory
import com.example.ui.components.ConditionalStreamChipsRow

@Composable
fun EditStudentDetailsDialog(
    student: StudentRecord,
    batches: List<AcademyBatch>,
    busy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        fullName: String,
        rollNumber: String,
        board: AcademicBoard,
        grade: Int,
        stream: AcademicStream,
        branch: AcademyBranch,
        batchId: String,
        studentPhone: String,
        parentName: String,
        parentPhone: String,
        address: String
    ) -> Unit,
    onLinkParent: ((String) -> Unit)? = null,
    onUnlinkParent: (() -> Unit)? = null
) {
    var fullName by remember(student.id) { mutableStateOf(student.fullName) }
    var rollNumber by remember(student.id) { mutableStateOf(student.rollNumber) }
    var branch by remember(student.id) { mutableStateOf(student.branchEnum) }
    var board by remember(student.id) { mutableStateOf(student.boardEnum) }
    var grade by remember(student.id) { mutableIntStateOf(student.gradeInt) }
    var stream by remember(student.id) { mutableStateOf(student.streamEnum) }
    var batchId by remember(student.id) { mutableStateOf(student.batchId) }
    var studentPhone by remember(student.id) { mutableStateOf(student.studentPhone) }
    var parentName by remember(student.id) { mutableStateOf(student.parentName) }
    var parentPhone by remember(student.id) { mutableStateOf(student.parentPhone) }
    var address by remember(student.id) { mutableStateOf(student.address) }
    var parentLinkInput by remember(student.id) { mutableStateOf(student.parentEmail.ifBlank { student.parentOwnerUid }) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val availableStreams = remember(grade) { AcademicStream.availableForGrade(grade) }
    val validStream = if (stream in availableStreams) stream else availableStreams.first()
    val matchingBatches = remember(batches, branch, board, grade, validStream) {
        batches.filter {
            it.branchEnum == branch &&
                it.boardEnum == board &&
                it.gradeInt == grade &&
                it.streamEnum == validStream
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Student Details") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("Full Name") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = rollNumber,
                    onValueChange = { rollNumber = it },
                    label = { Text("Roll Number") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Branch", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AcademyBranch.entries.forEach { b ->
                        FilterChip(
                            selected = branch == b,
                            onClick = { branch = b; batchId = "" },
                            label = { Text(b.shortLabel) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                Text("Board", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AcademicBoard.entries.forEach { b ->
                        FilterChip(
                            selected = board == b,
                            onClick = { board = b; batchId = "" },
                            label = { Text(b.shortLabel) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                Text("Class", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    (6..12).forEach { g ->
                        FilterChip(
                            selected = grade == g,
                            onClick = {
                                grade = g
                                stream = AcademicStream.availableForGrade(g).first()
                                batchId = ""
                            },
                            label = { Text("${g}th") },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                ConditionalStreamChipsRow(
                    grade = grade,
                    selectedStream = validStream,
                    onStreamChange = { stream = it; batchId = "" },
                    label = "Stream (Class 11–12)"
                )

                if (matchingBatches.isNotEmpty()) {
                    Text("Batch", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        matchingBatches.forEach { b ->
                            FilterChip(
                                selected = batchId == b.id,
                                onClick = { batchId = b.id },
                                label = { Text(b.name) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = studentPhone,
                    onValueChange = { studentPhone = it },
                    label = { Text("Student Phone") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = parentName,
                    onValueChange = { parentName = it },
                    label = { Text("Parent Name") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = parentPhone,
                    onValueChange = { parentPhone = it },
                    label = { Text("Parent Phone") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Residential Address") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                if (onLinkParent != null) {
                    androidx.compose.material3.HorizontalDivider()
                    Text(
                        text = "Parent Portal Account Link",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                    if (student.parentOwnerUid.isNotBlank()) {
                        Text(
                            text = "Currently linked: ${student.parentEmail.ifBlank { student.parentOwnerUid }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        Text(
                            text = "Not linked yet. Enter the parent's registered email or Parent UID after they sign up as Parent / Guardian.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedTextField(
                        value = parentLinkInput,
                        onValueChange = { parentLinkInput = it },
                        label = { Text("Parent Email or UID") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("link_parent_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            enabled = !busy && parentLinkInput.trim().isNotBlank(),
                            onClick = { onLinkParent(parentLinkInput.trim()) },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("link_parent_btn")
                        ) {
                            Text(if (student.parentOwnerUid.isNotBlank()) "Update Link" else "Link Parent")
                        }
                        if (student.parentOwnerUid.isNotBlank() && onUnlinkParent != null) {
                            TextButton(
                                enabled = !busy,
                                onClick = onUnlinkParent,
                                modifier = Modifier.heightIn(min = 48.dp).testTag("unlink_parent_btn")
                            ) {
                                Text("Unlink", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
                if (errorText != null) {
                    Text(errorText!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !busy,
                onClick = {
                    val sDigits = studentPhone.filter { it.isDigit() }
                    val pDigits = parentPhone.filter { it.isDigit() }
                    when {
                        fullName.trim().length < 2 -> errorText = "Enter student's full name."
                        sDigits.length !in 10..15 -> errorText = "Enter a valid student mobile number."
                        pDigits.length !in 10..15 -> errorText = "Enter a valid parent mobile number."
                        address.trim().length < 10 -> errorText = "Address must be at least 10 characters."
                        else -> {
                            errorText = null
                            onSave(
                                fullName,
                                rollNumber,
                                board,
                                grade,
                                validStream,
                                branch,
                                batchId.ifBlank { matchingBatches.firstOrNull()?.id.orEmpty() },
                                studentPhone,
                                parentName,
                                parentPhone,
                                address
                            )
                        }
                    }
                },
                modifier = Modifier.testTag("save_student_edit_button")
            ) {
                Text("Save Changes")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun EditHomeworkDialog(
    homework: HomeworkAssignment,
    busy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        instructions: String,
        subject: String,
        batchId: String,
        board: AcademicBoard,
        grade: Int,
        stream: AcademicStream,
        dueDate: String,
        submissionType: SubmissionType,
        externalLinkUrl: String
    ) -> Unit
) {
    var title by remember(homework.id) { mutableStateOf(homework.title) }
    var subject by remember(homework.id) { mutableStateOf(homework.subject) }
    var instructions by remember(homework.id) { mutableStateOf(homework.instructions) }
    var dueDate by remember(homework.id) { mutableStateOf(homework.dueDate) }
    var submissionType by remember(homework.id) { mutableStateOf(homework.submissionTypeEnum) }
    var externalLink by remember(homework.id) { mutableStateOf(homework.externalLinkUrl) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Homework") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = { Text("Subject") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = dueDate,
                    onValueChange = { dueDate = it },
                    label = { Text("Due Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = instructions,
                    onValueChange = { instructions = it },
                    label = { Text("Instructions") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SubmissionType.entries.forEach { st ->
                        FilterChip(
                            selected = submissionType == st,
                            onClick = { submissionType = st },
                            label = { Text(st.label) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = externalLink,
                    onValueChange = { externalLink = it },
                    label = { Text("External Link (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorText != null) {
                    Text(errorText!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !busy,
                onClick = {
                    when {
                        title.trim().length < 2 -> errorText = "Enter a valid title."
                        subject.trim().isEmpty() -> errorText = "Enter a subject."
                        instructions.trim().isEmpty() -> errorText = "Enter instructions."
                        !dueDate.matches(Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$")) -> errorText = "Use YYYY-MM-DD format."
                        else -> onSave(
                            title,
                            instructions,
                            subject,
                            homework.batchId,
                            homework.boardEnum,
                            homework.gradeInt,
                            homework.streamEnum,
                            dueDate,
                            submissionType,
                            externalLink
                        )
                    }
                },
                modifier = Modifier.testTag("save_homework_edit_button")
            ) {
                Text("Save Changes")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun EditExamUpdateDialog(
    update: ExamUpdate,
    busy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        message: String,
        category: UpdateCategory,
        targetBoard: String,
        targetGrade: Int,
        targetStream: String,
        batchId: String,
        examDate: String,
        important: Boolean
    ) -> Unit
) {
    var title by remember(update.id) { mutableStateOf(update.title) }
    var message by remember(update.id) { mutableStateOf(update.message) }
    var category by remember(update.id) { mutableStateOf(update.categoryEnum) }
    var examDate by remember(update.id) { mutableStateOf(update.examDate) }
    var important by remember(update.id) { mutableStateOf(update.important) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Notice / Update") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    UpdateCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    label = { Text("Message") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = examDate,
                    onValueChange = { examDate = it },
                    label = { Text("Date (Optional, YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Mark as Important", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = important, onCheckedChange = { important = it })
                }
                if (errorText != null) {
                    Text(errorText!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !busy,
                onClick = {
                    when {
                        title.trim().length < 2 -> errorText = "Enter a valid title."
                        message.trim().length < 2 -> errorText = "Enter a message."
                        else -> onSave(
                            title,
                            message,
                            category,
                            update.targetBoard,
                            update.targetGradeInt,
                            update.targetStream,
                            update.batchId,
                            examDate,
                            important
                        )
                    }
                },
                modifier = Modifier.testTag("save_update_edit_button")
            ) {
                Text("Save Changes")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun EditTestResultDialog(
    result: TestResult,
    busy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        testTitle: String,
        subject: String,
        marksObtained: Double,
        maxMarks: Double,
        examDate: String,
        remarks: String
    ) -> Unit
) {
    var testTitle by remember(result.id) { mutableStateOf(result.testTitle) }
    var subject by remember(result.id) { mutableStateOf(result.subject) }
    var marksStr by remember(result.id) {
        mutableStateOf(
            if (result.marksObtained == result.marksObtained.toLong().toDouble()) result.marksObtained.toLong().toString()
            else result.marksObtained.toString()
        )
    }
    var maxMarksStr by remember(result.id) {
        mutableStateOf(
            if (result.maxMarks == result.maxMarks.toLong().toDouble()) result.maxMarks.toLong().toString()
            else result.maxMarks.toString()
        )
    }
    var examDate by remember(result.id) { mutableStateOf(result.examDate) }
    var remarks by remember(result.id) { mutableStateOf(result.remarks) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Result • ${result.studentName}") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = testTitle,
                    onValueChange = { testTitle = it },
                    label = { Text("Test Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = { Text("Subject") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = marksStr,
                        onValueChange = { marksStr = it },
                        label = { Text("Marks") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = maxMarksStr,
                        onValueChange = { maxMarksStr = it },
                        label = { Text("Out of") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = examDate,
                    onValueChange = { examDate = it },
                    label = { Text("Exam Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = remarks,
                    onValueChange = { remarks = it },
                    label = { Text("Remarks") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorText != null) {
                    Text(errorText!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !busy,
                onClick = {
                    val m = marksStr.toDoubleOrNull()
                    val mx = maxMarksStr.toDoubleOrNull()
                    when {
                        testTitle.trim().length < 2 -> errorText = "Enter a valid test title."
                        subject.trim().isEmpty() -> errorText = "Enter a subject."
                        m == null || mx == null || mx <= 0.0 -> errorText = "Enter valid marks and max marks."
                        m < 0.0 || m > mx -> errorText = "Marks must be between 0 and $mx."
                        !examDate.matches(Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$")) -> errorText = "Use YYYY-MM-DD format."
                        else -> onSave(testTitle, subject, m, mx, examDate, remarks)
                    }
                },
                modifier = Modifier.testTag("save_result_edit_button")
            ) {
                Text("Save Changes")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
