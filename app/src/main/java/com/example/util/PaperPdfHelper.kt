package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.viewmodel.GeneratedPaper
import com.example.viewmodel.PaperQuestion
import com.example.viewmodel.PaperQuestionType
import com.example.viewmodel.PaperSetVariant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Generates authentic, print-ready classic Indian board / coaching exam PDFs.
 * - Student Question Paper PDF NEVER exposes textbook source tags (Exemplar / Exercise / Example).
 * - Classic black-and-white serif exam-sheet typography saves ink and looks genuinely printed.
 */
object PaperPdfHelper {

    private const val PAGE_W = 595
    private const val PAGE_H = 842
    private const val OUTER = 28f
    private const val MARGIN = 40f
    private const val CONTENT_W = PAGE_W - MARGIN * 2

    private val INK = Color.rgb(18, 18, 18)
    private val SUBTLE = Color.rgb(85, 85, 85)
    private val RULE = Color.rgb(40, 40, 40)
    private val LIGHT_RULE = Color.rgb(175, 175, 175)
    private val WATERMARK = Color.argb(14, 20, 20, 20)

    private val SERIF: Typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
    private val SERIF_BOLD: Typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
    private val SERIF_ITALIC: Typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
    private val SANS_BOLD: Typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)

    private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        val result = mutableListOf<String>()
        text.split('\n').forEach { para ->
            val words = para.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
            if (words.isEmpty()) {
                result.add("")
                return@forEach
            }
            var line = StringBuilder()
            for (word in words) {
                val candidate = if (line.isEmpty()) word else "$line $word"
                if (paint.measureText(candidate) <= maxWidth) {
                    line = StringBuilder(candidate)
                } else {
                    if (line.isNotEmpty()) result.add(line.toString())
                    if (paint.measureText(word) <= maxWidth) {
                        line = StringBuilder(word)
                    } else {
                        var chunk = StringBuilder()
                        for (ch in word) {
                            val next = chunk.toString() + ch
                            if (paint.measureText(next) > maxWidth && chunk.isNotEmpty()) {
                                result.add(chunk.toString())
                                chunk = StringBuilder(ch.toString())
                            } else {
                                chunk.append(ch)
                            }
                        }
                        line = chunk
                    }
                }
            }
            if (line.isNotEmpty()) result.add(line.toString())
        }
        return result
    }

    private fun drawPageFrame(canvas: Canvas, watermarkText: String) {
        val border = Paint().apply {
            color = RULE
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
        }
        canvas.drawRect(OUTER, OUTER, PAGE_W - OUTER, PAGE_H - OUTER, border)

        if (watermarkText.isNotBlank()) {
            val wm = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = WATERMARK
                textSize = 34f
                typeface = SERIF_BOLD
                textAlign = Paint.Align.CENTER
            }
            canvas.save()
            canvas.rotate(-34f, PAGE_W / 2f, PAGE_H / 2f)
            canvas.drawText(watermarkText.take(40), PAGE_W / 2f, PAGE_H / 2f, wm)
            canvas.restore()
        }
    }

    private fun drawClassicExamHeader(
        canvas: Canvas,
        paper: GeneratedPaper,
        docLabel: String,
        setLabel: String?,
        showStudentFields: Boolean
    ): Float {
        var y = 50f

        val academyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = INK
            textSize = 15.5f
            typeface = SERIF_BOLD
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.04f
        }
        val addressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = SUBTLE
            textSize = 8.2f
            typeface = SERIF
            textAlign = Paint.Align.CENTER
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = INK
            textSize = 12f
            typeface = SERIF_BOLD
            textAlign = Paint.Align.CENTER
        }
        val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = INK
            textSize = 9.2f
            typeface = SERIF_BOLD
        }
        val metaNormal = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = INK
            textSize = 9.2f
            typeface = SERIF
        }
        val rulePaint = Paint().apply { color = RULE; strokeWidth = 1.2f }
        val thinRule = Paint().apply { color = RULE; strokeWidth = 0.6f }

        canvas.drawText("MIT SIR'S ANADKAT ACADEMY", PAGE_W / 2f, y, academyPaint)
        y += 12f
        canvas.drawText(
            "${paper.branch.label}  •  Ph: ${paper.branch.phone}",
            PAGE_W / 2f, y, addressPaint
        )
        y += 16f

        val headline = if (docLabel == "QUESTION PAPER") paper.title.uppercase() else "${paper.title.uppercase()}  —  $docLabel"
        canvas.drawText(headline.take(64), PAGE_W / 2f, y, titlePaint)
        y += 8f

        // Classic double horizontal rule
        canvas.drawLine(MARGIN, y, PAGE_W - MARGIN, y, rulePaint)
        canvas.drawLine(MARGIN, y + 2.5f, PAGE_W - MARGIN, y + 2.5f, thinRule)
        y += 16f

        // Left & Right metadata block
        canvas.drawText("Class: ${paper.grade} (${paper.board.label})", MARGIN, y, metaPaint)
        val timeStr = "Time Allowed: ${paper.durationMinutes} mins"
        canvas.drawText(timeStr, PAGE_W - MARGIN - metaPaint.measureText(timeStr), y, metaPaint)
        y += 13f

        canvas.drawText("Subject: ${paper.subject}", MARGIN, y, metaPaint)
        val marksStr = "Maximum Marks: ${paper.totalMarks}"
        canvas.drawText(marksStr, PAGE_W - MARGIN - metaPaint.measureText(marksStr), y, metaPaint)
        y += 13f

        if (paper.chapters.isNotBlank()) {
            val ch = "Syllabus: ${paper.chapters}".take(68)
            canvas.drawText(ch, MARGIN, y, metaNormal)
        }
        if (setLabel != null) {
            val setText = setLabel.uppercase()
            val setPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = INK
                textSize = 9.5f
                typeface = SANS_BOLD
                textAlign = Paint.Align.CENTER
            }
            val bw = 54f
            val boxLeft = PAGE_W - MARGIN - bw
            val boxTop = y - 10.5f
            val boxStroke = Paint().apply { color = INK; style = Paint.Style.STROKE; strokeWidth = 1.1f }
            canvas.drawRect(boxLeft, boxTop, boxLeft + bw, boxTop + 15f, boxStroke)
            canvas.drawText(setText, boxLeft + bw / 2f, y + 0.5f, setPaint)
        }
        y += 8f
        canvas.drawLine(MARGIN, y, PAGE_W - MARGIN, y, thinRule)
        y += 13f

        if (showStudentFields) {
            val fPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = INK
                textSize = 8.8f
                typeface = SERIF
            }
            canvas.drawText("Student Name: ______________________________", MARGIN, y, fPaint)
            canvas.drawText("Roll No: _________   Date: __ / __ / ____", PAGE_W - MARGIN - 190f, y, fPaint)
            y += 9f
            canvas.drawLine(MARGIN, y, PAGE_W - MARGIN, y, thinRule)
            y += 13f
        }

        return y
    }

    private fun drawFooter(canvas: Canvas, leftText: String, pageLabel: String, showPto: Boolean) {
        val rule = Paint().apply { color = LIGHT_RULE; strokeWidth = 0.6f }
        canvas.drawLine(MARGIN, PAGE_H - 44f, PAGE_W - MARGIN, PAGE_H - 44f, rule)
        val fp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = SUBTLE
            textSize = 8f
            typeface = SERIF_ITALIC
        }
        canvas.drawText(leftText, MARGIN, PAGE_H - 33f, fp)
        val center = Paint(fp).apply { textAlign = Paint.Align.CENTER }
        canvas.drawText(pageLabel, PAGE_W / 2f, PAGE_H - 33f, center)
        if (showPto) {
            val right = Paint(fp).apply { typeface = SERIF_BOLD; color = INK; textAlign = Paint.Align.RIGHT }
            canvas.drawText("P.T.O.", PAGE_W - MARGIN, PAGE_H - 33f, right)
        }
    }

    private fun writeCachePdf(context: Context, doc: PdfDocument, fileName: String): File {
        val dir = File(context.cacheDir, "papers").apply { mkdirs() }
        val safeName = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_").take(80)
        val file = File(dir, safeName)
        return try {
            FileOutputStream(file).use { out -> doc.writeTo(out) }
            file
        } finally {
            runCatching { doc.close() }
        }
    }

    fun shareExistingPdf(context: Context, file: File, title: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(
            Intent.createChooser(intent, "Share $title").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        )
    }

    /**
     * Generates the student-ready Question Paper PDF.
     * ZERO source labels (no Exemplar / Exercise / Example hints) appear anywhere on the paper.
     */
    suspend fun generateQuestionPaperPdf(
        context: Context,
        paper: GeneratedPaper,
        sets: List<PaperSetVariant>
    ): Result<File> = withContext(Dispatchers.IO) {
        val doc = PdfDocument()
        try {
            var docPageNum = 0
            val instrPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = SUBTLE; textSize = 8.4f; typeface = SERIF_ITALIC }
            val secTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = INK
                textSize = 10f
                typeface = SERIF_BOLD
                textAlign = Paint.Align.CENTER
            }
            val secSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = SUBTLE
                textSize = 8.2f
                typeface = SERIF_ITALIC
                textAlign = Paint.Align.CENTER
            }
            val qPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; textSize = 9.9f; typeface = SERIF }
            val qNumPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; textSize = 9.9f; typeface = SERIF_BOLD }
            val optPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; textSize = 9.4f; typeface = SERIF }
            val marksPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = INK
                textSize = 9.2f
                typeface = SERIF_BOLD
                textAlign = Paint.Align.RIGHT
            }
            val thinRule = Paint().apply { color = LIGHT_RULE; strokeWidth = 0.6f }

            sets.forEach { variant ->
                var setPageNum = 1
                var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, ++docPageNum).create())
                var canvas = page.canvas
                drawPageFrame(canvas, paper.watermarkText)
                var y = drawClassicExamHeader(canvas, paper, "QUESTION PAPER", variant.setLabel, showStudentFields = true)

                fun nextPage() {
                    drawFooter(canvas, "${paper.title} • ${variant.setLabel}", "Page $setPageNum", showPto = true)
                    doc.finishPage(page)
                    setPageNum += 1
                    page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, ++docPageNum).create())
                    canvas = page.canvas
                    drawPageFrame(canvas, paper.watermarkText)
                    // Compact continuation header
                    val cont = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = SUBTLE; textSize = 8.5f; typeface = SERIF_ITALIC }
                    canvas.drawText(paper.title, MARGIN, 44f, cont)
                    val sr = "${variant.setLabel} (contd.)"
                    canvas.drawText(sr, PAGE_W - MARGIN - cont.measureText(sr), 44f, cont)
                    canvas.drawLine(MARGIN, 48f, PAGE_W - MARGIN, 48f, thinRule)
                    y = 66f
                }

                fun ensureSpace(needed: Float) {
                    if (y + needed > PAGE_H - 54f) nextPage()
                }

                // Classic General Instructions
                val instHead = Paint(qNumPaint).apply { textSize = 8.8f }
                canvas.drawText("General Instructions:", MARGIN, y, instHead)
                y += 11f
                listOf(
                    "1. All questions are compulsory. Attempt all questions neatly in the space/sheet provided.",
                    "2. Marks for each question are indicated in brackets on the right margin.",
                    "3. Write your Name, Roll Number, and Set Code (${variant.setLabel}) clearly on your answer sheet."
                ).forEach { line ->
                    canvas.drawText(line, MARGIN + 6f, y, instrPaint)
                    y += 10.5f
                }
                y += 4f
                canvas.drawLine(MARGIN, y, PAGE_W - MARGIN, y, thinRule)
                y += 14f

                val sectionLetters = listOf("A", "B", "C", "D", "E")
                val usedSections = variant.questions.map { it.sectionType }.distinct()
                var lastSection: PaperQuestionType? = null
                var qNumber = 0
                val numColW = 24f
                val marksColW = 30f
                val qTextW = CONTENT_W - numColW - marksColW

                variant.questions.forEach { q: PaperQuestion ->
                    if (q.sectionType != lastSection) {
                        lastSection = q.sectionType
                        val secIdx = usedSections.indexOf(lastSection).coerceAtLeast(0)
                        val secItems = variant.questions.filter { it.sectionType == lastSection }
                        val secMarks = secItems.sumOf { it.marks }
                        ensureSpace(40f)
                        y += 4f
                        canvas.drawText(
                            "SECTION ${sectionLetters.getOrElse(secIdx) { "" }} — ${q.sectionType.label.uppercase()}",
                            PAGE_W / 2f, y, secTitlePaint
                        )
                        y += 10.5f
                        canvas.drawText(
                            "(${secItems.size} question${if (secItems.size == 1) "" else "s"}  •  $secMarks marks)",
                            PAGE_W / 2f, y, secSubPaint
                        )
                        y += 5f
                        canvas.drawLine(PAGE_W / 2f - 70f, y, PAGE_W / 2f + 70f, y, thinRule)
                        y += 14f
                    }

                    qNumber += 1
                    val qLines = wrapText(q.questionText, qPaint, qTextW)

                    // Option layout: 2×2 grid if short enough, otherwise 1 per line
                    val letters = listOf("a", "b", "c", "d")
                    val halfColW = (qTextW - 14f) / 2f
                    val useTwoCol = q.isMcq && q.options.all { optPaint.measureText("(a) $it") <= halfColW }
                    val optLineGroups = if (q.isMcq) {
                        if (useTwoCol) emptyList()
                        else q.options.mapIndexed { i, opt -> wrapText("(${letters[i]}) $opt", optPaint, qTextW - 12f) }
                    } else emptyList()
                    val optHeight = when {
                        !q.isMcq -> 0f
                        useTwoCol -> 28f
                        else -> optLineGroups.sumOf { it.size } * 12.5f + 4f
                    }

                    ensureSpace(qLines.size * 13.5f + optHeight + 12f)

                    canvas.drawText("$qNumber.", MARGIN, y, qNumPaint)
                    canvas.drawText("[${q.marks}]", PAGE_W - MARGIN, y, marksPaint)
                    qLines.forEachIndexed { idx, ln ->
                        canvas.drawText(ln, MARGIN + numColW, y + idx * 13.2f, qPaint)
                    }
                    y += qLines.size * 13.2f + 3f

                    if (q.isMcq) {
                        if (useTwoCol) {
                            canvas.drawText("(a) ${q.options[0]}", MARGIN + numColW + 4f, y, optPaint)
                            canvas.drawText("(b) ${q.options[1]}", MARGIN + numColW + 4f + halfColW + 10f, y, optPaint)
                            y += 13f
                            canvas.drawText("(c) ${q.options[2]}", MARGIN + numColW + 4f, y, optPaint)
                            canvas.drawText("(d) ${q.options[3]}", MARGIN + numColW + 4f + halfColW + 10f, y, optPaint)
                            y += 13f
                        } else {
                            optLineGroups.forEach { lines ->
                                lines.forEach { ln ->
                                    canvas.drawText(ln, MARGIN + numColW + 4f, y, optPaint)
                                    y += 12.5f
                                }
                            }
                            y += 2f
                        }
                    }
                    y += 8f
                }

                // Clean exam end marker
                ensureSpace(22f)
                y += 8f
                val endPaint = Paint(secTitlePaint).apply { textSize = 9f; typeface = SERIF_ITALIC; color = SUBTLE }
                canvas.drawText("— End of Question Paper —", PAGE_W / 2f, y, endPaint)

                drawFooter(canvas, "${paper.title} • ${variant.setLabel}", "Page $setPageNum", showPto = false)
                doc.finishPage(page)
            }

            Result.success(writeCachePdf(context, doc, "${paper.title}_QuestionPaper.pdf"))
        } catch (e: Exception) {
            runCatching { doc.close() }
            Result.failure(e)
        }
    }

    suspend fun generateAnswerKeyPdf(
        context: Context,
        paper: GeneratedPaper,
        sets: List<PaperSetVariant>,
        includeSourceRefs: Boolean = true
    ): Result<File> = withContext(Dispatchers.IO) {
        val doc = PdfDocument()
        try {
            var docPageNum = 0
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; textSize = 9.4f; typeface = SERIF }
            val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; textSize = 9.5f; typeface = SERIF_BOLD }
            val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = SUBTLE; textSize = 8f; typeface = SERIF_ITALIC }
            val linePaint = Paint().apply { color = LIGHT_RULE; strokeWidth = 0.6f }

            sets.forEach { variant ->
                var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, ++docPageNum).create())
                var canvas = page.canvas
                drawPageFrame(canvas, "")
                var y = drawClassicExamHeader(canvas, paper, "ANSWER KEY", variant.setLabel, showStudentFields = false)

                fun ensureSpace(needed: Float) {
                    if (y + needed > PAGE_H - 52f) {
                        drawFooter(canvas, "Answer Key • ${variant.setLabel}", "Page $docPageNum", showPto = true)
                        doc.finishPage(page)
                        page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, ++docPageNum).create())
                        canvas = page.canvas
                        drawPageFrame(canvas, "")
                        y = 54f
                    }
                }

                // Table header
                canvas.drawText("Q.No", MARGIN, y, boldPaint)
                canvas.drawText("Marks", MARGIN + 42f, y, boldPaint)
                canvas.drawText("Answer", MARGIN + 88f, y, boldPaint)
                if (includeSourceRefs) {
                    canvas.drawText("Ref (Teacher)", PAGE_W - MARGIN - 110f, y, boldPaint)
                }
                y += 6f
                canvas.drawLine(MARGIN, y, PAGE_W - MARGIN, y, Paint().apply { color = RULE; strokeWidth = 0.9f })
                y += 13f

                val ansWidth = if (includeSourceRefs) CONTENT_W - 206f else CONTENT_W - 92f
                variant.questions.forEachIndexed { idx, q ->
                    val ans = q.answerKey.ifBlank {
                        if (q.isMcq) {
                            val safeIdx = q.correctOptionIndex.coerceIn(0, q.options.lastIndex)
                            "(${('a' + safeIdx)}) ${q.options[safeIdx]}"
                        } else "See Solutions"
                    }
                    val lines = wrapText(ans, textPaint, ansWidth)
                    ensureSpace(lines.size * 12.5f + 12f)
                    canvas.drawText("${idx + 1}.", MARGIN, y, boldPaint)
                    canvas.drawText("${q.marks}", MARGIN + 46f, y, textPaint)
                    lines.forEachIndexed { i, ln ->
                        canvas.drawText(ln, MARGIN + 88f, y + i * 12.5f, textPaint)
                    }
                    if (includeSourceRefs) {
                        val ref = if (q.sourceRef.isNotBlank()) "${q.source.badge}: ${q.sourceRef}" else q.source.badge
                        canvas.drawText(ref.take(24), PAGE_W - MARGIN - 110f, y, mutedPaint)
                    }
                    y += lines.size * 12.5f + 5f
                    canvas.drawLine(MARGIN, y - 2f, PAGE_W - MARGIN, y - 2f, linePaint)
                    y += 8f
                }

                drawFooter(canvas, "Answer Key • ${variant.setLabel}", "Page $docPageNum", showPto = false)
                doc.finishPage(page)
            }

            Result.success(writeCachePdf(context, doc, "${paper.title}_AnswerKey.pdf"))
        } catch (e: Exception) {
            runCatching { doc.close() }
            Result.failure(e)
        }
    }

    suspend fun generateDetailedSolutionsPdf(
        context: Context,
        paper: GeneratedPaper,
        canonicalSet: PaperSetVariant,
        includeSourceRefs: Boolean = true
    ): Result<File> = withContext(Dispatchers.IO) {
        val doc = PdfDocument()
        try {
            var docPageNum = 1
            var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, docPageNum).create())
            var canvas = page.canvas
            drawPageFrame(canvas, "")
            var y = drawClassicExamHeader(canvas, paper, "SOLUTIONS", canonicalSet.setLabel, showStudentFields = false)

            val bold = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; textSize = 9.7f; typeface = SERIF_BOLD }
            val body = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; textSize = 9.3f; typeface = SERIF }
            val refPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = SUBTLE; textSize = 8f; typeface = SERIF_ITALIC }
            val linePaint = Paint().apply { color = LIGHT_RULE; strokeWidth = 0.6f }

            fun ensureSpace(needed: Float) {
                if (y + needed > PAGE_H - 52f) {
                    drawFooter(canvas, "Solutions • ${canonicalSet.setLabel}", "Page $docPageNum", showPto = true)
                    doc.finishPage(page)
                    page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, ++docPageNum).create())
                    canvas = page.canvas
                    drawPageFrame(canvas, "")
                    y = 54f
                }
            }

            canonicalSet.questions.forEachIndexed { idx, q ->
                val qLines = wrapText("${idx + 1}. ${q.questionText}  [${q.marks} Marks]", bold, CONTENT_W)
                val solText = q.solutionSteps.ifBlank { q.answerKey }
                val sLines = wrapText(solText, body, CONTENT_W - 14f)
                val ansLines = wrapText("Answer: ${q.answerKey}", bold, CONTENT_W - 14f)
                ensureSpace((qLines.size + sLines.size + ansLines.size) * 12.5f + 26f)

                if (includeSourceRefs) {
                    val ref = if (q.sourceRef.isNotBlank()) "${q.source.label} — ${q.sourceRef}" else q.source.label
                    canvas.drawText(ref, MARGIN, y, refPaint)
                    y += 10.5f
                }
                qLines.forEach { ln ->
                    canvas.drawText(ln, MARGIN, y, bold)
                    y += 12.5f
                }
                y += 2f
                sLines.forEach { ln ->
                    canvas.drawText(ln, MARGIN + 12f, y, body)
                    y += 12.2f
                }
                ansLines.forEach { ln ->
                    canvas.drawText(ln, MARGIN + 12f, y, bold)
                    y += 12.5f
                }
                y += 5f
                canvas.drawLine(MARGIN, y - 2f, PAGE_W - MARGIN, y - 2f, linePaint)
                y += 10f
            }

            drawFooter(canvas, "Solutions • ${canonicalSet.setLabel}", "Page $docPageNum", showPto = false)
            doc.finishPage(page)
            Result.success(writeCachePdf(context, doc, "${paper.title}_Solutions.pdf"))
        } catch (e: Exception) {
            runCatching { doc.close() }
            Result.failure(e)
        }
    }

    suspend fun generateOmrSheetPdf(
        context: Context,
        paper: GeneratedPaper
    ): Result<File> = withContext(Dispatchers.IO) {
        val doc = PdfDocument()
        try {
            val totalMcqs = paper.mcqCount.coerceAtLeast(20).coerceAtMost(60)
            val page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, 1).create())
            val canvas = page.canvas
            drawPageFrame(canvas, "")
            var y = drawClassicExamHeader(canvas, paper, "OMR SHEET", null, showStudentFields = true)

            val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; style = Paint.Style.STROKE; strokeWidth = 0.9f }
            val label = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; textSize = 9.2f; typeface = SERIF_BOLD }
            val tiny = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; textSize = 7.8f; typeface = SANS_BOLD; textAlign = Paint.Align.CENTER }

            canvas.drawText("Set Code (darken one):", MARGIN, y + 3f, label)
            listOf("A", "B", "C", "D", "E").forEachIndexed { idx, s ->
                val cx = MARGIN + 132f + idx * 32f
                canvas.drawCircle(cx, y, 8.5f, stroke)
                canvas.drawText(s, cx, y + 3f, tiny)
            }
            y += 28f

            canvas.drawText("Darken ONE bubble completely for each question using a black/blue ballpoint pen.", MARGIN, y, Paint(label).apply { typeface = SERIF_ITALIC; color = SUBTLE })
            y += 22f

            val cols = 3
            val rowsPerCol = (totalMcqs + cols - 1) / cols
            val colW = CONTENT_W / cols
            val letters = listOf("A", "B", "C", "D")

            for (i in 0 until totalMcqs) {
                val col = i / rowsPerCol
                val row = i % rowsPerCol
                val xStart = MARGIN + col * colW
                val ry = y + row * 26f
                canvas.drawText("${i + 1}.", xStart + 4f, ry + 3f, label)
                letters.forEachIndexed { oIdx, letter ->
                    val cx = xStart + 38f + oIdx * 28f
                    canvas.drawCircle(cx, ry, 8.5f, stroke)
                    canvas.drawText(letter, cx, ry + 2.8f, tiny)
                }
            }

            drawFooter(canvas, "OMR Answer Sheet", "Page 1", showPto = false)
            doc.finishPage(page)
            Result.success(writeCachePdf(context, doc, "${paper.title}_OMR.pdf"))
        } catch (e: Exception) {
            runCatching { doc.close() }
            Result.failure(e)
        }
    }
}
