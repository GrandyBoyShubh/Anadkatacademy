package com.example.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AcademyBranch
import com.example.data.AcademicBoard
import com.example.data.DoubtLanguage
import com.example.util.AiAttachment
import com.example.util.MediaFileHelper
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import kotlin.random.Random

private const val PAPER_TAG = "PaperGeneratorVM"
private const val PAPER_PRIMARY_TIMEOUT_MS = 45_000L
private const val PAPER_FALLBACK_TIMEOUT_MS = 60_000L

enum class NcertQuestionSource(val label: String, val badge: String) {
    EXEMPLAR("NCERT Exemplar", "EXEMPLAR"),
    EXERCISE("NCERT Exercise", "EXERCISE"),
    EXAMPLE("NCERT Example", "EXAMPLE"),
    MANUAL("Teacher Added", "CUSTOM");

    companion object {
        fun fromRaw(raw: String): NcertQuestionSource {
            val u = raw.uppercase()
            return when {
                u.contains("EXEMPLAR") -> EXEMPLAR
                u.contains("EXAMPLE") -> EXAMPLE
                u.contains("MANUAL") || u.contains("CUSTOM") -> MANUAL
                else -> EXERCISE
            }
        }
    }
}

enum class PaperQuestionType(val label: String, val shortLabel: String, val defaultMarks: Int) {
    MCQ("Multiple Choice (MCQ)", "MCQ", 1),
    VSA("Very Short Answer", "VSA", 2),
    SA("Short Answer", "SA", 3),
    LA("Long Answer", "LA", 5),
    CASE_STUDY("Case Study / Source-Based", "CASE", 4);

    companion object {
        fun fromRaw(raw: String): PaperQuestionType {
            val u = raw.uppercase()
            return when {
                u.contains("MCQ") || u.contains("OBJECTIVE") || u.contains("CHOICE") -> MCQ
                u.contains("CASE") -> CASE_STUDY
                u.contains("LONG") || u == "LA" -> LA
                u.contains("VERY") || u == "VSA" -> VSA
                else -> SA
            }
        }
    }
}

data class PaperQuestion(
    val id: String = UUID.randomUUID().toString(),
    val sectionType: PaperQuestionType = PaperQuestionType.SA,
    val source: NcertQuestionSource = NcertQuestionSource.EXERCISE,
    val sourceRef: String = "",
    val marks: Int = 2,
    val questionText: String = "",
    val options: List<String> = emptyList(),
    val correctOptionIndex: Int = 0,
    val answerKey: String = "",
    val solutionSteps: String = ""
) {
    val isMcq: Boolean get() = sectionType == PaperQuestionType.MCQ && options.size == 4
}

data class GeneratedPaper(
    val title: String,
    val board: AcademicBoard,
    val branch: AcademyBranch,
    val grade: Int,
    val subject: String,
    val chapters: String,
    val durationMinutes: Int,
    val language: DoubtLanguage,
    val watermarkText: String,
    val setCount: Int,
    val fromUploadedDocument: Boolean,
    val uploadedFileName: String = "",
    val questions: List<PaperQuestion>,
    val shuffleSeed: Int = 42
) {
    val totalMarks: Int get() = questions.sumOf { it.marks.coerceAtLeast(1) }
    val mcqCount: Int get() = questions.count { it.isMcq }
}

data class PaperSetVariant(
    val setLabel: String,
    val questions: List<PaperQuestion>
)

sealed interface PaperStudioUiState {
    data object Idle : PaperStudioUiState
    data class Generating(val message: String) : PaperStudioUiState
    data class Ready(val paper: GeneratedPaper) : PaperStudioUiState
    data class Error(val message: String) : PaperStudioUiState
}

private val PAPER_SECTION_ORDER = listOf(
    PaperQuestionType.MCQ,
    PaperQuestionType.VSA,
    PaperQuestionType.SA,
    PaperQuestionType.CASE_STUDY,
    PaperQuestionType.LA
)

