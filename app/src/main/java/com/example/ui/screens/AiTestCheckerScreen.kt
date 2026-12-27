package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AcademyFormat
import com.example.data.CheckedPaperQuestion
import com.example.data.PracticeDeadlineRule
import com.example.data.StudentRecord
import com.example.data.UserProfile
import com.example.ui.components.AcademyCard
import com.example.ui.components.AcademyHeroBanner
import com.example.ui.components.ErrorNoticeCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.AcademyTheme
import com.example.util.AiAttachment
import com.example.util.MediaFileHelper
import com.example.viewmodel.AiTestCheckerViewModel
import com.example.viewmodel.CheckedPaperReport
import com.example.viewmodel.CheckingStrictness
import com.example.viewmodel.GradedQuestionItem
import com.example.viewmodel.GradedQuestionStatus
import com.example.viewmodel.PracticeAiState
import com.example.viewmodel.PracticeLoopViewModel
import com.example.viewmodel.TestCheckUiState
import com.example.viewmodel.formatMarks
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun AiTestCheckerScreen(
    profile: UserProfile,
    students: List<StudentRecord>,
    busySaving: Boolean,
    onSaveToStudent: (
        student: StudentRecord,
        testTitle: String,
        subject: String,
        marksObtained: Double,
        maxMarks: Double,
        examDate: String,
        remarks: String,
        onSuccess: () -> Unit
    ) -> Unit,
    onBack: () -> Unit,
    practiceVm: PracticeLoopViewModel? = null,
    deadlineRule: PracticeDeadlineRule = PracticeDeadlineRule(),
    authorName: String = profile.displayName,
    checkerViewModel: AiTestCheckerViewModel = viewModel()
) {
    BackHandler { onBack() }
    val context = LocalContext.current

    val uiState by checkerViewModel.uiState.collectAsStateWithLifecycle()
    val answerSheets by checkerViewModel.answerSheets.collectAsStateWithLifecycle()
    val referenceFiles by checkerViewModel.referenceKeyFiles.collectAsStateWithLifecycle()
    val attaching by checkerViewModel.attaching.collectAsStateWithLifecycle()
    val attachmentError by checkerViewModel.attachmentError.collectAsStateWithLifecycle()
    val practiceAiState by (practiceVm?.state
        ?: kotlinx.coroutines.flow.MutableStateFlow<PracticeAiState>(PracticeAiState.Idle)).collectAsStateWithLifecycle()

    val defaultSubject = remember(profile.subjects) {
        profile.subjects.split(",", "/").firstOrNull()?.trim().orEmpty().ifBlank { "Mathematics" }
    }
    var testTitle by remember { mutableStateOf("Class Test") }
    var subject by remember { mutableStateOf(defaultSubject) }
    var maxMarksText by remember { mutableStateOf("25") }
    var strictness by remember { mutableStateOf(CheckingStrictness.STANDARD) }
    var answerKeyNotes by remember { mutableStateOf("") }
    var selectedStudent by remember { mutableStateOf<StudentRecord?>(null) }
    var showStudentPicker by remember { mutableStateOf(false) }
    var savedBannerText by remember { mutableStateOf<String?>(null) }

    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var cameraTargetIsReference by remember { mutableStateOf(false) }

    val answerPhotosPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(6)
    ) { uris ->
        if (uris.isNotEmpty()) checkerViewModel.addAnswerImages(context, uris)
    }

    val answerPdfPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) checkerViewModel.addAnswerPdf(context, uri)
    }

    val refPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) checkerViewModel.addReferenceImage(context, uri)
    }

    val refPdfPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) checkerViewModel.addReferencePdf(context, uri)
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            if (cameraTargetIsReference) {
                checkerViewModel.addReferenceImage(context, uri)
            } else {
                checkerViewModel.addAnswerImages(context, listOf(uri))
            }
        }
        pendingCameraUri = null
    }

    val launchCamera: (Boolean) -> Unit = { isRef ->
        cameraTargetIsReference = isRef
        runCatching {
            val (uri, _) = MediaFileHelper.createCameraImageUri(context)
            pendingCameraUri = uri
            takePictureLauncher.launch(uri)
        }.onFailure {
            Toast.makeText(context, "Could not open camera.", Toast.LENGTH_SHORT).show()
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) launchCamera(cameraTargetIsReference)
        else Toast.makeText(context, "Camera permission is needed to scan test papers.", Toast.LENGTH_SHORT).show()
    }

    val requestCamera: (Boolean) -> Unit = { isRef ->
        cameraTargetIsReference = isRef
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            launchCamera(isRef)
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val todayIso = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    val readyReport = (uiState as? TestCheckUiState.Ready)?.report

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = Color.Transparent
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
                item {
                    AcademyHeroBanner(
                        eyebrow = "AI Evaluation Studio • Gemini Vision",
                        title = "AI Test Paper Checker",
                        subtitle = "Scan handwritten sheets, get step-wise marks & save straight to student results.",
                        trailing = {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier.testTag("ai_checker_back_btn")
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Back",
                                    tint = if (com.example.ui.theme.LocalThemeController.current.isDark) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    )
                }

                if (readyReport == null) {
                    item {
                        AcademyCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("Test Details", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedTextField(
                                        value = testTitle,
                                        onValueChange = { testTitle = it },
                                        label = { Text("Test Name") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1.2f)
                                    )
                                    OutlinedTextField(
                                        value = maxMarksText,
                                        onValueChange = { maxMarksText = it.filter { ch -> ch.isDigit() || ch == '.' }.take(5) },
                                        label = { Text("Max Marks") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        modifier = Modifier.weight(0.8f)
                                    )
                                }
                                OutlinedTextField(
                                    value = subject,
                                    onValueChange = { subject = it },
                                    label = { Text("Subject") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Text(
                                    "Checking Strictness",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CheckingStrictness.entries.forEach { level ->
                                        FilterChip(
                                            selected = strictness == level,
                                            onClick = { strictness = level },
                                            label = { Text(level.label) },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        )
                                    }
                                }

                                OutlinedButton(
                                    onClick = { showStudentPicker = true },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("pick_student_for_ai_check_btn")
                                ) {
                                    Icon(Icons.Rounded.Person, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = selectedStudent?.let {
                                            "${it.fullName} • Class ${it.gradeInt} ${it.boardEnum.shortLabel}"
                                        } ?: "Link Student (Optional — for saving marks)",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    item {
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
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Student Answer Sheet *", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text(
                                            "Add 1–6 clear photos or a PDF (${answerSheets.size}/6 attached)",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(
                                        onClick = { requestCamera(false) },
                                        enabled = !attaching && answerSheets.size < 6,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("capture_answer_photo_btn")
                                    ) {
                                        Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Scan", maxLines = 1)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            answerPhotosPicker.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        enabled = !attaching && answerSheets.size < 6,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("attach_answer_photos_btn")
                                    ) {
                                        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Photos", maxLines = 1)
                                    }
                                    OutlinedButton(
                                        onClick = { answerPdfPicker.launch(arrayOf("application/pdf")) },
                                        enabled = !attaching && answerSheets.size < 6,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("attach_answer_pdf_btn")
                                    ) {
                                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("PDF", maxLines = 1)
                                    }
                                }

                                if (answerSheets.isNotEmpty()) {
                                    AttachmentChipStrip(
                                        files = answerSheets,
                                        onRemove = { checkerViewModel.removeAnswerSheet(it) }
                                    )
                                }
                            }
                        }
                    }

                    item {
                        AcademyCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("Question Paper / Answer Key (Optional)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    "Attach the question paper or type key answers so AI checks strictly against your marking scheme.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(
                                        onClick = { requestCamera(true) },
                                        enabled = !attaching && referenceFiles.size < 3,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Key Scan", maxLines = 1)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            refPhotoPicker.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        enabled = !attaching && referenceFiles.size < 3,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Key Photo", maxLines = 1)
                                    }
                                    OutlinedButton(
                                        onClick = { refPdfPicker.launch(arrayOf("application/pdf")) },
                                        enabled = !attaching && referenceFiles.size < 3,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Key PDF", maxLines = 1)
                                    }
                                }
                                if (referenceFiles.isNotEmpty()) {
                                    AttachmentChipStrip(
                                        files = referenceFiles,
                                        onRemove = { checkerViewModel.removeReferenceFile(it) }
                                    )
                                }
                                OutlinedTextField(
                                    value = answerKeyNotes,
                                    onValueChange = { answerKeyNotes = it },
                                    label = { Text("Paste answer key or marking hints (optional)") },
                                    placeholder = { Text("e.g. Q1: 14.5 cm (2 marks), Q2: B (1 mark)…") },
                                    minLines = 2,
                                    maxLines = 4,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    if (attaching) {
                        item {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                    }

                    attachmentError?.let { err ->
                        item {
                            ErrorNoticeCard(message = err)
                        }
                    }

                    if (uiState is TestCheckUiState.Error) {
                        item {
                            ErrorNoticeCard(message = (uiState as TestCheckUiState.Error).message)
                        }
                    }

                    item {
                        val isChecking = uiState is TestCheckUiState.Loading
                        Button(
                            onClick = {
                                savedBannerText = null
                                checkerViewModel.clearAttachmentError()
                                checkerViewModel.checkPaper(
                                    subject = subject.trim(),
                                    testTitle = testTitle.trim(),
                                    expectedMaxMarks = maxMarksText.toDoubleOrNull(),
                                    strictness = strictness,
                                    answerKeyNotes = answerKeyNotes,
                                    selectedStudent = selectedStudent
                                )
                            },
                            enabled = !isChecking && !attaching && answerSheets.isNotEmpty(),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp).testTag("ai_check_paper_btn")
                        ) {
                            if (isChecking) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.5.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    (uiState as TestCheckUiState.Loading).stepLabel,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            } else {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Check Paper with AI", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                } else {
                    // Graded Report View
                    item {
                        CheckedScoreSummaryCard(
                            report = readyReport,
                            testTitle = testTitle,
                            subject = subject,
                            linkedStudent = selectedStudent,
                            savedMessage = savedBannerText,
                            busySaving = busySaving,
                            practiceBusy = practiceAiState is PracticeAiState.Loading,
                            practiceStatusText = when (val ps = practiceAiState) {
                                is PracticeAiState.Loading -> ps.label
                                is PracticeAiState.Error -> ps.message
                                is PracticeAiState.Success -> ps.message
                                PracticeAiState.Idle -> null
                            },
                            onPickStudent = { showStudentPicker = true },
                            onSaveMarks = {
                                val st = selectedStudent
                                if (st == null) {
                                    showStudentPicker = true
                                } else {
                                    val remarks = "AI Checked (${readyReport.overallGrade}): ${readyReport.overallSummary}".take(240)
                                    onSaveToStudent(
                                        st,
                                        testTitle.ifBlank { "AI Checked Test" },
                                        subject.ifBlank { "General" },
                                        readyReport.totalObtained,
                                        readyReport.totalMax,
                                        todayIso,
                                        remarks
                                    ) {
                                        savedBannerText = "Saved ${formatMarks(readyReport.totalObtained)}/${formatMarks(readyReport.totalMax)} to ${st.fullName}'s results!"
                                    }
                                }
                            },
                            onPublishPracticeLoop = if (practiceVm != null) {
                                {
                                    val st = selectedStudent
                                    if (st == null) {
                                        showStudentPicker = true
                                    } else {
                                        val converted = readyReport.questions.map { q ->
                                            CheckedPaperQuestion(
                                                qNo = q.qNo,
                                                questionSnippet = q.questionSnippet,
                                                studentAnswerSummary = q.studentAnswerSummary,
                                                status = q.status.name,
                                                marksAwarded = q.marksAwarded,
                                                maxMarks = q.maxMarks,
                                                feedback = q.feedback
                                            )
                                        }
                                        practiceVm.publishPaperWithAiPractice(
                                            student = st,
                                            testTitle = testTitle.ifBlank { "AI Checked Test" },
                                            subject = subject.ifBlank { "General" },
                                            examDate = todayIso,
                                            marksObtained = readyReport.totalObtained,
                                            maxMarks = readyReport.totalMax,
                                            teacherFeedback = readyReport.overallSummary,
                                            questions = converted,
                                            deadlineRule = deadlineRule,
                                            authorName = authorName
                                        ) {
                                            savedBannerText = "Published paper & AI practice questions to ${st.fullName}!"
                                        }
                                    }
                                }
                            } else null,
                            onShare = {
                                val summary = checkerViewModel.buildShareSummary(
                                    report = readyReport,
                                    testTitle = testTitle,
                                    subject = subject,
                                    studentName = selectedStudent?.fullName.orEmpty()
                                )
                                runCatching {
                                    context.startActivity(
                                        Intent.createChooser(
                                            Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_SUBJECT, "$testTitle — ${subject} Checked Paper")
                                                putExtra(Intent.EXTRA_TEXT, summary)
                                            },
                                            "Share Checked Paper"
                                        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                }
                            },
                            onCheckNext = {
                                savedBannerText = null
                                selectedStudent = null
                                checkerViewModel.checkNextPaper()
                            }
                        )
                    }

                    if (readyReport.strengths.isNotEmpty() || readyReport.improvements.isNotEmpty()) {
                        item {
                            AcademyCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (readyReport.strengths.isNotEmpty()) {
                                        Text("Strengths", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = AcademyTheme.semantic.success)
                                        readyReport.strengths.forEach {
                                            Text("• $it", style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                    if (readyReport.improvements.isNotEmpty()) {
                                        if (readyReport.strengths.isNotEmpty()) HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))
                                        Text("Areas to Improve", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = AcademyTheme.semantic.warning)
                                        readyReport.improvements.forEach {
                                            Text("• $it", style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            "Question-by-Question Review (tap − / + to adjust marks)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 4.dp, start = 2.dp)
                        )
                    }

                    itemsIndexed(readyReport.questions) { idx, qItem ->
                        GradedQuestionCard(
                            item = qItem,
                            onDecrease = { checkerViewModel.adjustQuestionMarks(idx, -0.5) },
                            onIncrease = { checkerViewModel.adjustQuestionMarks(idx, 0.5) }
                        )
                    }
                }
            }
        }
    }

    if (showStudentPicker) {
        StudentPickerForAiCheckerDialog(
            students = students,
            detectedName = readyReport?.detectedStudentName.orEmpty(),
            onDismiss = { showStudentPicker = false },
            onSelect = { st ->
                selectedStudent = st
                showStudentPicker = false
            }
        )
    }
}

@Composable
private fun AttachmentChipStrip(
    files: List<AiAttachment>,
    onRemove: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        files.forEachIndexed { idx, att ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.heightIn(min = 64.dp)
            ) {
                Row(
                    modifier = Modifier.padding(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val bmp = att.bitmap
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = att.fileName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(48.dp).clip(RoundedCornerShape(8.dp))
                        )
                    } else {
                        Box(
                            modifier = Modifier.size(48.dp).clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Description, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                    Text(
                        text = att.fileName,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 100.dp)
                    )
                    IconButton(onClick = { onRemove(idx) }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Remove ${att.fileName}", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun CheckedScoreSummaryCard(
    report: CheckedPaperReport,
    testTitle: String,
    subject: String,
    linkedStudent: StudentRecord?,
    savedMessage: String?,
    busySaving: Boolean,
    practiceBusy: Boolean = false,
    practiceStatusText: String? = null,
    onPickStudent: () -> Unit,
    onSaveMarks: () -> Unit,
    onPublishPracticeLoop: (() -> Unit)? = null,
    onShare: () -> Unit,
    onCheckNext: () -> Unit
) {
    val pct = report.percentage.roundToInt()
    val scoreColor = when {
        pct >= 75 -> AcademyTheme.semantic.success
        pct >= 45 -> AcademyTheme.semantic.warning
        else -> AcademyTheme.semantic.danger
    }

    AcademyCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "${testTitle.ifBlank { "Class Test" }} • $subject",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = linkedStudent?.fullName ?: report.detectedStudentName.ifBlank { "Unlinked Student" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    StatusPill(
                        text = "Grade ${report.overallGrade} • $pct%",
                        color = scoreColor,
                        containerColor = scoreColor.copy(alpha = 0.16f)
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = scoreColor.copy(alpha = 0.14f),
                    modifier = Modifier.size(76.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = formatMarks(report.totalObtained),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = scoreColor
                            )
                            Text(
                                text = "/ ${formatMarks(report.totalMax)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Text(
                text = report.overallSummary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            savedMessage?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = AcademyTheme.semantic.success.copy(alpha = 0.14f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = AcademyTheme.semantic.success, modifier = Modifier.size(18.dp))
                        Text(msg, style = MaterialTheme.typography.bodySmall, color = AcademyTheme.semantic.success, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Button(
                onClick = onSaveMarks,
                enabled = !busySaving,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("save_checked_marks_btn")
            ) {
                if (busySaving) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                } else {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (linkedStudent != null) "Save to ${linkedStudent.fullName}'s Results" else "Select Student & Save Marks",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (onPublishPracticeLoop != null) {
                val wrongCount = remember(report.questions) {
                    report.questions.count { it.status != GradedQuestionStatus.CORRECT }
                }
                OutlinedButton(
                    onClick = onPublishPracticeLoop,
                    enabled = !busySaving && !practiceBusy,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("publish_ai_practice_btn")
                ) {
                    if (practiceBusy) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (wrongCount > 0) "Publish Paper + ${wrongCount * 3} AI Practice Qs" else "Publish Checked Paper",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (!practiceStatusText.isNullOrBlank()) {
                    Text(
                        text = practiceStatusText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onShare,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("share_checked_report_btn")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Share")
                }
                OutlinedButton(
                    onClick = onCheckNext,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("check_next_paper_btn")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Next Paper")
                }
            }
            if (linkedStudent != null) {
                TextButton(
                    onClick = onPickStudent,
                    modifier = Modifier.align(Alignment.CenterHorizontally).heightIn(min = 48.dp)
                ) {
                    Text("Change Linked Student")
                }
            }
        }
    }
}

@Composable
private fun GradedQuestionCard(
    item: GradedQuestionItem,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit
) {
    val badgeColor = when (item.status) {
        GradedQuestionStatus.CORRECT -> AcademyTheme.semantic.success
        GradedQuestionStatus.PARTIAL -> AcademyTheme.semantic.warning
        GradedQuestionStatus.WRONG -> AcademyTheme.semantic.danger
        GradedQuestionStatus.BLANK -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    AcademyCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(item.qNo, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    StatusPill(
                        text = item.status.label,
                        color = badgeColor,
                        containerColor = badgeColor.copy(alpha = 0.14f)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onDecrease) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Subtract 0.5 mark")
                    }
                    Text(
                        text = "${formatMarks(item.marksAwarded)} / ${formatMarks(item.maxMarks)}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onIncrease) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add 0.5 mark")
                    }
                }
            }

            if (item.questionSnippet.isNotBlank()) {
                Text(
                    text = item.questionSnippet,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (item.studentAnswerSummary.isNotBlank()) {
                Text(
                    text = "Written: ${item.studentAnswerSummary}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium
                )
            }
            if (item.feedback.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = item.feedback,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun StudentPickerForAiCheckerDialog(
    students: List<StudentRecord>,
    detectedName: String,
    onDismiss: () -> Unit,
    onSelect: (StudentRecord) -> Unit
) {
    var query by remember(detectedName) { mutableStateOf(detectedName) }
    val filtered = remember(students, query) {
        val q = query.trim().lowercase()
        if (q.isBlank()) students.take(30)
        else students.filter {
            it.fullName.lowercase().contains(q) || it.rollNumber.lowercase().contains(q)
        }.take(30)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Link Student") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    label = { Text("Search name or roll no.") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (filtered.isEmpty()) {
                    Text(
                        "No matching students found.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 280.dp)) {
                        itemsIndexed(filtered) { _, student ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable { onSelect(student) }
                                    .padding(horizontal = 4.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(student.fullName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        AcademyFormat.batchDisplayLabel(student.boardEnum, student.gradeInt, student.streamEnum, student.branchEnum),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (student.rollNumber.isNotBlank()) {
                                    Text("#${student.rollNumber}", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            HorizontalDivider()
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
