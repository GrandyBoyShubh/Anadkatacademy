package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AcademyFormat
import com.example.data.AcademicBoard
import com.example.data.BankQuestion
import com.example.data.DoubtLanguage
import com.example.data.QuestionBankRepository
import com.example.data.UserProfile
import com.example.ui.components.AcademyCard
import com.example.ui.components.AcademyHeroBanner
import com.example.ui.components.ErrorNoticeCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.AcademyTheme
import com.example.util.PaperPdfHelper
import com.example.viewmodel.GeneratedPaper
import com.example.viewmodel.NcertQuestionSource
import com.example.viewmodel.PaperGeneratorViewModel
import com.example.viewmodel.PaperQuestion
import com.example.viewmodel.PaperQuestionType
import com.example.viewmodel.PaperStudioUiState
import kotlinx.coroutines.launch
import java.io.File

private val PAPER_SUBJECTS = listOf(
    "Mathematics", "Science", "Physics", "Chemistry", "Biology",
    "English", "Accountancy", "Economics", "Business Studies", "Social Studies"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NcertPaperStudioScreen(
    profile: UserProfile,
    isMainAdmin: Boolean = false,
    onBack: () -> Unit,
    viewModel: PaperGeneratorViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val bankRepo = remember(context) { QuestionBankRepository(context) }
    val bankQuestions by bankRepo.observeAllQuestions().collectAsStateWithLifecycle(initialValue = emptyList())
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val attachment by viewModel.attachment.collectAsStateWithLifecycle()
    val attachmentBusy by viewModel.attachmentBusy.collectAsStateWithLifecycle()
    val attachmentError by viewModel.attachmentError.collectAsStateWithLifecycle()

    // Mode: 0 = Question Bank (default, ZERO AI), 1 = From PDF/Photo, 2 = AI Draft
    var modeIndex by remember { mutableIntStateOf(0) }
    var grade by remember { mutableIntStateOf(10) }
    var board by remember { mutableStateOf(AcademicBoard.CBSE) }
    var subject by remember { mutableStateOf("Mathematics") }
    var chapters by remember { mutableStateOf("") }
    var paperTitle by remember { mutableStateOf("") }
    var durationMinutes by remember { mutableIntStateOf(60) }
    var language by remember { mutableStateOf(DoubtLanguage.ENGLISH) }
    var watermark by remember { mutableStateOf("MIT Sir's Anadkat Academy") }
    var setCount by remember { mutableIntStateOf(2) }
    var selectedSources by remember {
        mutableStateOf(
            setOf(
                NcertQuestionSource.EXEMPLAR,
                NcertQuestionSource.EXERCISE,
                NcertQuestionSource.EXAMPLE
            )
        )
    }

    var mcqCount by remember { mutableIntStateOf(5) }
    var vsaCount by remember { mutableIntStateOf(3) }
    var saCount by remember { mutableIntStateOf(3) }
    var caseCount by remember { mutableIntStateOf(1) }
    var laCount by remember { mutableIntStateOf(2) }
    var extractMaxQ by remember { mutableIntStateOf(12) }

    var previewSetIdx by remember { mutableIntStateOf(0) }
    var editingQuestion by remember { mutableStateOf<PaperQuestion?>(null) }
    var showAddQuestion by remember { mutableStateOf(false) }
    var exportBusyLabel by remember { mutableStateOf<String?>(null) }
    var previewingPdf by remember { mutableStateOf<Pair<File, String>?>(null) }
    var includeRefsInTeacherKey by remember { mutableStateOf(true) }

    // Question Bank state
    var selectedBankIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var bankFilterGrade by remember { mutableStateOf<Int?>(null) }
    var bankFilterSubject by remember { mutableStateOf<String?>(null) }
    var bankFilterChapter by remember { mutableStateOf<String?>(null) }
    var bankFilterSource by remember { mutableStateOf<NcertQuestionSource?>(null) }
    var bankFilterType by remember { mutableStateOf<PaperQuestionType?>(null) }
    var bankSearch by remember { mutableStateOf("") }
    var showAddBankQ by remember { mutableStateOf(false) }
    var editingBankQ by remember { mutableStateOf<BankQuestion?>(null) }
    var showImportDialog by remember { mutableStateOf(false) }
    var importBusy by remember { mutableStateOf(false) }
    var savingToBank by remember { mutableStateOf(false) }

    val selectedBankQuestions = remember(bankQuestions, selectedBankIds) {
        bankQuestions.filter { it.id in selectedBankIds }
    }
    val selectedBankMarks = remember(selectedBankQuestions) {
        selectedBankQuestions.sumOf { it.marksInt }
    }

    val pdfPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.attachPdf(context, uri)
    }
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) viewModel.attachImage(context, uri)
    }
    val importPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                importBusy = true
                QuestionBankRepository.parseImportUri(context, uri, board, grade, subject, language)
                    .onSuccess { list ->
                        bankRepo.addQuestionsBatch(list, profile.displayName)
                            .onSuccess { count ->
                                Toast.makeText(context, "Imported $count question(s) into Question Bank!", Toast.LENGTH_LONG).show()
                                showImportDialog = false
                            }
                            .onFailure { Toast.makeText(context, it.message ?: "Save failed", Toast.LENGTH_LONG).show() }
                    }
                    .onFailure { Toast.makeText(context, it.message ?: "Could not parse file", Toast.LENGTH_LONG).show() }
                importBusy = false
            }
        }
    }

    val totalPlannedMarks = mcqCount * 1 + vsaCount * 2 + saCount * 3 + caseCount * 4 + laCount * 5
    val totalPlannedQ = mcqCount + vsaCount + saCount + caseCount + laCount

    val activePreview = previewingPdf
    if (activePreview != null) {
        InAppPdfViewerScreen(
            pdfFile = activePreview.first,
            title = activePreview.second,
            onBack = { previewingPdf = null }
        )
    } else {
    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (uiState is PaperStudioUiState.Idle && modeIndex == 0 && selectedBankQuestions.isNotEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 8.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                "${selectedBankQuestions.size} Question(s) Selected",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "Total: $selectedBankMarks Marks • No AI",
                                style = MaterialTheme.typography.labelSmall,
                                color = AcademyTheme.semantic.success
                            )
                        }
                        Button(
                            onClick = {
                                val chs = selectedBankQuestions.map { it.chapter }.distinct().joinToString(", ")
                                viewModel.loadPaperFromBank(
                                    title = paperTitle,
                                    board = selectedBankQuestions.first().boardEnum,
                                    branch = profile.branchEnum,
                                    grade = selectedBankQuestions.first().gradeInt,
                                    subject = selectedBankQuestions.first().subject,
                                    chapters = chs,
                                    durationMinutes = durationMinutes,
                                    language = language,
                                    watermarkText = watermark,
                                    setCount = setCount,
                                    questions = selectedBankQuestions.map { it.toPaperQuestion() }
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("bank_build_paper_btn")
                        ) {
                            Text("Build Paper →", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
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
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = onBack, modifier = Modifier.testTag("paper_studio_back")) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                            }
                            Column {
                                Text(
                                    "NCERT Paper Studio",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    "Exemplar • Exercises • Examples",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (uiState is PaperStudioUiState.Ready) {
                            TextButton(
                                onClick = {
                                    previewSetIdx = 0
                                    viewModel.resetStudio()
                                },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("New Paper")
                            }
                        }
                    }
                }

                item {
                    AcademyHeroBanner(
                        eyebrow = "Quantum-Style Generator • ${profile.branchEnum.shortLabel}",
                        title = if (uiState is PaperStudioUiState.Ready) {
                            val p = (uiState as PaperStudioUiState.Ready).paper
                            "${p.title} (${p.totalMarks}M)"
                        } else "Build NCERT Papers Fast",
                        subtitle = if (uiState is PaperStudioUiState.Ready) {
                            val p = (uiState as PaperStudioUiState.Ready).paper
                            "${p.questions.size} questions • ${p.setCount} shuffled set(s) • Answer Key & OMR ready"
                        } else "Generate multi-set question papers, answer keys, step-by-step solutions & OMR sheets."
                    )
                }

                when (val s = uiState) {
                    is PaperStudioUiState.Generating -> {
                        item {
                            AcademyCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(28.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CircularProgressIndicator(color = AcademyTheme.semantic.goldAccent)
                                    Text(s.message, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(
                                        "Formatting clean Unicode math, NCERT tags, answer key & step-by-step solutions…",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    is PaperStudioUiState.Error -> {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                ErrorNoticeCard(message = s.message)
                                OutlinedButton(
                                    onClick = { viewModel.resetStudio() },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                ) {
                                    Text("Back to Blueprint")
                                }
                            }
                        }
                    }

                    is PaperStudioUiState.Idle -> {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ModePillButton(
                                    label = "Question Bank",
                                    selected = modeIndex == 0,
                                    onClick = { modeIndex = 0 },
                                    modifier = Modifier.weight(1.1f).testTag("paper_mode_bank")
                                )
                                ModePillButton(
                                    label = "PDF / Photo",
                                    selected = modeIndex == 1,
                                    onClick = { modeIndex = 1 },
                                    modifier = Modifier.weight(1f).testTag("paper_mode_pdf")
                                )
                                ModePillButton(
                                    label = "AI Draft",
                                    selected = modeIndex == 2,
                                    onClick = { modeIndex = 2 },
                                    modifier = Modifier.weight(0.9f).testTag("paper_mode_ai")
                                )
                            }
                        }

                        if (modeIndex == 0) {
                            questionBankItems(
                                questions = bankQuestions,
                                selectedIds = selectedBankIds,
                                filterGrade = bankFilterGrade,
                                filterSubject = bankFilterSubject,
                                filterChapter = bankFilterChapter,
                                filterSource = bankFilterSource,
                                filterType = bankFilterType,
                                searchQuery = bankSearch,
                                canDeleteAny = isMainAdmin,
                                currentUid = profile.uid,
                                onFilterGrade = { bankFilterGrade = it; bankFilterChapter = null },
                                onFilterSubject = { bankFilterSubject = it; bankFilterChapter = null },
                                onFilterChapter = { bankFilterChapter = it },
                                onFilterSource = { bankFilterSource = it },
                                onFilterType = { bankFilterType = it },
                                onSearchChange = { bankSearch = it },
                                onToggleSelect = { id ->
                                    selectedBankIds = if (id in selectedBankIds) selectedBankIds - id else selectedBankIds + id
                                },
                                onSelectAllFiltered = { list ->
                                    selectedBankIds = selectedBankIds + list.map { it.id }
                                },
                                onClearSelection = { selectedBankIds = emptySet() },
                                onAddClick = { showAddBankQ = true },
                                onImportClick = { showImportDialog = true },
                                onEditClick = { editingBankQ = it },
                                onDeleteClick = { q ->
                                    scope.launch {
                                        bankRepo.deleteQuestion(q.id)
                                            .onSuccess {
                                                selectedBankIds = selectedBankIds - q.id
                                                Toast.makeText(context, "Question removed from bank.", Toast.LENGTH_SHORT).show()
                                            }
                                            .onFailure { Toast.makeText(context, it.message ?: "Delete failed", Toast.LENGTH_SHORT).show() }
                                    }
                                }
                            )
                        }

                        if (modeIndex == 1) {
                            item {
                                AcademyCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            "EXACT TEXTBOOK EXTRACTION",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = AcademyTheme.semantic.goldAccent,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            "Attach an NCERT chapter PDF, Exemplar PDF, or photo to pull verbatim Exercise & Example questions directly into your paper.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            OutlinedButton(
                                                onClick = { pdfPicker.launch(arrayOf("application/pdf")) },
                                                shape = RoundedCornerShape(14.dp),
                                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("paper_pick_pdf")
                                            ) {
                                                Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("Pick PDF", maxLines = 1)
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                                },
                                                shape = RoundedCornerShape(14.dp),
                                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("paper_pick_photo")
                                            ) {
                                                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("Pick Photo", maxLines = 1)
                                            }
                                        }
                                        if (attachmentBusy) {
                                            Text("Loading file…", style = MaterialTheme.typography.bodySmall)
                                        }
                                        attachmentError?.let {
                                            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                                        }
                                        attachment?.let { att ->
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = AcademyTheme.semantic.successContainer,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text(
                                                        "${att.fileName} (${AcademyFormat.formatFileSize(att.sizeBytes)})",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    IconButton(onClick = { viewModel.clearAttachment() }) {
                                                        Icon(Icons.Rounded.Close, contentDescription = "Remove file", modifier = Modifier.size(18.dp))
                                                    }
                                                }
                                            }
                                        }
                                        BlueprintStepperRow("Max Questions to Extract", extractMaxQ, 1, 30) { extractMaxQ = it }
                                    }
                                }
                            }
                        }

                        if (modeIndex != 0) item {
                            AcademyCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text("PAPER DETAILS", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                    OutlinedTextField(
                                        value = paperTitle,
                                        onValueChange = { paperTitle = it },
                                        label = { Text("Test Title (e.g., Unit Test 2 – Quadratic Equations)") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("paper_title_input")
                                    )
                                    OutlinedTextField(
                                        value = chapters,
                                        onValueChange = { chapters = it },
                                        label = { Text(if (modeIndex == 1) "Chapter(s) (optional)" else "NCERT Chapter Name(s) *") },
                                        placeholder = { Text("e.g., Quadratic Equations, Real Numbers") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("paper_chapters_input")
                                    )

                                    Text("NCERT Sources", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf(
                                            NcertQuestionSource.EXEMPLAR,
                                            NcertQuestionSource.EXERCISE,
                                            NcertQuestionSource.EXAMPLE
                                        ).forEach { src ->
                                            val chosen = src in selectedSources
                                            FilterChip(
                                                selected = chosen,
                                                onClick = {
                                                    selectedSources = if (chosen) selectedSources - src else selectedSources + src
                                                },
                                                label = { Text(src.label) },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            )
                                        }
                                    }

                                    Text("Class", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        (6..12).forEach { g ->
                                            FilterChip(
                                                selected = grade == g,
                                                onClick = { grade = g },
                                                label = { Text("$g") },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            )
                                        }
                                    }

                                    Text("Subject", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        PAPER_SUBJECTS.forEach { sName ->
                                            FilterChip(
                                                selected = subject == sName,
                                                onClick = { subject = sName },
                                                label = { Text(sName) },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            )
                                        }
                                    }

                                    Text("Board & Medium", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        AcademicBoard.entries.forEach { b ->
                                            FilterChip(
                                                selected = board == b,
                                                onClick = { board = b },
                                                label = { Text(b.label) },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            )
                                        }
                                    }
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        DoubtLanguage.entries.forEach { lang ->
                                            FilterChip(
                                                selected = language == lang,
                                                onClick = { language = lang },
                                                label = { Text(lang.label) },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            )
                                        }
                                    }

                                    OutlinedTextField(
                                        value = watermark,
                                        onValueChange = { watermark = it },
                                        label = { Text("PDF Watermark Text") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    BlueprintStepperRow("Shuffled Sets (A–E)", setCount, 1, 5) { setCount = it }
                                    BlueprintStepperRow("Duration (minutes)", durationMinutes, 15, 240, step = 15) { durationMinutes = it }
                                }
                            }
                        }

                        if (modeIndex == 2) {
                            item {
                                AcademyCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("SECTION BLUEPRINT", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                            StatusPill(
                                                text = "$totalPlannedQ Qs • $totalPlannedMarks Marks",
                                                color = AcademyTheme.semantic.success,
                                                containerColor = AcademyTheme.semantic.successContainer
                                            )
                                        }
                                        BlueprintStepperRow("MCQ (1 mark)", mcqCount, 0, 20) { mcqCount = it }
                                        BlueprintStepperRow("Very Short Answer (2m)", vsaCount, 0, 12) { vsaCount = it }
                                        BlueprintStepperRow("Short Answer (3m)", saCount, 0, 10) { saCount = it }
                                        BlueprintStepperRow("Case Study (4m)", caseCount, 0, 5) { caseCount = it }
                                        BlueprintStepperRow("Long Answer (5m)", laCount, 0, 6) { laCount = it }
                                    }
                                }
                            }
                        }

                        if (modeIndex != 0) item {
                            Button(
                                onClick = {
                                    if (modeIndex == 2) {
                                        viewModel.generateFromBlueprint(
                                            title = paperTitle,
                                            board = board,
                                            branch = profile.branchEnum,
                                            grade = grade,
                                            subject = subject,
                                            chapters = chapters,
                                            sources = selectedSources,
                                            durationMinutes = durationMinutes,
                                            language = language,
                                            watermarkText = watermark,
                                            setCount = setCount,
                                            mcqCount = mcqCount,
                                            vsaCount = vsaCount,
                                            saCount = saCount,
                                            caseCount = caseCount,
                                            laCount = laCount
                                        )
                                    } else {
                                        viewModel.extractFromAttachment(
                                            title = paperTitle,
                                            board = board,
                                            branch = profile.branchEnum,
                                            grade = grade,
                                            subject = subject,
                                            chapters = chapters,
                                            sources = selectedSources,
                                            durationMinutes = durationMinutes,
                                            language = language,
                                            watermarkText = watermark,
                                            setCount = setCount,
                                            maxQuestions = extractMaxQ
                                        )
                                    }
                                },
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("paper_generate_button")
                            ) {
                                Icon(
                                    if (modeIndex == 2) Icons.Rounded.AutoAwesome else Icons.Rounded.MenuBook,
                                    contentDescription = null
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    if (modeIndex == 2) "Draft NCERT Paper ($totalPlannedMarks Marks)"
                                    else "Extract Exact NCERT Questions",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                if (modeIndex == 2) "Tip: After reviewing, tap 'Save All to Bank' so future papers need zero AI."
                                else "Tip: Attach clear NCERT pages to extract verbatim questions and save them permanently to your Question Bank.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    is PaperStudioUiState.Ready -> {
                        val paper = s.paper
                        val sets = PaperGeneratorViewModel.buildPaperSets(paper)
                        val safeIdx = previewSetIdx.coerceIn(0, sets.lastIndex)
                        val activeSet = sets[safeIdx]

                        item {
                            PaperExportPanel(
                                paper = paper,
                                busyLabel = exportBusyLabel,
                                includeRefsInTeacherKey = includeRefsInTeacherKey,
                                onToggleRefsInTeacherKey = { includeRefsInTeacherKey = it },
                                onExportPaper = {
                                    scope.launch {
                                        exportBusyLabel = "Preparing Question Paper PDF…"
                                        PaperPdfHelper.generateQuestionPaperPdf(context, paper, sets)
                                            .onSuccess { file -> previewingPdf = file to "${paper.title} • Paper" }
                                            .onFailure { Toast.makeText(context, it.message ?: "Export failed", Toast.LENGTH_SHORT).show() }
                                        exportBusyLabel = null
                                    }
                                },
                                onExportKey = {
                                    scope.launch {
                                        exportBusyLabel = "Preparing Answer Key PDF…"
                                        PaperPdfHelper.generateAnswerKeyPdf(context, paper, sets, includeRefsInTeacherKey)
                                            .onSuccess { file -> previewingPdf = file to "${paper.title} • Answer Key" }
                                            .onFailure { Toast.makeText(context, it.message ?: "Export failed", Toast.LENGTH_SHORT).show() }
                                        exportBusyLabel = null
                                    }
                                },
                                onExportSolutions = {
                                    scope.launch {
                                        exportBusyLabel = "Preparing Solutions PDF…"
                                        PaperPdfHelper.generateDetailedSolutionsPdf(context, paper, sets.first(), includeRefsInTeacherKey)
                                            .onSuccess { file -> previewingPdf = file to "${paper.title} • Solutions" }
                                            .onFailure { Toast.makeText(context, it.message ?: "Export failed", Toast.LENGTH_SHORT).show() }
                                        exportBusyLabel = null
                                    }
                                },
                                onExportOmr = {
                                    scope.launch {
                                        exportBusyLabel = "Preparing OMR Sheet PDF…"
                                        PaperPdfHelper.generateOmrSheetPdf(context, paper)
                                            .onSuccess { file -> previewingPdf = file to "${paper.title} • OMR Sheet" }
                                            .onFailure { Toast.makeText(context, it.message ?: "Export failed", Toast.LENGTH_SHORT).show() }
                                        exportBusyLabel = null
                                    }
                                }
                            )
                        }

                        item {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (paper.fromUploadedDocument) AcademyTheme.semantic.successContainer else AcademyTheme.semantic.warningContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        if (paper.uploadedFileName == "Question Bank (Hand-Picked)") "Built directly from your verified Question Bank (no AI). Student PDF hides all source labels."
                                        else if (paper.fromUploadedDocument) "Extracted from ${paper.uploadedFileName}. Review wording & tap 'Save All to Bank' to reuse forever without AI."
                                        else "AI-drafted NCERT & Exemplar questions. Review wording & tap 'Save All to Bank' to store verified ones permanently.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (paper.fromUploadedDocument) AcademyTheme.semantic.success else AcademyTheme.semantic.warning
                                    )
                                    if (paper.uploadedFileName != "Question Bank (Hand-Picked)") {
                                        OutlinedButton(
                                            enabled = !savingToBank,
                                            onClick = {
                                                scope.launch {
                                                    savingToBank = true
                                                    val batchList = paper.questions.map { q ->
                                                        BankQuestion(
                                                            board = paper.board.name,
                                                            grade = paper.grade.toLong(),
                                                            subject = paper.subject,
                                                            chapter = paper.chapters.ifBlank { "General" },
                                                            sectionType = q.sectionType.name,
                                                            source = q.source.name,
                                                            sourceRef = q.sourceRef,
                                                            marks = q.marks.toLong(),
                                                            questionText = q.questionText,
                                                            options = q.options,
                                                            correctOptionIndex = q.correctOptionIndex.toLong(),
                                                            answerKey = q.answerKey,
                                                            solutionSteps = q.solutionSteps,
                                                            language = paper.language.name
                                                        )
                                                    }
                                                    bankRepo.addQuestionsBatch(batchList, profile.displayName)
                                                        .onSuccess { n -> Toast.makeText(context, "Saved $n question(s) to Question Bank!", Toast.LENGTH_LONG).show() }
                                                        .onFailure { Toast.makeText(context, it.message ?: "Save failed", Toast.LENGTH_LONG).show() }
                                                    savingToBank = false
                                                }
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.heightIn(min = 48.dp).testTag("save_all_to_bank_btn")
                                        ) {
                                            Text(if (savingToBank) "Saving…" else "Save All ${paper.questions.size} Qs to Question Bank")
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                                    sets.forEachIndexed { idx, v ->
                                        FilterChip(
                                            selected = safeIdx == idx,
                                            onClick = { previewSetIdx = idx },
                                            label = { Text(v.setLabel) },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        )
                                    }
                                }
                                if (paper.setCount > 1) {
                                    OutlinedButton(
                                        onClick = { viewModel.reshuffleSets() },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Shuffle")
                                    }
                                }
                            }
                        }

                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "PREVIEW • ${activeSet.setLabel.uppercase()} (${activeSet.questions.size} Qs)",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                TextButton(
                                    onClick = { showAddQuestion = true },
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("paper_add_manual_q")
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Add Question")
                                }
                            }
                        }

                        itemsIndexed(activeSet.questions, key = { _, q -> "${activeSet.setLabel}_${q.id}" }) { idx, q ->
                            PaperQuestionPreviewCard(
                                number = idx + 1,
                                question = q,
                                onEdit = { editingQuestion = paper.questions.find { it.id == q.id } ?: q },
                                onDelete = { viewModel.deleteQuestion(q.id) }
                            )
                        }
                    }
                }

                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }

    editingQuestion?.let { q ->
        EditPaperQuestionDialog(
            initial = q,
            onDismiss = { editingQuestion = null },
            onSave = { updated ->
                viewModel.updateQuestion(updated)
                editingQuestion = null
            }
        )
    }

    if (showAddQuestion) {
        EditPaperQuestionDialog(
            initial = null,
            onDismiss = { showAddQuestion = false },
            onSave = { newQ ->
                viewModel.addManualQuestion(newQ)
                showAddQuestion = false
            }
        )
    }

    if (showAddBankQ || editingBankQ != null) {
        EditBankQuestionDialog(
            initial = editingBankQ,
            defaultBoard = board,
            defaultGrade = bankFilterGrade ?: grade,
            defaultSubject = bankFilterSubject ?: subject,
            defaultLanguage = language,
            onDismiss = { showAddBankQ = false; editingBankQ = null },
            onSave = { q ->
                val isEdit = editingBankQ != null
                showAddBankQ = false
                editingBankQ = null
                scope.launch {
                    val res = if (isEdit) bankRepo.updateQuestion(q).map { q.id } else bankRepo.addQuestion(q, profile.displayName)
                    res.onSuccess {
                        Toast.makeText(context, if (isEdit) "Question updated!" else "Saved to Question Bank!", Toast.LENGTH_SHORT).show()
                    }.onFailure {
                        Toast.makeText(context, it.message ?: "Save failed", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        )
    }

    if (showImportDialog) {
        ImportQuestionBankDialog(
            context = context,
            busy = importBusy,
            onDismiss = { showImportDialog = false },
            onPickFile = { importPicker.launch(arrayOf("text/csv", "text/comma-separated-values", "application/json", "text/plain")) }
        )
    }
    }
}

@Composable
private fun ModePillButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else AcademyTheme.semantic.cardBorder),
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun BlueprintStepperRow(
    label: String,
    value: Int,
    min: Int,
    max: Int,
    step: Int = 1,
    onChange: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onChange((value - step).coerceAtLeast(min)) }, enabled = value > min) {
                Text("−", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
            Text(
                "$value",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.width(34.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            IconButton(onClick = { onChange((value + step).coerceAtMost(max)) }, enabled = value < max) {
                Text("+", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun PaperExportPanel(
    paper: GeneratedPaper,
    busyLabel: String?,
    includeRefsInTeacherKey: Boolean,
    onToggleRefsInTeacherKey: (Boolean) -> Unit,
    onExportPaper: () -> Unit,
    onExportKey: () -> Unit,
    onExportSolutions: () -> Unit,
    onExportOmr: () -> Unit
) {
    AcademyCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("PREVIEW & PRINT PDFs", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                Text("${paper.setCount} Set(s) • ${paper.totalMarks}M", style = MaterialTheme.typography.labelSmall, color = AcademyTheme.semantic.goldAccent)
            }
            Text(
                "Tap any button to preview inside the app first, then print or share. Student Paper PDF hides all NCERT/Exemplar source tags.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FilterChip(
                selected = includeRefsInTeacherKey,
                onClick = { onToggleRefsInTeacherKey(!includeRefsInTeacherKey) },
                label = { Text(if (includeRefsInTeacherKey) "Teacher Key/Solutions: Show Refs" else "Teacher Key/Solutions: Hide Refs") },
                modifier = Modifier.heightIn(min = 48.dp)
            )
            if (busyLabel != null) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Text(busyLabel, style = MaterialTheme.typography.bodySmall)
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onExportPaper,
                    enabled = busyLabel == null,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("export_question_paper_pdf")
                ) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Paper PDF", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onExportKey,
                    enabled = busyLabel == null,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("export_answer_key_pdf")
                ) {
                    Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Answer Key", maxLines = 1)
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onExportSolutions,
                    enabled = busyLabel == null,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("export_solutions_pdf")
                ) {
                    Icon(Icons.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Solutions", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onExportOmr,
                    enabled = busyLabel == null,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("export_omr_pdf")
                ) {
                    Icon(Icons.Rounded.GridOn, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("OMR Sheet", maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun PaperQuestionPreviewCard(
    number: Int,
    question: PaperQuestion,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val srcColor = when (question.source) {
        NcertQuestionSource.EXEMPLAR -> AcademyTheme.semantic.info
        NcertQuestionSource.EXERCISE -> AcademyTheme.semantic.success
        NcertQuestionSource.EXAMPLE -> AcademyTheme.semantic.warning
        NcertQuestionSource.MANUAL -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val srcBg = when (question.source) {
        NcertQuestionSource.EXEMPLAR -> AcademyTheme.semantic.infoContainer
        NcertQuestionSource.EXERCISE -> AcademyTheme.semantic.successContainer
        NcertQuestionSource.EXAMPLE -> AcademyTheme.semantic.warningContainer
        NcertQuestionSource.MANUAL -> MaterialTheme.colorScheme.surfaceVariant
    }

    AcademyCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    StatusPill(
                        text = if (question.sourceRef.isNotBlank()) "${question.source.badge} • ${question.sourceRef}" else question.source.badge,
                        color = srcColor,
                        containerColor = srcBg
                    )
                    StatusPill(
                        text = "${question.marks}M",
                        color = MaterialTheme.colorScheme.onSurface,
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                }
                Row {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit question", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete question", modifier = Modifier.size(18.dp), tint = AcademyTheme.semantic.danger)
                    }
                }
            }

            Text(
                "Q$number. ${question.questionText}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )

            if (question.isMcq) {
                val letters = listOf("A", "B", "C", "D")
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    question.options.forEachIndexed { i, opt ->
                        val isAns = i == question.correctOptionIndex
                        Text(
                            "(${letters[i]}) $opt${if (isAns) "  ✓" else ""}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (isAns) FontWeight.Bold else FontWeight.Normal,
                            color = if (isAns) AcademyTheme.semantic.success else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (question.answerKey.isNotBlank()) {
                HorizontalDivider(color = AcademyTheme.semantic.cardBorder)
                Text(
                    "Answer: ${question.answerKey}",
                    style = MaterialTheme.typography.bodySmall,
                    color = AcademyTheme.semantic.success,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
