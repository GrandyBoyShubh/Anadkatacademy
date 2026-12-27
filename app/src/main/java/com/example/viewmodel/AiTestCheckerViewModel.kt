package com.example.viewmodel

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.util.Log
import androidx.core.content.FileProvider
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import kotlin.math.roundToInt

private const val TAG = "AiTestCheckerVM"
private const val PRIMARY_TIMEOUT_MS = 30_000L
private const val FALLBACK_TIMEOUT_MS = 40_000L

const val AI_CHECKER_HEADER = "Mit Sir's paper checking by AI"
const val AI_CHECKER_DISCLAIMER =
    "AI can make mistakes. You can always cross check your sheet with subject teacher and/or at reception if you have any query in checking by AI bot."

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
        "Follow fair board-style step marking: award proportional step marks, deduct appropriate penalties for calculation, unit, concept, or sign mistakes."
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

data class PracticeQuestionWithAnswer(
    val question: String,
    val finalAnswer: String
)

data class GradedQuestionItem(
    val qNo: String,
    val questionSnippet: String,
    val studentAnswerSummary: String,
    val status: GradedQuestionStatus,
    val marksAwarded: Double,
    val maxMarks: Double,
    val feedback: String,
    val section: String = "",
    val subPart: String = "",
    val marksCut: Double = (maxMarks - marksAwarded).coerceAtLeast(0.0),
    val deductionReason: String = "",
    val redInkMistakes: List<String> = emptyList(),
    val modelAnswer: String = "",
    val practiceQuestions: List<PracticeQuestionWithAnswer> = emptyList()
) {
    val displayLabel: String
        get() = buildString {
            if (section.isNotBlank()) append("$section • ")
            append(qNo.ifBlank { "Q" })
            if (subPart.isNotBlank() && !qNo.contains(subPart, ignoreCase = true)) {
                append(" $subPart")
            }
        }.trim()
}