private const val PAPER_SYSTEM_INSTRUCTION = """
You are the senior academic question-paper setter for MIT Sir's Anadkat Academy (Ahmedabad, Classes 6–12).
Your job is to prepare structured, print-ready exam question papers drawn strictly from NCERT Textbook Exercises, NCERT Solved Examples, and NCERT Exemplar problems.

CRITICAL ACCURACY & FORMATTING RULES:
1. Only include questions belonging to the exact Class, Subject, Chapter(s), and requested NCERT sources (NCERT Exemplar, NCERT Exercise, NCERT Example).
2. For every question, set `source` to exactly one of: "EXEMPLAR", "EXERCISE", or "EXAMPLE".
3. Set `sourceRef` to the most accurate concise reference label (e.g., "Ex 4.3 Q5", "Example 7", "Exemplar Ex 4.1 Q3") ONLY when confident; otherwise write a short topic tag like "Exemplar (Quadratic)" or "NCERT Exercise".
4. If a PDF or photo is attached, EXTRACT the actual verbatim questions visible inside that document (do NOT invent unrelated questions). Tag each extracted question with its exact source and numbering seen in the attachment.
5. NEVER use LaTeX delimiters or commands (no $, no \frac, no \sqrt, no \pm, no \times, no \( or \[).
6. Use crisp Unicode math symbols directly: x², x³, √, ∛, ±, ×, ÷, Δ, π, θ, °, ≤, ≥, ≠, ≈, →, ⇒, ∴, ∵, ∠, △.
7. Write fractions cleanly using parentheses, e.g. (-b ± √(b² - 4ac)) / (2a).
8. For MCQ questions, provide EXACTLY 4 distinct options (do NOT prefix options with "A)", "B)", etc.) and set `correctOptionIndex` (0..3).
9. Always provide a crisp `answerKey` and clear step-by-step `solutionSteps` for every single question.
10. Follow the requested language (English, Hindi, or Gujarati) strictly.
"""

class PaperGeneratorViewModel : ViewModel() {

