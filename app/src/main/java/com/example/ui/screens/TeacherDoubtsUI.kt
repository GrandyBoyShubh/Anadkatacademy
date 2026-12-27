package com.example.ui.screens

import android.widget.Toast
import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.QuestionAnswer
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AcademyFormat
import com.example.data.AcademicStream
import com.example.data.FacultyDirectoryEntry
import com.example.data.TeacherDoubt
import com.example.data.UserProfile
import com.example.ui.components.AcademyCard
import com.example.ui.components.AttachmentPreviewChip
import com.example.ui.components.EmptyStateView
import com.example.ui.components.StatusPill
import com.example.ui.components.academyGlassTopAppBarColors
import com.example.ui.theme.AcademyTheme
import com.example.util.DriveBridgeConfig
import com.example.util.GoogleDriveVideoHelper
import com.example.util.MediaFileHelper
import com.example.util.PickedVideoInfo
import com.example.util.PreparedUploadFile
import com.example.util.PrivacyFilter
import com.example.util.PrivacyFilterBar
import com.example.util.PrivacyFilterState
import com.example.util.UploadedDriveVideo
import kotlinx.coroutines.launch
import java.util.Locale

private const val ANY_TEACHER_UID = "ANY"
private const val ANY_TEACHER_LABEL = "Any Available Teacher"

private fun defaultSubjectsForStream(stream: AcademicStream): List<String> = when (stream) {
    AcademicStream.SCIENCE -> listOf("Mathematics", "Physics", "Chemistry", "Biology", "English")
    AcademicStream.COMMERCE -> listOf("Accountancy", "Economics", "Business Studies", "Mathematics", "English")
    AcademicStream.HUMANITIES -> listOf("History", "Political Science", "Psychology", "English", "Economics")
    AcademicStream.FOUNDATION -> listOf("Mathematics", "Science", "English", "Social Studies", "Gujarati", "Hindi")
}

private fun normalizeSubjectKey(raw: String): String {
    val clean = raw.trim().lowercase(Locale.US)
    return when {
        clean == "math" || clean == "maths" || clean == "mathematics" -> "mathematics"
        clean == "sst" || clean == "social science" || clean == "social studies" -> "social studies"
        clean == "accounts" || clean == "account" || clean == "accountancy" -> "accountancy"
        clean == "bst" || clean == "business studies" || clean == "ocm" -> "business studies"
        clean == "eco" || clean == "economics" -> "economics"
        clean == "bio" || clean == "biology" -> "biology"
        clean == "phy" || clean == "physics" -> "physics"
        clean == "chem" || clean == "chemistry" -> "chemistry"
        clean == "sci" || clean == "science" -> "science"
        clean == "eng" || clean == "english" -> "english"
        else -> clean
    }
}

private fun facultyTeachesSubject(faculty: FacultyDirectoryEntry, subject: String): Boolean {
    val targetKey = normalizeSubjectKey(subject)
    if (targetKey.isEmpty()) return false
    return faculty.subjectList.any { normalizeSubjectKey(it) == targetKey }
}

