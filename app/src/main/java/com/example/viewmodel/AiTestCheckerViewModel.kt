package com.example.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.StudentRecord
import com.example.util.AiAttachment
import com.example.util.MediaFileHelper
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import kotlin.math.roundToInt

private const val TAG = "AiTestCheckerVM"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val CHECKER_TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val CHECKER_NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val CHECKER_TRANSIENT_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

enum class CheckingStrictness(val label: String, val rubricNote: String) {
    LENIENT(
        "Lenient",
        "Award generous step-marking whenever the student shows the right concept or formula, even with minor arithmetic or wording slips."
    ),
    STANDARD(
        "Standard",
        "Follow fair CBSE/GSEB school marking: award proportional step marks, deduct small penalties for calculation, unit, or sign mistakes."
    ),
    STRICT_BOARD(
        "Strict Board",
        "Follow strict Board Exam marking: require correct final answer, SI units, stated formulas, balanced equations, and neat step justification."
    )
}

enum class GradedQuestionStatus(val label: String) {
    CORRECT("Correct"),
    PARTIAL("Partial"),
    WRONG("Wrong"),
    BLANK("Blank");

    companion object {
        fun fromRaw(raw: String): GradedQuestionStatus = when (raw.trim().uppercase()) {
            "CORRECT" -> CORRECT
            "PARTIAL" -> PARTIAL
            "BLANK", "UNATTEMPTED", "SKIPPED" -> BLANK
            else -> WRONG
        }
    }
}

data class GradedQuestionItem(
    val qNo: String,
    val questionSnippet: String,
    val studentAnswerSummary: String,
    val status: GradedQuestionStatus,
    val marksAwarded: Double,
    val maxMarks: Double,
    val feedback: String
)

data class CheckedPaperReport(
    val detectedStudentName: String,
    val totalObtained: Double,
    val totalMax: Double,
    val overallGrade: String,
    val overallSummary: String,
    val strengths: List<String>,
    val improvements: List<String>,
    val questions: List<GradedQuestionItem>
) {
    val percentage: Double
        get() = if (totalMax > 0.0) ((totalObtained / totalMax) * 100.0).coerceIn(0.0, 100.0) else 0.0
}

sealed interface TestCheckUiState {
    data object Idle : TestCheckUiState
    data class Loading(val stepLabel: String) : TestCheckUiState
    data class Ready(val report: CheckedPaperReport) : TestCheckUiState
    data class Error(val message: String) : TestCheckUiState
}

private const val PAPER_CHECKER_SYSTEM_INSTRUCTION = """
You are an expert senior school examiner for MIT Sir's Anadkat Academy (Ahmedabad, Classes 6–12 across CBSE, ICSE/ISC, GSEB, and IB boards).

TASK:
Carefully examine the attached student answer sheet images/PDF (handwritten or typed) and evaluate every question accurately and fairly.
If a Question Paper or Answer Key (image, PDF, or text) is provided, grade strictly against it.
If no Answer Key is provided, infer each question and its standard textbook/board solution from the student's sheet and evaluate mathematically and conceptually.

GRADING RULES:
1. Read handwriting carefully! Check every step, sign, unit, formula, diagram label, and final value.
2. NEVER invent questions that aren't visible on the sheet unless an attached Question Paper clearly lists unattempted questions (mark those BLANK with 0 marks).
3. Ensure marksAwarded is between 0 and maxMarks for every question, and totalObtained equals the sum of marksAwarded across all listed questions.
4. If the teacher supplied an expected Total Marks value, ensure totalMax matches it closely.
5. Keep feedback crisp, constructive, and specific to what the student wrote (e.g., "Correct formula, but sign error in step 2: -4 became +4").
6. Write clean Unicode math (x², √, ±, ×, ÷, π, Δ, θ, °, ≤, ≥, ≠) — NO LaTeX backslashes or dollar signs.
7. Be honest when handwriting is blurry or partially cropped: note that clearly in that question's feedback so the teacher can verify.
8. Extract the student's name if written on top of the paper; otherwise return an empty string.
"""

class AiTestCheckerViewModel : ViewModel() {