    private val paperSchema = Schema.obj(
        properties = mapOf(
            "questions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "sectionType" to Schema.string(description = "One of: MCQ, VSA, SA, CASE_STUDY, LA"),
                        "source" to Schema.string(description = "One of: EXEMPLAR, EXERCISE, EXAMPLE"),
                        "sourceRef" to Schema.string(description = "Short reference like 'Ex 4.3 Q5', 'Example 6', or 'Exemplar Ex 4.1 Q2'"),
                        "marks" to Schema.integer(description = "Marks allocated to this question"),
                        "questionText" to Schema.string(description = "Full question wording in clean Unicode math"),
                        "options" to Schema.array(
                            items = Schema.string(),
                            description = "Exactly 4 plain option texts for MCQ; empty array for non-MCQ"
                        ),
                        "correctOptionIndex" to Schema.integer(description = "0-based index (0..3) for MCQ; 0 for non-MCQ"),
                        "answerKey" to Schema.string(description = "Concise final answer or MCQ option text"),
                        "solutionSteps" to Schema.string(description = "Clear step-by-step marking scheme / solution")
                    )
                ),
                description = "Ordered list of exam questions"
            )
        )
    )

    private fun createPaperModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = paperSchema
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content {
                text(PAPER_SYSTEM_INSTRUCTION.trimIndent())
            }
        )

    private val primaryModel by lazy {
        createPaperModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }
    private val fallbackModel by lazy {
        createPaperModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val _uiState = MutableStateFlow<PaperStudioUiState>(PaperStudioUiState.Idle)
    val uiState: StateFlow<PaperStudioUiState> = _uiState.asStateFlow()

    private val _attachment = MutableStateFlow<AiAttachment?>(null)
    val attachment: StateFlow<AiAttachment?> = _attachment.asStateFlow()

    private val _attachmentBusy = MutableStateFlow(false)
    val attachmentBusy: StateFlow<Boolean> = _attachmentBusy.asStateFlow()

    private val _attachmentError = MutableStateFlow<String?>(null)
    val attachmentError: StateFlow<String?> = _attachmentError.asStateFlow()

    private var activeJob: Job? = null

    fun attachPdf(context: Context, uri: Uri) {
        viewModelScope.launch {
            _attachmentBusy.value = true
            _attachmentError.value = null
            val res = MediaFileHelper.prepareAiPdfFromUri(context, uri)
            res.onSuccess { _attachment.value = it }
                .onFailure { _attachmentError.value = it.message ?: "Could not load PDF." }
            _attachmentBusy.value = false
        }
    }

    fun attachImage(context: Context, uri: Uri) {
        viewModelScope.launch {
            _attachmentBusy.value = true
            _attachmentError.value = null
            val res = MediaFileHelper.prepareAiImageFromUri(context, uri, fallbackName = "ncert_page.jpg")
            res.onSuccess { _attachment.value = it }
                .onFailure { _attachmentError.value = it.message ?: "Could not load image." }
            _attachmentBusy.value = false
        }
    }

    fun clearAttachment() {
        _attachment.value = null
        _attachmentError.value = null
    }

    fun resetStudio() {
        activeJob?.cancel()
        _uiState.value = PaperStudioUiState.Idle
    }

    fun loadPaperFromBank(
        title: String,
        board: AcademicBoard,
        branch: AcademyBranch,
        grade: Int,
        subject: String,
        chapters: String,
        durationMinutes: Int,
        language: DoubtLanguage,
        watermarkText: String,
        setCount: Int,
        questions: List<PaperQuestion>
    ) {
        if (questions.isEmpty()) {
            _uiState.value = PaperStudioUiState.Error("Select at least 1 question from your Question Bank.")
            return
        }
        activeJob?.cancel()
        val sorted = questions.sortedBy { PAPER_SECTION_ORDER.indexOf(it.sectionType).takeIf { i -> i >= 0 } ?: 99 }
        _uiState.value = PaperStudioUiState.Ready(
            GeneratedPaper(
                title = title.ifBlank { "Class $grade $subject Test" },
                board = board,
                branch = branch,
                grade = grade,
                subject = subject,
                chapters = chapters.ifBlank { "Selected Question Bank" },
                durationMinutes = durationMinutes.coerceIn(15, 240),
                language = language,
                watermarkText = watermarkText.ifBlank { "MIT Sir's Anadkat Academy" },
                setCount = setCount.coerceIn(1, 5),
                fromUploadedDocument = true,
                uploadedFileName = "Question Bank (Hand-Picked)",
                questions = sorted
            )
        )
    }

    fun generateFromBlueprint(
        title: String,
        board: AcademicBoard,
        branch: AcademyBranch,
        grade: Int,
        subject: String,
        chapters: String,
        sources: Set<NcertQuestionSource>,
        durationMinutes: Int,
        language: DoubtLanguage,
        watermarkText: String,
        setCount: Int,
        mcqCount: Int,
        vsaCount: Int,
        saCount: Int,
        caseCount: Int,
        laCount: Int
    ) {
        val totalQ = mcqCount + vsaCount + saCount + caseCount + laCount
        if (chapters.isBlank()) {
            _uiState.value = PaperStudioUiState.Error("Enter at least one NCERT chapter name.")
            return
        }
        if (sources.isEmpty()) {
            _uiState.value = PaperStudioUiState.Error("Select at least one source (Exemplar, Exercise, or Example).")
            return
        }
        if (totalQ <= 0) {
            _uiState.value = PaperStudioUiState.Error("Add at least 1 question in the blueprint.")
            return
        }

        val sourceNames = sources.joinToString(", ") { it.label }
        val prompt = buildString {
            appendLine("Create an exam question paper with EXACTLY the following blueprint:")
            appendLine("Board: ${board.label} | Class: $grade | Subject: $subject")
            appendLine("Chapter(s): $chapters")
            appendLine("Allowed Sources ONLY: $sourceNames")
            appendLine("Language: ${language.promptDirective}")
            appendLine("Required question counts:")
            if (mcqCount > 0) appendLine("- MCQ (1 mark each): $mcqCount question(s) with 4 options each")
            if (vsaCount > 0) appendLine("- VSA / Very Short (2 marks each): $vsaCount question(s)")
            if (saCount > 0) appendLine("- SA / Short Answer (3 marks each): $saCount question(s)")
            if (caseCount > 0) appendLine("- CASE_STUDY (4 marks each): $caseCount question(s)")
            if (laCount > 0) appendLine("- LA / Long Answer (5 marks each): $laCount question(s)")
            appendLine("Distribute questions cleanly across the selected NCERT sources ($sourceNames).")
            appendLine("Return ONLY valid JSON matching the schema.")
        }

        runGeneration(
            loadingMsg = "Drafting $totalQ NCERT questions…",
            attachmentToUse = null,
            prompt = prompt,
            meta = PaperMeta(title, board, branch, grade, subject, chapters, durationMinutes, language, watermarkText, setCount, false, "")
        )
    }

    fun extractFromAttachment(
        title: String,
        board: AcademicBoard,
        branch: AcademyBranch,
        grade: Int,
        subject: String,
        chapters: String,
        sources: Set<NcertQuestionSource>,
        durationMinutes: Int,
        language: DoubtLanguage,
        watermarkText: String,
        setCount: Int,
        maxQuestions: Int
    ) {
        val file = _attachment.value
        if (file == null) {
            _uiState.value = PaperStudioUiState.Error("Attach an NCERT / Exemplar PDF or textbook photo first.")
            return
        }
        val sourceNames = sources.ifEmpty {
            setOf(NcertQuestionSource.EXEMPLAR, NcertQuestionSource.EXERCISE, NcertQuestionSource.EXAMPLE)
        }.joinToString(", ") { it.label }

        val prompt = buildString {
            appendLine("Extract up to $maxQuestions VERBATIM exam questions from the attached NCERT document/photo.")
            appendLine("Class: $grade | Subject: $subject | Chapter(s): ${chapters.ifBlank { "From attached file" }}")
            appendLine("Prioritize these sources visible in the document: $sourceNames")
            appendLine("Language: ${language.promptDirective}")
            appendLine("Keep the exact original question wording and exercise/example/exemplar numbering in `sourceRef`.")
            appendLine("Classify each question's `sectionType` (MCQ, VSA, SA, CASE_STUDY, LA) and assign standard NCERT board marks (MCQ=1, VSA=2, SA=3, CASE_STUDY=4, LA=5).")
            appendLine("Include accurate `answerKey` and crisp `solutionSteps` for every extracted question.")
            appendLine("Return ONLY valid JSON matching the schema.")
        }

        runGeneration(
            loadingMsg = "Reading ${file.fileName}…",
            attachmentToUse = file,
            prompt = prompt,
            meta = PaperMeta(title, board, branch, grade, subject, chapters.ifBlank { file.fileName.substringBeforeLast('.') }, durationMinutes, language, watermarkText, setCount, true, file.fileName)
        )
    }

    private data class PaperMeta(
        val title: String,
        val board: AcademicBoard,
        val branch: AcademyBranch,
        val grade: Int,
        val subject: String,
        val chapters: String,
        val durationMinutes: Int,
        val language: DoubtLanguage,
        val watermarkText: String,
        val setCount: Int,
        val fromUploadedDocument: Boolean,
        val uploadedFileName: String
    )

    private fun runGeneration(
        loadingMsg: String,
        attachmentToUse: AiAttachment?,
        prompt: String,
        meta: PaperMeta
    ) {
        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            _uiState.value = PaperStudioUiState.Generating(loadingMsg)
            try {
                val reqContent = content {
                    if (attachmentToUse != null) {
                        val bmp = attachmentToUse.bitmap
                        val pdf = attachmentToUse.pdfBytes
                        if (attachmentToUse.isImage && bmp != null && !bmp.isRecycled) {
                            image(bmp)
                        } else if (attachmentToUse.isPdf && pdf != null && pdf.isNotEmpty()) {
                            inlineData(pdf, "application/pdf")
                        }
                    }
                    text(prompt)
                }

                val jsonText = try {
                    withTimeout(PAPER_PRIMARY_TIMEOUT_MS) {
                        primaryModel.generateContent(reqContent).text.orEmpty()
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(PAPER_TAG, "Primary paper model failed, trying fallback", e)
                    _uiState.value = PaperStudioUiState.Generating("Retrying with fast backup model…")
                    withTimeout(PAPER_FALLBACK_TIMEOUT_MS) {
                        fallbackModel.generateContent(reqContent).text.orEmpty()
                    }
                }

                val parsed = parseQuestions(jsonText)
                if (parsed.isEmpty()) {
                    _uiState.value = PaperStudioUiState.Error(
                        "Could not extract structured questions. Try fewer questions or a clearer NCERT PDF/photo."
                    )
                    return@launch
                }

                val sorted = parsed.sortedBy { PAPER_SECTION_ORDER.indexOf(it.sectionType).takeIf { i -> i >= 0 } ?: 99 }
                _uiState.value = PaperStudioUiState.Ready(
                    GeneratedPaper(
                        title = meta.title.ifBlank { "Class ${meta.grade} ${meta.subject} Test" },
                        board = meta.board,
                        branch = meta.branch,
                        grade = meta.grade,
                        subject = meta.subject,
                        chapters = meta.chapters,
                        durationMinutes = meta.durationMinutes.coerceIn(15, 240),
                        language = meta.language,
                        watermarkText = meta.watermarkText.ifBlank { "MIT Sir's Anadkat Academy" },
                        setCount = meta.setCount.coerceIn(1, 5),
                        fromUploadedDocument = meta.fromUploadedDocument,
                        uploadedFileName = meta.uploadedFileName,
                        questions = sorted
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(PAPER_TAG, "Paper generation failed", e)
                _uiState.value = PaperStudioUiState.Error(
                    e.message?.take(200) ?: "Failed to generate paper. Check your internet connection and retry."
                )
            }
        }
    }

    private fun parseQuestions(raw: String): List<PaperQuestion> {
        val cleaned = raw.trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        if (cleaned.isEmpty()) return emptyList()

        val root = JSONObject(cleaned)
        val arr = root.optJSONArray("questions") ?: JSONArray()
        val out = mutableListOf<PaperQuestion>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val qText = obj.optString("questionText").trim()
            if (qText.isBlank()) continue
            val type = PaperQuestionType.fromRaw(obj.optString("sectionType"))
            val source = NcertQuestionSource.fromRaw(obj.optString("source"))
            val optsArr = obj.optJSONArray("options")
            val options = mutableListOf<String>()
            if (optsArr != null) {
                for (j in 0 until optsArr.length()) {
                    val opt = optsArr.optString(j).trim()
                    if (opt.isNotEmpty()) options.add(opt)
                }
            }
            val safeOptions = if (type == PaperQuestionType.MCQ && options.size == 4) options else emptyList()
            val safeCorrect = if (safeOptions.size == 4) obj.optInt("correctOptionIndex", 0).coerceIn(0, 3) else 0
            val defaultAns = if (safeOptions.size == 4) "${('A' + safeCorrect)}) ${safeOptions[safeCorrect]}" else ""
            out.add(
                PaperQuestion(
                    sectionType = if (type == PaperQuestionType.MCQ && safeOptions.size != 4) PaperQuestionType.VSA else type,
                    source = source,
                    sourceRef = obj.optString("sourceRef").trim().take(60),
                    marks = obj.optInt("marks", type.defaultMarks).coerceIn(1, 10),
                    questionText = qText,
                    options = safeOptions,
                    correctOptionIndex = safeCorrect,
                    answerKey = obj.optString("answerKey").trim().ifBlank { defaultAns },
                    solutionSteps = obj.optString("solutionSteps").trim()
                )
            )
        }
        return out
    }

    fun updatePaperMetadata(title: String, durationMinutes: Int, watermark: String, setCount: Int) {
        val current = (_uiState.value as? PaperStudioUiState.Ready)?.paper ?: return
        _uiState.value = PaperStudioUiState.Ready(
            current.copy(
                title = title.trim().ifBlank { current.title },
                durationMinutes = durationMinutes.coerceIn(15, 240),
                watermarkText = watermark.trim().ifBlank { "MIT Sir's Anadkat Academy" },
                setCount = setCount.coerceIn(1, 5)
            )
        )
    }

    fun reshuffleSets() {
        val current = (_uiState.value as? PaperStudioUiState.Ready)?.paper ?: return
        _uiState.value = PaperStudioUiState.Ready(current.copy(shuffleSeed = current.shuffleSeed + 17))
    }

    fun updateQuestion(updated: PaperQuestion) {
        val current = (_uiState.value as? PaperStudioUiState.Ready)?.paper ?: return
        val next = current.questions.map { if (it.id == updated.id) updated else it }
        _uiState.value = PaperStudioUiState.Ready(current.copy(questions = next))
    }

    fun addManualQuestion(q: PaperQuestion) {
        val current = (_uiState.value as? PaperStudioUiState.Ready)?.paper ?: return
        val next = (current.questions + q).sortedBy { PAPER_SECTION_ORDER.indexOf(it.sectionType).takeIf { i -> i >= 0 } ?: 99 }
        _uiState.value = PaperStudioUiState.Ready(current.copy(questions = next))
    }

    fun deleteQuestion(questionId: String) {
        val current = (_uiState.value as? PaperStudioUiState.Ready)?.paper ?: return
        val next = current.questions.filterNot { it.id == questionId }
        _uiState.value = PaperStudioUiState.Ready(current.copy(questions = next))
    }

    companion object {
        fun buildPaperSets(paper: GeneratedPaper): List<PaperSetVariant> {
            val letters = listOf("A", "B", "C", "D", "E")
            val count = paper.setCount.coerceIn(1, 5)
            return (0 until count).map { setIdx ->
                if (setIdx == 0) {
                    PaperSetVariant("Set ${letters[setIdx]}", paper.questions)
                } else {
                    val rng = Random(paper.shuffleSeed * 997 + setIdx * 31)
                    val grouped = PAPER_SECTION_ORDER.flatMap { type ->
                        val bucket = paper.questions.filter { it.sectionType == type }.shuffled(rng)
                        bucket.map { q ->
                            if (q.isMcq) {
                                val correctText = q.options[q.correctOptionIndex]
                                val shuffledOpts = q.options.shuffled(rng)
                                val newIdx = shuffledOpts.indexOf(correctText).coerceAtLeast(0)
                                q.copy(
                                    options = shuffledOpts,
                                    correctOptionIndex = newIdx,
                                    answerKey = "${('A' + newIdx)}) $correctText"
                                )
                            } else q
                        }
                    }
                    PaperSetVariant("Set ${letters[setIdx]}", grouped)
                }
            }
        }
    }
}