private fun buildSubjectOptions(
    facultyList: List<FacultyDirectoryEntry>,
    stream: AcademicStream
): List<Pair<String, List<FacultyDirectoryEntry>>> {
    val canonicalByKey = linkedMapOf<String, String>()
    // Seed with stream defaults first
    defaultSubjectsForStream(stream).forEach { subj ->
        canonicalByKey.putIfAbsent(normalizeSubjectKey(subj), subj)
    }
    // Merge any subjects entered by teachers in the directory
    facultyList.forEach { teacher ->
        teacher.subjectList.forEach { subj ->
            val key = normalizeSubjectKey(subj)
            if (key.isNotEmpty()) {
                val pretty = subj.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
                canonicalByKey.putIfAbsent(key, pretty)
            }
        }
    }
    val mapped = canonicalByKey.values.map { subj ->
        subj to facultyList.filter { facultyTeachesSubject(it, subj) }
    }
    // Sort subjects that have assigned teachers first, preserving natural order
    return mapped.sortedByDescending { it.second.isNotEmpty() }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun StudentAskTeacherScreen(
    profile: UserProfile,
    facultyList: List<FacultyDirectoryEntry>,
    doubts: List<TeacherDoubt>,
    busy: Boolean,
    message: String?,
    onClearMessage: () -> Unit,
    onSubmitDoubt: (
        subject: String,
        teacherUid: String,
        teacherName: String,
        doubtMessage: String,
        attachment: PreparedUploadFile?,
        onSuccess: () -> Unit
    ) -> Unit,
    onDeletePendingDoubt: (TeacherDoubt) -> Unit,
    onSendFollowUp: (doubt: TeacherDoubt, followUpText: String, onSuccess: () -> Unit) -> Unit,
    onOpenAttachment: (TeacherDoubt) -> Unit,
    onOpenSolutionPdf: (TeacherDoubt) -> Unit,
    onOpenSolutionVideo: (TeacherDoubt) -> Unit = {},
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(message) {
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            onClearMessage()
        }
    }

    val subjectOptions = remember(facultyList, profile.streamEnum) {
        buildSubjectOptions(facultyList, profile.streamEnum)
    }
    var privacyState by remember {
        mutableStateOf(PrivacyFilter.defaultsForRole(isMainAdmin = false, isTeacher = false))
    }

    var selectedSubject by remember(subjectOptions) {
        mutableStateOf(subjectOptions.firstOrNull()?.first ?: "Mathematics")
    }
    val matchingTeachers = remember(subjectOptions, selectedSubject) {
        subjectOptions.firstOrNull { it.first == selectedSubject }?.second.orEmpty()
    }

    var selectedTeacherUid by remember { mutableStateOf(ANY_TEACHER_UID) }
    var selectedTeacherName by remember { mutableStateOf(ANY_TEACHER_LABEL) }

    // Keep teacher selection valid when subject changes
    LaunchedEffect(selectedSubject, matchingTeachers) {
        if (selectedTeacherUid != ANY_TEACHER_UID &&
            matchingTeachers.none { it.effectiveUid == selectedTeacherUid }
        ) {
            if (matchingTeachers.size == 1) {
                selectedTeacherUid = matchingTeachers.first().effectiveUid
                selectedTeacherName = matchingTeachers.first().displayName
            } else {
                selectedTeacherUid = ANY_TEACHER_UID
                selectedTeacherName = ANY_TEACHER_LABEL
            }
        }
    }

    var doubtText by remember { mutableStateOf("") }
    var attachedFile by remember { mutableStateOf<PreparedUploadFile?>(null) }
    var preparingFile by remember { mutableStateOf(false) }
    var doubtPendingDelete by remember { mutableStateOf<TeacherDoubt?>(null) }
    var doubtPendingFollowUp by remember { mutableStateOf<TeacherDoubt?>(null) }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                preparingFile = true
                MediaFileHelper.prepareImageFromUri(context, uri)
                    .onSuccess { attachedFile = it }
                    .onFailure {
                        Toast.makeText(
                            context,
                            it.message ?: "Could not load photo.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                preparingFile = false
            }
        }
    }

    val pdfPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                preparingFile = true
                MediaFileHelper.preparePdfFromUri(context, uri)
                    .onSuccess { attachedFile = it }
                    .onFailure {
                        Toast.makeText(
                            context,
                            it.message ?: "Could not load PDF.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                preparingFile = false
            }
        }
    }

    val pendingCount = remember(doubts) { doubts.count { it.isPending } }
    val solvedCount = remember(doubts) { doubts.count { !it.isPending } }
    val canSend = !busy && !preparingFile && (doubtText.trim().isNotEmpty() || attachedFile != null)

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = Color.Transparent,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Ask a Teacher", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "Pick subject, choose teacher & send PDF/photo",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("ask_teacher_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back to Home"
                        )
                    }
                },
                colors = academyGlassTopAppBarColors()
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().widthIn(max = 840.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Compose Doubt Card
                item {
                    AcademyCard(modifier = Modifier.fillMaxWidth().testTag("ask_teacher_form_card")) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            // Step 1: Subject
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    "1. Choose Subject",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    subjectOptions.forEach { (subject, teachers) ->
                                        val label = if (teachers.isNotEmpty()) {
                                            "$subject (${teachers.size})"
                                        } else {
                                            subject
                                        }
                                        FilterChip(
                                            selected = selectedSubject == subject,
                                            onClick = { selectedSubject = subject },
                                            label = { Text(label, maxLines = 1) },
                                            modifier = Modifier.testTag(
                                                "doubt_subject_${subject.lowercase(Locale.US).replace(' ', '_')}"
                                            )
                                        )
                                    }
                                }
                            }

                            HorizontalDivider()

                            // Step 2: Teacher
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    "2. Choose Teacher for $selectedSubject",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                if (matchingTeachers.isEmpty()) {
                                    Text(
                                        "No teacher has listed $selectedSubject yet — your doubt will go to all faculty so any available teacher can solve it.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    matchingTeachers.forEach { teacher ->
                                        val isSelected = selectedTeacherUid == teacher.effectiveUid
                                        TeacherPickerRow(
                                            name = teacher.displayName,
                                            subtitle = buildString {
                                                if (teacher.subjects.isNotBlank()) append(teacher.subjects)
                                                else append(selectedSubject)
                                                append(" • ${teacher.branchEnum.shortLabel}")
                                            },
                                            selected = isSelected,
                                            onClick = {
                                                selectedTeacherUid = teacher.effectiveUid
                                                selectedTeacherName = teacher.displayName
                                            },
                                            modifier = Modifier.testTag("doubt_teacher_${teacher.effectiveUid}")
                                        )
                                    }
                                }

                                TeacherPickerRow(
                                    name = ANY_TEACHER_LABEL,
                                    subtitle = "Visible to all $selectedSubject faculty for fastest reply",
                                    selected = selectedTeacherUid == ANY_TEACHER_UID,
                                    isFallback = true,
                                    onClick = {
                                        selectedTeacherUid = ANY_TEACHER_UID
                                        selectedTeacherName = ANY_TEACHER_LABEL
                                    },
                                    modifier = Modifier.testTag("doubt_teacher_any")
                                )
                            }

                            HorizontalDivider()

                            // Step 3: Attach Photo or PDF
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    "3. Attach Photo or PDF (Optional, max 2 MB)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            imagePickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        enabled = !busy && !preparingFile,
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("doubt_attach_photo_btn")
                                    ) {
                                        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Photo", maxLines = 1)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            pdfPickerLauncher.launch(arrayOf("application/pdf"))
                                        },
                                        enabled = !busy && !preparingFile,
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("doubt_attach_pdf_btn")
                                    ) {
                                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("PDF File", maxLines = 1)
                                    }
                                }

                                if (preparingFile) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                        Text("Preparing file...", style = MaterialTheme.typography.bodySmall)
                                    }
                                }

                                attachedFile?.let { file ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = AcademyTheme.semantic.infoContainer,
                                        border = BorderStroke(1.dp, AcademyTheme.semantic.info.copy(alpha = 0.35f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(start = 12.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = if (file.mimeType == "application/pdf") Icons.Rounded.PictureAsPdf else Icons.Rounded.Description,
                                                contentDescription = "Selected attachment",
                                                tint = AcademyTheme.semantic.info,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Spacer(Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = file.fileName,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = AcademyFormat.formatFileSize(file.sizeBytes),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            IconButton(onClick = { attachedFile = null }) {
                                                Icon(Icons.Rounded.Close, contentDescription = "Remove attachment")
                                            }
                                        }
                                    }
                                }
                            }

                            // Step 4: Message & Send
                            OutlinedTextField(
                                value = doubtText,
                                onValueChange = { if (it.length <= 2000) doubtText = it },
                                label = { Text("4. Write your doubt / question") },
                                placeholder = { Text("Explain which step, sum, or question you need help with...") },
                                minLines = 3,
                                maxLines = 6,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("doubt_message_input")
                            )

                            Button(
                                onClick = {
                                    onSubmitDoubt(
                                        selectedSubject,
                                        selectedTeacherUid,
                                        selectedTeacherName,
                                        doubtText,
                                        attachedFile
                                    ) {
                                        doubtText = ""
                                        attachedFile = null
                                    }
                                },
                                enabled = canSend,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 50.dp)
                                    .testTag("doubt_send_btn")
                            ) {
                                if (busy) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text("Sending doubt...")
                                } else {
                                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Send Doubt to ${selectedTeacherName.substringBefore(" ")}")
                                }
                            }
                        }
                    }
                }

                // My Sent Doubts header
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "My Sent Doubts (${doubts.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (pendingCount > 0) {
                                StatusPill(
                                    "$pendingCount Pending",
                                    AcademyTheme.semantic.warning,
                                    AcademyTheme.semantic.warningContainer
                                )
                            }
                            if (solvedCount > 0) {
                                StatusPill(
                                    "$solvedCount Solved",
                                    AcademyTheme.semantic.success,
                                    AcademyTheme.semantic.successContainer
                                )
                            }
                        }
                    }
                }

                // Privacy protection banner (locked ON for students)
                item {
                    PrivacyFilterBar(
                        state = privacyState,
                        canRevealPii = false,
                        onUpdate = { privacyState = it }
                    )
                }

                if (doubts.isEmpty()) {
                    item {
                        EmptyStateView(
                            title = "No doubts sent yet",
                            subtitle = "Choose a subject and teacher above to send your question, photo, or PDF.",
                            icon = Icons.Rounded.QuestionAnswer
                        )
                    }
                } else {
                    items(doubts, key = { it.id }) { doubt ->
                        StudentDoubtHistoryCard(
                            doubt = doubt,
                            privacyState = privacyState,
                            busy = busy,
                            onOpenAttachment = { onOpenAttachment(doubt) },
                            onOpenSolutionPdf = { onOpenSolutionPdf(doubt) },
                            onOpenSolutionVideo = { onOpenSolutionVideo(doubt) },
                            onAskFollowUp = { doubtPendingFollowUp = doubt },
                            onWithdraw = { doubtPendingDelete = doubt }
                        )
                    }
                }
            }
        }
    }

    doubtPendingFollowUp?.let { target ->
        var followUpText by remember(target.id) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { if (!busy) doubtPendingFollowUp = null },
            title = { Text("Ask a Follow-Up • ${target.subject}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "This reopens your doubt for ${target.solvedByName.ifBlank { target.teacherName }} with your follow-up question.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = followUpText,
                        onValueChange = { if (it.length <= 1000) followUpText = it },
                        label = { Text("Follow-up question") },
                        placeholder = { Text("Ask about any unclear step in the solution...") },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth().testTag("doubt_followup_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSendFollowUp(target, followUpText) {
                            doubtPendingFollowUp = null
                        }
                    },
                    enabled = !busy && followUpText.trim().isNotEmpty(),
                    modifier = Modifier.testTag("confirm_send_followup_btn")
                ) { Text("Send Follow-Up") }
            },
            dismissButton = {
                TextButton(onClick = { doubtPendingFollowUp = null }, enabled = !busy) { Text("Cancel") }
            }
        )
    }

    doubtPendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { doubtPendingDelete = null },
            title = { Text("Withdraw this doubt?") },
            text = { Text("Your pending ${target.subject} doubt sent to ${target.teacherName} will be removed.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeletePendingDoubt(target)
                        doubtPendingDelete = null
                    },
                    modifier = Modifier.testTag("confirm_withdraw_doubt_btn")
                ) { Text("Withdraw") }
            },
            dismissButton = {
                TextButton(onClick = { doubtPendingDelete = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun TeacherPickerRow(
    name: String,
    subtitle: String,
    selected: Boolean,
    isFallback: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        },
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else AcademyTheme.semantic.cardBorder
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(
                        if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surface
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isFallback) Icons.Rounded.SupportAgent else Icons.Rounded.Person,
                    contentDescription = name,
                    tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Selected",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun StudentDoubtHistoryCard(
    doubt: TeacherDoubt,
    privacyState: PrivacyFilterState,
    busy: Boolean,
    onOpenAttachment: () -> Unit,
    onOpenSolutionPdf: () -> Unit,
    onOpenSolutionVideo: () -> Unit,
    onAskFollowUp: () -> Unit,
    onWithdraw: () -> Unit
) {
    val isPending = doubt.isPending
    AcademyCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = doubt.subject,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "To: ${doubt.teacherName} • ${AcademyFormat.formatTimestamp(doubt.createdAt)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusPill(
                    text = doubt.statusEnum.label,
                    color = if (isPending) AcademyTheme.semantic.warning else AcademyTheme.semantic.success,
                    containerColor = if (isPending) AcademyTheme.semantic.warningContainer else AcademyTheme.semantic.successContainer
                )
            }

            if (doubt.message.isNotBlank()) {
                Text(privacyState.sanitizeMessage(doubt.message), style = MaterialTheme.typography.bodyMedium)
            }

            if (doubt.hasFollowUp) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = AcademyTheme.semantic.infoContainer.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Your Follow-Up Question",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = AcademyTheme.semantic.info
                        )
                        Text(privacyState.sanitizeMessage(doubt.followUpMessage), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            if (doubt.hasQuestionAttachment) {
                AttachmentPreviewChip(
                    fileName = doubt.attachmentName,
                    mimeType = doubt.attachmentMimeType,
                    sizeLabel = AcademyFormat.formatFileSize(doubt.attachmentSizeBytes),
                    onClick = onOpenAttachment
                )
            }

            if (!isPending) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AcademyTheme.semantic.successContainer.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, AcademyTheme.semantic.success.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Rounded.CheckCircle,
                                contentDescription = "Solved",
                                tint = AcademyTheme.semantic.success,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Solution from ${doubt.solvedByName.ifBlank { doubt.teacherName }}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = AcademyTheme.semantic.success
                            )
                        }
                        if (doubt.solutionNote.isNotBlank()) {
                            Text(privacyState.sanitizeMessage(doubt.solutionNote), style = MaterialTheme.typography.bodySmall)
                        }
                        if (doubt.hasSolutionPdf) {
                            Button(
                                onClick = onOpenSolutionPdf,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("open_solution_pdf_${doubt.id}")
                            ) {
                                Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Open Solution PDF (${AcademyFormat.formatFileSize(doubt.solutionSizeBytes)})")
                            }
                        }
                        if (doubt.hasActiveSolutionVideo) {
                            Button(
                                onClick = onOpenSolutionVideo,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("watch_solution_video_${doubt.id}")
                            ) {
                                Icon(Icons.Rounded.PlayCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Watch Video Explanation")
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    tint = AcademyTheme.semantic.warning,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = GoogleDriveVideoHelper.formatRemainingTime(doubt.videoDeleteAfter),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AcademyTheme.semantic.warning
                                )
                            }
                        } else if (doubt.hasSolutionVideoRecord && (doubt.isVideoDeleted || doubt.isVideoExpired)) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Video explanation expired & removed 24 hrs after viewing.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = onAskFollowUp,
                            enabled = !busy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("ask_followup_${doubt.id}")
                        ) {
                            Icon(Icons.Rounded.QuestionAnswer, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Still Unclear? Ask Follow-Up")
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = onWithdraw,
                        enabled = !busy,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Withdraw")
                    }
                }
            }
        }
    }
}

