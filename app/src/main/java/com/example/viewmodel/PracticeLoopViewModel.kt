package com.example.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CheckedPaper
import com.example.data.CheckedPaperQuestion
import com.example.data.FeatureRepository
import com.example.data.PracticeDeadlineRule
import com.example.data.PracticeQuestionItem
import com.example.data.StudentRecord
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

private const val PRACTICE_TAG = "PracticeLoopVM"
private const val PRACTICE_PRIMARY_TIMEOUT_MS = 25_000L
private const val PRACTICE_FALLBACK_TIMEOUT_MS = 35_000L

private val PRACTICE_TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val PRACTICE_NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val PRACTICE_TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

sealed interface PracticeAiState {
    data object Idle : PracticeAiState
    data class Loading(val label: String) : PracticeAiState
    data class Success(val message: String, val passed: Boolean? = null) : PracticeAiState
    data class Error(val message: String) : PracticeAiState
}

/**
 * Firebase AI Logic ViewModel powering:
 * 1) Generating 3 targeted practice questions for every wrong/blank/partial question on a checked paper.
 * 2) Verifying a student's uploaded PDF of solved practice work before marking the task COMPLETE.
 */
class PracticeLoopViewModel(
    private val featureRepo: FeatureRepository
) : ViewModel() {

    private val practiceListSchema = Schema.obj(
        properties = mapOf(
            "questions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "sourceQNo" to Schema.string(description = "Original wrong question number, e.g., Q2"),
                        "sourceTopic" to Schema.string(description = "Short concept name tested"),
                        "prompt" to Schema.string(description = "Complete practice question using clean Unicode math"),
                        "hint" to Schema.string(description = "Short 1-line hint without giving away the final answer")
                    )
                ),
                description = "Exactly 3 practice questions for each incorrect question supplied"
            )
        )
    )

    private val verifySchema = Schema.obj(
        properties = mapOf(
            "passed" to Schema.boolean(description = "True ONLY if the uploaded PDF shows genuine, mostly-correct solved work for ALL assigned practice questions"),
            "solvedCount" to Schema.integer(description = "Count of assigned practice questions attempted and solved accurately"),
            "totalAssigned" to Schema.integer(description = "Total number of assigned practice questions"),
            "summary" to Schema.string(description = "Concise, encouraging 2-3 sentence verification verdict citing any missing or incorrect work")
        )
    )

    private fun practiceGenModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = practiceListSchema
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

    private fun verifyModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = verifySchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

    private val primaryGen by lazy { practiceGenModel("gemini-4-hydrogen", ThinkingLevel.LOW) }
    private val fallbackGen by lazy { practiceGenModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL) }
    private val primaryVerify by lazy { verifyModel("gemini-4-hydrogen", ThinkingLevel.LOW) }
    private val fallbackVerify by lazy { verifyModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL) }

    private val _state = MutableStateFlow<PracticeAiState>(PracticeAiState.Idle)
    val state: StateFlow<PracticeAiState> = _state.asStateFlow()

    fun resetState() {
        _state.value = PracticeAiState.Idle
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || PRACTICE_NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return PRACTICE_TRANSIENT_HTTP_REGEX.containsMatchIn(msg) ||
                PRACTICE_TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRACTICE_PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(PRACTICE_TAG, "Primary model timed out; failing over", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(PRACTICE_TAG, "Primary model transient error; failing over", e)
        }
        return withTimeout(PRACTICE_FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    /**
     * Generates 3 targeted practice questions per wrong/partial/blank question,
     * attaches the admin's uniform deadline, and publishes to checkedPapers.
     */
    fun publishPaperWithAiPractice(
        student: StudentRecord,
        testTitle: String,
        subject: String,
        examDate: String,
        marksObtained: Double,
        maxMarks: Double,
        teacherFeedback: String,
        questions: List<CheckedPaperQuestion>,
        deadlineRule: PracticeDeadlineRule,
        authorName: String,
        onPublished: () -> Unit = {}
    ) {
        val wrongQuestions = questions.filter { it.needsPractice }
        viewModelScope.launch {
            try {
                val practiceItems = if (wrongQuestions.isEmpty()) {
                    emptyList()
                } else {
                    _state.value = PracticeAiState.Loading(
                        "Generating ${wrongQuestions.size * 3} AI practice questions for ${wrongQuestions.size} missed item(s)…"
                    )
                    val promptText = buildString {
                        appendLine("You are a senior tutor at MIT Sir's Anadkat Academy (Class ${student.gradeInt} ${student.boardEnum.shortLabel}, Subject: $subject).")
                        appendLine("For EVERY wrong/partial/blank question below, generate EXACTLY 3 fresh practice questions targeting the exact same concept and common mistake.")
                        appendLine("Use clean Unicode math symbols (x², √, ±, ×, ÷, π, Δ, θ) — no LaTeX.")
                        appendLine()
                        wrongQuestions.forEach { q ->
                            appendLine("${q.qNo} [${q.status}]: ${q.questionSnippet.ifBlank { "Concept check" }}")
                            if (q.studentAnswerSummary.isNotBlank()) appendLine("  Student wrote: ${q.studentAnswerSummary}")
                            if (q.feedback.isNotBlank()) appendLine("  Mistake/feedback: ${q.feedback}")
                        }
                    }
                    val jsonText = runWithFallback(primaryGen, fallbackGen) { model ->
                        val buf = StringBuilder()
                        model.generateContentStream(promptText).collect { chunk ->
                            buf.append(chunk.text.orEmpty())
                        }
                        buf.toString()
                    }
                    if (jsonText.isBlank()) {
                        _state.value = PracticeAiState.Error("AI returned an empty practice set. Please retry.")
                        return@launch
                    }
                    parsePracticeQuestions(jsonText)
                }

                _state.value = PracticeAiState.Loading("Publishing checked paper & uniform deadline…")
                val uniformDeadline = if (practiceItems.isNotEmpty()) deadlineRule.computeDeadlineFrom() else null
                val result = featureRepo.publishCheckedPaper(
                    student = student,
                    testTitle = testTitle,
                    subject = subject,
                    examDate = examDate,
                    marksObtained = marksObtained,
                    maxMarks = maxMarks,
                    teacherFeedback = teacherFeedback,
                    questions = questions,
                    practiceQuestions = practiceItems,
                    uniformDeadlineAt = uniformDeadline,
                    authorName = authorName
                )
                result.onSuccess {
                    _state.value = PracticeAiState.Success(
                        if (practiceItems.isNotEmpty()) {
                            "Paper published to ${student.fullName} with ${practiceItems.size} AI practice questions!"
                        } else {
                            "Paper published to ${student.fullName} (all correct — no practice needed!)."
                        }
                    )
                    onPublished()
                }.onFailure { err ->
                    _state.value = PracticeAiState.Error(err.localizedMessage ?: "Failed to publish checked paper.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(PRACTICE_TAG, "Practice generation timed out", e)
                _state.value = PracticeAiState.Error("AI practice generation timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(PRACTICE_TAG, "Practice generation failed", e)
                _state.value = PracticeAiState.Error(e.localizedMessage ?: "Could not generate AI practice questions.")
            }
        }
    }

    /**
     * Compiles 1-8 camera/gallery page photos into a compressed PDF and runs the exact AI verification pipeline.
     */
    fun submitAndVerifyPracticeImages(
        context: Context,
        paper: CheckedPaper,
        imageUris: List<Uri>,
        onClearDraft: () -> Unit = {}
    ) {
        if (imageUris.isEmpty()) {
            _state.value = PracticeAiState.Error("Add at least 1 scanned page first.")
            return
        }
        viewModelScope.launch {
            _state.value = PracticeAiState.Loading("Compiling ${imageUris.size} scanned page(s) into a PDF…")
            val pdfResult = MediaFileHelper.createPdfFromImageUris(
                context = context,
                imageUris = imageUris,
                baseName = "practice_${paper.subject.take(20)}"
            )
            pdfResult.onSuccess { (pdfUri, _) ->
                onClearDraft()
                submitAndVerifyPracticePdf(context, paper, pdfUri)
            }.onFailure { err ->
                _state.value = PracticeAiState.Error(err.localizedMessage ?: "Could not create PDF from scanned pages.")
            }
        }
    }

    /**
     * Reads the student's uploaded PDF, verifies every assigned practice question via Firebase AI Logic,
     * and only marks COMPLETED + notifies Admin Inbox if the AI confirms work is accurate.
     */
    fun submitAndVerifyPracticePdf(
        context: Context,
        paper: CheckedPaper,
        pdfUri: Uri
    ) {
        viewModelScope.launch {
            _state.value = PracticeAiState.Loading("Reading your solved PDF…")
            try {
                val upload = MediaFileHelper.preparePdfFromUri(context, pdfUri).getOrElse { err ->
                    _state.value = PracticeAiState.Error(err.localizedMessage ?: "Could not read selected PDF.")
                    return@launch
                }
                val pdfBytes = context.contentResolver.openInputStream(pdfUri)?.use { it.readBytes() }
                if (pdfBytes == null || pdfBytes.isEmpty()) {
                    _state.value = PracticeAiState.Error("Selected PDF is empty.")
                    return@launch
                }
                if (pdfBytes.size > 18_000_000) {
                    _state.value = PracticeAiState.Error("PDF is too large for AI verification (max 18 MB).")
                    return@launch
                }

                val assigned = paper.parsedPracticeQuestions
                _state.value = PracticeAiState.Loading("AI is checking your solutions in ${upload.fileName}…")
                val prompt = content {
                    text(
                        buildString {
                            appendLine("Verify this student's uploaded solved practice PDF for ${paper.testTitle} (${paper.subject}).")
                            appendLine("Assigned practice questions (${assigned.size} total):")
                            assigned.forEachIndexed { idx, p ->
                                appendLine("${idx + 1}. [${p.sourceQNo}] ${p.prompt}")
                            }
                            appendLine()
                            appendLine("STRICT VERIFICATION RULE:")
                            appendLine("- Set passed = true ONLY if the PDF clearly contains genuine, mostly-correct worked solutions for ALL ${assigned.size} assigned practice questions.")
                            appendLine("- If the PDF is blank, unrelated, unreadable, missing questions, or contains mostly wrong solutions, set passed = false and explain briefly what to fix.")
                        }
                    )
                    inlineData(pdfBytes, "application/pdf")
                }

                val jsonText = runWithFallback(primaryVerify, fallbackVerify) { model ->
                    val buf = StringBuilder()
                    model.generateContentStream(prompt).collect { chunk ->
                        buf.append(chunk.text.orEmpty())
                    }
                    buf.toString()
                }
                if (jsonText.isBlank()) {
                    _state.value = PracticeAiState.Error("AI returned an empty verification result. Please retry.")
                    return@launch
                }
                val obj = JSONObject(jsonText)
                val passed = obj.optBoolean("passed", false)
                val solvedCount = obj.optInt("solvedCount", 0)
                val totalAssigned = obj.optInt("totalAssigned", assigned.size)
                val summary = obj.optString("summary").ifBlank {
                    if (passed) "All $solvedCount/$totalAssigned practice questions verified accurately."
                    else "Only $solvedCount/$totalAssigned questions could be verified. Please complete and re-upload."
                }

                _state.value = PracticeAiState.Loading("Saving verification result…")
                featureRepo.saveVerifiedPracticePdf(
                    paper = paper,
                    upload = upload,
                    passed = passed,
                    aiSummary = summary
                ).onSuccess {
                    _state.value = PracticeAiState.Success(
                        message = if (passed) {
                            "AI Verified Complete! $solvedCount/$totalAssigned correct. Notification sent."
                        } else {
                            "Needs Retry: $summary"
                        },
                        passed = passed
                    )
                }.onFailure { err ->
                    _state.value = PracticeAiState.Error(err.localizedMessage ?: "Could not save verification result.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(PRACTICE_TAG, "PDF AI verification timed out", e)
                _state.value = PracticeAiState.Error("AI verification timed out. Please retry with a smaller PDF.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(PRACTICE_TAG, "PDF AI verification failed", e)
                _state.value = PracticeAiState.Error(e.localizedMessage ?: "Could not verify PDF right now.")
            }
        }
    }

    private fun parsePracticeQuestions(rawJson: String): List<PracticeQuestionItem> {
        val obj = JSONObject(rawJson)
        val arr = obj.optJSONArray("questions") ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                val prompt = item.optString("prompt").trim()
                if (prompt.isBlank()) continue
                add(
                    PracticeQuestionItem(
                        id = "p${i + 1}",
                        sourceQNo = item.optString("sourceQNo").ifBlank { "Q${(i / 3) + 1}" },
                        sourceTopic = item.optString("sourceTopic").trim(),
                        prompt = prompt,
                        hint = item.optString("hint").trim()
                    )
                )
            }
        }
    }
}