data class CheckedPaperReport(
    val detectedStudentName: String,
    val totalObtained: Double,
    val totalMax: Double,
    val overallGrade: String,
    val overallSummary: String,
    val strengths: List<String>,
    val improvements: List<String>,
    val questions: List<GradedQuestionItem>,
    val boardUsed: String = "",
    val headerTitle: String = AI_CHECKER_HEADER,
    val disclaimer: String = AI_CHECKER_DISCLAIMER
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
You are an expert senior board examiner for MIT Sir's Anadkat Academy (Ahmedabad, Classes 6–12 across CBSE, ICSE/ISC, GSEB, and IB boards).

HEADER & DISCLAIMER:
- Top header title MUST be exactly: "Mit Sir's paper checking by AI"
- Small disclaimer right below MUST be exactly: "AI can make mistakes. You can always cross check your sheet with subject teacher and/or at reception if you have any query in checking by AI bot."

INPUT ORDER:
- The FIRST attached PDF/file(s) labeled as QUESTION PAPER are the official Question Paper (and optional Answer Key).
- The REST of the attached PDF/image file(s) labeled as ANSWER SHEET are the student's Answer Sheet(s).
- Evaluate strictly as per the STUDENT'S BOARD marking scheme (CBSE, ICSE/ISC, GSEB, or IB).

GRADING & PRESENTATION RULES:
1. Present a neat and clean question-wise full report. ALWAYS include exact Section name (e.g., "Section A"), Question number (e.g., "Q3"), and Sub-part label (e.g., "(a)", "(ii)") accurately to avoid any checking mistake.
2. Read handwriting carefully! Check every step, sign, SI unit, formula, balanced equation, diagram label, and final answer.
3. Mark mistakes clearly in red-ink style notes ("redInkMistakes"): quote or point to the exact wrong step/line and state the mistake clearly.
4. Show clearly WHERE and HOW MUCH marks were cut and WHY ("marksCut" and "deductionReason").
5. Provide a neat board-standard "modelAnswer" showing how to write the complete full-mark answer.
6. For EVERY question done WRONG, PARTIAL, or BLANK/NOT ATTEMPTED, write EXACTLY 3 targeted practice questions WITH their final answers ("practiceQuestions": [{ "question": "...", "finalAnswer": "..." }]). For CORRECT questions, return an empty practiceQuestions list.
7. NEVER invent questions not visible on the sheet unless an attached Question Paper clearly lists unattempted questions (mark those BLANK with marksAwarded = 0 and marksCut = maxMarks).
8. Ensure marksAwarded is between 0 and maxMarks, marksCut = maxMarks - marksAwarded, and totalObtained equals the sum of marksAwarded across all listed questions.
9. If an expected Total Marks value is provided, ensure totalMax matches it closely.
10. Write clean Unicode math (x², √, ±, ×, ÷, π, Δ, θ, °, ≤, ≥, ≠) — NO LaTeX backslashes or dollar signs.
11. Keep each field crisp and neat so long papers fit comfortably inside the output limit.
12. Be honest when handwriting is blurry or cropped: note that clearly so the teacher or reception can cross check.
13. Extract the student's name if written on top of the paper; otherwise return an empty string.
"""

class AiTestCheckerViewModel : ViewModel() {

    private val reportSchema = Schema.obj(
        properties = mapOf(
            "headerTitle" to Schema.string(description = "Must be exactly: Mit Sir's paper checking by AI"),
            "disclaimer" to Schema.string(description = "Exact disclaimer sentence"),
            "boardUsed" to Schema.string(description = "Board rubric used, e.g., CBSE, ICSE/ISC, GSEB, IB"),
            "detectedStudentName" to Schema.string(
                description = "Student name written on the paper header, or empty string if not visible"
            ),
            "totalObtained" to Schema.double(description = "Total marks awarded (sum of question marks)"),
            "totalMax" to Schema.double(description = "Total maximum marks for the test"),
            "overallGrade" to Schema.string(description = "Short letter grade such as A1, A2, B1, B2, C, D, or E"),
            "overallSummary" to Schema.string(description = "Concise 2-3 sentence summary of performance"),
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
                        "section" to Schema.string(description = "Section name, e.g., Section A (empty if none)"),
                        "qNo" to Schema.string(description = "Question number, e.g., Q1, Q2"),
                        "subPart" to Schema.string(description = "Sub-part label, e.g., (a), (ii) (empty if none)"),
                        "questionSnippet" to Schema.string(description = "Short topic or question summary"),
                        "studentAnswerSummary" to Schema.string(description = "Brief transcription of what the student wrote"),
                        "status" to Schema.enumeration(
                            values = listOf("CORRECT", "PARTIAL", "WRONG", "BLANK"),
                            description = "Result classification"
                        ),
                        "marksAwarded" to Schema.double(description = "Marks awarded for this question"),
                        "maxMarks" to Schema.double(description = "Maximum marks for this question"),
                        "marksCut" to Schema.double(description = "Marks deducted (maxMarks - marksAwarded)"),
                        "deductionReason" to Schema.string(description = "Where and how much marks were cut and why"),
                        "redInkMistakes" to Schema.array(
                            items = Schema.string(),
                            description = "Specific red-ink mistake annotations pointing to wrong steps/lines"
                        ),
                        "modelAnswer" to Schema.string(description = "Proper board-style model answer for full marks"),
                        "feedback" to Schema.string(description = "Constructive examiner remark"),
                        "practiceQuestions" to Schema.array(
                            items = Schema.obj(
                                properties = mapOf(
                                    "question" to Schema.string(description = "Practice question text"),
                                    "finalAnswer" to Schema.string(description = "Concise final answer")
                                )
                            ),
                            description = "EXACTLY 3 practice questions with final answers for WRONG, PARTIAL, or BLANK; empty for CORRECT"
                        )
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
            MediaFileHelper.prepareAiImageFromUri(context, uri, "question_paper_${_referenceKeyFiles.value.size + 1}.jpg")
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
        val newCut = (item.maxMarks - newMarks).coerceAtLeast(0.0)
        val newStatus = when {
            newMarks >= item.maxMarks && item.maxMarks > 0.0 -> GradedQuestionStatus.CORRECT
            newMarks > 0.0 -> GradedQuestionStatus.PARTIAL
            item.status == GradedQuestionStatus.BLANK && newMarks == 0.0 -> GradedQuestionStatus.BLANK
            else -> GradedQuestionStatus.WRONG
        }
        updatedQuestions[index] = item.copy(marksAwarded = newMarks, marksCut = newCut, status = newStatus)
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
        selectedStudent: StudentRecord?,
        boardLabel: String = "",
        studentSelfCheckMode: Boolean = false
    ) {
        val sheets = _answerSheets.value
        if (sheets.isEmpty()) {
            _attachmentError.value = "Please attach at least 1 photo or PDF of the answer sheet."
            return
        }
        val refs = _referenceKeyFiles.value
        val totalPayloadBytes = (sheets + refs).sumOf { it.sizeBytes }
        if (totalPayloadBytes > 18_000_000L) {
            _attachmentError.value = "Combined attachments exceed 18 MB. Please remove a file or use smaller images."
            return
        }

        val resolvedBoard = selectedStudent?.let { "${it.boardEnum.shortLabel} Class ${it.gradeInt}" }
            ?: boardLabel.ifBlank { "CBSE" }

        viewModelScope.launch {
            _uiState.value = TestCheckUiState.Loading("Reading question paper & checking answers…")
            try {
                val prompt = content {
                    val header = buildString {
                        appendLine("Header to output: $AI_CHECKER_HEADER")
                        appendLine("Disclaimer to output: $AI_CHECKER_DISCLAIMER")
                        appendLine("Mode: ${if (studentSelfCheckMode) "Student Practice Self-Check (DOES NOT change official marks)" else "Teacher Evaluation"}")
                        appendLine("Test Title: ${testTitle.ifBlank { "Class Test" }}")
                        appendLine("Subject: ${subject.ifBlank { "General" }}")
                        appendLine("Student's Board: $resolvedBoard")
                        if (selectedStudent != null) {
                            appendLine("Expected Student: ${selectedStudent.fullName} (Class ${selectedStudent.gradeInt} ${selectedStudent.boardEnum.shortLabel})")
                        }
                        if (expectedMaxMarks != null && expectedMaxMarks > 0.0) {
                            appendLine("Expected Total Max Marks: ${formatMarks(expectedMaxMarks)}")
                        }
                        appendLine("Checking Strictness: ${strictness.label} — ${strictness.rubricNote}")
                        if (answerKeyNotes.isNotBlank()) {
                            appendLine()
                            appendLine("Answer Key / Marking Scheme Notes:")
                            appendLine(answerKeyNotes.trim())
                        }
                        appendLine()
                        if (refs.isNotEmpty()) {
                            appendLine("INPUT ORDER: First ${refs.size} file(s) are the QUESTION PAPER. The rest (${sheets.size} file(s)) are the STUDENT'S ANSWER SHEET.")
                        } else {
                            appendLine("INPUT ORDER: No separate Question Paper attached. Infer questions clearly from the ${sheets.size} ANSWER SHEET file(s).")
                        }
                    }
                    text(header)

                    if (refs.isNotEmpty()) {
                        refs.forEachIndexed { idx, att ->
                            text("QUESTION PAPER File ${idx + 1}: ${att.fileName}")
                            att.bitmap?.let { image(it) }
                            att.pdfBytes?.let { inlineData(it, "application/pdf") }
                        }
                    }

                    sheets.forEachIndexed { idx, att ->
                        text("ANSWER SHEET File ${idx + 1}: ${att.fileName}")
                        att.bitmap?.let { image(it) }
                        att.pdfBytes?.let { inlineData(it, "application/pdf") }
                    }
                    text(
                        "Grade every question as per the student's board with exact Section, Q No, and Sub-part labels. " +
                            "Show red-ink mistakes, where & how much marks cut and why, neat model answer, and EXACTLY 3 practice questions with final answers for each wrong, partial, or unattempted question."
                    )
                }

                val jsonText = runWithFallback { model ->
                    val buffer = StringBuilder()
                    model.generateContentStream(prompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            buffer.append(delta)
                            if (buffer.length > 60) {
                                _uiState.value = TestCheckUiState.Loading("Preparing red-ink report & practice Qs…")
                            }
                        }
                    }
                    buffer.toString()
                }

                if (jsonText.isBlank()) {
                    _uiState.value = TestCheckUiState.Error("AI returned an empty grading report. Please retry with clearer photos.")
                    return@launch
                }

                val report = parseReport(jsonText, expectedMaxMarks, resolvedBoard)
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

    private fun parseReport(rawJson: String, expectedMaxMarks: Double?, fallbackBoard: String): CheckedPaperReport {
        val obj = JSONObject(rawJson)
        val qArr = obj.optJSONArray("questions")
        val questions = buildList {
            if (qArr != null) {
                for (i in 0 until qArr.length()) {
                    val q = qArr.optJSONObject(i) ?: continue
                    val maxM = ((q.optDouble("maxMarks", 0.0).coerceAtLeast(0.0) * 2.0).roundToInt()) / 2.0
                    val gotRaw = q.optDouble("marksAwarded", 0.0).coerceIn(0.0, if (maxM > 0.0) maxM else 100.0)
                    val gotM = ((gotRaw * 2.0).roundToInt()) / 2.0
                    val cutM = if (maxM > 0.0) (maxM - gotM).coerceAtLeast(0.0)
                    else ((q.optDouble("marksCut", 0.0).coerceAtLeast(0.0) * 2.0).roundToInt()) / 2.0
                    val mistakes = buildList {
                        val mArr = q.optJSONArray("redInkMistakes")
                        if (mArr != null) {
                            for (j in 0 until mArr.length()) {
                                mArr.optString(j).trim().takeIf { it.isNotBlank() }?.let(::add)
                            }
                        }
                    }
                    val practice = buildList {
                        val pArr = q.optJSONArray("practiceQuestions")
                        if (pArr != null) {
                            for (j in 0 until pArr.length()) {
                                val pObj = pArr.optJSONObject(j) ?: continue
                                val qText = pObj.optString("question").trim()
                                val aText = pObj.optString("finalAnswer").trim()
                                if (qText.isNotBlank()) {
                                    add(PracticeQuestionWithAnswer(qText, aText))
                                }
                            }
                        }
                    }.take(3)
                    add(
                        GradedQuestionItem(
                            qNo = q.optString("qNo").trim().ifBlank { "Q${i + 1}" },
                            questionSnippet = q.optString("questionSnippet").trim(),
                            studentAnswerSummary = q.optString("studentAnswerSummary").trim(),
                            status = GradedQuestionStatus.fromRaw(q.optString("status")),
                            marksAwarded = gotM,
                            maxMarks = maxM,
                            feedback = q.optString("feedback").trim(),
                            section = q.optString("section").trim(),
                            subPart = q.optString("subPart").trim(),
                            marksCut = cutM,
                            deductionReason = q.optString("deductionReason").trim(),
                            redInkMistakes = mistakes,
                            modelAnswer = q.optString("modelAnswer").trim(),
                            practiceQuestions = practice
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
            questions = questions,
            boardUsed = obj.optString("boardUsed").trim().ifBlank { fallbackBoard },
            headerTitle = AI_CHECKER_HEADER,
            disclaimer = AI_CHECKER_DISCLAIMER
        )
    }

    /**
     * Builds a neat downloadable/shareable Red-Ink Annotated Sheet PDF containing:
     * 1) Top banner with "Mit Sir's paper checking by AI" + disclaimer + red score circle.
     * 2) Each attached answer-sheet photo page stamped with red-ink margin notes & mistake highlights.
     * 3) Structured question-wise report with marks cut & why, model answers, and 3 practice Qs + final answers.
     */
    suspend fun generateRedInkAnnotatedPdf(
        context: Context,
        report: CheckedPaperReport,
        testTitle: String,
        subject: String,
        studentName: String,
        boardLabel: String,
        isSelfCheck: Boolean
    ): Result<Uri> = withContext(Dispatchers.IO) {
        val pdf = PdfDocument()
        try {
            val pageW = 595 // A4 pt
            val pageH = 842
            val margin = 32f
            val contentW = (pageW - margin * 2).toInt()
            val redInk = Color.rgb(198, 40, 40)
            val redSoftBg = Color.rgb(255, 240, 240)
            val darkInk = Color.rgb(12, 53, 64)
            val grayText = Color.rgb(75, 92, 99)
            val greenInk = Color.rgb(27, 94, 32)
            val greenBg = Color.rgb(238, 248, 240)
            val blueBg = Color.rgb(240, 246, 250)

            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 1.6f
            }

            fun textPaint(size: Float, color: Int, bold: Boolean = false, italic: Boolean = false) =
                TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    textSize = size
                    this.color = color
                    typeface = when {
                        bold && italic -> Typeface.create(Typeface.DEFAULT, Typeface.BOLD_ITALIC)
                        bold -> Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                        italic -> Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
                        else -> Typeface.DEFAULT
                    }
                }

            fun drawWrapped(canvas: Canvas, text: String, x: Float, y: Float, width: Int, paint: TextPaint): Float {
                val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, width.coerceAtLeast(80))
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .setLineSpacing(2f, 1.15f)
                    .build()
                canvas.save()
                canvas.translate(x, y)
                layout.draw(canvas)
                canvas.restore()
                return y + layout.height
            }

            fun measureWrappedHeight(text: String, width: Int, paint: TextPaint): Int =
                StaticLayout.Builder.obtain(text, 0, text.length, paint, width.coerceAtLeast(80))
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .setLineSpacing(2f, 1.15f)
                    .build().height

            var pageNum = 1
            fun drawHeaderBanner(canvas: Canvas): Float {
                var y = margin
                fillPaint.color = darkInk
                canvas.drawRoundRect(RectF(margin, y, pageW - margin, y + 66f), 10f, 10f, fillPaint)
                canvas.drawText(AI_CHECKER_HEADER, margin + 14f, y + 25f, textPaint(16f, Color.WHITE, bold = true))
                val discPaint = textPaint(7.8f, Color.rgb(220, 236, 238))
                drawWrapped(canvas, AI_CHECKER_DISCLAIMER, margin + 14f, y + 32f, contentW - 105, discPaint)

                // Red-ink score stamp circle
                val cx = pageW - margin - 40f
                val cy = y + 33f
                fillPaint.color = Color.WHITE
                canvas.drawCircle(cx, cy, 26f, fillPaint)
                strokePaint.color = redInk
                strokePaint.strokeWidth = 2.4f
                canvas.drawCircle(cx, cy, 25f, strokePaint)
                val scoreTp = textPaint(12f, redInk, bold = true).apply { textAlign = Paint.Align.CENTER }
                val maxTp = textPaint(8.5f, redInk).apply { textAlign = Paint.Align.CENTER }
                canvas.drawText(formatMarks(report.totalObtained), cx, cy - 1f, scoreTp)
                canvas.drawLine(cx - 14f, cy + 2f, cx + 14f, cy + 2f, strokePaint.apply { strokeWidth = 1f })
                canvas.drawText("/ ${formatMarks(report.totalMax)}", cx, cy + 12f, maxTp)

                y += 76f
                val metaText = buildString {
                    append("Test: ${testTitle.ifBlank { "Class Test" }}  •  Subject: ${subject.ifBlank { "General" }}")
                    append("  •  Board: ${report.boardUsed.ifBlank { boardLabel.ifBlank { "CBSE" } }}")
                    val stu = studentName.ifBlank { report.detectedStudentName }
                    if (stu.isNotBlank()) append("\nStudent: $stu")
                    append("  •  Grade: ${report.overallGrade} (${report.percentage.roundToInt()}%)")
                    if (isSelfCheck) append("  •  Practice Self-Check (Does NOT change official marks)")
                }
                y = drawWrapped(canvas, metaText, margin, y, contentW, textPaint(9.5f, grayText, bold = true)) + 8f
                return y
            }

            // 1) Red-ink annotated image pages for each bitmap answer sheet
            val imageSheets = _answerSheets.value.filter { it.bitmap != null }
            imageSheets.forEachIndexed { idx, att ->
                val page = pdf.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum++).create())
                val canvas = page.canvas
                canvas.drawColor(Color.WHITE)
                var y = drawHeaderBanner(canvas)

                val label = "Red-Ink Annotated Answer Sheet — Page ${idx + 1} (${att.fileName})"
                canvas.drawText(label, margin, y + 8f, textPaint(9.5f, redInk, bold = true))
                y += 16f

                val bmp = att.bitmap!!
                val mistakeLines = report.questions.flatMap { q ->
                    if (q.redInkMistakes.isNotEmpty()) q.redInkMistakes.map { "✗ ${q.displayLabel}: $it" }
                    else if (q.status != GradedQuestionStatus.CORRECT && q.deductionReason.isNotBlank()) {
                        listOf("✗ ${q.displayLabel} (−${formatMarks(q.marksCut)}): ${q.deductionReason}")
                    } else emptyList()
                }.take(5)
                val noteBoxH = if (mistakeLines.isNotEmpty()) 26f + mistakeLines.size * 14f else 28f
                val maxImgH = (pageH - margin - noteBoxH - 12f - y).coerceAtLeast(180f)
                val scale = minOf(contentW / bmp.width.toFloat(), maxImgH / bmp.height.toFloat())
                val drawW = bmp.width * scale
                val drawH = bmp.height * scale
                val left = margin + (contentW - drawW) / 2f
                val dst = RectF(left, y, left + drawW, y + drawH)
                canvas.drawBitmap(bmp, Rect(0, 0, bmp.width, bmp.height), dst, null)
                strokePaint.color = redInk
                strokePaint.strokeWidth = 1.6f
                canvas.drawRect(dst, strokePaint)

                // Red-ink margin callout overlay top-right of sheet
                val badgeW = 132f
                val badgeRect = RectF(dst.right - badgeW - 8f, dst.top + 8f, dst.right - 8f, dst.top + 42f)
                fillPaint.color = Color.argb(232, 255, 240, 240)
                canvas.drawRoundRect(badgeRect, 6f, 6f, fillPaint)
                strokePaint.color = redInk
                strokePaint.strokeWidth = 1.4f
                canvas.drawRoundRect(badgeRect, 6f, 6f, strokePaint)
                canvas.drawText(
                    "CHECKED: ${formatMarks(report.totalObtained)}/${formatMarks(report.totalMax)}",
                    badgeRect.left + 8f,
                    badgeRect.top + 15f,
                    textPaint(9f, redInk, bold = true)
                )
                val wrongCount = report.questions.count { it.status != GradedQuestionStatus.CORRECT }
                canvas.drawText(
                    "$wrongCount item(s) need review",
                    badgeRect.left + 8f,
                    badgeRect.top + 27f,
                    textPaint(7.8f, redInk)
                )

                val boxTop = pageH - margin - noteBoxH
                fillPaint.color = redSoftBg
                canvas.drawRoundRect(RectF(margin, boxTop, pageW - margin, pageH - margin), 6f, 6f, fillPaint)
                strokePaint.color = redInk
                strokePaint.strokeWidth = 1f
                canvas.drawRoundRect(RectF(margin, boxTop, pageW - margin, pageH - margin), 6f, 6f, strokePaint)
                val summaryNotes = if (mistakeLines.isNotEmpty()) {
                    "Red-Ink Notes:\n" + mistakeLines.joinToString("\n")
                } else {
                    "Red-Ink Note: Great job! No major errors flagged. See full question report next."
                }
                drawWrapped(canvas, summaryNotes, margin + 8f, boxTop + 6f, contentW - 16, textPaint(8.2f, redInk))
                pdf.finishPage(page)
            }

            // 2) Full Neat Question-Wise Report + Model Answers + 3 Practice Qs with Final Answers
            var currentPage = pdf.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum++).create())
            var canvas = currentPage.canvas
            canvas.drawColor(Color.WHITE)
            var y = drawHeaderBanner(canvas)

            fun ensureSpace(needed: Float) {
                if (y + needed > pageH - margin) {
                    pdf.finishPage(currentPage)
                    currentPage = pdf.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum++).create())
                    canvas = currentPage.canvas
                    canvas.drawColor(Color.WHITE)
                    y = margin
                    canvas.drawText("$AI_CHECKER_HEADER (cont.)", margin, y + 10f, textPaint(9.5f, redInk, bold = true))
                    y += 18f
                    strokePaint.color = Color.LTGRAY
                    strokePaint.strokeWidth = 0.8f
                    canvas.drawLine(margin, y, pageW - margin, y, strokePaint)
                    y += 10f
                }
            }

            val summaryBody = textPaint(9.2f, darkInk)
            val sumText = "Overall Summary: ${report.overallSummary}"
            ensureSpace(measureWrappedHeight(sumText, contentW, summaryBody) + 12f)
            y = drawWrapped(canvas, sumText, margin, y, contentW, summaryBody) + 10f

            report.questions.forEach { q ->
                val statusColor = when (q.status) {
                    GradedQuestionStatus.CORRECT -> greenInk
                    GradedQuestionStatus.PARTIAL -> Color.rgb(190, 110, 0)
                    else -> redInk
                }
                val titlePaint = textPaint(10f, darkInk, bold = true)
                val bodyPaint = textPaint(8.6f, darkInk)
                val redPaint = textPaint(8.5f, redInk)
                val greenPaint = textPaint(8.4f, greenInk)

                val lines = mutableListOf<Pair<String, TextPaint>>()
                if (q.questionSnippet.isNotBlank()) lines.add("Q: ${q.questionSnippet}" to textPaint(8.5f, grayText, italic = true))
                if (q.studentAnswerSummary.isNotBlank()) lines.add("Student wrote: ${q.studentAnswerSummary}" to bodyPaint)
                if (q.marksCut > 0.0 || q.deductionReason.isNotBlank()) {
                    lines.add("Marks cut: −${formatMarks(q.marksCut)}  •  Why: ${q.deductionReason.ifBlank { q.feedback }}" to redPaint)
                }
                if (q.redInkMistakes.isNotEmpty()) {
                    lines.add("Red-Ink Mistakes:\n" + q.redInkMistakes.joinToString("\n") { "  ✗ $it" } to redPaint)
                }
                if (q.modelAnswer.isNotBlank()) {
                    lines.add("Model Answer:\n${q.modelAnswer}" to greenPaint)
                }
                if (q.practiceQuestions.isNotEmpty()) {
                    val pqStr = buildString {
                        appendLine("3 Practice Questions (with Final Answers):")
                        q.practiceQuestions.forEachIndexed { i, pq ->
                            append("${i + 1}. ${pq.question}")
                            if (pq.finalAnswer.isNotBlank()) append("  [Ans: ${pq.finalAnswer}]")
                            if (i < q.practiceQuestions.lastIndex) appendLine()
                        }
                    }
                    lines.add(pqStr to textPaint(8.3f, darkInk))
                } else if (q.feedback.isNotBlank() && q.deductionReason.isBlank()) {
                    lines.add("Remark: ${q.feedback}" to bodyPaint)
                }

                val totalH = 26f + lines.sumOf { measureWrappedHeight(it.first, contentW - 20, it.second) + 6 }
                ensureSpace(totalH.coerceAtMost(pageH - margin * 2 - 40f))

                val cardTop = y
                fillPaint.color = if (q.status == GradedQuestionStatus.CORRECT) greenBg else blueBg
                val safeCardH = totalH.coerceAtMost(pageH - margin - cardTop)
                canvas.drawRoundRect(RectF(margin, cardTop, pageW - margin, cardTop + safeCardH), 6f, 6f, fillPaint)
                strokePaint.color = statusColor
                strokePaint.strokeWidth = 1f
                canvas.drawRoundRect(RectF(margin, cardTop, pageW - margin, cardTop + safeCardH), 6f, 6f, strokePaint)

                canvas.drawText(q.displayLabel, margin + 10f, y + 15f, titlePaint)
                val rightLabel = "${q.status.label.uppercase()}  •  ${formatMarks(q.marksAwarded)} / ${formatMarks(q.maxMarks)}"
                val rightPaint = textPaint(9.2f, statusColor, bold = true).apply { textAlign = Paint.Align.RIGHT }
                canvas.drawText(rightLabel, pageW - margin - 10f, y + 15f, rightPaint)
                y += 23f

                lines.forEach { (txt, p) ->
                    val h = measureWrappedHeight(txt, contentW - 20, p)
                    if (y + h + 6 > pageH - margin) {
                        pdf.finishPage(currentPage)
                        currentPage = pdf.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum++).create())
                        canvas = currentPage.canvas
                        canvas.drawColor(Color.WHITE)
                        y = margin + 8f
                    }
                    y = drawWrapped(canvas, txt, margin + 10f, y, contentW - 20, p) + 5f
                }
                y += 12f
            }

            // Footer disclaimer on final page
            ensureSpace(34f)
            drawWrapped(canvas, AI_CHECKER_DISCLAIMER, margin, y + 4f, contentW, textPaint(7.8f, grayText, italic = true))
            pdf.finishPage(currentPage)

            val dir = File(context.cacheDir, "homework").apply { mkdirs() }
            val safeSlug = testTitle.replace(Regex("[^a-zA-Z0-9]+"), "_").trim('_').ifBlank { "paper" }
            val outFile = File(dir, "mit_sir_ai_checked_${safeSlug}_${System.currentTimeMillis()}.pdf")
            FileOutputStream(outFile).use { pdf.writeTo(it) }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
            Result.success(uri)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to generate red-ink annotated PDF", e)
            Result.failure(e)
        } finally {
            pdf.close()
        }
    }

    fun buildShareSummary(
        report: CheckedPaperReport,
        testTitle: String,
        subject: String,
        studentName: String
    ): String = buildString {
        appendLine(AI_CHECKER_HEADER)
        appendLine(AI_CHECKER_DISCLAIMER)
        appendLine()
        appendLine("Test: ${testTitle.ifBlank { "Class Test" }} ($subject)")
        if (report.boardUsed.isNotBlank()) appendLine("Board: ${report.boardUsed}")
        val displayStudent = studentName.ifBlank { report.detectedStudentName }
        if (displayStudent.isNotBlank()) appendLine("Student: $displayStudent")
        appendLine("Score: ${formatMarks(report.totalObtained)} / ${formatMarks(report.totalMax)} (${report.percentage.roundToInt()}% • Grade ${report.overallGrade})")
        appendLine()
        appendLine("Summary: ${report.overallSummary}")
        if (report.questions.isNotEmpty()) {
            appendLine()
            appendLine("Question-Wise Report:")
            report.questions.forEach { q ->
                appendLine("• ${q.displayLabel} [${q.status.label}] ${formatMarks(q.marksAwarded)}/${formatMarks(q.maxMarks)}")
                if (q.marksCut > 0.0 || q.deductionReason.isNotBlank()) {
                    appendLine("  Marks cut: −${formatMarks(q.marksCut)} (${q.deductionReason.ifBlank { q.feedback }})")
                }
                q.redInkMistakes.forEach { m -> appendLine("  [Red Ink] $m") }
                if (q.modelAnswer.isNotBlank()) appendLine("  Model Answer: ${q.modelAnswer}")
                if (q.practiceQuestions.isNotEmpty()) {
                    appendLine("  Practice Qs:")
                    q.practiceQuestions.forEachIndexed { idx, pq ->
                        appendLine("    ${idx + 1}. ${pq.question}${if (pq.finalAnswer.isNotBlank()) " (Ans: ${pq.finalAnswer})" else ""}")
                    }
                }
            }
        }
    }.trim()
}

fun formatMarks(value: Double): String {
    val rounded = ((value * 2.0).roundToInt()) / 2.0
    return if (rounded % 1.0 == 0.0) rounded.toInt().toString() else String.format(java.util.Locale.US, "%.1f", rounded)
}