private enum class DoubtInboxFilter(val label: String) {
    MY_BRANCH_SUBJECT("My Branch & Subj"),
    FOR_ME("For Me"),
    PENDING("Pending"),
    SOLVED("Solved"),
    ALL("All")
}

private fun matchesTeacherBranchAndSubject(doubt: TeacherDoubt, profile: UserProfile): Boolean {
    if (doubt.teacherUid == profile.uid) return true
    val mySubjects = profile.subjects
        .split(',', '/', ';', '&', '\n')
        .map { normalizeSubjectKey(it) }
        .filter { it.isNotEmpty() }
    val sameBranch = doubt.branchEnum == profile.branchEnum
    val subjectMatches = mySubjects.isNotEmpty() && normalizeSubjectKey(doubt.subject) in mySubjects
    return sameBranch && (subjectMatches || mySubjects.isEmpty() || doubt.teacherUid == ANY_TEACHER_UID)
}

@Composable
fun TeacherDoubtsInboxTab(
    profile: UserProfile,
    doubts: List<TeacherDoubt>,
    busy: Boolean,
    onOpenQuestionAttachment: (TeacherDoubt) -> Unit,
    onOpenSolutionPdf: (TeacherDoubt) -> Unit,
    onOpenSolutionVideo: (TeacherDoubt) -> Unit = {},
    isMainAdmin: Boolean = false,
    driveBridgeConfig: DriveBridgeConfig = DriveBridgeConfig(),
    onOpenDriveSetup: () -> Unit = {},
    onCleanupExpiredVideos: (config: DriveBridgeConfig, doubts: List<TeacherDoubt>) -> Unit = { _, _ -> },
    onSolveDoubt: (
        doubt: TeacherDoubt,
        solutionNote: String,
        attachedPdf: PreparedUploadFile?,
        solutionVideo: UploadedDriveVideo?,
        autoGeneratePdf: Boolean,
        onSuccess: () -> Unit
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val expiredVideoCount = remember(doubts) {
        doubts.count { it.hasSolutionVideoRecord && !it.isVideoDeleted && it.isVideoExpired }
    }
    val myUid = profile.uid
    val matchedPendingCount = remember(doubts, profile) {
        doubts.count { it.isPending && matchesTeacherBranchAndSubject(it, profile) }
    }
    var activeFilter by remember {
        mutableStateOf(
            if (doubts.any { it.isPending && matchesTeacherBranchAndSubject(it, profile) }) {
                DoubtInboxFilter.MY_BRANCH_SUBJECT
            } else {
                DoubtInboxFilter.PENDING
            }
        )
    }
    var subjectFilter by remember { mutableStateOf("ALL") }
    var solvingDoubt by remember { mutableStateOf<TeacherDoubt?>(null) }
    var privacyState by remember(isMainAdmin) {
        mutableStateOf(PrivacyFilter.defaultsForRole(isMainAdmin = isMainAdmin, isTeacher = true))
    }

    val forMePendingCount = remember(doubts, myUid) {
        doubts.count { it.isPending && (it.teacherUid == myUid || it.teacherUid == ANY_TEACHER_UID) }
    }
    val allPendingCount = remember(doubts) { doubts.count { it.isPending } }
    val solvedCount = remember(doubts) { doubts.count { !it.isPending } }

    val subjects = remember(doubts) {
        doubts.map { it.subject }.filter { it.isNotBlank() }.distinctBy { it.lowercase(Locale.US) }.sorted()
    }

    val filteredDoubts = remember(doubts, activeFilter, subjectFilter, profile) {
        doubts.filter { d ->
            val filterMatch = when (activeFilter) {
                DoubtInboxFilter.MY_BRANCH_SUBJECT -> matchesTeacherBranchAndSubject(d, profile)
                DoubtInboxFilter.FOR_ME -> d.teacherUid == myUid || d.teacherUid == ANY_TEACHER_UID
                DoubtInboxFilter.PENDING -> d.isPending
                DoubtInboxFilter.SOLVED -> !d.isPending
                DoubtInboxFilter.ALL -> true
            }
            val subjectMatch = subjectFilter == "ALL" || d.subject.equals(subjectFilter, ignoreCase = true)
            filterMatch && subjectMatch
        }.sortedWith(
            compareBy<TeacherDoubt> { if (it.isPending) 0 else 1 }
                .thenBy { if (it.hasFollowUp && it.isPending) 0 else 1 }
                .thenBy { if (it.teacherUid == myUid) 0 else 1 }
                .thenBy { if (matchesTeacherBranchAndSubject(it, profile)) 0 else 1 }
                .thenByDescending { it.createdAt?.seconds ?: 0L }
        )
    }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Student Doubts Inbox", style = MaterialTheme.typography.headlineLarge)
                Text(
                    "Prioritizing ${profile.branchEnum.shortLabel}${if (profile.subjects.isNotBlank()) " • ${profile.subjects}" else ""}. Reply with a Solution PDF or Academy Video.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (isMainAdmin) {
                    OutlinedButton(
                        onClick = onOpenDriveSetup,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.Videocam, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (driveBridgeConfig.isConfigured) {
                                "5 TB Academy Drive Connected${if (driveBridgeConfig.ownerEmail.isNotBlank()) " • ${driveBridgeConfig.ownerEmail}" else ""}"
                            } else {
                                "Connect Shared 5 TB Google Drive (Admin)"
                            }
                        )
                    }
                }
            }
        }

        if (expiredVideoCount > 0 && driveBridgeConfig.isConfigured) {
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AcademyTheme.semantic.warningContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                "$expiredVideoCount Expired Video(s)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = AcademyTheme.semantic.warning
                            )
                            Text(
                                "Past 24 hrs since viewed. Remove from Academy Drive to free space.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Button(
                            onClick = { onCleanupExpiredVideos(driveBridgeConfig, doubts) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Clean Up")
                        }
                    }
                }
            }
        }

        // Fast-start queue card
        if (allPendingCount > 0) {
            item {
                val nextPending = doubts.firstOrNull {
                    it.isPending && matchesTeacherBranchAndSubject(it, profile)
                } ?: doubts.firstOrNull {
                    it.isPending && (it.teacherUid == myUid || it.teacherUid == ANY_TEACHER_UID)
                } ?: doubts.firstOrNull { it.isPending }
                AcademyCard(
                    onClick = { solvingDoubt = nextPending },
                    modifier = Modifier.fillMaxWidth().testTag("teacher_start_solving_card")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(AcademyTheme.semantic.warningContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.HourglassTop,
                                contentDescription = "Pending doubts",
                                tint = AcademyTheme.semantic.warning
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "$allPendingCount Pending ($matchedPendingCount match your branch & subject)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Tap to solve the next priority doubt and send a PDF reply.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            Icons.Rounded.SkipNext,
                            contentDescription = "Solve next",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // Primary filters
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = activeFilter == DoubtInboxFilter.MY_BRANCH_SUBJECT,
                    onClick = { activeFilter = DoubtInboxFilter.MY_BRANCH_SUBJECT },
                    label = { Text("My Branch & Subj ($matchedPendingCount)") },
                    modifier = Modifier.testTag("doubt_filter_branch_subject")
                )
                FilterChip(
                    selected = activeFilter == DoubtInboxFilter.FOR_ME,
                    onClick = { activeFilter = DoubtInboxFilter.FOR_ME },
                    label = { Text("For Me ($forMePendingCount)") },
                    modifier = Modifier.testTag("doubt_filter_for_me")
                )
                FilterChip(
                    selected = activeFilter == DoubtInboxFilter.PENDING,
                    onClick = { activeFilter = DoubtInboxFilter.PENDING },
                    label = { Text("All Pending ($allPendingCount)") },
                    modifier = Modifier.testTag("doubt_filter_pending")
                )
                FilterChip(
                    selected = activeFilter == DoubtInboxFilter.SOLVED,
                    onClick = { activeFilter = DoubtInboxFilter.SOLVED },
                    label = { Text("Solved ($solvedCount)") },
                    modifier = Modifier.testTag("doubt_filter_solved")
                )
                FilterChip(
                    selected = activeFilter == DoubtInboxFilter.ALL,
                    onClick = { activeFilter = DoubtInboxFilter.ALL },
                    label = { Text("All (${doubts.size})") },
                    modifier = Modifier.testTag("doubt_filter_all")
                )
            }
        }

        // Subject filter chips
        if (subjects.size > 1) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = subjectFilter == "ALL",
                        onClick = { subjectFilter = "ALL" },
                        label = { Text("All Subjects") }
                    )
                    subjects.forEach { subj ->
                        FilterChip(
                            selected = subjectFilter.equals(subj, ignoreCase = true),
                            onClick = { subjectFilter = subj },
                            label = { Text(subj) }
                        )
                    }
                }
            }
        }

        // Privacy filter controls (defaults ON; Main Admin can toggle unmasking)
        item {
            PrivacyFilterBar(
                state = privacyState,
                canRevealPii = isMainAdmin,
                onUpdate = { privacyState = it }
            )
        }

        if (filteredDoubts.isEmpty()) {
            item {
                EmptyStateView(
                    title = if (activeFilter == DoubtInboxFilter.PENDING) "All caught up!" else "No doubts here",
                    subtitle = if (activeFilter == DoubtInboxFilter.PENDING) {
                        "No pending student doubts right now. New doubts will appear automatically."
                    } else {
                        "Try switching filter tabs or subjects above."
                    },
                    icon = Icons.Rounded.QuestionAnswer
                )
            }
        } else {
            items(filteredDoubts, key = { it.id }) { doubt ->
                TeacherDoubtInboxCard(
                    doubt = doubt,
                    privacyState = privacyState,
                    isAddressedToMe = doubt.teacherUid == myUid,
                    onOpenQuestionAttachment = { onOpenQuestionAttachment(doubt) },
                    onOpenSolutionPdf = { onOpenSolutionPdf(doubt) },
                    onOpenSolutionVideo = { onOpenSolutionVideo(doubt) },
                    onSolve = { solvingDoubt = doubt }
                )
            }
        }
    }

    solvingDoubt?.let { current ->
        val nextPending = doubts.firstOrNull {
            it.id != current.id && it.isPending && (it.teacherUid == myUid || it.teacherUid == ANY_TEACHER_UID)
        } ?: doubts.firstOrNull { it.id != current.id && it.isPending }

        SolveTeacherDoubtDialog(
            doubt = current,
            privacyState = privacyState,
            busy = busy,
            hasNextPending = nextPending != null,
            driveBridgeConfig = driveBridgeConfig,
            onOpenQuestionAttachment = { onOpenQuestionAttachment(current) },
            onDismiss = { solvingDoubt = null },
            onSend = { note, pdf, video, autoGen, openNext ->
                onSolveDoubt(current, note, pdf, video, autoGen) {
                    solvingDoubt = if (openNext) nextPending else null
                }
            }
        )
    }
}

