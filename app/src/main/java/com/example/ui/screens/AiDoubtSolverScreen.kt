package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AcademyFormat
import com.example.data.AiDoubtRecord
import com.example.data.AiDoubtTurn
import com.example.data.DoubtLanguage
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.AcademyCard
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorNoticeCard
import com.example.ui.components.LoadingCenter
import com.example.ui.components.StatusPill
import com.example.ui.theme.AcademyTheme
import com.example.ui.theme.ThemeModeIconButton
import com.example.util.AiAttachment
import com.example.util.MediaFileHelper
import com.example.viewmodel.AiDoubtSolverViewModel
import com.example.viewmodel.DoubtSolverUiState
import com.example.viewmodel.PracticeMcqQuestion
import com.example.viewmodel.PracticeQuizState

private val DOUBT_SUBJECTS = listOf(
    "Mathematics",
    "Physics",
    "Chemistry",
    "Biology",
    "Science",
    "English",
    "Social Studies",
    "Accountancy",
    "Economics",
    "Business Studies",
    "Other"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiDoubtSolverScreen(
    profile: UserProfile,
    viewModel: AiDoubtSolverViewModel,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val snackbarHostState = remember { SnackbarHostState() }

    val solverState by viewModel.solverState.collectAsStateWithLifecycle()
    val conversationTurns by viewModel.conversationTurns.collectAsStateWithLifecycle()
    val selectedLanguage by viewModel.selectedLanguage.collectAsStateWithLifecycle()
    val streamingFollowUp by viewModel.streamingFollowUpText.collectAsStateWithLifecycle()
    val followUpBusy by viewModel.followUpBusy.collectAsStateWithLifecycle()
    val followUpError by viewModel.followUpError.collectAsStateWithLifecycle()
    val quizState by viewModel.quizState.collectAsStateWithLifecycle()
    val attachment by viewModel.selectedAttachment.collectAsStateWithLifecycle()
    val attachmentBusy by viewModel.attachmentBusy.collectAsStateWithLifecycle()
    val attachmentError by viewModel.attachmentError.collectAsStateWithLifecycle()
    val historyState by viewModel.historyState.collectAsStateWithLifecycle()
    val historyBusy by viewModel.historyBusy.collectAsStateWithLifecycle()
    val historyFeedback by viewModel.historyFeedback.collectAsStateWithLifecycle()

    var activeSection by rememberSaveable { mutableIntStateOf(0) } // 0 = Solve, 1 = History
    var selectedSubject by rememberSaveable { mutableStateOf(DOUBT_SUBJECTS.first()) }
    var questionText by rememberSaveable { mutableStateOf("") }
    var followUpInput by rememberSaveable { mutableStateOf("") }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    var historySearch by rememberSaveable { mutableStateOf("") }
    var historySubjectFilter by rememberSaveable { mutableStateOf("ALL") }
    var viewingDoubt by remember { mutableStateOf<AiDoubtRecord?>(null) }
    var deletingDoubt by remember { mutableStateOf<AiDoubtRecord?>(null) }

    LaunchedEffect(historyFeedback) {
        if (historyFeedback != null) {
            snackbarHostState.showSnackbar(historyFeedback!!)
            viewModel.clearHistoryFeedback()
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        pendingCameraUri = null
        if (success && uri != null) {
            viewModel.attachImage(context, uri, "camera_doubt.jpg")
        }
    }

    val launchCamera: () -> Unit = {
        runCatching {
            val (uri, _) = MediaFileHelper.createCameraImageUri(context)
            pendingCameraUri = uri
            takePictureLauncher.launch(uri)
        }.onFailure { err ->
            pendingCameraUri = null
            Toast.makeText(
                context,
                err.localizedMessage ?: "Unable to open camera on this device.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchCamera()
        } else {
            Toast.makeText(
                context,
                "Camera permission denied. You can still pick a photo or upload a PDF.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.attachImage(context, uri, "doubt_photo.jpg")
        }
    }

    val pdfPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.attachPdf(context, uri)
        }
    }

    val historyItems = (historyState as? UiState.Success)?.data.orEmpty()

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = "AI MIT Sir",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(8.dp).size(20.dp)
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "AI MIT Sir",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Step-by-step tutor • EN / हि / ગુજ",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("ai_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back to Student Portal"
                        )
                    }
                },
                actions = {
                    ThemeModeIconButton()
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 840.dp)
            ) {
                // Mode toggle row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilterChip(
                        selected = activeSection == 0,
                        onClick = { activeSection = 0 },
                        label = { Text("Solve Doubt") },
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("ai_tab_solve")
                    )
                    FilterChip(
                        selected = activeSection == 1,
                        onClick = { activeSection = 1 },
                        label = {
                            Text("Saved History (${historyItems.size})", maxLines = 1)
                        },
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.History,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("ai_tab_history")
                    )
                }

                AnimatedContent(
                    targetState = activeSection,
                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                    label = "ai_section_switch",
                    modifier = Modifier.weight(1f)
                ) { section ->
                    if (section == 0) {
                        SolveDoubtTabContent(
                            profile = profile,
                            selectedSubject = selectedSubject,
                            onSubjectSelected = { selectedSubject = it },
                            selectedLanguage = selectedLanguage,
                            onLanguageSelected = { viewModel.setLanguage(it) },
                            questionText = questionText,
                            onQuestionChange = { questionText = it },
                            followUpInput = followUpInput,
                            onFollowUpChange = { followUpInput = it },
                            conversationTurns = conversationTurns,
                            streamingFollowUp = streamingFollowUp,
                            followUpBusy = followUpBusy,
                            followUpError = followUpError,
                            quizState = quizState,
                            attachment = attachment,
                            attachmentBusy = attachmentBusy,
                            attachmentError = attachmentError,
                            solverState = solverState,
                            onCaptureCamera = {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.CAMERA
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) launchCamera()
                                else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            },
                            onPickPhoto = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onPickPdf = {
                                pdfPickerLauncher.launch(arrayOf("application/pdf"))
                            },
                            onRemoveAttachment = { viewModel.removeAttachment() },
                            onDismissAttachmentError = { viewModel.clearAttachmentError() },
                            onSolve = {
                                viewModel.solveDoubt(profile, selectedSubject, questionText)
                            },
                            onSendFollowUp = {
                                val prompt = followUpInput
                                followUpInput = ""
                                viewModel.askFollowUp(profile, prompt)
                            },
                            onGenerateQuiz = {
                                viewModel.generatePracticeQuiz(profile)
                            },
                            onResetNewDoubt = {
                                questionText = ""
                                followUpInput = ""
                                viewModel.resetForNewDoubt()
                            },
                            onCopyAnswer = { text ->
                                clipboard.setText(AnnotatedString(text))
                                Toast.makeText(context, "Solution copied!", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        SavedHistoryTabContent(
                            historyState = historyState,
                            historyBusy = historyBusy,
                            searchQuery = historySearch,
                            onSearchChange = { historySearch = it },
                            subjectFilter = historySubjectFilter,
                            onSubjectFilterChange = { historySubjectFilter = it },
                            onOpenDoubt = { viewingDoubt = it },
                            onRequestDelete = { deletingDoubt = it },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
    }

    if (viewingDoubt != null) {
        val doubt = viewingDoubt!!
        AlertDialog(
            onDismissRequest = { viewingDoubt = null },
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatusPill(
                            text = doubt.subject,
                            color = AcademyTheme.semantic.goldAccent,
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        )
                        StatusPill(
                            text = doubt.languageEnum.nativeLabel,
                            color = MaterialTheme.colorScheme.secondary,
                            containerColor = MaterialTheme.colorScheme.secondaryContainer
                        )
                        Text(
                            text = AcademyFormat.formatTimestamp(doubt.createdAt),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = doubt.questionText.ifBlank { "Attached problem: ${doubt.attachmentName}" },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (doubt.hasAttachment) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (doubt.isPdfAttachment) Icons.Rounded.PictureAsPdf else Icons.Rounded.Image,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "${doubt.attachmentName} (${AcademyFormat.formatFileSize(doubt.attachmentSizeBytes)})",
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    FormattedTutorAnswer(answerText = doubt.answerText)
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(doubt.answerText))
                            Toast.makeText(context, "Solution copied!", Toast.LENGTH_SHORT).show()
                        }
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Copy")
                    }
                    Button(
                        onClick = {
                            selectedSubject = doubt.subject
                            viewModel.resumeSavedDoubt(doubt)
                            viewingDoubt = null
                            activeSection = 0
                        },
                        modifier = Modifier.testTag("ai_continue_chat_button")
                    ) {
                        Icon(Icons.Rounded.Forum, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Follow-up")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { viewingDoubt = null }) {
                    Text("Close")
                }
            }
        )
    }

    if (deletingDoubt != null) {
        val target = deletingDoubt!!
        AlertDialog(
            onDismissRequest = { deletingDoubt = null },
            title = { Text("Delete saved doubt?") },
            text = {
                Text("This will permanently remove this ${target.subject} doubt and solution from your cloud history.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        deletingDoubt = null
                        viewModel.deleteHistoryItem(target.id)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("ai_confirm_delete_button")
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingDoubt = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun SolveDoubtTabContent(
    profile: UserProfile,
    selectedSubject: String,
    onSubjectSelected: (String) -> Unit,
    selectedLanguage: DoubtLanguage,
    onLanguageSelected: (DoubtLanguage) -> Unit,
    questionText: String,
    onQuestionChange: (String) -> Unit,
    followUpInput: String,
    onFollowUpChange: (String) -> Unit,
    conversationTurns: List<AiDoubtTurn>,
    streamingFollowUp: String?,
    followUpBusy: Boolean,
    followUpError: String?,
    quizState: PracticeQuizState,
    attachment: AiAttachment?,
    attachmentBusy: Boolean,
    attachmentError: String?,
    solverState: DoubtSolverUiState,
    onCaptureCamera: () -> Unit,
    onPickPhoto: () -> Unit,
    onPickPdf: () -> Unit,
    onRemoveAttachment: () -> Unit,
    onDismissAttachmentError: () -> Unit,
    onSolve: () -> Unit,
    onSendFollowUp: () -> Unit,
    onGenerateQuiz: () -> Unit,
    onResetNewDoubt: () -> Unit,
    onCopyAnswer: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val isBusy = solverState is DoubtSolverUiState.Loading || solverState is DoubtSolverUiState.Streaming
    val canSolve = !isBusy && !attachmentBusy && (questionText.isNotBlank() || attachment != null)

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .animateContentSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Scope & language card
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.School,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Academic Doubts Only • Class ${profile.gradeInt} (${profile.boardEnum.shortLabel})",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "Ask step-by-step doubts, chat follow-ups, or generate practice MCQs.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Translate,
                        contentDescription = "Explanation language",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    DoubtLanguage.entries.forEach { lang ->
                        FilterChip(
                            selected = selectedLanguage == lang,
                            onClick = { onLanguageSelected(lang) },
                            label = { Text(lang.nativeLabel, maxLines = 1) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("ai_lang_${lang.name.lowercase()}")
                        )
                    }
                }
            }
        }

        // Show full composer when idle/error/loading initial, compact header when chatting
        AnimatedVisibility(visible = solverState !is DoubtSolverUiState.Solved || conversationTurns.isEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Subject",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DOUBT_SUBJECTS.forEach { subject ->
                            FilterChip(
                                selected = selectedSubject == subject,
                                onClick = { onSubjectSelected(subject) },
                                label = { Text(subject) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                }

                AcademyCard {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = questionText,
                            onValueChange = { if (it.length <= 2000) onQuestionChange(it) },
                            label = { Text("Type your doubt or question number") },
                            placeholder = {
                                Text("e.g., Solve x² - 5x + 6 = 0, or 'Solve Q.4 from the attached sheet'")
                            },
                            minLines = 3,
                            maxLines = 6,
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ai_doubt_question_input")
                        )

                        Text(
                            text = "Attach Question Photo or PDF",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onCaptureCamera,
                                enabled = !isBusy && !attachmentBusy,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("ai_attach_camera_button")
                            ) {
                                Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Camera", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onPickPhoto,
                                enabled = !isBusy && !attachmentBusy,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("ai_attach_photo_button")
                            ) {
                                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Photo", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onPickPdf,
                                enabled = !isBusy && !attachmentBusy,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("ai_attach_pdf_button")
                            ) {
                                Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("PDF", maxLines = 1)
                            }
                        }

                        if (attachmentBusy) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(top = 4.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Text(
                                    text = "Preparing attachment...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (attachmentError != null) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.errorContainer
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(start = 12.dp, top = 4.dp, bottom = 4.dp, end = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = attachmentError,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(onClick = onDismissAttachmentError) {
                                        Icon(
                                            Icons.Rounded.Close,
                                            contentDescription = "Dismiss error",
                                            tint = MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (attachment != null) {
                            AttachmentPreviewCard(
                                attachment = attachment,
                                enabled = !isBusy,
                                onRemove = onRemoveAttachment
                            )
                        }

                        Button(
                            onClick = onSolve,
                            enabled = canSolve,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("ai_solve_button")
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(Modifier.width(10.dp))
                                Text("Solving...")
                            } else {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Solve in ${selectedLanguage.label}")
                            }
                        }
                    }
                }
            }
        }

        // Solution / Multi-turn chat panel
        when (solverState) {
            is DoubtSolverUiState.Idle -> {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, AcademyTheme.semantic.cardBorder)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Description,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(12.dp).size(28.dp)
                            )
                        }
                        Text(
                            text = "Ready for your doubt",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "Switch between English, हिंदी, or ગુજરાતી anytime — ask follow-ups and test yourself with 3 quick MCQs.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            is DoubtSolverUiState.Loading -> {
                AcademyCard {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
                        Column {
                            Text(
                                text = "AI MIT Sir is analyzing your doubt...",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                            )
                            Text(
                                text = "Preparing step-by-step explanation in ${selectedLanguage.label}.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            is DoubtSolverUiState.Streaming -> {
                AcademyCard {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            StatusPill(
                                text = "Writing in ${selectedLanguage.label}...",
                                color = AcademyTheme.semantic.goldAccent,
                                containerColor = MaterialTheme.colorScheme.primaryContainer
                            )
                        }
                        FormattedTutorAnswer(answerText = solverState.partialText)
                    }
                }
            }

            is DoubtSolverUiState.Solved -> {
                // Header row with New Doubt button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StatusPill(
                            text = selectedSubject,
                            color = AcademyTheme.semantic.goldAccent,
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        )
                        if (solverState.savedToHistory) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = AcademyTheme.semantic.successContainer
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.CloudDone,
                                        contentDescription = null,
                                        tint = AcademyTheme.semantic.success,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Saved",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = AcademyTheme.semantic.success,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                }
                            }
                        }
                    }
                    TextButton(
                        onClick = onResetNewDoubt,
                        modifier = Modifier.testTag("ai_new_doubt_button")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("New Doubt")
                    }
                }

                // Multi-turn conversation bubbles
                conversationTurns.forEach { turn ->
                    if (turn.role == "user") {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "You",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = AcademyTheme.semantic.goldAccent
                                )
                                Text(
                                    text = turn.text,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    } else {
                        AcademyCard {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "AI MIT Sir",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = AcademyTheme.semantic.goldAccent
                                    )
                                    IconButton(
                                        onClick = { onCopyAnswer(turn.text) },
                                        modifier = Modifier.testTag("ai_copy_answer_button")
                                    ) {
                                        Icon(
                                            Icons.Rounded.ContentCopy,
                                            contentDescription = "Copy solution",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                FormattedTutorAnswer(answerText = turn.text)
                            }
                        }
                    }
                }

                if (streamingFollowUp != null) {
                    AcademyCard {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                StatusPill(
                                    text = "Replying in ${selectedLanguage.label}...",
                                    color = AcademyTheme.semantic.goldAccent,
                                    containerColor = MaterialTheme.colorScheme.primaryContainer
                                )
                            }
                            if (streamingFollowUp.isNotEmpty()) {
                                FormattedTutorAnswer(answerText = streamingFollowUp)
                            }
                        }
                    }
                }

                if (followUpError != null) {
                    ErrorNoticeCard(message = followUpError)
                }

                if (solverState.saveWarning != null) {
                    Text(
                        text = "Note: ${solverState.saveWarning}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                // Follow-up input box
                AcademyCard {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Ask a follow-up question (${selectedLanguage.nativeLabel})",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = followUpInput,
                                onValueChange = { if (it.length <= 1000) onFollowUpChange(it) },
                                placeholder = { Text("e.g., Why did we divide by 2? Explain simpler") },
                                maxLines = 3,
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("ai_followup_input")
                            )
                            Button(
                                onClick = onSendFollowUp,
                                enabled = !followUpBusy && followUpInput.isNotBlank(),
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier
                                    .size(52.dp)
                                    .testTag("ai_followup_send_button")
                            ) {
                                if (followUpBusy) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Send,
                                        contentDescription = "Send follow-up"
                                    )
                                }
                            }
                        }

                        // Practice MCQs action button
                        OutlinedButton(
                            onClick = onGenerateQuiz,
                            enabled = !followUpBusy && quizState !is PracticeQuizState.Loading,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("ai_generate_quiz_button")
                        ) {
                            if (quizState is PracticeQuizState.Loading) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.width(8.dp))
                                Text("Creating 3 Practice MCQs...")
                            } else {
                                Icon(Icons.Rounded.Quiz, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    if (quizState is PracticeQuizState.Ready) "Regenerate 3 Practice MCQs"
                                    else "Practice 3 MCQs on This Concept"
                                )
                            }
                        }
                    }
                }

                // Practice MCQ section
                when (quizState) {
                    is PracticeQuizState.Error -> ErrorNoticeCard(message = quizState.message)
                    is PracticeQuizState.Ready -> PracticeQuizSection(questions = quizState.questions)
                    else -> Unit
                }
            }

            is DoubtSolverUiState.Error -> {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ErrorNoticeCard(message = solverState.message)
                    OutlinedButton(
                        onClick = onSolve,
                        enabled = canSolve,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("ai_retry_button")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Retry")
                    }
                }
            }
        }

        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun PracticeQuizSection(questions: List<PracticeMcqQuestion>) {
    val selectedAnswers = remember(questions) { mutableStateMapOf<Int, Int>() }
    val correctCount = questions.indices.count { idx ->
        selectedAnswers[idx] == questions[idx].correctIndex
    }

    AcademyCard {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Quiz, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        text = "Quick Practice Quiz",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
                if (selectedAnswers.isNotEmpty()) {
                    StatusPill(
                        text = "$correctCount/${questions.size} Correct",
                        color = AcademyTheme.semantic.success,
                        containerColor = AcademyTheme.semantic.successContainer
                    )
                }
            }

            questions.forEachIndexed { qIdx, q ->
                val picked = selectedAnswers[qIdx]
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, AcademyTheme.semantic.cardBorder)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Q${qIdx + 1}. ${formatInlineMathText(q.question)}",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                        q.options.forEachIndexed { optIdx, optText ->
                            val isSelected = picked == optIdx
                            val isCorrect = optIdx == q.correctIndex
                            val bg = when {
                                picked == null -> MaterialTheme.colorScheme.surface
                                isCorrect -> AcademyTheme.semantic.successContainer
                                isSelected && !isCorrect -> AcademyTheme.semantic.dangerContainer
                                else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.6f)
                            }
                            val borderColor = when {
                                picked == null -> AcademyTheme.semantic.cardBorder
                                isCorrect -> AcademyTheme.semantic.success
                                isSelected && !isCorrect -> AcademyTheme.semantic.danger
                                else -> AcademyTheme.semantic.cardBorder
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = bg,
                                border = BorderStroke(1.dp, borderColor),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(enabled = picked == null) {
                                        selectedAnswers[qIdx] = optIdx
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${('A' + optIdx)}. ${formatInlineMathText(optText)}",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontWeight = if (isSelected || (picked != null && isCorrect)) FontWeight.Bold else FontWeight.Normal
                                        ),
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (picked != null && isCorrect) {
                                        Icon(
                                            Icons.Rounded.CheckCircle,
                                            contentDescription = "Correct answer",
                                            tint = AcademyTheme.semantic.success,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (picked != null && q.explanation.isNotBlank()) {
                            Text(
                                text = "Why: ${formatInlineMathText(q.explanation)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AttachmentPreviewCard(
    attachment: AiAttachment,
    enabled: Boolean,
    onRemove: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val bmp = attachment.bitmap
            if (attachment.isImage && bmp != null && !bmp.isRecycled) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "Attached doubt photo preview",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(8.dp))
                )
            } else {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(56.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (attachment.isPdf) Icons.Rounded.PictureAsPdf else Icons.Rounded.Image,
                            contentDescription = "Attached file",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = attachment.fileName,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${if (attachment.isPdf) "PDF Document" else "Photo"} • ${AcademyFormat.formatFileSize(attachment.sizeBytes)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            IconButton(
                onClick = onRemove,
                enabled = enabled,
                modifier = Modifier.testTag("ai_remove_attachment_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Remove attachment",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SavedHistoryTabContent(
    historyState: UiState<List<AiDoubtRecord>>,
    historyBusy: Boolean,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    subjectFilter: String,
    onSubjectFilterChange: (String) -> Unit,
    onOpenDoubt: (AiDoubtRecord) -> Unit,
    onRequestDelete: (AiDoubtRecord) -> Unit,
    modifier: Modifier = Modifier
) {
    when (historyState) {
        is UiState.Loading -> LoadingCenter(modifier = modifier.fillMaxWidth())
        is UiState.Error -> {
            Box(modifier = modifier.fillMaxWidth().padding(16.dp)) {
                ErrorNoticeCard(message = historyState.message)
            }
        }
        is UiState.Success -> {
            val allItems = historyState.data
            val subjects = remember(allItems) {
                listOf("ALL") + allItems.map { it.subject }.distinct().sorted()
            }
            val filtered = remember(allItems, searchQuery, subjectFilter) {
                val q = searchQuery.trim().lowercase()
                allItems.filter { item ->
                    val subjectMatch = subjectFilter == "ALL" || item.subject == subjectFilter
                    val searchMatch = q.isEmpty() ||
                        item.questionText.lowercase().contains(q) ||
                        item.answerText.lowercase().contains(q) ||
                        item.subject.lowercase().contains(q) ||
                        item.attachmentName.lowercase().contains(q)
                    subjectMatch && searchMatch
                }
            }

            Column(modifier = modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("Search saved doubts, subjects, or files") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .testTag("ai_history_search_input")
                )

                if (subjects.size > 1) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        subjects.forEach { subj ->
                            FilterChip(
                                selected = subjectFilter == subj,
                                onClick = { onSubjectFilterChange(subj) },
                                label = { Text(if (subj == "ALL") "All Subjects" else subj) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                } else {
                    Spacer(Modifier.height(10.dp))
                }

                if (filtered.isEmpty()) {
                    EmptyStateView(
                        title = if (allItems.isEmpty()) "No saved doubts yet" else "No matching doubts",
                        subtitle = if (allItems.isEmpty()) {
                            "Solved doubts will automatically appear here for quick revision and follow-up chats."
                        } else {
                            "Try clearing your search or selecting All Subjects."
                        },
                        icon = Icons.Rounded.History,
                        modifier = Modifier.fillMaxWidth().padding(24.dp)
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(filtered, key = { it.id }) { record ->
                            AcademyCard(onClick = { onOpenDoubt(record) }) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            StatusPill(
                                                text = record.subject,
                                                color = AcademyTheme.semantic.goldAccent,
                                                containerColor = MaterialTheme.colorScheme.primaryContainer
                                            )
                                            StatusPill(
                                                text = record.languageEnum.nativeLabel,
                                                color = MaterialTheme.colorScheme.secondary,
                                                containerColor = MaterialTheme.colorScheme.secondaryContainer
                                            )
                                            Text(
                                                text = AcademyFormat.formatTimestamp(record.createdAt),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1
                                            )
                                        }
                                        IconButton(
                                            onClick = { onRequestDelete(record) },
                                            enabled = !historyBusy,
                                            modifier = Modifier.testTag("ai_delete_doubt_${record.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = "Delete doubt",
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }

                                    Text(
                                        text = record.questionText.ifBlank { "Uploaded question: ${record.attachmentName}" },
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )

                                    if (record.hasAttachment) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (record.isPdfAttachment) Icons.Rounded.PictureAsPdf else Icons.Rounded.Image,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.secondary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = "${record.attachmentName} • ${AcademyFormat.formatFileSize(record.attachmentSizeBytes)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.secondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    Text(
                                        text = formatTutorPreviewText(record.answerText),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        item { Spacer(Modifier.height(16.dp)) }
                    }
                }
            }
        }
    }
}
