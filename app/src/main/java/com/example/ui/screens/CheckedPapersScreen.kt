package com.example.ui.screens

import android.Manifest
import android.app.DatePickerDialog
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AcademyFormat
import com.example.data.CheckedPaper
import com.example.data.FeatureFormat
import com.example.data.FeatureRepository
import com.example.data.PracticeDeadlineRule
import com.example.data.PracticeStatus
import com.example.ui.components.AcademyCard
import com.example.ui.components.EmptyStateView
import com.example.ui.components.StatusPill
import com.example.ui.components.academyGlassTopAppBarColors
import com.example.ui.theme.AcademyTheme
import com.example.util.MediaFileHelper
import com.example.viewmodel.PracticeAiState
import com.example.viewmodel.PracticeLoopViewModel
import com.example.viewmodel.formatMarks
import com.google.firebase.Timestamp
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Date
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheckedPapersScreen(
    papers: List<CheckedPaper>,
    deadlineRule: PracticeDeadlineRule,
    isTeacherView: Boolean,
    isMainAdmin: Boolean,
    adminName: String,
    featureRepo: FeatureRepository,
    practiceVm: PracticeLoopViewModel,
    onSaveDeadlineRule: (mode: String, hours: Long, fixedAt: Timestamp?, note: String) -> Unit,
    onCheckOverdue: (List<CheckedPaper>) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val aiState by practiceVm.state.collectAsStateWithLifecycle()

    var selectedPaper by remember { mutableStateOf<CheckedPaper?>(null) }
    var showRuleDialog by remember { mutableStateOf(false) }
    var pendingUploadPaper by remember { mutableStateOf<CheckedPaper?>(null) }
    var statusFilter by remember { mutableStateOf<PracticeStatus?>(null) }
    var scannedPageUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    LaunchedEffect(papers) {
        onCheckOverdue(papers)
        // Refresh selected paper when snapshot updates
        selectedPaper?.let { current ->
            papers.firstOrNull { it.id == current.id }?.let { selectedPaper = it }
        }
    }

    val pdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val target = pendingUploadPaper
        pendingUploadPaper = null
        if (uri != null && target != null) {
            practiceVm.submitAndVerifyPracticePdf(context, target, uri)
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { captured ->
        val uri = pendingCameraUri
        pendingCameraUri = null
        if (captured && uri != null) {
            if (scannedPageUris.size < 8) {
                scannedPageUris = scannedPageUris + uri
            } else {
                Toast.makeText(context, "Maximum 8 pages per scan.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val launchCameraCapture = {
        val (uri, _) = MediaFileHelper.createCameraImageUri(context)
        pendingCameraUri = uri
        cameraLauncher.launch(uri)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) launchCameraCapture()
        else Toast.makeText(context, "Camera permission is needed to scan notebook pages.", Toast.LENGTH_SHORT).show()
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(8)) { uris ->
        if (uris.isNotEmpty()) {
            scannedPageUris = (scannedPageUris + uris).distinct().take(8)
        }
    }

    val filteredPapers = remember(papers, statusFilter) {
        if (statusFilter == null) papers
        else papers.filter { it.practiceStatusEnum == statusFilter }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        topBar = {
            TopAppBar(
                colors = academyGlassTopAppBarColors(),
                title = {
                    Column {
                        Text(
                            if (selectedPaper != null) selectedPaper!!.testTitle else "Checked Papers & AI Practice",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            deadlineRule.summaryLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = {
                        if (selectedPaper != null) selectedPaper = null else onBack()
                    }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (isMainAdmin && selectedPaper == null) {
                        IconButton(
                            onClick = { showRuleDialog = true },
                            modifier = Modifier.testTag("practice_deadline_rule_btn")
                        ) {
                            Icon(Icons.Rounded.Settings, contentDescription = "Uniform Deadline Rule")
                        }
                    }
                }
            )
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
            // Live AI verification / status banner
            when (val s = aiState) {
                is PracticeAiState.Loading -> {
                    AcademyCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                            Text(s.label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        }
                    }
                }
                is PracticeAiState.Success -> {
                    val ok = s.passed != false
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (ok) AcademyTheme.semantic.successContainer else AcademyTheme.semantic.warningContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                s.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (ok) AcademyTheme.semantic.success else AcademyTheme.semantic.warning,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { practiceVm.resetState() }) { Text("OK") }
                        }
                    }
                }
                is PracticeAiState.Error -> {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = AcademyTheme.semantic.dangerContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.ErrorOutline, null, tint = AcademyTheme.semantic.danger)
                            Spacer(Modifier.width(8.dp))
                            Text(s.message, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            TextButton(onClick = { practiceVm.resetState() }) { Text("Dismiss") }
                        }
                    }
                }
                PracticeAiState.Idle -> Unit
            }

            val detail = selectedPaper
            if (detail != null) {
                CheckedPaperDetailContent(
                    paper = detail,
                    isTeacherView = isTeacherView,
                    busy = aiState is PracticeAiState.Loading,
                    scannedPageUris = scannedPageUris,
                    onScanCamera = {
                        if (scannedPageUris.size >= 8) {
                            Toast.makeText(context, "Maximum 8 pages per scan.", Toast.LENGTH_SHORT).show()
                        } else if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                            launchCameraCapture()
                        } else {
                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                        }
                    },
                    onPickPhotos = {
                        if (scannedPageUris.size >= 8) {
                            Toast.makeText(context, "Maximum 8 pages per scan.", Toast.LENGTH_SHORT).show()
                        } else {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                    },
                    onRemoveScanPage = { idx ->
                        scannedPageUris = scannedPageUris.filterIndexed { i, _ -> i != idx }
                    },
                    onClearScanPages = { scannedPageUris = emptyList() },
                    onSubmitScannedPages = {
                        practiceVm.submitAndVerifyPracticeImages(context, detail, scannedPageUris) {
                            scannedPageUris = emptyList()
                        }
                    },
                    onUploadPracticePdf = {
                        pendingUploadPaper = detail
                        pdfPicker.launch(arrayOf("application/pdf"))
                    },
                    onDownloadPdf = {
                        scope.launch {
                            featureRepo.downloadPracticePdfBytes(detail.id, detail.practicePdfChunkCount.toInt())
                                .onSuccess { bytes ->
                                    MediaFileHelper.openBytesWithSystemViewer(
                                        context,
                                        bytes,
                                        detail.practicePdfName.ifBlank { "practice_work.pdf" },
                                        "application/pdf"
                                    ).onFailure {
                                        Toast.makeText(context, "No PDF viewer found.", Toast.LENGTH_SHORT).show()
                                    }
                                }
                                .onFailure {
                                    Toast.makeText(context, "Could not open PDF.", Toast.LENGTH_SHORT).show()
                                }
                        }
                    }
                )
            } else {
                // Filter chips row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = statusFilter == null,
                        onClick = { statusFilter = null },
                        label = { Text("All (${papers.size})") }
                    )
                    FilterChip(
                        selected = statusFilter == PracticeStatus.PENDING,
                        onClick = { statusFilter = if (statusFilter == PracticeStatus.PENDING) null else PracticeStatus.PENDING },
                        label = { Text("Due") }
                    )
                    FilterChip(
                        selected = statusFilter == PracticeStatus.COMPLETED,
                        onClick = { statusFilter = if (statusFilter == PracticeStatus.COMPLETED) null else PracticeStatus.COMPLETED },
                        label = { Text("Verified") }
                    )
                    FilterChip(
                        selected = statusFilter == PracticeStatus.OVERDUE,
                        onClick = { statusFilter = if (statusFilter == PracticeStatus.OVERDUE) null else PracticeStatus.OVERDUE },
                        label = { Text("Missed") }
                    )
                }

                if (filteredPapers.isEmpty()) {
                    EmptyStateView(
                        title = "No checked papers yet",
                        subtitle = if (isTeacherView) {
                            "Check a student's answer sheet in AI Test Checker and tap Publish with AI Practice."
                        } else {
                            "Your evaluated exam papers, question-wise marks, and personalized AI practice tasks will appear here."
                        },
                        icon = Icons.Rounded.Description
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        items(filteredPapers, key = { it.id }) { paper ->
                            val (statusColor, statusBg) = practiceStatusColors(paper.practiceStatusEnum)
                            AcademyCard(
                                onClick = { selectedPaper = paper },
                                modifier = Modifier.fillMaxWidth().testTag("checked_paper_card_${paper.id}")
                            ) {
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
                                                paper.testTitle,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                if (isTeacherView) "${paper.studentName} • ${paper.subject}"
                                                else "${paper.subject} • ${AcademyFormat.formatDisplayDate(paper.examDate)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        StatusPill(
                                            text = "${paper.percentage.roundToInt()}% • ${paper.gradeLabel}",
                                            color = AcademyTheme.semantic.info,
                                            containerColor = AcademyTheme.semantic.infoContainer
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            if (paper.hasPracticeTask) {
                                                "${paper.practiceCount} AI practice Qs • Due ${FeatureFormat.formatDateTime(paper.practiceDeadlineAt)}"
                                            } else {
                                                "No wrong questions — Great work!"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        StatusPill(paper.practiceStatusEnum.label, statusColor, statusBg)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRuleDialog) {
        PracticeDeadlineRuleDialog(
            current = deadlineRule,
            onDismiss = { showRuleDialog = false },
            onSave = { mode, hours, fixedAt, note ->
                onSaveDeadlineRule(mode, hours, fixedAt, note)
                showRuleDialog = false
            }
        )
    }
}

@Composable
private fun CheckedPaperDetailContent(
    paper: CheckedPaper,
    isTeacherView: Boolean,
    busy: Boolean,
    scannedPageUris: List<Uri>,
    onScanCamera: () -> Unit,
    onPickPhotos: () -> Unit,
    onRemoveScanPage: (Int) -> Unit,
    onClearScanPages: () -> Unit,
    onSubmitScannedPages: () -> Unit,
    onUploadPracticePdf: () -> Unit,
    onDownloadPdf: () -> Unit
) {
    val questions = remember(paper.questionsJson) { paper.parsedQuestions }
    val practice = remember(paper.practiceQuestionsJson) { paper.parsedPracticeQuestions }
    val (pColor, pBg) = practiceStatusColors(paper.practiceStatusEnum)

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        item {
            AcademyCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(paper.subject, style = MaterialTheme.typography.labelMedium, color = AcademyTheme.semantic.goldAccent)
                            Text(
                                "${formatMarks(paper.marksObtained)} / ${formatMarks(paper.maxMarks)} (${paper.percentage.roundToInt()}%)",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        StatusPill(paper.practiceStatusEnum.label, pColor, pBg)
                    }
                    if (paper.teacherFeedback.isNotBlank()) {
                        Text(
                            "Teacher Feedback: ${paper.teacherFeedback}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    if (paper.hasPracticeTask) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.Schedule, null, modifier = Modifier.size(16.dp), tint = pColor)
                            Text(
                                "Uniform Practice Deadline: ${FeatureFormat.formatDateTime(paper.practiceDeadlineAt)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = pColor,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        if (paper.hasPracticeTask) {
            item {
                AcademyCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.AutoAwesome, null, tint = AcademyTheme.semantic.goldAccent)
                            Text(
                                "AI Practice Set (${practice.size} Qs • 3 per mistake)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        practice.forEachIndexed { idx, p ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        "P${idx + 1} • From ${p.sourceQNo}${if (p.sourceTopic.isNotBlank()) " (${p.sourceTopic})" else ""}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AcademyTheme.semantic.goldAccent,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(p.prompt, style = MaterialTheme.typography.bodyMedium)
                                    if (p.hint.isNotBlank()) {
                                        Text(
                                            "Hint: ${p.hint}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        if (paper.aiVerificationSummary.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = pBg,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        if (paper.practiceStatusEnum == PracticeStatus.COMPLETED) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                                        null,
                                        tint = pColor
                                    )
                                    Text(paper.aiVerificationSummary, style = MaterialTheme.typography.bodySmall, color = pColor)
                                }
                            }
                        }

                        if (!isTeacherView && paper.practiceStatusEnum != PracticeStatus.COMPLETED) {
                            if (scannedPageUris.isNotEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                "Scanned Pages (${scannedPageUris.size}/8)",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold
                                            )
                                            TextButton(onClick = onClearScanPages, enabled = !busy) { Text("Clear") }
                                        }
                                        Row(
                                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            scannedPageUris.forEachIndexed { idx, _ ->
                                                Surface(
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = MaterialTheme.colorScheme.surface,
                                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        modifier = Modifier.padding(start = 10.dp)
                                                    ) {
                                                        Text("Page ${idx + 1}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                                        IconButton(
                                                            onClick = { onRemoveScanPage(idx) },
                                                            enabled = !busy
                                                        ) {
                                                            Icon(Icons.Rounded.Close, contentDescription = "Remove page ${idx + 1}", modifier = Modifier.size(16.dp))
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                        Button(
                                            onClick = onSubmitScannedPages,
                                            enabled = !busy,
                                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("submit_scanned_practice_btn")
                                        ) {
                                            Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Build PDF & Verify with AI (${scannedPageUris.size})")
                                        }
                                    }
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = onScanCamera,
                                    enabled = !busy,
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("scan_practice_camera_btn")
                                ) {
                                    Icon(Icons.Rounded.CameraAlt, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Scan Page", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                OutlinedButton(
                                    onClick = onPickPhotos,
                                    enabled = !busy,
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("pick_practice_photos_btn")
                                ) {
                                    Icon(Icons.Rounded.PhotoLibrary, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Photos", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            if (!isTeacherView && paper.practiceStatusEnum != PracticeStatus.COMPLETED) {
                                OutlinedButton(
                                    onClick = onUploadPracticePdf,
                                    enabled = !busy,
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("upload_practice_pdf_btn")
                                ) {
                                    Icon(Icons.Rounded.UploadFile, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (paper.hasUploadedPdf) "Re-upload PDF" else "Upload PDF", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            if (paper.hasUploadedPdf) {
                                OutlinedButton(
                                    onClick = onDownloadPdf,
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("view_practice_pdf_btn")
                                ) {
                                    Icon(Icons.Rounded.PictureAsPdf, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("View PDF", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (questions.isNotEmpty()) {
            item {
                Text(
                    "Question-wise Breakdown (${questions.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            items(questions) { q ->
                val badge = when (q.status) {
                    "CORRECT" -> AcademyTheme.semantic.success to AcademyTheme.semantic.successContainer
                    "PARTIAL" -> AcademyTheme.semantic.warning to AcademyTheme.semantic.warningContainer
                    else -> AcademyTheme.semantic.danger to AcademyTheme.semantic.dangerContainer
                }
                AcademyCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(q.qNo, fontWeight = FontWeight.Bold)
                                StatusPill(q.status, badge.first, badge.second)
                            }
                            Text("${formatMarks(q.marksAwarded)} / ${formatMarks(q.maxMarks)}", fontWeight = FontWeight.Bold)
                        }
                        if (q.questionSnippet.isNotBlank()) {
                            Text(q.questionSnippet, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (q.feedback.isNotBlank()) {
                            Text(q.feedback, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun practiceStatusColors(status: PracticeStatus) = when (status) {
    PracticeStatus.COMPLETED -> AcademyTheme.semantic.success to AcademyTheme.semantic.successContainer
    PracticeStatus.PENDING, PracticeStatus.VERIFYING -> AcademyTheme.semantic.warning to AcademyTheme.semantic.warningContainer
    PracticeStatus.NEEDS_RETRY, PracticeStatus.OVERDUE -> AcademyTheme.semantic.danger to AcademyTheme.semantic.dangerContainer
    PracticeStatus.NONE -> AcademyTheme.semantic.info to AcademyTheme.semantic.infoContainer
}

@Composable
private fun PracticeDeadlineRuleDialog(
    current: PracticeDeadlineRule,
    onDismiss: () -> Unit,
    onSave: (mode: String, hours: Long, fixedAt: Timestamp?, note: String) -> Unit
) {
    val context = LocalContext.current
    var mode by remember { mutableStateOf(current.mode) }
    var hoursText by remember { mutableStateOf(current.deadlineHours.toString()) }
    var fixedMillis by remember { mutableStateOf(current.fixedDeadlineAt?.toDate()?.time ?: (System.currentTimeMillis() + 48 * 3600_000L)) }
    var note by remember { mutableStateOf(current.note) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Uniform Practice Deadline Rule") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Applies fairly across every student when a checked paper generates AI practice questions.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = mode == "RELATIVE_HOURS",
                        onClick = { mode = "RELATIVE_HOURS" },
                        label = { Text("Hours After") }
                    )
                    FilterChip(
                        selected = mode == "FIXED_DATE",
                        onClick = { mode = "FIXED_DATE" },
                        label = { Text("Fixed Date") }
                    )
                }
                if (mode == "RELATIVE_HOURS") {
                    OutlinedTextField(
                        value = hoursText,
                        onValueChange = { hoursText = it.filter(Char::isDigit).take(3) },
                        label = { Text("Hours allowed (1–720)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    OutlinedButton(
                        onClick = {
                            val cal = Calendar.getInstance().apply { timeInMillis = fixedMillis }
                            DatePickerDialog(
                                context,
                                { _, y, m, d ->
                                    cal.set(y, m, d, 21, 0, 0)
                                    fixedMillis = cal.timeInMillis
                                },
                                cal.get(Calendar.YEAR),
                                cal.get(Calendar.MONTH),
                                cal.get(Calendar.DAY_OF_MONTH)
                            ).show()
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Text("Pick Date: ${FeatureFormat.formatDateTimeMillis(fixedMillis)}")
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(240) },
                    label = { Text("Rule note (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                val hrs = hoursText.toLongOrNull()?.coerceIn(1L, 720L) ?: 48L
                val ts = if (mode == "FIXED_DATE") Timestamp(Date(fixedMillis)) else null
                onSave(mode, hrs, ts, note)
            }) { Text("Save Rule") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