@Composable
private fun TeacherDoubtInboxCard(
    doubt: TeacherDoubt,
    privacyState: PrivacyFilterState,
    isAddressedToMe: Boolean,
    onOpenQuestionAttachment: () -> Unit,
    onOpenSolutionPdf: () -> Unit,
    onOpenSolutionVideo: () -> Unit,
    onSolve: () -> Unit
) {
    AcademyCard(modifier = Modifier.fillMaxWidth().testTag("teacher_doubt_card_${doubt.id}")) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "${doubt.subject} • ${doubt.studentName}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${doubt.batchLabel} • ${AcademyFormat.formatTimestamp(doubt.createdAt)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (isAddressedToMe) "Asked directly to you" else "Asked to: ${doubt.teacherName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isAddressedToMe) AcademyTheme.semantic.goldAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (isAddressedToMe) FontWeight.Bold else FontWeight.Normal
                    )
                }
                StatusPill(
                    text = when {
                        doubt.isPending && doubt.hasFollowUp -> "Follow-Up"
                        doubt.isPending -> "Pending"
                        else -> "Solved"
                    },
                    color = when {
                        doubt.isPending && doubt.hasFollowUp -> AcademyTheme.semantic.info
                        doubt.isPending -> AcademyTheme.semantic.warning
                        else -> AcademyTheme.semantic.success
                    },
                    containerColor = when {
                        doubt.isPending && doubt.hasFollowUp -> AcademyTheme.semantic.infoContainer
                        doubt.isPending -> AcademyTheme.semantic.warningContainer
                        else -> AcademyTheme.semantic.successContainer
                    }
                )
            }

            if (doubt.message.isNotBlank()) {
                Text(privacyState.sanitizeMessage(doubt.message), style = MaterialTheme.typography.bodyMedium)
            }

            if (doubt.hasFollowUp) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = AcademyTheme.semantic.infoContainer.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, AcademyTheme.semantic.info.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Student Follow-Up Question",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = AcademyTheme.semantic.info
                        )
                        Text(privacyState.sanitizeMessage(doubt.followUpMessage), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            if (doubt.hasQuestionAttachment) {
                AttachmentPreviewChip(
                    fileName = doubt.attachmentName,
                    mimeType = doubt.attachmentMimeType,
                    sizeLabel = AcademyFormat.formatFileSize(doubt.attachmentSizeBytes),
                    onClick = onOpenQuestionAttachment
                )
            }

            if (!doubt.isPending && (doubt.solutionNote.isNotBlank() || doubt.hasSolutionPdf)) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = AcademyTheme.semantic.successContainer.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Replied by ${doubt.solvedByName.ifBlank { "Faculty" }}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = AcademyTheme.semantic.success
                        )
                        if (doubt.solutionNote.isNotBlank()) {
                            Text(
                                text = privacyState.sanitizeMessage(doubt.solutionNote),
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            if (doubt.hasSolutionVideoRecord) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (doubt.isVideoDeleted || doubt.isVideoExpired) MaterialTheme.colorScheme.surfaceVariant else AcademyTheme.semantic.infoContainer.copy(alpha = 0.7f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Videocam,
                            contentDescription = null,
                            tint = if (doubt.isVideoDeleted || doubt.isVideoExpired) MaterialTheme.colorScheme.onSurfaceVariant else AcademyTheme.semantic.info,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = when {
                                doubt.isVideoDeleted -> "Drive Video deleted (24h post-view)"
                                doubt.isVideoExpired -> "Video expired — ready to delete from Drive"
                                doubt.videoFirstViewedAt != null -> "Video watched • ${GoogleDriveVideoHelper.formatRemainingTime(doubt.videoDeleteAfter)}"
                                else -> "Video attached • waiting for student view"
                            },
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (doubt.hasSolutionPdf) {
                    OutlinedButton(
                        onClick = onOpenSolutionPdf,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Sent PDF", maxLines = 1)
                    }
                }
                if (doubt.hasActiveSolutionVideo) {
                    OutlinedButton(
                        onClick = onOpenSolutionVideo,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.PlayCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Video", maxLines = 1)
                    }
                }
                Button(
                    onClick = onSolve,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("solve_doubt_btn_${doubt.id}")
                ) {
                    Icon(
                        imageVector = if (doubt.isPending) Icons.Rounded.UploadFile else Icons.Rounded.PictureAsPdf,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (doubt.isPending) "Solve & Reply" else "Update Reply",
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun SolveTeacherDoubtDialog(
    doubt: TeacherDoubt,
    privacyState: PrivacyFilterState,
    busy: Boolean,
    hasNextPending: Boolean,
    driveBridgeConfig: DriveBridgeConfig,
    onOpenQuestionAttachment: () -> Unit,
    onDismiss: () -> Unit,
    onSend: (
        note: String,
        attachedPdf: PreparedUploadFile?,
        solutionVideo: UploadedDriveVideo?,
        autoGeneratePdf: Boolean,
        openNext: Boolean
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var solutionNote by remember(doubt.id) { mutableStateOf(doubt.solutionNote) }
    var attachedPdf by remember(doubt.id) { mutableStateOf<PreparedUploadFile?>(null) }
    var pickedVideo by remember(doubt.id) { mutableStateOf<PickedVideoInfo?>(null) }
    var autoGeneratePdf by remember(doubt.id) { mutableStateOf(true) }
    var preparingPdf by remember(doubt.id) { mutableStateOf(false) }
    var uploadingVideo by remember(doubt.id) { mutableStateOf(false) }
    var uploadProgress by remember(doubt.id) { mutableIntStateOf(0) }

    fun triggerSubmit(openNext: Boolean) {
        val video = pickedVideo
        if (video == null) {
            onSend(solutionNote, attachedPdf, null, autoGeneratePdf, openNext)
            return
        }
        if (!driveBridgeConfig.isConfigured) {
            Toast.makeText(
                context,
                "Academy Google Drive isn't connected yet. Ask the Main Admin to set it up once in Doubts Inbox.",
                Toast.LENGTH_LONG
            ).show()
            return
        }
        scope.launch {
            uploadingVideo = true
            uploadProgress = 0
            GoogleDriveVideoHelper.uploadVideoViaBridge(
                context = context,
                config = driveBridgeConfig,
                picked = video,
                doubtId = doubt.id,
                onProgress = { pct -> uploadProgress = pct }
            ).onSuccess { uploaded ->
                uploadingVideo = false
                onSend(solutionNote, attachedPdf, uploaded, autoGeneratePdf && attachedPdf == null, openNext)
            }.onFailure { err ->
                uploadingVideo = false
                Toast.makeText(
                    context,
                    err.message ?: "Academy Drive video upload failed.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    val pdfPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                preparingPdf = true
                MediaFileHelper.preparePdfFromUri(context, uri)
                    .onSuccess {
                        attachedPdf = it
                        autoGeneratePdf = false
                    }
                    .onFailure {
                        Toast.makeText(
                            context,
                            it.message ?: "Could not load PDF file.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                preparingPdf = false
            }
        }
    }

    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                GoogleDriveVideoHelper.inspectPickedVideo(context, uri)
                    .onSuccess { info ->
                        pickedVideo = info
                        if (solutionNote.trim().isEmpty()) autoGeneratePdf = false
                    }
                    .onFailure {
                        Toast.makeText(context, it.message ?: "Could not load video.", Toast.LENGTH_LONG).show()
                    }
            }
        }
    }

    val isWorking = busy || uploadingVideo || preparingPdf
    val canSubmit = !isWorking && (solutionNote.trim().isNotEmpty() || attachedPdf != null || pickedVideo != null)

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = {
            Column {
                Text("Solve Doubt • ${doubt.subject}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    "${doubt.studentName} • ${doubt.batchLabel}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            "Student Question",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = AcademyTheme.semantic.goldAccent
                        )
                        if (doubt.message.isNotBlank()) {
                            Text(privacyState.sanitizeMessage(doubt.message), style = MaterialTheme.typography.bodySmall)
                        }
                        if (doubt.hasFollowUp) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = AcademyTheme.semantic.infoContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(8.dp)) {
                                    Text(
                                        "Follow-Up from Student",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = AcademyTheme.semantic.info
                                    )
                                    Text(privacyState.sanitizeMessage(doubt.followUpMessage), style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                        if (doubt.hasQuestionAttachment) {
                            AttachmentPreviewChip(
                                fileName = doubt.attachmentName,
                                mimeType = doubt.attachmentMimeType,
                                sizeLabel = AcademyFormat.formatFileSize(doubt.attachmentSizeBytes),
                                onClick = onOpenQuestionAttachment
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = solutionNote,
                    onValueChange = { if (it.length <= 3000) solutionNote = it },
                    label = { Text("Solution explanation / steps") },
                    placeholder = { Text("Write clear step-by-step answer or remarks for the PDF...") },
                    minLines = 4,
                    maxLines = 8,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("solve_doubt_note_input")
                )

                OutlinedButton(
                    onClick = { pdfPickerLauncher.launch(arrayOf("application/pdf")) },
                    enabled = !busy && !preparingPdf,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("solve_doubt_pick_pdf_btn")
                ) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (attachedPdf == null) "Attach Solution PDF (max 2 MB)" else "Change Solution PDF")
                }

                if (preparingPdf) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Text("Loading PDF...", style = MaterialTheme.typography.bodySmall)
                    }
                }

                attachedPdf?.let { pdf ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = AcademyTheme.semantic.successContainer.copy(alpha = 0.7f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 10.dp, top = 4.dp, bottom = 4.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = "Selected PDF", tint = AcademyTheme.semantic.success, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(pdf.fileName, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(AcademyFormat.formatFileSize(pdf.sizeBytes), style = MaterialTheme.typography.labelSmall)
                            }
                            IconButton(onClick = { attachedPdf = null }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Remove PDF")
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = {
                        videoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                    },
                    enabled = !isWorking,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("solve_doubt_pick_video_btn")
                ) {
                    Icon(Icons.Rounded.Videocam, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (pickedVideo == null) "Attach Video (Academy Drive, max 500 MB)" else "Change Explanation Video")
                }

                pickedVideo?.let { vid ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = AcademyTheme.semantic.infoContainer.copy(alpha = 0.7f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Videocam, contentDescription = "Selected video", tint = AcademyTheme.semantic.info, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(vid.fileName, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "${if (vid.sizeBytes > 0L) AcademyFormat.formatFileSize(vid.sizeBytes) else "Video"} • Auto-deletes 24h after viewing",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                                IconButton(onClick = { pickedVideo = null }, enabled = !uploadingVideo) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Remove video")
                                }
                            }
                            if (uploadingVideo) {
                                LinearProgressIndicator(
                                    progress = { (uploadProgress / 100f).coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Text(
                                    "Uploading to Google Drive… $uploadProgress%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AcademyTheme.semantic.info
                                )
                            }
                        }
                    }
                }

                if (attachedPdf == null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                "Auto-generate Solution PDF",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                "Creates a neat academy PDF from your explanation above.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = autoGeneratePdf,
                            onCheckedChange = { autoGeneratePdf = it },
                            enabled = !isWorking,
                            modifier = Modifier.testTag("solve_doubt_auto_pdf_switch")
                        )
                    }
                }
            }
        },
        confirmButton = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp), horizontalAlignment = Alignment.End) {
                if (hasNextPending) {
                    Button(
                        onClick = { triggerSubmit(openNext = true) },
                        enabled = canSubmit,
                        modifier = Modifier.heightIn(min = 48.dp).testTag("solve_doubt_send_next_btn")
                    ) {
                        if (isWorking) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(if (uploadingVideo) "Uploading $uploadProgress%…" else "Send & Next")
                    }
                }
                OutlinedButton(
                    onClick = { triggerSubmit(openNext = false) },
                    enabled = canSubmit,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("solve_doubt_send_btn")
                ) {
                    Text(
                        when {
                            uploadingVideo -> "Uploading $uploadProgress%…"
                            pickedVideo != null && attachedPdf != null -> "Upload Video & PDF"
                            pickedVideo != null -> "Upload Video & Send"
                            attachedPdf != null -> "Send PDF"
                            autoGeneratePdf -> "Generate & Send PDF"
                            else -> "Send Reply"
                        }
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isWorking) {
                Text("Cancel")
            }
        }
    )
}