    private val reportSchema = Schema.obj(
        properties = mapOf(
            "detectedStudentName" to Schema.string(
                description = "Student name written on the paper header, or empty string if not visible"
            ),
            "totalObtained" to Schema.double(description = "Total marks awarded (sum of question marks)"),
            "totalMax" to Schema.double(description = "Total maximum marks for the test"),
            "overallGrade" to Schema.string(description = "Short letter grade such as A1, A2, B1, B2, C, D, or E"),
            "overallSummary" to Schema.string(description = "Concise 2-3 sentence teacher-ready summary of performance"),
            "strengths" to Schema.array(
                items = Schema.string(),
                description = "2 to 4 concise bullet points on what the student did well"
            ),
            "improvements" to Schema.array(
                items = Schema.string(),
                description = "2 to 4 concise bullet points on mistakes to fix or revise"
            ),
            "questions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "qNo" to Schema.string(description = "Question label, e.g., Q1, Q2(a)"),
                        "questionSnippet" to Schema.string(description = "Short topic or prompt summary"),
                        "studentAnswerSummary" to Schema.string(description = "Brief transcription of what the student wrote"),
                        "status" to Schema.enumeration(
                            values = listOf("CORRECT", "PARTIAL", "WRONG", "BLANK"),
                            description = "Result classification"
                        ),
                        "marksAwarded" to Schema.double(description = "Marks awarded for this question"),
                        "maxMarks" to Schema.double(description = "Maximum marks for this question"),
                        "feedback" to Schema.string(description = "Specific reason marks were given or deducted")
                    )
                ),
                description = "Question-by-question grading breakdown in order"
            )
        )
    )

    private fun createCheckerModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = reportSchema
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content {
                text(PAPER_CHECKER_SYSTEM_INSTRUCTION.trimIndent())
            }
        )

    private val primaryModel by lazy {
        createCheckerModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createCheckerModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private val _uiState = MutableStateFlow<TestCheckUiState>(TestCheckUiState.Idle)
    val uiState: StateFlow<TestCheckUiState> = _uiState.asStateFlow()

    private val _answerSheets = MutableStateFlow<List<AiAttachment>>(emptyList())
    val answerSheets: StateFlow<List<AiAttachment>> = _answerSheets.asStateFlow()

    private val _referenceKeyFiles = MutableStateFlow<List<AiAttachment>>(emptyList())
    val referenceKeyFiles: StateFlow<List<AiAttachment>> = _referenceKeyFiles.asStateFlow()

    private val _attachmentError = MutableStateFlow<String?>(null)
    val attachmentError: StateFlow<String?> = _attachmentError.asStateFlow()

    private val _attaching = MutableStateFlow(false)
    val attaching: StateFlow<Boolean> = _attaching.asStateFlow()

    fun clearAttachmentError() {
        _attachmentError.value = null
    }

    fun addAnswerImages(context: Context, uris: List<Uri>) {
        if (uris.isEmpty()) return
        val remaining = (6 - _answerSheets.value.size).coerceAtLeast(0)
        if (remaining == 0) {
            _attachmentError.value = "You can attach up to 6 answer-sheet pages per check."
            return
        }
        viewModelScope.launch {
            _attaching.value = true
            val added = mutableListOf<AiAttachment>()
            var lastErr: String? = null
            uris.take(remaining).forEachIndexed { idx, uri ->
                MediaFileHelper.prepareAiImageFromUri(context, uri, "answer_page_${_answerSheets.value.size + idx + 1}.jpg")
                    .onSuccess { added.add(it) }
                    .onFailure { lastErr = it.localizedMessage ?: "Could not load photo." }
            }
            if (added.isNotEmpty()) {
                _answerSheets.value = (_answerSheets.value + added).take(6)
            }
            _attachmentError.value = lastErr
            _attaching.value = false
        }
    }

    fun addAnswerPdf(context: Context, uri: Uri) {
        if (_answerSheets.value.size >= 6) {
            _attachmentError.value = "Maximum 6 attachments per paper check."
            return
        }
        viewModelScope.launch {
            _attaching.value = true
            MediaFileHelper.prepareAiPdfFromUri(context, uri)
                .onSuccess { att -> _answerSheets.value = (_answerSheets.value + att).take(6) }
                .onFailure { _attachmentError.value = it.localizedMessage ?: "Could not load PDF." }
            _attaching.value = false
        }
    }

    fun removeAnswerSheet(index: Int) {
        val current = _answerSheets.value.toMutableList()
        if (index in current.indices) {
            current.removeAt(index)
            _answerSheets.value = current
        }
    }

    fun addReferenceImage(context: Context, uri: Uri) {
        if (_referenceKeyFiles.value.size >= 3) {
            _attachmentError.value = "Up to 3 question paper / answer key files allowed."
            return
        }
        viewModelScope.launch {
            _attaching.value = true
            MediaFileHelper.prepareAiImageFromUri(context, uri, "answer_key_${_referenceKeyFiles.value.size + 1}.jpg")
                .onSuccess { att -> _referenceKeyFiles.value = (_referenceKeyFiles.value + att).take(3) }
                .onFailure { _attachmentError.value = it.localizedMessage ?: "Could not load image." }
            _attaching.value = false
        }
    }

    fun addReferencePdf(context: Context, uri: Uri) {
        if (_referenceKeyFiles.value.size >= 3) {
            _attachmentError.value = "Up to 3 question paper / answer key files allowed."
            return
        }
        viewModelScope.launch {
            _attaching.value = true
            MediaFileHelper.prepareAiPdfFromUri(context, uri)
                .onSuccess { att -> _referenceKeyFiles.value = (_referenceKeyFiles.value + att).take(3) }
                .onFailure { _attachmentError.value = it.localizedMessage ?: "Could not load PDF." }
            _attaching.value = false
        }
    }

    fun removeReferenceFile(index: Int) {
        val current = _referenceKeyFiles.value.toMutableList()
        if (index in current.indices) {
            current.removeAt(index)
            _referenceKeyFiles.value = current
        }
    }

    fun checkNextPaper() {
        _answerSheets.value = emptyList()
        _uiState.value = TestCheckUiState.Idle
        _attachmentError.value = null
    }

    fun resetError() {
        if (_uiState.value is TestCheckUiState.Error) {
            _uiState.value = TestCheckUiState.Idle
        }
    }

    private fun computeGrade(percentage: Double): String = when {
        percentage >= 91.0 -> "A1"
        percentage >= 81.0 -> "A2"
        percentage >= 71.0 -> "B1"
        percentage >= 61.0 -> "B2"
        percentage >= 51.0 -> "C1"
        percentage >= 41.0 -> "C2"
        percentage >= 33.0 -> "D"
        else -> "E"
    }

    fun adjustQuestionMarks(index: Int, delta: Double) {
        val current = (_uiState.value as? TestCheckUiState.Ready)?.report ?: return
        if (index !in current.questions.indices) return
        val updatedQuestions = current.questions.toMutableList()
        val item = updatedQuestions[index]
        val newMarks = (((item.marksAwarded + delta) * 2.0).roundToInt() / 2.0).coerceIn(0.0, item.maxMarks.coerceAtLeast(0.5))
        val newStatus = when {
            newMarks >= item.maxMarks && item.maxMarks > 0.0 -> GradedQuestionStatus.CORRECT
            newMarks > 0.0 -> GradedQuestionStatus.PARTIAL
            item.status == GradedQuestionStatus.BLANK && newMarks == 0.0 -> GradedQuestionStatus.BLANK
            else -> GradedQuestionStatus.WRONG
        }
        updatedQuestions[index] = item.copy(marksAwarded = newMarks, status = newStatus)
        val newTotal = ((updatedQuestions.sumOf { it.marksAwarded } * 2.0).roundToInt()) / 2.0
        val newMax = current.totalMax.coerceAtLeast(updatedQuestions.sumOf { it.maxMarks }).coerceAtLeast(newTotal)
        val pct = if (newMax > 0.0) (newTotal / newMax) * 100.0 else 0.0
        _uiState.value = TestCheckUiState.Ready(
            current.copy(
                questions = updatedQuestions,
                totalObtained = newTotal,
                totalMax = newMax,
                overallGrade = computeGrade(pct)
            )
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || CHECKER_NON_TRANSIENT_HTTP_REGEX.containsMatchIn(message)) {
                return false
            }
            return CHECKER_TRANSIENT_HTTP_REGEX.containsMatchIn(message) ||
                CHECKER_TRANSIENT_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        _uiState.value = TestCheckUiState.Loading("Switching to fast backup model…")
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    fun checkPaper(
        subject: String,
        testTitle: String,
        expectedMaxMarks: Double?,
        strictness: CheckingStrictness,
        answerKeyNotes: String,
        selectedStudent: StudentRecord?
    ) {
        val sheets = _answerSheets.value
        if (sheets.isEmpty()) {
            _attachmentError.value = "Please attach at least 1 photo or PDF of the student's answer sheet."
            return
        }
        val refs = _referenceKeyFiles.value
        val totalPayloadBytes = (sheets + refs).sumOf { it.sizeBytes }
        if (totalPayloadBytes > 18_000_000L) {
            _attachmentError.value = "Combined attachments exceed 18 MB. Please remove a file or use smaller images."
            return
        }

        viewModelScope.launch {
            _uiState.value = TestCheckUiState.Loading("Reading handwritten answers & checking steps…")
            try {
                val prompt = content {
                    val header = buildString {
                        appendLine("Test Title: ${testTitle.ifBlank { "Class Test" }}")
                        appendLine("Subject: ${subject.ifBlank { "General" }}")
                        if (selectedStudent != null) {
                            appendLine("Expected Student: ${selectedStudent.fullName} (Class ${selectedStudent.gradeInt} ${selectedStudent.boardEnum.shortLabel})")
                        }
                        if (expectedMaxMarks != null && expectedMaxMarks > 0.0) {
                            appendLine("Expected Total Max Marks: ${formatMarks(expectedMaxMarks)}")
                        }
                        appendLine("Checking Strictness: ${strictness.label} — ${strictness.rubricNote}")
                        if (answerKeyNotes.isNotBlank()) {
                            appendLine()
                            appendLine("Teacher's Answer Key / Marking Scheme Notes:")
                            appendLine(answerKeyNotes.trim())
                        }
                    }
                    text(header)

                    if (refs.isNotEmpty()) {
                        text("Attached Question Paper / Answer Key reference (${refs.size} file(s)):")
                        refs.forEachIndexed { idx, att ->
                            text("Reference ${idx + 1}: ${att.fileName}")
                            att.bitmap?.let { image(it) }
                            att.pdfBytes?.let { inlineData(it, "application/pdf") }
                        }
                    }

                    text("Attached Student Answer Sheet (${sheets.size} page(s)) to check and grade:")
                    sheets.forEachIndexed { idx, att ->
                        text("Answer Sheet Page ${idx + 1}: ${att.fileName}")
                        att.bitmap?.let { image(it) }
                        att.pdfBytes?.let { inlineData(it, "application/pdf") }
                    }
                    text("Grade every question carefully and return the structured JSON report.")
                }

                val jsonText = runWithFallback { model ->
                    val buffer = StringBuilder()
                    model.generateContentStream(prompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            buffer.append(delta)
                            if (buffer.length > 60) {
                                _uiState.value = TestCheckUiState.Loading("Compiling marks & question feedback…")
                            }
                        }
                    }
                    buffer.toString()
                }

                if (jsonText.isBlank()) {
                    _uiState.value = TestCheckUiState.Error("AI returned an empty grading report. Please retry with clearer photos.")
                    return@launch
                }

                val report = parseReport(jsonText, expectedMaxMarks)
                _uiState.value = TestCheckUiState.Ready(report)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI paper checking timed out after fallback", e)
                _uiState.value = TestCheckUiState.Error(
                    "Checking timed out. Try checking fewer pages at once (2–4 clear photos work fastest)."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI paper checking failed", e)
                _uiState.value = TestCheckUiState.Error(
                    e.localizedMessage ?: "Failed to check the test paper. Please verify your connection and retry."
                )
            }
        }
    }

    private fun parseReport(rawJson: String, expectedMaxMarks: Double?): CheckedPaperReport {
        val obj = JSONObject(rawJson)
        val qArr = obj.optJSONArray("questions")
        val questions = buildList {
            if (qArr != null) {
                for (i in 0 until qArr.length()) {
                    val q = qArr.optJSONObject(i) ?: continue
                    val maxM = q.optDouble("maxMarks", 0.0).coerceAtLeast(0.0)
                    val gotM = q.optDouble("marksAwarded", 0.0).coerceIn(0.0, if (maxM > 0.0) maxM else 100.0)
                    add(
                        GradedQuestionItem(
                            qNo = q.optString("qNo").ifBlank { "Q${i + 1}" },
                            questionSnippet = q.optString("questionSnippet"),
                            studentAnswerSummary = q.optString("studentAnswerSummary"),
                            status = GradedQuestionStatus.fromRaw(q.optString("status")),
                            marksAwarded = ((gotM * 2.0).roundToInt()) / 2.0,
                            maxMarks = ((maxM * 2.0).roundToInt()) / 2.0,
                            feedback = q.optString("feedback")
                        )
                    )
                }
            }
        }

        val strengths = buildList {
            val arr = obj.optJSONArray("strengths")
            if (arr != null) for (i in 0 until arr.length()) arr.optString(i).takeIf { it.isNotBlank() }?.let(::add)
        }
        val improvements = buildList {
            val arr = obj.optJSONArray("improvements")
            if (arr != null) for (i in 0 until arr.length()) arr.optString(i).takeIf { it.isNotBlank() }?.let(::add)
        }

        val sumGot = if (questions.isNotEmpty()) questions.sumOf { it.marksAwarded } else obj.optDouble("totalObtained", 0.0)
        val sumMax = if (questions.isNotEmpty()) questions.sumOf { it.maxMarks } else obj.optDouble("totalMax", 0.0)
        val totalMax = when {
            expectedMaxMarks != null && expectedMaxMarks > 0.0 -> expectedMaxMarks
            sumMax > 0.0 -> sumMax
            else -> obj.optDouble("totalMax", 0.0).coerceAtLeast(sumGot)
        }
        val safeObtained = sumGot.coerceIn(0.0, if (totalMax > 0.0) totalMax else sumGot)
        val pct = if (totalMax > 0.0) (safeObtained / totalMax) * 100.0 else 0.0

        return CheckedPaperReport(
            detectedStudentName = obj.optString("detectedStudentName").trim(),
            totalObtained = ((safeObtained * 2.0).roundToInt()) / 2.0,
            totalMax = ((totalMax * 2.0).roundToInt()) / 2.0,
            overallGrade = obj.optString("overallGrade").ifBlank { computeGrade(pct) },
            overallSummary = obj.optString("overallSummary").ifBlank { "Checked successfully." },
            strengths = strengths,
            improvements = improvements,
            questions = questions
        )
    }

    fun buildShareSummary(
        report: CheckedPaperReport,
        testTitle: String,
        subject: String,
        studentName: String
    ): String = buildString {
        appendLine("MIT Sir's Anadkat Academy — AI Checked Paper")
        appendLine("Test: ${testTitle.ifBlank { "Class Test" }} ($subject)")
        val displayStudent = studentName.ifBlank { report.detectedStudentName }
        if (displayStudent.isNotBlank()) appendLine("Student: $displayStudent")
        appendLine("Score: ${formatMarks(report.totalObtained)} / ${formatMarks(report.totalMax)} (${report.percentage.roundToInt()}% • Grade ${report.overallGrade})")
        appendLine()
        appendLine("Summary: ${report.overallSummary}")
        if (report.questions.isNotEmpty()) {
            appendLine()
            appendLine("Question Breakdown:")
            report.questions.forEach { q ->
                appendLine("• ${q.qNo} [${q.status.label}] ${formatMarks(q.marksAwarded)}/${formatMarks(q.maxMarks)}: ${q.feedback}")
            }
        }
        if (report.improvements.isNotEmpty()) {
            appendLine()
            appendLine("Focus Areas:")
            report.improvements.forEach { appendLine("- $it") }
        }
    }.trim()
}

fun formatMarks(value: Double): String {
    val rounded = ((value * 2.0).roundToInt()) / 2.0
    return if (rounded % 1.0 == 0.0) rounded.toInt().toString() else String.format(java.util.Locale.US, "%.1f", rounded)
}
