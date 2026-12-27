package com.example.ui.screens

import android.app.DatePickerDialog
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AssignmentTurnedIn
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.HomeWork
import androidx.compose.material.icons.rounded.Timer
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
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AcademicBoard
import com.example.data.AcademicStream
import com.example.data.FeatureFormat
import com.example.data.OnlineTest
import com.example.data.OnlineTestQuestion
import com.example.data.OnlineTestSubmission
import com.example.data.QuizCodec
import com.example.data.StudentRecord
import com.example.data.UserProfile
import com.example.ui.components.AcademyCard
import com.example.ui.components.EmptyStateView
import com.example.ui.components.StatusPill
import com.example.ui.components.academyGlassTopAppBarColors
import com.example.ui.theme.AcademyTheme
import com.example.viewmodel.formatMarks
import com.google.firebase.Timestamp
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.Date
import kotlin.math.roundToInt

/**
 * "Take Tests from Home" Online Test Portal — shared role-aware screen:
 * - Students: take assigned tests remotely with countdown timer & auto-submit on expiry.
 * - Teachers/Admins: create, assign, close/re-open home tests & grade short-answer submissions.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnlineTestsScreen(
    profile: UserProfile,
    studentRecord: StudentRecord?,
    tests: List<OnlineTest>,
    submissions: List<OnlineTestSubmission>,
    isTeacherView: Boolean,
    busy: Boolean,
    onCreateTest: (
        title: String,
        subject: String,
        instructions: String,
        board: AcademicBoard,
        grade: Int,
        stream: AcademicStream,
        branch: String,
        durationMinutes: Int,
        dueAt: Timestamp,
        questions: List<OnlineTestQuestion>,
        targetStreamOverride: String?,
        targetStreams: List<String>
    ) -> Unit,
    onToggleTestStatus: (testId: String, active: Boolean) -> Unit,
    onSubmitTest: (test: OnlineTest, answers: Map<String, String>, submitReason: String) -> Unit,
    onGradeSubmission: (submissionId: String, score: Double, maxMarks: Double, feedback: String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    var activeStudentTest by remember { mutableStateOf<OnlineTest?>(null) }
    var viewingSubmissionsFor by remember { mutableStateOf<OnlineTest?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }

    val visibleTests = remember(tests, isTeacherView, profile, studentRecord) {
        if (isTeacherView) tests else tests.filter { it.matchesStudent(profile, studentRecord) }
    }
    val subByTestId = remember(submissions) { submissions.associateBy { it.testId } }

    if (activeStudentTest != null) {
        HomeTestRunnerScreen(
            test = activeStudentTest!!,
            onSubmit = { ans, reason ->
                val t = activeStudentTest!!
                activeStudentTest = null
                onSubmitTest(t, ans, reason)
            },
            onBack = { activeStudentTest = null }
        )
        return
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        topBar = {
            TopAppBar(
                colors = academyGlassTopAppBarColors(),
                title = {
                    Text(
                        if (viewingSubmissionsFor != null) "${viewingSubmissionsFor!!.title} Submissions"
                        else if (isTeacherView) "Online Home Tests"
                        else "Take Tests from Home",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = {
                        if (viewingSubmissionsFor != null) viewingSubmissionsFor = null else onBack()
                    }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            if (isTeacherView && viewingSubmissionsFor == null) {
                FloatingActionButton(
                    onClick = { showCreateDialog = true },
                    modifier = Modifier.testTag("create_online_test_fab")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Create home test")
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .widthIn(max = 840.dp)
                .padding(horizontal = 16.dp)
        ) {
            val inspecting = viewingSubmissionsFor
            if (inspecting != null) {
                val testSubs = remember(submissions, inspecting.id) {
                    submissions.filter { it.testId == inspecting.id }
                }
                if (testSubs.isEmpty()) {
                    EmptyStateView(
                        title = "No submissions yet",
                        subtitle = "Students assigned to this test will appear here after submitting.",
                        icon = Icons.Rounded.AssignmentTurnedIn
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        items(testSubs, key = { it.id }) { sub ->
                            var scoreInput by remember(sub.id, sub.totalScore) { mutableStateOf(formatMarks(sub.totalScore)) }
                            var feedbackInput by remember(sub.id, sub.teacherFeedback) { mutableStateOf(sub.teacherFeedback) }
                            AcademyCard(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(sub.studentName, fontWeight = FontWeight.Bold)
                                        StatusPill(
                                            text = "${sub.percentage.roundToInt()}% • ${sub.status}",
                                            color = if (sub.status == "GRADED") AcademyTheme.semantic.success else AcademyTheme.semantic.warning,
                                            containerColor = if (sub.status == "GRADED") AcademyTheme.semantic.successContainer else AcademyTheme.semantic.warningContainer
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        OutlinedTextField(
                                            value = scoreInput,
                                            onValueChange = { scoreInput = it },
                                            label = { Text("Score / ${formatMarks(sub.maxMarks)}") },
                                            singleLine = true,
                                            modifier = Modifier.weight(0.42f)
                                        )
                                        OutlinedTextField(
                                            value = feedbackInput,
                                            onValueChange = { feedbackInput = it },
                                            label = { Text("Feedback") },
                                            singleLine = true,
                                            modifier = Modifier.weight(0.58f)
                                        )
                                    }
                                    Button(
                                        onClick = {
                                            val sc = scoreInput.toDoubleOrNull() ?: sub.totalScore
                                            onGradeSubmission(sub.id, sc, sub.maxMarks, feedbackInput)
                                        },
                                        enabled = !busy,
                                        modifier = Modifier.align(Alignment.End).heightIn(min = 48.dp)
                                    ) { Text("Save Grade") }
                                }
                            }
                        }
                    }
                }
            } else if (visibleTests.isEmpty()) {
                EmptyStateView(
                    title = "No home tests assigned",
                    subtitle = if (isTeacherView) "Tap + to assign a remote MCQ or short-answer test students can take from home."
                    else "Remote tests assigned to your class will appear here.",
                    icon = Icons.Rounded.HomeWork
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 88.dp)
                ) {
                    items(visibleTests, key = { it.id }) { test ->
                        val mySub = subByTestId[test.id]
                        val subCount = submissions.count { it.testId == test.id }
                        AcademyCard(modifier = Modifier.fillMaxWidth().testTag("online_test_card_${test.id}")) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(test.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(
                                            "${test.subject} • ${test.questionCount} Qs • ${formatMarks(test.totalMarks)} marks • ${test.durationMinutes} min",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    StatusPill(
                                        text = when {
                                            !isTeacherView && mySub != null -> "${mySub.percentage.roundToInt()}%"
                                            !test.active -> "Closed"
                                            test.pastDue -> "Ended"
                                            else -> "Open"
                                        },
                                        color = if (test.active && !test.pastDue) AcademyTheme.semantic.success else AcademyTheme.semantic.warning,
                                        containerColor = if (test.active && !test.pastDue) AcademyTheme.semantic.successContainer else AcademyTheme.semantic.warningContainer
                                    )
                                }
                                Text(
                                    "Due: ${FeatureFormat.formatDateTime(test.dueAt)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (isTeacherView) {
                                        OutlinedButton(
                                            onClick = { viewingSubmissionsFor = test },
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                        ) { Text("Submissions ($subCount)") }
                                        OutlinedButton(
                                            onClick = { onToggleTestStatus(test.id, !test.active) },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) { Text(if (test.active) "Close" else "Re-open") }
                                    } else {
                                        if (mySub == null && test.active && !test.pastDue) {
                                            Button(
                                                onClick = { activeStudentTest = test },
                                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("start_online_test_${test.id}")
                                            ) { Text("Start Home Test") }
                                        } else if (mySub != null) {
                                            Text(
                                                "Submitted • Score: ${formatMarks(mySub.totalScore)}/${formatMarks(mySub.maxMarks)}${if (mySub.teacherFeedback.isNotBlank()) " • ${mySub.teacherFeedback}" else ""}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = AcademyTheme.semantic.success,
                                                fontWeight = FontWeight.SemiBold
                                            )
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

    if (showCreateDialog) {
        CreateOnlineTestDialog(
            defaultBoard = profile.boardEnum,
            defaultGrade = profile.gradeInt,
            onDismiss = { showCreateDialog = false },
            onSave = { title, subject, instructions, board, grade, stream, branch, mins, dueAt, qs, targetStreamOverride, targetStreams ->
                showCreateDialog = false
                onCreateTest(title, subject, instructions, board, grade, stream, branch, mins, dueAt, qs, targetStreamOverride, targetStreams)
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeTestRunnerScreen(
    test: OnlineTest,
    onSubmit: (answers: Map<String, String>, submitReason: String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { /* keep student inside active test until submitted or explicit confirm */ }
    val questions = remember(test.questionsJson) { test.parsedQuestions }
    val answers = remember { mutableStateMapOf<String, String>() }
    var remainingSecs by remember(test.id) { mutableLongStateOf(test.durationMinutes * 60L) }
    var submitted by remember { mutableStateOf(false) }

    LaunchedEffect(test.id) {
        while (remainingSecs > 0L && !submitted) {
            delay(1000L)
            remainingSecs -= 1L
        }
        if (!submitted && remainingSecs <= 0L) {
            submitted = true
            onSubmit(answers.toMap(), "TIME_EXPIRED")
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        topBar = {
            TopAppBar(
                colors = academyGlassTopAppBarColors(),
                title = { Text(test.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                actions = {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (remainingSecs <= 120L) AcademyTheme.semantic.dangerContainer else AcademyTheme.semantic.goldContainer,
                        modifier = Modifier.padding(end = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.Timer, null, tint = if (remainingSecs <= 120L) AcademyTheme.semantic.danger else AcademyTheme.semantic.goldAccent)
                            Text(QuizCodec.formatCountdown(remainingSecs), fontWeight = FontWeight.Bold)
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
                .padding(horizontal = 16.dp)
        ) {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(vertical = 12.dp)
            ) {
                if (test.instructions.isNotBlank()) {
                    item {
                        Text(test.instructions, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                itemsIndexed(questions) { idx, q ->
                    AcademyCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Q${idx + 1}", fontWeight = FontWeight.Bold, color = AcademyTheme.semantic.goldAccent)
                                Text("${formatMarks(q.marks)} marks", style = MaterialTheme.typography.labelSmall)
                            }
                            Text(q.text, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            if (q.type == "SHORT_ANSWER") {
                                OutlinedTextField(
                                    value = answers[q.id].orEmpty(),
                                    onValueChange = { answers[q.id] = it },
                                    label = { Text("Your answer") },
                                    minLines = 2,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            } else {
                                q.options.filter { it.isNotBlank() }.forEachIndexed { optIdx, opt ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        RadioButton(
                                            selected = answers[q.id] == optIdx.toString(),
                                            onClick = { answers[q.id] = optIdx.toString() }
                                        )
                                        Text(opt, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(onClick = onBack, modifier = Modifier.heightIn(min = 48.dp)) { Text("Exit") }
                Button(
                    onClick = {
                        if (!submitted) {
                            submitted = true
                            onSubmit(answers.toMap(), "MANUAL")
                        }
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("submit_home_test_btn")
                ) { Text("Submit Test (${answers.size}/${questions.size})") }
            }
        }
    }
}

@Composable
private fun CreateOnlineTestDialog(
    defaultBoard: AcademicBoard,
    defaultGrade: Int,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        subject: String,
        instructions: String,
        board: AcademicBoard,
        grade: Int,
        stream: AcademicStream,
        branch: String,
        durationMinutes: Int,
        dueAt: Timestamp,
        questions: List<OnlineTestQuestion>,
        targetStreamOverride: String?,
        targetStreams: List<String>
    ) -> Unit
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf("Mathematics") }
    var instructions by remember { mutableStateOf("Complete honestly within the time limit.") }
    var durationText by remember { mutableStateOf("30") }
    var dueMillis by remember { mutableLongStateOf(System.currentTimeMillis() + 2 * 86_400_000L) }
    var grade by remember { mutableIntStateOf(defaultGrade.coerceIn(6, 12)) }
    var board by remember { mutableStateOf(defaultBoard) }
    var testStream by remember { mutableStateOf(AcademicStream.SCIENCE) }
    var testAllStreams by remember { mutableStateOf(true) }
    var testSelectedStreams by remember { mutableStateOf(emptySet<AcademicStream>()) }

    var qText by remember { mutableStateOf("") }
    var qType by remember { mutableStateOf("MCQ") }
    var qMarks by remember { mutableStateOf("2") }
    var optA by remember { mutableStateOf("") }
    var optB by remember { mutableStateOf("") }
    var optC by remember { mutableStateOf("") }
    var optD by remember { mutableStateOf("") }
    var correctIdx by remember { mutableIntStateOf(0) }
    var questions by remember { mutableStateOf(listOf<OnlineTestQuestion>()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Assign Home Test") },
        text = {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item { OutlinedTextField(title, { title = it }, label = { Text("Test Title") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(subject, { subject = it }, label = { Text("Subject") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(durationText, { durationText = it.filter(Char::isDigit).take(3) }, label = { Text("Mins") }, singleLine = true, modifier = Modifier.width(88.dp))
                    }
                }
                item {
                    OutlinedButton(
                        onClick = {
                            val cal = Calendar.getInstance().apply { timeInMillis = dueMillis }
                            DatePickerDialog(context, { _, y, m, d ->
                                cal.set(y, m, d, 21, 0, 0)
                                dueMillis = cal.timeInMillis
                            }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) { Text("Due: ${FeatureFormat.formatDateTimeMillis(dueMillis)}") }
                }
                item {
                    com.example.ui.components.StandardAndStreamSelector(
                        selectedGrade = grade,
                        onGradeChange = { grade = it },
                        selectedStream = testStream,
                        onStreamChange = { testStream = it },
                        allowAllStreams = true,
                        allStreamsSelected = testAllStreams,
                        onAllStreamsToggle = { testAllStreams = it },
                        multiSelectStreams = true,
                        selectedStreams = testSelectedStreams,
                        onSelectedStreamsChange = { testSelectedStreams = it },
                        gradeLabel = "Target Class",
                        streamLabel = "Target Stream(s) (Class 11–12)"
                    )
                }
                item { OutlinedTextField(instructions, { instructions = it }, label = { Text("Instructions") }, modifier = Modifier.fillMaxWidth()) }
                item {
                    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Add Question (${questions.size} added)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(selected = qType == "MCQ", onClick = { qType = "MCQ" }, label = { Text("MCQ") })
                                FilterChip(selected = qType == "SHORT_ANSWER", onClick = { qType = "SHORT_ANSWER" }, label = { Text("Short Ans") })
                                OutlinedTextField(qMarks, { qMarks = it }, label = { Text("Marks") }, singleLine = true, modifier = Modifier.width(80.dp))
                            }
                            OutlinedTextField(qText, { qText = it }, label = { Text("Question text") }, modifier = Modifier.fillMaxWidth())
                            if (qType == "MCQ") {
                                OutlinedTextField(optA, { optA = it }, label = { Text("Option A") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(optB, { optB = it }, label = { Text("Option B") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(optC, { optC = it }, label = { Text("Option C") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(optD, { optD = it }, label = { Text("Option D") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf("A", "B", "C", "D").forEachIndexed { idx, lbl ->
                                        FilterChip(selected = correctIdx == idx, onClick = { correctIdx = idx }, label = { Text(lbl) })
                                    }
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    if (qText.isNotBlank()) {
                                        questions = questions + OnlineTestQuestion(
                                            id = "t${questions.size + 1}",
                                            type = qType,
                                            text = qText.trim(),
                                            marks = qMarks.toDoubleOrNull()?.coerceIn(0.5, 50.0) ?: 2.0,
                                            options = listOf(optA, optB, optC, optD),
                                            correctIndex = correctIdx
                                        )
                                        qText = ""; optA = ""; optB = ""; optC = ""; optD = ""
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) { Text("+ Add Question") }
                        }
                    }
                }
                itemsIndexed(questions) { idx, q ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text("${idx + 1}. ${q.text} (${formatMarks(q.marks)}m)", modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        IconButton(onClick = { questions = questions.filterIndexed { i, _ -> i != idx } }) {
                            Icon(Icons.Rounded.DeleteOutline, "Remove question")
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = title.isNotBlank() && subject.isNotBlank() && questions.isNotEmpty(),
                onClick = {
                    val normalized = if (grade in 11..12 && !testAllStreams) {
                        AcademicStream.normalizeTargets(testSelectedStreams)
                    } else emptyList()
                    val singleOverride = when {
                        grade in 6..10 -> null
                        testAllStreams || normalized.isEmpty() -> "ALL"
                        normalized.size == 1 -> normalized.first()
                        else -> "ALL"
                    }
                    val stream = if (grade in 6..10) AcademicStream.FOUNDATION else testStream
                    onSave(
                        title, subject, instructions, board, grade, stream, "ALL",
                        durationText.toIntOrNull()?.coerceIn(5, 240) ?: 30,
                        Timestamp(Date(dueMillis)),
                        questions,
                        singleOverride,
                        normalized
                    )
                }
            ) { Text("Publish") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
