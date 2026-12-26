package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.data.LectureQuiz
import com.example.data.QuizAttempt
import com.example.data.QuizCodec
import com.example.data.QuizStatus
import com.example.data.QuizSubmitReason
import com.example.data.StudentRecord
import com.example.data.UserProfile
import com.example.ui.components.AcademyCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.AcademyTheme
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private fun Context.findActivity(): Activity? {
    var ctx = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentLectureQuizScreen(
    profile: UserProfile,
    student: StudentRecord?,
    quizzes: List<LectureQuiz>,
    attempts: List<QuizAttempt>,
    busy: Boolean,
    onStartAttempt: (LectureQuiz, (Result<QuizAttempt>) -> Unit) -> Unit,
    onSaveProgress: (attemptId: String, answers: Map<String, Int>) -> Unit,
    onSubmitAttempt: (
        attemptId: String,
        quiz: LectureQuiz,
        answers: Map<String, Int>,
        reason: QuizSubmitReason,
        onDone: (Result<QuizAttempt>) -> Unit
    ) -> Unit,
    onBack: () -> Unit
) {
    var activeQuiz by remember { mutableStateOf<LectureQuiz?>(null) }
    var activeAttempt by remember { mutableStateOf<QuizAttempt?>(null) }
    var resultPair by remember { mutableStateOf<Pair<LectureQuiz, QuizAttempt>?>(null) }
    var pendingStartQuiz by remember { mutableStateOf<LectureQuiz?>(null) }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    val matchingQuizzes = remember(quizzes, profile, student, attempts) {
        val attemptQuizIds = attempts.map { it.quizId }.toSet()
        quizzes.filter { q -> q.matchesStudent(profile, student) || q.id in attemptQuizIds }
            .sortedWith(
                compareByDescending<LectureQuiz> { it.isOpenForStudent }
                    .thenBy { it.availableUntilMillis }
            )
    }
    val attemptsByQuiz = remember(attempts) { attempts.associateBy { it.quizId } }

    // Keep live clock updated for deadline badges and auto-finalizing overdue IN_PROGRESS attempts
    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(1000L)
        }
    }

    LaunchedEffect(attempts, quizzes) {
        if (activeQuiz != null) return@LaunchedEffect
        val now = System.currentTimeMillis()
        attempts.filter { !it.isSubmitted }.forEach { att ->
            val q = quizzes.firstOrNull { it.id == att.quizId } ?: return@forEach
            val effectiveDeadline = if (q.availableUntilMillis > 0L && att.deadlineAtMillis > 0L) {
                minOf(att.deadlineAtMillis, q.availableUntilMillis)
            } else {
                maxOf(att.deadlineAtMillis, q.availableUntilMillis)
            }
            if (effectiveDeadline in 1L..now) {
                val reason = if (q.availableUntilMillis in 1L..now) {
                    QuizSubmitReason.DEADLINE_PASSED
                } else {
                    QuizSubmitReason.TIME_EXPIRED
                }
                onSubmitAttempt(att.id, q, att.parsedAnswers, reason) {}
            }
        }
    }

    val currentActiveQuiz = activeQuiz
    val currentActiveAttempt = activeAttempt
    val currentResult = resultPair

    if (currentActiveQuiz != null && currentActiveAttempt != null) {
        StudentQuizRunnerScreen(
            quiz = currentActiveQuiz,
            attempt = currentActiveAttempt,
            onSaveProgress = { ans -> onSaveProgress(currentActiveAttempt.id, ans) },
            onSubmit = { ans, reason ->
                onSubmitAttempt(currentActiveAttempt.id, currentActiveQuiz, ans, reason) { res ->
                    val finalAttempt = res.getOrNull() ?: currentActiveAttempt.copy(
                        status = "SUBMITTED",
                        answersJson = QuizCodec.encodeAnswers(ans),
                        submitReason = reason.name,
                        leftAppDetected = reason == QuizSubmitReason.LEFT_APP,
                        score = QuizCodec.grade(currentActiveQuiz.parsedQuestions, ans).score,
                        maxMarks = QuizCodec.grade(currentActiveQuiz.parsedQuestions, ans).maxMarks,
                        percentage = QuizCodec.grade(currentActiveQuiz.parsedQuestions, ans).percentage,
                        gradeLabel = QuizCodec.grade(currentActiveQuiz.parsedQuestions, ans).gradeLabel
                    )
                    activeQuiz = null
                    activeAttempt = null
                    resultPair = currentActiveQuiz to finalAttempt
                }
            }
        )
        return
    }

    if (currentResult != null) {
        StudentQuizResultScreen(
            quiz = currentResult.first,
            attempt = currentResult.second,
            onBack = { resultPair = null }
        )
        return
    }

    BackHandler(onBack = onBack)

    val availableCount = matchingQuizzes.count { q ->
        val att = attemptsByQuiz[q.id]
        q.statusEnum == QuizStatus.ACTIVE && (q.availableUntilMillis == 0L || nowMs < q.availableUntilMillis) &&
            (att == null || !att.isSubmitted)
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Lecture Quizzes", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "$availableCount open • ${attempts.count { it.isSubmitted }} completed",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("student_quiz_back_btn")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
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
                modifier = Modifier.fillMaxSize().widthIn(max = 840.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = AcademyTheme.semantic.goldContainer.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, AcademyTheme.semantic.goldAccent.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Security,
                                contentDescription = "Anti-cheat enabled",
                                tint = AcademyTheme.semantic.goldAccent,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                "Anti-Cheat Active: Once you start a quiz, leaving or minimizing the app immediately auto-submits your test.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                if (matchingQuizzes.isEmpty()) {
                    item {
                        AcademyCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(28.dp).fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Quiz, contentDescription = null, tint = AcademyTheme.semantic.goldAccent, modifier = Modifier.size(36.dp))
                                Text("No quizzes assigned right now", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    "End-of-lecture quizzes posted by your teacher will appear here automatically.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(matchingQuizzes, key = { it.id }) { quiz ->
                        val att = attemptsByQuiz[quiz.id]
                        val isExpired = quiz.availableUntilMillis > 0L && nowMs >= quiz.availableUntilMillis
                        val canTake = quiz.statusEnum == QuizStatus.ACTIVE && !isExpired && (att == null || !att.isSubmitted)
                        val isInProgress = att != null && !att.isSubmitted && !isExpired

                        val pillText = when {
                            att?.isSubmitted == true -> att.submitReasonEnum.badgeLabel
                            isInProgress -> "In Progress"
                            quiz.statusEnum == QuizStatus.CLOSED -> "Closed"
                            isExpired -> "Expired"
                            else -> "Open"
                        }
                        val pillColor = when {
                            att?.leftAppDetected == true -> AcademyTheme.semantic.danger
                            att?.isSubmitted == true -> AcademyTheme.semantic.success
                            isInProgress -> AcademyTheme.semantic.warning
                            canTake -> AcademyTheme.semantic.success
                            else -> AcademyTheme.semantic.danger
                        }
                        val pillBg = when {
                            att?.leftAppDetected == true -> AcademyTheme.semantic.dangerContainer
                            att?.isSubmitted == true -> AcademyTheme.semantic.successContainer
                            isInProgress -> AcademyTheme.semantic.warningContainer
                            canTake -> AcademyTheme.semantic.successContainer
                            else -> AcademyTheme.semantic.dangerContainer
                        }

                        AcademyCard(modifier = Modifier.fillMaxWidth().testTag("student_quiz_card_${quiz.id}")) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(quiz.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(
                                            "${quiz.subject} • By ${quiz.authorName.ifBlank { "Faculty" }}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    StatusPill(text = pillText, color = pillColor, containerColor = pillBg)
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    QuizMetaChip(Icons.Rounded.Quiz, "${quiz.questionCount} Qs • ${QuizCodec.formatMarks(quiz.totalMarks)}m")
                                    QuizMetaChip(Icons.Rounded.Timer, "${quiz.durationMinutesInt} min timer")
                                    QuizMetaChip(Icons.Rounded.Schedule, "Before ${QuizCodec.formatDeadline(quiz.availableUntil)}")
                                }

                                if (att?.isSubmitted == true) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "Score: ${QuizCodec.formatMarks(att.score)} / ${QuizCodec.formatMarks(att.maxMarks)} (${att.percentage.roundToInt()}%)",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        OutlinedButton(
                                            onClick = { resultPair = quiz to att },
                                            modifier = Modifier.heightIn(min = 48.dp).testTag("view_quiz_result_${quiz.id}")
                                        ) {
                                            Text("View Result")
                                        }
                                    }
                                } else if (canTake) {
                                    Button(
                                        onClick = {
                                            if (isInProgress && att != null) {
                                                activeQuiz = quiz
                                                activeAttempt = att
                                            } else {
                                                pendingStartQuiz = quiz
                                            }
                                        },
                                        enabled = !busy,
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("start_quiz_btn_${quiz.id}")
                                    ) {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                        Spacer(Modifier.width(6.dp))
                                        Text(if (isInProgress) "Resume Quiz" else "Start Timed Quiz")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingStartQuiz?.let { quiz ->
        val secsToDeadline = ((quiz.availableUntilMillis - System.currentTimeMillis()) / 1000L).coerceAtLeast(0L)
        val durationSecs = quiz.durationMinutesInt * 60L
        val effectiveMins = ((minOf(secsToDeadline, durationSecs)) / 60.0).let { if (it < 1) "< 1" else it.toInt().toString() }
        AlertDialog(
            onDismissRequest = { pendingStartQuiz = null },
            icon = { Icon(Icons.Rounded.Security, contentDescription = null, tint = AcademyTheme.semantic.goldAccent) },
            title = { Text("Start \"${quiz.title}\"?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("• Countdown timer: ${quiz.durationMinutesInt} minutes once started.", style = MaterialTheme.typography.bodySmall)
                    Text("• Must finish before: ${QuizCodec.formatDeadline(quiz.availableUntil)}.", style = MaterialTheme.typography.bodySmall)
                    if (secsToDeadline < durationSecs) {
                        Text(
                            "• Deadline is close — you will have about $effectiveMins min left to complete it.",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = AcademyTheme.semantic.danger
                        )
                    }
                    Text(
                        "• Anti-Cheat Lock: Leaving the app, switching apps, pressing Home, or locking your screen will IMMEDIATELY auto-submit your quiz.",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = AcademyTheme.semantic.danger
                    )
                    Text("• Single attempt only. Screenshots are blocked.", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val target = quiz
                        pendingStartQuiz = null
                        onStartAttempt(target) { res ->
                            res.onSuccess { attempt ->
                                if (attempt.isSubmitted) {
                                    resultPair = target to attempt
                                } else {
                                    activeQuiz = target
                                    activeAttempt = attempt
                                }
                            }
                        }
                    },
                    enabled = !busy,
                    modifier = Modifier.testTag("confirm_start_quiz_btn")
                ) {
                    Text("I Understand, Start")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingStartQuiz = null }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StudentQuizRunnerScreen(
    quiz: LectureQuiz,
    attempt: QuizAttempt,
    onSaveProgress: (Map<String, Int>) -> Unit,
    onSubmit: (Map<String, Int>, QuizSubmitReason) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val questions = remember(quiz.questionsJson) { quiz.parsedQuestions }
    val answers = remember(attempt.id) {
        mutableStateMapOf<String, Int>().apply { putAll(attempt.parsedAnswers) }
    }
    var currentIndex by remember { mutableIntStateOf(0) }
    var submittedFlag by remember(attempt.id) { mutableStateOf(false) }
    var showSubmitDialog by remember { mutableStateOf(false) }
    var showExitWarning by remember { mutableStateOf(false) }

    val effectiveDeadlineMs = remember(quiz.availableUntilMillis, attempt.deadlineAtMillis) {
        val qEnd = quiz.availableUntilMillis
        val aEnd = attempt.deadlineAtMillis
        when {
            qEnd > 0L && aEnd > 0L -> minOf(qEnd, aEnd)
            aEnd > 0L -> aEnd
            qEnd > 0L -> qEnd
            else -> System.currentTimeMillis() + quiz.durationMinutesInt * 60_000L
        }
    }

    var remainingSeconds by remember {
        mutableLongStateOf(((effectiveDeadlineMs - System.currentTimeMillis()) / 1000L).coerceAtLeast(0L))
    }

    val latestOnSubmit by rememberUpdatedState(onSubmit)
    val latestAnswersSnapshot = { answers.toMap() }

    fun triggerSubmit(reason: QuizSubmitReason) {
        if (submittedFlag) return
        submittedFlag = true
        latestOnSubmit(latestAnswersSnapshot(), reason)
    }

    // Block screenshots & hide content from Recents thumbnail during active quiz
    DisposableEffect(context) {
        val window = context.findActivity()?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    // Anti-cheat: IMMEDIATELY auto-submit if student leaves/minimizes/switches app
    DisposableEffect(lifecycleOwner, attempt.id) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                val changingConfig = context.findActivity()?.isChangingConfigurations == true
                if (!changingConfig && !submittedFlag) {
                    triggerSubmit(QuizSubmitReason.LEFT_APP)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Countdown timer & availability deadline enforcement
    LaunchedEffect(attempt.id, effectiveDeadlineMs) {
        while (!submittedFlag) {
            val now = System.currentTimeMillis()
            val rem = ((effectiveDeadlineMs - now) / 1000L).coerceAtLeast(0L)
            remainingSeconds = rem
            if (now >= effectiveDeadlineMs) {
                val reason = if (quiz.availableUntilMillis in 1L..now) {
                    QuizSubmitReason.DEADLINE_PASSED
                } else {
                    QuizSubmitReason.TIME_EXPIRED
                }
                triggerSubmit(reason)
                break
            }
            delay(500L)
        }
    }

    // Intercept Back button inside quiz so student can't dismiss without submitting
    BackHandler(enabled = !submittedFlag) {
        showExitWarning = true
    }

    val isUrgent = remainingSeconds <= 60L
    val currentQ = questions.getOrNull(currentIndex)
    val answeredCount = answers.size
    val progress = if (questions.isEmpty()) 0f else answeredCount.toFloat() / questions.size.toFloat()

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(quiz.title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Rounded.Security, contentDescription = null, modifier = Modifier.size(12.dp), tint = AcademyTheme.semantic.goldAccent)
                            Text("Leave-app auto-submit active", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                },
                actions = {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (isUrgent) AcademyTheme.semantic.dangerContainer else AcademyTheme.semantic.goldContainer,
                        border = BorderStroke(
                            1.dp,
                            if (isUrgent) AcademyTheme.semantic.danger else AcademyTheme.semantic.goldAccent.copy(alpha = 0.4f)
                        ),
                        modifier = Modifier.padding(end = 12.dp).testTag("quiz_countdown_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Timer,
                                contentDescription = "Time remaining",
                                tint = if (isUrgent) AcademyTheme.semantic.danger else AcademyTheme.semantic.goldAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                QuizCodec.formatCountdown(remainingSeconds),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (isUrgent) AcademyTheme.semantic.danger else AcademyTheme.semantic.goldAccent
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        "Question ${currentIndex + 1} of ${questions.size}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "$answeredCount / ${questions.size} answered",
                        style = MaterialTheme.typography.labelMedium,
                        color = AcademyTheme.semantic.goldAccent,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            }

            // Question Navigator Chips
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                questions.forEachIndexed { idx, q ->
                    val isAnswered = answers.containsKey(q.id)
                    val isCurrent = idx == currentIndex
                    Surface(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable { currentIndex = idx },
                        shape = CircleShape,
                        color = when {
                            isCurrent -> MaterialTheme.colorScheme.primary
                            isAnswered -> AcademyTheme.semantic.goldContainer
                            else -> MaterialTheme.colorScheme.surface
                        },
                        border = BorderStroke(
                            width = if (isCurrent) 2.dp else 1.dp,
                            color = if (isCurrent || isAnswered) AcademyTheme.semantic.goldAccent else AcademyTheme.semantic.cardBorder
                        )
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                "${idx + 1}",
                                fontWeight = FontWeight.Bold,
                                color = if (isCurrent) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Active Question Card
            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (currentQ != null) {
                    AcademyCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(quiz.subject.uppercase(), style = MaterialTheme.typography.labelSmall, color = AcademyTheme.semantic.goldAccent, fontWeight = FontWeight.Bold)
                                StatusPill(
                                    text = "${QuizCodec.formatMarks(currentQ.marks)} mark${if (currentQ.marks == 1.0) "" else "s"}",
                                    color = AcademyTheme.semantic.goldAccent,
                                    containerColor = AcademyTheme.semantic.goldContainer
                                )
                            }
                            Text(
                                currentQ.text,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    val labels = listOf("A", "B", "C", "D")
                    currentQ.options.forEachIndexed { optIdx, optText ->
                        if (optText.isNotBlank()) {
                            val selected = answers[currentQ.id] == optIdx
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 56.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        if (!submittedFlag) {
                                            answers[currentQ.id] = optIdx
                                            onSaveProgress(answers.toMap())
                                        }
                                    }
                                    .testTag("quiz_option_$optIdx"),
                                shape = RoundedCornerShape(16.dp),
                                color = if (selected) AcademyTheme.semantic.goldContainer else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) AcademyTheme.semantic.goldAccent else AcademyTheme.semantic.cardBorder
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (selected) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.surfaceVariant
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            labels[optIdx],
                                            fontWeight = FontWeight.Bold,
                                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    Text(
                                        optText,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Navigation Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { if (currentIndex > 0) currentIndex -= 1 },
                    enabled = currentIndex > 0,
                    modifier = Modifier.weight(1f).heightIn(min = 50.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Prev")
                }
                if (currentIndex < questions.lastIndex) {
                    Button(
                        onClick = { currentIndex += 1 },
                        modifier = Modifier.weight(1f).heightIn(min = 50.dp)
                    ) {
                        Text("Next")
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                } else {
                    Button(
                        onClick = { showSubmitDialog = true },
                        modifier = Modifier.weight(1f).heightIn(min = 50.dp).testTag("quiz_submit_btn")
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Submit Quiz")
                    }
                }
            }
            if (currentIndex < questions.lastIndex) {
                OutlinedButton(
                    onClick = { showSubmitDialog = true },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Text("Finish & Submit ($answeredCount/${questions.size} answered)")
                }
            }
        }
    }

    if (showSubmitDialog) {
        val unanswered = (questions.size - answeredCount).coerceAtLeast(0)
        AlertDialog(
            onDismissRequest = { showSubmitDialog = false },
            title = { Text("Submit Quiz Now?") },
            text = {
                Text(
                    if (unanswered > 0) "You have $unanswered unanswered question${if (unanswered == 1) "" else "s"}. Once submitted, your score is locked."
                    else "All questions answered! Submit and view your score?"
                )
            },
            confirmButton = {
                Button(onClick = {
                    showSubmitDialog = false
                    triggerSubmit(QuizSubmitReason.MANUAL)
                }) { Text("Submit") }
            },
            dismissButton = {
                TextButton(onClick = { showSubmitDialog = false }) { Text("Keep Working") }
            }
        )
    }

    if (showExitWarning) {
        AlertDialog(
            onDismissRequest = { showExitWarning = false },
            icon = { Icon(Icons.Rounded.Warning, contentDescription = null, tint = AcademyTheme.semantic.danger) },
            title = { Text("Cannot Exit Mid-Quiz") },
            text = {
                Text("This quiz is locked to prevent cheating. Pressing Home or leaving the app will auto-submit your test immediately. Do you want to stay or submit now?")
            },
            confirmButton = {
                Button(onClick = { showExitWarning = false }) { Text("Stay in Quiz") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showExitWarning = false
                    triggerSubmit(QuizSubmitReason.MANUAL)
                }) { Text("Submit & Exit", color = AcademyTheme.semantic.danger) }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StudentQuizResultScreen(
    quiz: LectureQuiz,
    attempt: QuizAttempt,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val questions = remember(quiz.questionsJson) { quiz.parsedQuestions }
    val answers = remember(attempt.answersJson) { attempt.parsedAnswers }
    val reason = attempt.submitReasonEnum
    val isAlertReason = reason == QuizSubmitReason.LEFT_APP || reason == QuizSubmitReason.TIME_EXPIRED || reason == QuizSubmitReason.DEADLINE_PASSED

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Quiz Result", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") }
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
                AcademyCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(20.dp).fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(quiz.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "${QuizCodec.formatMarks(attempt.score)} / ${QuizCodec.formatMarks(attempt.maxMarks)}",
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        StatusPill(
                            text = "${attempt.percentage.roundToInt()}% • ${attempt.gradeLabel}",
                            color = AcademyTheme.semantic.goldAccent,
                            containerColor = AcademyTheme.semantic.goldContainer
                        )
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (reason == QuizSubmitReason.LEFT_APP) AcademyTheme.semantic.dangerContainer
                    else if (isAlertReason) AcademyTheme.semantic.warningContainer
                    else AcademyTheme.semantic.successContainer,
                    border = BorderStroke(
                        1.dp,
                        (if (reason == QuizSubmitReason.LEFT_APP) AcademyTheme.semantic.danger else if (isAlertReason) AcademyTheme.semantic.warning else AcademyTheme.semantic.success).copy(alpha = 0.25f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            if (isAlertReason) Icons.Rounded.Warning else Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = if (reason == QuizSubmitReason.LEFT_APP) AcademyTheme.semantic.danger
                            else if (isAlertReason) AcademyTheme.semantic.warning
                            else AcademyTheme.semantic.success
                        )
                        Column {
                            Text(
                                reason.label,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (reason == QuizSubmitReason.LEFT_APP) AcademyTheme.semantic.danger
                                else if (isAlertReason) AcademyTheme.semantic.warning
                                else AcademyTheme.semantic.success
                            )
                            if (reason == QuizSubmitReason.LEFT_APP) {
                                Text(
                                    "Your quiz was locked and submitted automatically when you left the app. Ask your teacher if this was an emergency.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            item {
                Text("Answer Review", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }

            items(questions.withIndex().toList(), key = { it.value.id }) { (idx, q) ->
                val picked = answers[q.id]
                val isCorrect = picked == q.correctIndex
                val labels = listOf("A", "B", "C", "D")
                AcademyCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Q${idx + 1} • ${QuizCodec.formatMarks(q.marks)}m", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            Icon(
                                if (isCorrect) Icons.Rounded.CheckCircle else Icons.Rounded.Cancel,
                                contentDescription = if (isCorrect) "Correct" else "Incorrect",
                                tint = if (isCorrect) AcademyTheme.semantic.success else AcademyTheme.semantic.danger,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(q.text, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            "Your answer: ${if (picked != null) "${labels[picked]}. ${q.options.getOrNull(picked).orEmpty()}" else "Not answered"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isCorrect) AcademyTheme.semantic.success else AcademyTheme.semantic.danger
                        )
                        if (!isCorrect) {
                            Text(
                                "Correct answer: ${labels[q.correctIndex]}. ${q.options.getOrNull(q.correctIndex).orEmpty()}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = AcademyTheme.semantic.goldAccent
                            )
                        }
                    }
                }
            }

            item {
                Button(
                    onClick = onBack,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp)
                ) {
                    Text("Back to Lecture Quizzes")
                }
            }
        }
    }
}
