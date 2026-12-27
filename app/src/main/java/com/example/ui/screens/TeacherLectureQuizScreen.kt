package com.example.ui.screens

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.AcademyBatch
import com.example.data.AcademyBranch
import com.example.data.AcademyFormat
import com.example.data.AcademicBoard
import com.example.data.AcademicStream
import com.example.data.LectureQuiz
import com.example.data.QuizAttempt
import com.example.data.QuizCodec
import com.example.data.QuizQuestion
import com.example.data.QuizStatus
import com.example.data.QuizSubmitReason
import com.example.data.UserProfile
import com.example.ui.components.AcademyCard
import com.example.ui.components.ConditionalStreamChipsRow
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.StatusPill
import com.example.ui.components.academyGlassTopAppBarColors
import com.example.ui.theme.AcademyTheme
import java.util.Calendar
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeacherLectureQuizScreen(
    profile: UserProfile,
    batches: List<AcademyBatch>,
    quizzes: List<LectureQuiz>,
    attempts: List<QuizAttempt>,
    busy: Boolean,
    onCreateQuiz: (
        title: String,
        subject: String,
        instructions: String,
        board: AcademicBoard,
        grade: Int,
        stream: AcademicStream,
        branch: String,
        batchId: String,
        durationMinutes: Int,
        availableUntilMillis: Long,
        questions: List<QuizQuestion>,
        sendAlert: Boolean,
        targetStreamOverride: String?,
        targetStreams: List<String>,
        onSuccess: () -> Unit
    ) -> Unit,
    onUpdateQuiz: (
        quizId: String,
        title: String,
        subject: String,
        instructions: String,
        board: AcademicBoard,
        grade: Int,
        stream: AcademicStream,
        branch: String,
        batchId: String,
        durationMinutes: Int,
        availableUntilMillis: Long,
        questions: List<QuizQuestion>,
        status: QuizStatus,
        onSuccess: () -> Unit
    ) -> Unit,
    onSetStatus: (LectureQuiz, QuizStatus) -> Unit,
    onDeleteQuiz: (LectureQuiz) -> Unit,
    onResetAttempt: (QuizAttempt) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var filterMode by remember { mutableIntStateOf(0) } // 0=All, 1=Open, 2=Closed
    var showEditor by remember { mutableStateOf(false) }
    var editingQuiz by remember { mutableStateOf<LectureQuiz?>(null) }
    var viewingResultsQuiz by remember { mutableStateOf<LectureQuiz?>(null) }
    var pendingDeleteQuiz by remember { mutableStateOf<LectureQuiz?>(null) }

    val sortedQuizzes = remember(quizzes) {
        quizzes.sortedByDescending { it.createdAt?.seconds ?: 0L }
    }
    val filteredQuizzes = remember(sortedQuizzes, filterMode) {
        when (filterMode) {
            1 -> sortedQuizzes.filter { it.isOpenForStudent }
            2 -> sortedQuizzes.filter { !it.isOpenForStudent }
            else -> sortedQuizzes
        }
    }
    val openCount = remember(sortedQuizzes) { sortedQuizzes.count { it.isOpenForStudent } }
    val submittedAttempts = remember(attempts) { attempts.filter { it.isSubmitted } }
    val leftAppCount = remember(submittedAttempts) { submittedAttempts.count { it.leftAppDetected } }
    val avgScore = remember(submittedAttempts) {
        if (submittedAttempts.isEmpty()) 0 else submittedAttempts.map { it.percentage }.average().roundToInt()
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Lecture Quizzes", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "Timed exit checks with leave-app lock",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("teacher_quiz_back_btn")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = academyGlassTopAppBarColors()
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    editingQuiz = null
                    showEditor = true
                },
                icon = { Icon(Icons.Rounded.Add, contentDescription = "Create quiz") },
                text = { Text("New Quiz") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("teacher_create_quiz_fab")
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().widthIn(max = 860.dp),
                contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 100.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        KpiMetricCard(
                            label = "Live",
                            value = "$openCount",
                            caption = "${sortedQuizzes.size} total",
                            icon = Icons.Rounded.Quiz,
                            accent = AcademyTheme.semantic.success,
                            accentContainer = AcademyTheme.semantic.successContainer,
                            modifier = Modifier.weight(1f)
                        )
                        KpiMetricCard(
                            label = "Avg Score",
                            value = if (submittedAttempts.isEmpty()) "—" else "$avgScore%",
                            caption = "${submittedAttempts.size} submitted",
                            icon = Icons.Rounded.Assessment,
                            accent = AcademyTheme.semantic.goldAccent,
                            accentContainer = AcademyTheme.semantic.goldContainer,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                if (leftAppCount > 0) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = AcademyTheme.semantic.dangerContainer,
                            border = BorderStroke(1.dp, AcademyTheme.semantic.danger.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.Security, contentDescription = null, tint = AcademyTheme.semantic.danger, modifier = Modifier.size(18.dp))
                                Text(
                                    "$leftAppCount attempt${if (leftAppCount == 1) "" else "s"} auto-submitted due to leaving the app.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AcademyTheme.semantic.danger,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("All (${sortedQuizzes.size})", "Live ($openCount)", "Closed (${sortedQuizzes.size - openCount})").forEachIndexed { idx, label ->
                            FilterChip(
                                selected = filterMode == idx,
                                onClick = { filterMode = idx },
                                label = { Text(label) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                }

                if (filteredQuizzes.isEmpty()) {
                    item {
                        AcademyCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(28.dp).fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Quiz,
                                    contentDescription = null,
                                    tint = AcademyTheme.semantic.goldAccent,
                                    modifier = Modifier.size(36.dp)
                                )
                                Text(
                                    "No lecture quizzes yet",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    "Create a timed exit quiz with an availability deadline and automatic leave-app submission.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(filteredQuizzes, key = { it.id }) { quiz ->
                        val quizAttempts = remember(attempts, quiz.id) { attempts.filter { it.quizId == quiz.id } }
                        val quizLeftFlags = remember(quizAttempts) { quizAttempts.count { it.leftAppDetected } }
                        val statusLabel = when {
                            quiz.statusEnum == QuizStatus.CLOSED -> "Closed"
                            quiz.isDeadlinePassed -> "Expired"
                            else -> "Live"
                        }
                        val statusColor = when (statusLabel) {
                            "Live" -> AcademyTheme.semantic.success
                            "Expired" -> AcademyTheme.semantic.warning
                            else -> AcademyTheme.semantic.danger
                        }
                        val statusBg = when (statusLabel) {
                            "Live" -> AcademyTheme.semantic.successContainer
                            "Expired" -> AcademyTheme.semantic.warningContainer
                            else -> AcademyTheme.semantic.dangerContainer
                        }

                        AcademyCard(modifier = Modifier.fillMaxWidth().testTag("teacher_quiz_card_${quiz.id}")) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            quiz.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            "${quiz.subject} • ${quiz.classLabel}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    StatusPill(text = statusLabel, color = statusColor, containerColor = statusBg)
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    QuizMetaChip(Icons.Rounded.Quiz, "${quiz.questionCount} Qs • ${QuizCodec.formatMarks(quiz.totalMarks)}m")
                                    QuizMetaChip(Icons.Rounded.Timer, "${quiz.durationMinutesInt} min timer")
                                    QuizMetaChip(Icons.Rounded.Schedule, "Before ${QuizCodec.formatDeadline(quiz.availableUntil)}")
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "${quizAttempts.size} attempt${if (quizAttempts.size == 1) "" else "s"}" +
                                            if (quizLeftFlags > 0) " • $quizLeftFlags left app" else "",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (quizLeftFlags > 0) AcademyTheme.semantic.danger else AcademyTheme.semantic.goldAccent,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        "By ${quiz.authorName.ifBlank { "Faculty" }}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = { viewingResultsQuiz = quiz },
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("quiz_results_btn_${quiz.id}")
                                    ) {
                                        Icon(Icons.Rounded.Assessment, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Results")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            editingQuiz = quiz
                                            showEditor = true
                                        },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Edit")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val next = if (quiz.statusEnum == QuizStatus.ACTIVE) QuizStatus.CLOSED else QuizStatus.ACTIVE
                                            onSetStatus(quiz, next)
                                        },
                                        enabled = !busy,
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(
                                            if (quiz.statusEnum == QuizStatus.ACTIVE) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (quiz.statusEnum == QuizStatus.ACTIVE) "Close" else "Reopen")
                                    }
                                    IconButton(
                                        onClick = { pendingDeleteQuiz = quiz },
                                        enabled = !busy
                                    ) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete quiz", tint = AcademyTheme.semantic.danger)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        TeacherQuizEditorDialog(
            profile = profile,
            batches = batches,
            existingQuiz = editingQuiz,
            busy = busy,
            onDismiss = {
                showEditor = false
                editingQuiz = null
            },
            onSave = { title, subject, instructions, board, grade, stream, branch, batchId, duration, deadlineMs, questions, sendAlert, targetStreamOverride, targetStreams ->
                val ex = editingQuiz
                if (ex == null) {
                    onCreateQuiz(title, subject, instructions, board, grade, stream, branch, batchId, duration, deadlineMs, questions, sendAlert, targetStreamOverride, targetStreams) {
                        showEditor = false
                        editingQuiz = null
                    }
                } else {
                    onUpdateQuiz(ex.id, title, subject, instructions, board, grade, stream, branch, batchId, duration, deadlineMs, questions, ex.statusEnum) {
                        showEditor = false
                        editingQuiz = null
                    }
                }
            }
        )
    }

    viewingResultsQuiz?.let { quiz ->
        val quizAttempts = attempts.filter { it.quizId == quiz.id }
            .sortedByDescending { it.submittedAt?.seconds ?: it.startedAt?.seconds ?: 0L }
        TeacherQuizResultsDialog(
            quiz = quiz,
            attempts = quizAttempts,
            busy = busy,
            onResetAttempt = onResetAttempt,
            onDismiss = { viewingResultsQuiz = null }
        )
    }

    pendingDeleteQuiz?.let { quiz ->
        AlertDialog(
            onDismissRequest = { pendingDeleteQuiz = null },
            title = { Text("Delete Quiz?") },
            text = { Text("Delete \"${quiz.title}\" and all recorded student attempts? This cannot be undone.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteQuiz(quiz)
                        pendingDeleteQuiz = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AcademyTheme.semantic.danger)
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteQuiz = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
internal fun QuizMetaChip(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, AcademyTheme.semantic.cardBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(13.dp), tint = AcademyTheme.semantic.goldAccent)
            Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Medium, maxLines = 1)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TeacherQuizEditorDialog(
    profile: UserProfile,
    batches: List<AcademyBatch>,
    existingQuiz: LectureQuiz?,
    busy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        subject: String,
        instructions: String,
        board: AcademicBoard,
        grade: Int,
        stream: AcademicStream,
        branch: String,
        batchId: String,
        durationMinutes: Int,
        availableUntilMillis: Long,
        questions: List<QuizQuestion>,
        sendAlert: Boolean,
        targetStreamOverride: String?,
        targetStreams: List<String>
    ) -> Unit
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf(existingQuiz?.title.orEmpty()) }
    var subject by remember { mutableStateOf(existingQuiz?.subject?.ifBlank { "Maths" } ?: "Maths") }
    var instructions by remember {
        mutableStateOf(
            existingQuiz?.instructions ?: "Answer all questions before the timer ends. Do not leave the app — leaving auto-submits your quiz."
        )
    }
    var board by remember { mutableStateOf(existingQuiz?.boardEnum ?: AcademicBoard.CBSE) }
    var grade by remember { mutableIntStateOf(existingQuiz?.gradeInt ?: 10) }
    var stream by remember { mutableStateOf(existingQuiz?.streamEnum ?: AcademicStream.FOUNDATION) }
    var allStreamsSelected by remember {
        mutableStateOf(
            existingQuiz != null && existingQuiz.gradeInt in 11..12 &&
                (existingQuiz.stream.equals("ALL", ignoreCase = true) || existingQuiz.targetStreams.contains("ALL"))
        )
    }
    var selectedStreams by remember {
        mutableStateOf(
            existingQuiz?.targetStreams
                ?.mapNotNull { AcademicStream.fromRawOrNull(it) }
                ?.toSet()
                ?: emptySet()
        )
    }
    var branch by remember { mutableStateOf(existingQuiz?.branch ?: "ALL") }
    var batchId by remember { mutableStateOf(existingQuiz?.batchId.orEmpty()) }
    var durationText by remember { mutableStateOf((existingQuiz?.durationMinutesInt ?: 15).toString()) }
    var sendAlert by remember { mutableStateOf(existingQuiz == null) }
    var errorText by remember { mutableStateOf<String?>(null) }

    // Default availability deadline: today at 10:00 PM (or tomorrow 10:00 PM if past 9:30 PM)
    var deadlineMillis by remember {
        mutableLongStateOf(
            existingQuiz?.availableUntilMillis?.takeIf { it > System.currentTimeMillis() }
                ?: Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, 22)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                    if (timeInMillis <= System.currentTimeMillis() + 30 * 60_000L) {
                        add(Calendar.DAY_OF_YEAR, 1)
                    }
                }.timeInMillis
        )
    }

    val questions = remember {
        mutableStateListOf<QuizQuestion>().apply {
            val existing = existingQuiz?.parsedQuestions.orEmpty()
            if (existing.isNotEmpty()) {
                addAll(existing)
            } else {
                add(QuizQuestion(id = "q1", text = "", marks = 1.0, options = listOf("", "", "", ""), correctIndex = 0))
            }
        }
    }

    val matchingBatches = remember(batches, board, grade, stream, branch) {
        batches.filter { b ->
            b.boardEnum == board && b.gradeInt == grade &&
                (grade in 6..10 || b.streamEnum == stream) &&
                (branch == "ALL" || b.branchEnum.name == branch)
        }
    }

    val totalMarks = remember(questions.toList()) { questions.sumOf { it.marks } }

    fun pickDateAndTime() {
        val cal = Calendar.getInstance().apply { timeInMillis = deadlineMillis }
        DatePickerDialog(
            context,
            { _, year, month, day ->
                cal.set(year, month, day)
                TimePickerDialog(
                    context,
                    { _, hour, minute ->
                        cal.set(Calendar.HOUR_OF_DAY, hour)
                        cal.set(Calendar.MINUTE, minute)
                        cal.set(Calendar.SECOND, 0)
                        deadlineMillis = cal.timeInMillis
                    },
                    cal.get(Calendar.HOUR_OF_DAY),
                    cal.get(Calendar.MINUTE),
                    false
                ).show()
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    title = { Text(if (existingQuiz == null) "Create Lecture Quiz" else "Edit Lecture Quiz", fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, contentDescription = "Close") }
                    },
                    actions = {
                        StatusPill(
                            text = "${questions.size} Qs • ${QuizCodec.formatMarks(totalMarks)}m",
                            color = AcademyTheme.semantic.goldAccent,
                            containerColor = AcademyTheme.semantic.goldContainer,
                            modifier = Modifier.padding(end = 12.dp)
                        )
                    }
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (errorText != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = AcademyTheme.semantic.dangerContainer,
                        border = BorderStroke(1.dp, AcademyTheme.semantic.danger.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            errorText!!,
                            color = AcademyTheme.semantic.danger,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                // Basics Card
                AcademyCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Quiz Details", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            label = { Text("Quiz Title *") },
                            placeholder = { Text("e.g., Quadratics Lecture Exit Quiz") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("quiz_title_input")
                        )
                        OutlinedTextField(
                            value = subject,
                            onValueChange = { subject = it },
                            label = { Text("Subject *") },
                            placeholder = { Text("e.g., Maths, Physics, Chemistry") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("quiz_subject_input")
                        )
                        OutlinedTextField(
                            value = instructions,
                            onValueChange = { instructions = it },
                            label = { Text("Instructions (optional)") },
                            maxLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // Target Class Card
                AcademyCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Assign to Class / Batch", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("Board", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AcademicBoard.entries.forEach { b ->
                                FilterChip(
                                    selected = board == b,
                                    onClick = { board = b; batchId = "" },
                                    label = { Text(b.shortLabel) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                        Text("Class", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            (6..12).forEach { g ->
                                FilterChip(
                                    selected = grade == g,
                                    onClick = {
                                        grade = g
                                        if (g in 6..10) {
                                            stream = AcademicStream.FOUNDATION
                                            allStreamsSelected = false
                                            selectedStreams = emptySet()
                                        } else if (stream == AcademicStream.FOUNDATION) {
                                            stream = AcademicStream.SCIENCE
                                            allStreamsSelected = true
                                            selectedStreams = emptySet()
                                        }
                                        batchId = ""
                                    },
                                    label = { Text("${g}th") },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                        ConditionalStreamChipsRow(
                            grade = grade,
                            selectedStream = stream,
                            onStreamChange = { stream = it; batchId = "" },
                            allowAllStreams = true,
                            allStreamsSelected = allStreamsSelected,
                            onAllStreamsToggle = { allStreamsSelected = it; batchId = "" },
                            multiSelectStreams = true,
                            selectedStreams = selectedStreams,
                            onSelectedStreamsChange = { selectedStreams = it; batchId = "" },
                            label = "Stream (Class 11–12)"
                        )
                        Text("Branch", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = branch == "ALL",
                                onClick = { branch = "ALL"; batchId = "" },
                                label = { Text("All Branches") },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                            AcademyBranch.entries.forEach { br ->
                                FilterChip(
                                    selected = branch == br.name,
                                    onClick = { branch = br.name; batchId = "" },
                                    label = { Text(br.shortLabel) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                        if (matchingBatches.isNotEmpty()) {
                            Text("Batch (Optional)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = batchId.isBlank(),
                                    onClick = { batchId = "" },
                                    label = { Text("All Matching") },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                                matchingBatches.forEach { b ->
                                    FilterChip(
                                        selected = batchId == b.id,
                                        onClick = { batchId = b.id },
                                        label = { Text(b.name.take(20)) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Timing & Anti-Cheat Card
                AcademyCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Timer & Availability Deadline", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        OutlinedTextField(
                            value = durationText,
                            onValueChange = { raw -> durationText = raw.filter { it.isDigit() }.take(3) },
                            label = { Text("Countdown Timer (minutes) *") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("quiz_duration_input")
                        )
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(5, 10, 15, 20, 30, 45).forEach { mins ->
                                FilterChip(
                                    selected = durationText == mins.toString(),
                                    onClick = { durationText = mins.toString() },
                                    label = { Text("${mins}m") },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Must Complete Before", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    QuizCodec.formatDeadlineMillis(deadlineMillis),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = AcademyTheme.semantic.goldAccent
                                )
                            }
                            OutlinedButton(
                                onClick = { pickDateAndTime() },
                                modifier = Modifier.heightIn(min = 48.dp).testTag("quiz_deadline_picker_btn")
                            ) {
                                Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Change")
                            }
                        }
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = false,
                                onClick = {
                                    deadlineMillis = Calendar.getInstance().apply {
                                        set(Calendar.HOUR_OF_DAY, 22); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0)
                                        if (timeInMillis <= System.currentTimeMillis() + 5 * 60_000L) add(Calendar.DAY_OF_YEAR, 1)
                                    }.timeInMillis
                                },
                                label = { Text("10:00 PM") },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                            FilterChip(
                                selected = false,
                                onClick = { deadlineMillis = System.currentTimeMillis() + 2 * 60 * 60_000L },
                                label = { Text("+2 Hours") },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                            FilterChip(
                                selected = false,
                                onClick = {
                                    deadlineMillis = Calendar.getInstance().apply {
                                        add(Calendar.DAY_OF_YEAR, 1); set(Calendar.HOUR_OF_DAY, 9); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0)
                                    }.timeInMillis
                                },
                                label = { Text("Tomorrow 9 AM") },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = AcademyTheme.semantic.goldContainer.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Security, contentDescription = null, tint = AcademyTheme.semantic.goldAccent, modifier = Modifier.size(18.dp))
                                Text(
                                    "Anti-cheat is always enabled: screenshots are blocked and leaving the app auto-submits immediately.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        if (existingQuiz == null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Send class alert notification", style = MaterialTheme.typography.bodyMedium)
                                Switch(checked = sendAlert, onCheckedChange = { sendAlert = it })
                            }
                        }
                    }
                }

                // Questions Builder
                Text(
                    "Questions (${questions.size}) • Total ${QuizCodec.formatMarks(totalMarks)} marks",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                questions.forEachIndexed { idx, q ->
                    AcademyCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Question ${idx + 1}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedTextField(
                                        value = QuizCodec.formatMarks(q.marks),
                                        onValueChange = { raw ->
                                            val parsed = raw.toDoubleOrNull()?.coerceIn(0.5, 100.0) ?: 1.0
                                            questions[idx] = q.copy(marks = parsed)
                                        },
                                        label = { Text("Marks") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.width(86.dp)
                                    )
                                    if (questions.size > 1) {
                                        IconButton(onClick = { questions.removeAt(idx) }) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "Remove question", tint = AcademyTheme.semantic.danger)
                                        }
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = q.text,
                                onValueChange = { questions[idx] = q.copy(text = it) },
                                label = { Text("Question prompt *") },
                                minLines = 2,
                                modifier = Modifier.fillMaxWidth().testTag("quiz_q_text_$idx")
                            )
                            Text("Options (tap circle to mark correct answer)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            val labels = listOf("A", "B", "C", "D")
                            q.options.forEachIndexed { optIdx, optText ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    RadioButton(
                                        selected = q.correctIndex == optIdx,
                                        onClick = { questions[idx] = q.copy(correctIndex = optIdx) }
                                    )
                                    OutlinedTextField(
                                        value = optText,
                                        onValueChange = { newVal ->
                                            val updatedOpts = q.options.toMutableList()
                                            updatedOpts[optIdx] = newVal
                                            questions[idx] = q.copy(options = updatedOpts)
                                        },
                                        label = { Text("Option ${labels[optIdx]}${if (q.correctIndex == optIdx) " (Correct)" else ""}") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = {
                        val nextId = "q${System.currentTimeMillis() % 100000}_${questions.size + 1}"
                        questions.add(QuizQuestion(id = nextId, text = "", marks = 1.0, options = listOf("", "", "", ""), correctIndex = 0))
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("quiz_add_question_btn")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Add Question")
                }

                Button(
                    onClick = {
                        val duration = durationText.toIntOrNull() ?: 0
                        val cleanQuestions = questions.mapIndexed { i, q ->
                            q.copy(
                                id = q.id.ifBlank { "q${i + 1}" },
                                text = q.text.trim(),
                                options = q.options.map { it.trim() }
                            )
                        }
                        when {
                            title.trim().length < 2 -> errorText = "Enter a quiz title (at least 2 characters)."
                            subject.isBlank() -> errorText = "Enter a subject name."
                            duration !in 1..180 -> errorText = "Timer duration must be between 1 and 180 minutes."
                            deadlineMillis <= System.currentTimeMillis() + 60_000L -> errorText = "Availability deadline must be in the future."
                            cleanQuestions.any { it.text.isBlank() } -> errorText = "Fill in every question prompt."
                            cleanQuestions.any { q -> q.options.count { it.isNotBlank() } < 2 } -> errorText = "Provide at least 2 options for every question."
                            else -> {
                                errorText = null
                                val isSenior = grade in 11..12
                                val effectiveAll = isSenior && (allStreamsSelected || selectedStreams.isEmpty())
                                val streamOverride = when {
                                    !isSenior -> AcademicStream.FOUNDATION.name
                                    effectiveAll -> "ALL"
                                    selectedStreams.size == 1 -> selectedStreams.first().name
                                    else -> "ALL"
                                }
                                val streamTargets = when {
                                    !isSenior -> listOf(AcademicStream.FOUNDATION.name)
                                    effectiveAll -> listOf("ALL")
                                    else -> selectedStreams.map { it.name }
                                }
                                onSave(
                                    title.trim(),
                                    subject.trim(),
                                    instructions.trim(),
                                    board,
                                    grade,
                                    if (!isSenior) AcademicStream.FOUNDATION else (selectedStreams.firstOrNull() ?: stream),
                                    branch,
                                    batchId,
                                    duration,
                                    deadlineMillis,
                                    cleanQuestions,
                                    sendAlert,
                                    streamOverride,
                                    streamTargets
                                )
                            }
                        }
                    },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("quiz_publish_btn")
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (existingQuiz == null) "Publish Lecture Quiz" else "Save Changes")
                }

                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TeacherQuizResultsDialog(
    quiz: LectureQuiz,
    attempts: List<QuizAttempt>,
    busy: Boolean,
    onResetAttempt: (QuizAttempt) -> Unit,
    onDismiss: () -> Unit
) {
    var pendingReset by remember { mutableStateOf<QuizAttempt?>(null) }
    val submitted = attempts.filter { it.isSubmitted }
    val avgPct = if (submitted.isEmpty()) 0 else submitted.map { it.percentage }.average().roundToInt()
    val leftAppCount = submitted.count { it.leftAppDetected }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(quiz.title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Bold)
                            Text("Student Submissions & Flags", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, contentDescription = "Close") }
                    }
                )
            }
        ) { padding ->
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        KpiMetricCard(
                            label = "Attempts",
                            value = "${attempts.size}",
                            caption = "${submitted.size} finished",
                            icon = Icons.Rounded.CheckCircle,
                            accent = AcademyTheme.semantic.info,
                            accentContainer = AcademyTheme.semantic.infoContainer,
                            modifier = Modifier.weight(1f)
                        )
                        KpiMetricCard(
                            label = "Avg / Flags",
                            value = if (submitted.isEmpty()) "—" else "$avgPct%",
                            caption = "$leftAppCount left app",
                            icon = if (leftAppCount > 0) Icons.Rounded.Warning else Icons.Rounded.Security,
                            accent = if (leftAppCount > 0) AcademyTheme.semantic.danger else AcademyTheme.semantic.success,
                            accentContainer = if (leftAppCount > 0) AcademyTheme.semantic.dangerContainer else AcademyTheme.semantic.successContainer,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (attempts.isEmpty()) {
                    item {
                        AcademyCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(24.dp).fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text("No attempts recorded yet", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    "Student submissions will appear live here as soon as they start or finish.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(attempts, key = { it.id }) { att ->
                        val reason = att.submitReasonEnum
                        val pillColor = when (reason) {
                            QuizSubmitReason.LEFT_APP -> AcademyTheme.semantic.danger
                            QuizSubmitReason.TIME_EXPIRED, QuizSubmitReason.DEADLINE_PASSED -> AcademyTheme.semantic.warning
                            QuizSubmitReason.IN_PROGRESS -> AcademyTheme.semantic.info
                            QuizSubmitReason.MANUAL -> AcademyTheme.semantic.success
                        }
                        val pillBg = when (reason) {
                            QuizSubmitReason.LEFT_APP -> AcademyTheme.semantic.dangerContainer
                            QuizSubmitReason.TIME_EXPIRED, QuizSubmitReason.DEADLINE_PASSED -> AcademyTheme.semantic.warningContainer
                            QuizSubmitReason.IN_PROGRESS -> AcademyTheme.semantic.infoContainer
                            QuizSubmitReason.MANUAL -> AcademyTheme.semantic.successContainer
                        }

                        AcademyCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(att.studentName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(
                                            buildString {
                                                if (att.rollNumber.isNotBlank()) append("Roll #${att.rollNumber} • ")
                                                append(att.submittedAt?.let { QuizCodec.formatDeadline(it) } ?: "Started ${QuizCodec.formatDeadline(att.startedAt)}")
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    StatusPill(text = reason.badgeLabel, color = pillColor, containerColor = pillBg)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        if (att.isSubmitted) {
                                            "${QuizCodec.formatMarks(att.score)} / ${QuizCodec.formatMarks(att.maxMarks)} (${att.percentage.roundToInt()}% • ${att.gradeLabel})"
                                        } else {
                                            "Currently taking quiz..."
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    OutlinedButton(
                                        onClick = { pendingReset = att },
                                        enabled = !busy,
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Reset")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingReset?.let { att ->
        AlertDialog(
            onDismissRequest = { pendingReset = null },
            title = { Text("Reset Attempt?") },
            text = { Text("Allow ${att.studentName} to retake \"${quiz.title}\"? Their previous attempt (${att.submitReasonEnum.badgeLabel}) will be deleted.") },
            confirmButton = {
                Button(onClick = {
                    onResetAttempt(att)
                    pendingReset = null
                }) { Text("Allow Retake") }
            },
            dismissButton = {
                TextButton(onClick = { pendingReset = null }) { Text("Cancel") }
            }
        )
    }
}
