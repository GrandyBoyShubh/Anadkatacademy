package com.example.data

import android.content.Context
import android.net.Uri
import com.example.R
import com.example.viewmodel.NcertQuestionSource
import com.example.viewmodel.PaperQuestion
import com.example.viewmodel.PaperQuestionType
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.util.UUID

data class BankQuestion(
    val id: String = "",
    val board: String = AcademicBoard.CBSE.name,
    val grade: Long = 10L,
    val subject: String = "Mathematics",
    val chapter: String = "",
    val sectionType: String = PaperQuestionType.SA.name,
    val source: String = NcertQuestionSource.EXERCISE.name,
    val sourceRef: String = "",
    val marks: Long = 2L,
    val questionText: String = "",
    val options: List<String> = emptyList(),
    val correctOptionIndex: Long = 0L,
    val answerKey: String = "",
    val solutionSteps: String = "",
    val language: String = DoubtLanguage.ENGLISH.name,
    val createdByUid: String = "",
    val createdByName: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    val gradeInt: Int get() = grade.toInt().coerceIn(6, 12)
    val marksInt: Int get() = marks.toInt().coerceIn(1, 10)
    val boardEnum: AcademicBoard get() = AcademicBoard.fromRaw(board)
    val sectionEnum: PaperQuestionType get() = PaperQuestionType.fromRaw(sectionType)
    val sourceEnum: NcertQuestionSource get() = NcertQuestionSource.fromRaw(source)
    val languageEnum: DoubtLanguage
        get() = DoubtLanguage.entries.firstOrNull { it.name.equals(language, true) } ?: DoubtLanguage.ENGLISH

    fun toPaperQuestion(): PaperQuestion = PaperQuestion(
        id = id.ifBlank { UUID.randomUUID().toString() },
        sectionType = if (sectionEnum == PaperQuestionType.MCQ && options.size != 4) PaperQuestionType.VSA else sectionEnum,
        source = sourceEnum,
        sourceRef = sourceRef,
        marks = marksInt,
        questionText = questionText,
        options = if (options.size == 4) options else emptyList(),
        correctOptionIndex = correctOptionIndex.toInt().coerceIn(0, 3),
        answerKey = answerKey,
        solutionSteps = solutionSteps
    )
}

class QuestionBankRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth
    private val col = db.collection("questionBank")

    private fun requireUid(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Please sign in to access the Question Bank.")

    fun observeAllQuestions(): Flow<List<BankQuestion>> =
        col.snapshots().map { snap ->
            snap.documents.mapNotNull { doc ->
                doc.toObject(BankQuestion::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?.copy(id = doc.id)
            }.sortedWith(
                compareBy<BankQuestion>({ it.gradeInt }, { it.subject.lowercase() }, { it.chapter.lowercase() }, { it.sourceRef.lowercase() })
            )
        }

    private fun toCreateMap(q: BankQuestion, uid: String, creatorName: String): Map<String, Any> {
        val cleanOpts = if (q.sectionEnum == PaperQuestionType.MCQ && q.options.size == 4) {
            q.options.map { it.trim().take(250) }
        } else {
            emptyList()
        }
        val safeType = if (q.sectionEnum == PaperQuestionType.MCQ && cleanOpts.size != 4) {
            PaperQuestionType.VSA
        } else q.sectionEnum
        return mapOf(
            "board" to q.boardEnum.name,
            "grade" to q.gradeInt.toLong(),
            "subject" to q.subject.trim().take(60).ifBlank { "General" },
            "chapter" to q.chapter.trim().take(120).ifBlank { "General" },
            "sectionType" to safeType.name,
            "source" to q.sourceEnum.name,
            "sourceRef" to q.sourceRef.trim().take(80),
            "marks" to q.marksInt.toLong(),
            "questionText" to q.questionText.trim().take(2000),
            "options" to cleanOpts,
            "correctOptionIndex" to (if (cleanOpts.size == 4) q.correctOptionIndex.toInt().coerceIn(0, 3) else 0).toLong(),
            "answerKey" to q.answerKey.trim().take(1000),
            "solutionSteps" to q.solutionSteps.trim().take(3000),
            "language" to q.languageEnum.name,
            "createdByUid" to uid,
            "createdByName" to creatorName.trim().take(100).ifBlank { "Faculty" },
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    suspend fun addQuestion(q: BankQuestion, creatorName: String): Result<String> = runCatching {
        val uid = requireUid()
        if (q.questionText.trim().length < 2) {
            throw IllegalArgumentException("Question wording is too short.")
        }
        val ref = col.document()
        ref.set(toCreateMap(q, uid, creatorName)).await()
        ref.id
    }

    suspend fun addQuestionsBatch(questions: List<BankQuestion>, creatorName: String): Result<Int> = runCatching {
        val uid = requireUid()
        val valid = questions.filter { it.questionText.trim().length >= 2 }
        if (valid.isEmpty()) throw IllegalArgumentException("No valid questions to import.")
        var saved = 0
        valid.chunked(350).forEach { chunk ->
            val batch = db.batch()
            chunk.forEach { q ->
                batch.set(col.document(), toCreateMap(q, uid, creatorName))
                saved += 1
            }
            batch.commit().await()
        }
        saved
    }

    suspend fun updateQuestion(q: BankQuestion): Result<Unit> = runCatching {
        requireUid()
        if (q.id.isBlank()) throw IllegalArgumentException("Missing question ID.")
        val cleanOpts = if (q.sectionEnum == PaperQuestionType.MCQ && q.options.size == 4) {
            q.options.map { it.trim().take(250) }
        } else emptyList()
        val safeType = if (q.sectionEnum == PaperQuestionType.MCQ && cleanOpts.size != 4) {
            PaperQuestionType.VSA
        } else q.sectionEnum
        col.document(q.id).update(
            mapOf(
                "board" to q.boardEnum.name,
                "grade" to q.gradeInt.toLong(),
                "subject" to q.subject.trim().take(60).ifBlank { "General" },
                "chapter" to q.chapter.trim().take(120).ifBlank { "General" },
                "sectionType" to safeType.name,
                "source" to q.sourceEnum.name,
                "sourceRef" to q.sourceRef.trim().take(80),
                "marks" to q.marksInt.toLong(),
                "questionText" to q.questionText.trim().take(2000),
                "options" to cleanOpts,
                "correctOptionIndex" to (if (cleanOpts.size == 4) q.correctOptionIndex.toInt().coerceIn(0, 3) else 0).toLong(),
                "answerKey" to q.answerKey.trim().take(1000),
                "solutionSteps" to q.solutionSteps.trim().take(3000),
                "language" to q.languageEnum.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun deleteQuestion(questionId: String): Result<Unit> = runCatching {
        requireUid()
        col.document(questionId).delete().await()
    }

    companion object {
        const val CSV_TEMPLATE =
            "chapter,source,sourceRef,type,marks,question,optA,optB,optC,optD,correct,answer,solution\n" +
                "\"Quadratic Equations\",EXERCISE,\"Ex 4.3 Q3\",SA,3,\"Find the roots of x² - 3x - 10 = 0.\",,,,,\"\",\"x = 5, -2\",\"Factor as (x - 5)(x + 2) = 0.\"\n" +
                "\"Quadratic Equations\",EXEMPLAR,\"Exemplar Ex 4.1 Q1\",MCQ,1,\"Which of the following is a quadratic equation?\",\"x² + 2x + 1 = (4 - x)² + 3\",\"-2x² = (5 - x)(2x - 2/5)\",\"x³ - x² = (x - 1)³\",\"None of these\",C,\"(c) x³ - x² = (x - 1)³\",\"Expanding (x - 1)³ cancels x³ leaving a quadratic equation.\""

        suspend fun parseImportUri(
            context: Context,
            uri: Uri,
            defaultBoard: AcademicBoard,
            defaultGrade: Int,
            defaultSubject: String,
            defaultLanguage: DoubtLanguage
        ): Result<List<BankQuestion>> = withContext(Dispatchers.IO) {
            runCatching {
                val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?.trim().orEmpty()
                if (raw.isEmpty()) throw IllegalArgumentException("Selected file is empty.")
                if (raw.startsWith("[")) {
                    parseJson(raw, defaultBoard, defaultGrade, defaultSubject, defaultLanguage)
                } else {
                    parseCsv(raw, defaultBoard, defaultGrade, defaultSubject, defaultLanguage)
                }
            }
        }

        private fun parseJson(
            raw: String,
            defaultBoard: AcademicBoard,
            defaultGrade: Int,
            defaultSubject: String,
            defaultLanguage: DoubtLanguage
        ): List<BankQuestion> {
            val arr = JSONArray(raw)
            val out = mutableListOf<BankQuestion>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val qText = o.optString("questionText").ifBlank { o.optString("question") }.trim()
                if (qText.length < 2) continue
                val optsArr = o.optJSONArray("options")
                val opts = mutableListOf<String>()
                if (optsArr != null) {
                    for (j in 0 until optsArr.length()) {
                        val s = optsArr.optString(j).trim()
                        if (s.isNotEmpty()) opts.add(s)
                    }
                }
                val type = PaperQuestionType.fromRaw(o.optString("sectionType").ifBlank { o.optString("type", "SA") })
                val correct = o.optInt("correctOptionIndex", 0).coerceIn(0, 3)
                out.add(
                    BankQuestion(
                        board = o.optString("board").ifBlank { defaultBoard.name },
                        grade = o.optInt("grade", defaultGrade).coerceIn(6, 12).toLong(),
                        subject = o.optString("subject").ifBlank { defaultSubject },
                        chapter = o.optString("chapter").ifBlank { "General" },
                        sectionType = type.name,
                        source = NcertQuestionSource.fromRaw(o.optString("source", "EXERCISE")).name,
                        sourceRef = o.optString("sourceRef").trim(),
                        marks = o.optInt("marks", type.defaultMarks).coerceIn(1, 10).toLong(),
                        questionText = qText,
                        options = if (opts.size == 4) opts else emptyList(),
                        correctOptionIndex = correct.toLong(),
                        answerKey = o.optString("answerKey").ifBlank { o.optString("answer") }.trim(),
                        solutionSteps = o.optString("solutionSteps").ifBlank { o.optString("solution") }.trim(),
                        language = o.optString("language").ifBlank { defaultLanguage.name }
                    )
                )
            }
            return out
        }

        private fun parseCsvLine(line: String): List<String> {
            val out = mutableListOf<String>()
            val cur = StringBuilder()
            var inQuotes = false
            var i = 0
            while (i < line.length) {
                val ch = line[i]
                when {
                    ch == '"' && inQuotes && i + 1 < line.length && line[i + 1] == '"' -> {
                        cur.append('"')
                        i += 1
                    }
                    ch == '"' -> inQuotes = !inQuotes
                    ch == ',' && !inQuotes -> {
                        out.add(cur.toString().trim())
                        cur.clear()
                    }
                    else -> cur.append(ch)
                }
                i += 1
            }
            out.add(cur.toString().trim())
            return out
        }

        private fun parseCsv(
            raw: String,
            defaultBoard: AcademicBoard,
            defaultGrade: Int,
            defaultSubject: String,
            defaultLanguage: DoubtLanguage
        ): List<BankQuestion> {
            val lines = raw.split(Regex("\\r?\\n")).filter { it.isNotBlank() }
            if (lines.size < 2) throw IllegalArgumentException("CSV must include a header row and at least 1 question row.")
            val headers = parseCsvLine(lines.first()).map { it.lowercase().trim() }
            fun idxOf(vararg keys: String): Int = headers.indexOfFirst { h -> keys.any { h == it } }
            val iChapter = idxOf("chapter")
            val iSubject = idxOf("subject")
            val iGrade = idxOf("grade", "class")
            val iBoard = idxOf("board")
            val iSource = idxOf("source")
            val iRef = idxOf("sourceref", "ref")
            val iType = idxOf("type", "sectiontype")
            val iMarks = idxOf("marks")
            val iQ = idxOf("question", "questiontext")
            val iA = idxOf("opta", "a")
            val iB = idxOf("optb", "b")
            val iC = idxOf("optc", "c")
            val iD = idxOf("optd", "d")
            val iCorrect = idxOf("correct", "correctoptionindex")
            val iAns = idxOf("answer", "answerkey")
            val iSol = idxOf("solution", "solutionsteps")
            if (iQ < 0) throw IllegalArgumentException("CSV is missing a 'question' column header.")

            fun col(cells: List<String>, idx: Int): String = if (idx in cells.indices) cells[idx].trim() else ""

            val out = mutableListOf<BankQuestion>()
            for (r in 1 until lines.size) {
                val cells = parseCsvLine(lines[r])
                val qText = col(cells, iQ)
                if (qText.length < 2) continue
                val type = PaperQuestionType.fromRaw(col(cells, iType).ifBlank { "SA" })
                val opts = listOf(col(cells, iA), col(cells, iB), col(cells, iC), col(cells, iD)).filter { it.isNotEmpty() }
                val correctRaw = col(cells, iCorrect).uppercase()
                val correctIdx = when (correctRaw) {
                    "A", "0" -> 0
                    "B", "1" -> 1
                    "C", "2" -> 2
                    "D", "3" -> 3
                    else -> 0
                }
                val marks = col(cells, iMarks).toIntOrNull()?.coerceIn(1, 10) ?: type.defaultMarks
                val grade = col(cells, iGrade).toIntOrNull()?.coerceIn(6, 12) ?: defaultGrade
                out.add(
                    BankQuestion(
                        board = col(cells, iBoard).ifBlank { defaultBoard.name },
                        grade = grade.toLong(),
                        subject = col(cells, iSubject).ifBlank { defaultSubject },
                        chapter = col(cells, iChapter).ifBlank { "General" },
                        sectionType = type.name,
                        source = NcertQuestionSource.fromRaw(col(cells, iSource).ifBlank { "EXERCISE" }).name,
                        sourceRef = col(cells, iRef),
                        marks = marks.toLong(),
                        questionText = qText,
                        options = if (opts.size == 4) opts else emptyList(),
                        correctOptionIndex = correctIdx.toLong(),
                        answerKey = col(cells, iAns),
                        solutionSteps = col(cells, iSol),
                        language = defaultLanguage.name
                    )
                )
            }
            return out
        }
    }
}
