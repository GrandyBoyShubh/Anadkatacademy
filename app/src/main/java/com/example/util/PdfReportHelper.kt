package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.AcademyFormat
import com.example.data.FeePayment
import com.example.data.StudentRecord
import com.example.data.TeacherDoubt
import com.example.data.TestResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.roundToInt

object PdfReportHelper {

    suspend fun shareFeeReceiptPdf(
        context: Context,
        student: StudentRecord?,
        payment: FeePayment
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val doc = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
            val page = doc.startPage(pageInfo)
            val canvas = page.canvas

            val headerPaint = Paint().apply {
                color = Color.parseColor("#0C3740")
                style = Paint.Style.FILL
            }
            canvas.drawRect(0f, 0f, 595f, 120f, headerPaint)

            val whiteTitle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 22f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val whiteSub = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#DDEEEF")
                textSize = 11f
            }
            canvas.drawText("MIT Sir's Anadkat Academy", 40f, 52f, whiteTitle)
            val branch = student?.branchEnum
            canvas.drawText(
                branch?.let { "${it.label} • ${it.phone}" } ?: "Ahmedabad • Classes 6–12 (CBSE, ICSE/ISC, GSEB, IB)",
                40f,
                74f,
                whiteSub
            )
            canvas.drawText(
                "OFFICIAL FEE RECEIPT",
                40f,
                98f,
                Paint(whiteSub).apply {
                    color = Color.parseColor("#D4E157")
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
            )

            val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#546E7A")
                textSize = 11f
            }
            val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#102027")
                textSize = 13f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val dividerPaint = Paint().apply {
                color = Color.parseColor("#CFD8DC")
                strokeWidth = 1f
            }

            var y = 165f
            fun drawRow(label: String, value: String) {
                canvas.drawText(label, 40f, y, labelPaint)
                canvas.drawText(value, 220f, y, valuePaint)
                y += 12f
                canvas.drawLine(40f, y, 555f, y, dividerPaint)
                y += 26f
            }

            drawRow("Receipt Number", payment.receiptNumber)
            drawRow("Payment Date", AcademyFormat.formatTimestamp(payment.paidAt))
            drawRow("Student Name", payment.studentName.ifBlank { student?.fullName.orEmpty() })
            if (student != null) {
                drawRow("Batch / Class", AcademyFormat.batchDisplayLabel(student.boardEnum, student.gradeInt, student.streamEnum, student.branchEnum))
                if (student.rollNumber.isNotBlank()) drawRow("Roll Number", student.rollNumber)
            }
            drawRow("Installment", payment.installmentLabel)
            drawRow("Payment Mode", payment.paymentModeEnum.label)
            if (payment.notes.isNotBlank()) drawRow("Notes", payment.notes)

            y += 10f
            val boxPaint = Paint().apply {
                color = Color.parseColor("#E8F5E9")
                style = Paint.Style.FILL
            }
            canvas.drawRoundRect(40f, y, 555f, y + 72f, 12f, 12f, boxPaint)
            canvas.drawText("AMOUNT RECEIVED", 60f, y + 26f, labelPaint)
            canvas.drawText(
                AcademyFormat.formatInr(payment.amountInr),
                60f,
                y + 54f,
                Paint(valuePaint).apply {
                    textSize = 24f
                    color = Color.parseColor("#1B5E20")
                }
            )
            if (student != null && student.totalAnnualFee > 0L) {
                canvas.drawText("REMAINING BALANCE", 330f, y + 26f, labelPaint)
                canvas.drawText(
                    AcademyFormat.formatInr(student.pendingFee),
                    330f,
                    y + 54f,
                    Paint(valuePaint).apply {
                        textSize = 18f
                        color = if (student.pendingFee == 0L) Color.parseColor("#1B5E20") else Color.parseColor("#B71C1C")
                    }
                )
            }

            val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#78909C")
                textSize = 10f
            }
            canvas.drawText("This is a digitally generated fee receipt from MIT Sir's Anadkat Academy.", 40f, 790f, footerPaint)
            if (branch != null) {
                canvas.drawText(branch.address.take(92), 40f, 808f, footerPaint)
            }

            doc.finishPage(page)

            val file = writePdfToCache(context, doc, "Fee_Receipt_${AcademyFormat.sanitizeId(payment.receiptNumber)}.pdf")
            doc.close()

            withContext(Dispatchers.Main) {
                sharePdfFile(context, file, "Fee Receipt • ${payment.receiptNumber}")
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun shareReportCardPdf(
        context: Context,
        studentName: String,
        student: StudentRecord?,
        results: List<TestResult>
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val doc = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
            val page = doc.startPage(pageInfo)
            val canvas = page.canvas

            val headerPaint = Paint().apply {
                color = Color.parseColor("#0C3740")
                style = Paint.Style.FILL
            }
            canvas.drawRect(0f, 0f, 595f, 120f, headerPaint)

            val whiteTitle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 22f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val whiteSub = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#DDEEEF")
                textSize = 11f
            }
            canvas.drawText("MIT Sir's Anadkat Academy", 40f, 52f, whiteTitle)
            canvas.drawText(
                student?.let { "${it.branchEnum.label} • ${AcademyFormat.batchDisplayLabel(it.boardEnum, it.gradeInt, it.streamEnum)}" }
                    ?: "Student Progress Report Card",
                40f,
                74f,
                whiteSub
            )
            canvas.drawText(
                "ACADEMIC PROGRESS REPORT",
                40f,
                98f,
                Paint(whiteSub).apply {
                    color = Color.parseColor("#D4E157")
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
            )

            val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#102027")
                textSize = 12f
            }
            val boldPaint = Paint(bodyPaint).apply {
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#546E7A")
                textSize = 10.5f
            }
            val dividerPaint = Paint().apply {
                color = Color.parseColor("#CFD8DC")
                strokeWidth = 1f
            }

            var y = 155f
            canvas.drawText("Student: $studentName", 40f, y, boldPaint)
            if (student != null && student.rollNumber.isNotBlank()) {
                canvas.drawText("Roll No: ${student.rollNumber}", 380f, y, bodyPaint)
            }
            y += 22f
            val avgPct = if (results.isEmpty()) 0 else results.map { it.percentage }.average().roundToInt()
            val attPct = student?.attendancePercent ?: 0
            canvas.drawText("Tests Evaluated: ${results.size}", 40f, y, mutedPaint)
            canvas.drawText("Average Score: $avgPct%", 210f, y, mutedPaint)
            canvas.drawText("Attendance: $attPct%", 380f, y, mutedPaint)
            y += 26f

            // Table header
            val tableHeaderBg = Paint().apply { color = Color.parseColor("#ECEFF1") }
            canvas.drawRect(40f, y - 14f, 555f, y + 12f, tableHeaderBg)
            canvas.drawText("Test / Subject", 48f, y + 3f, boldPaint.apply { textSize = 10.5f })
            canvas.drawText("Date", 280f, y + 3f, boldPaint)
            canvas.drawText("Marks", 375f, y + 3f, boldPaint)
            canvas.drawText("%", 455f, y + 3f, boldPaint)
            canvas.drawText("Grade", 500f, y + 3f, boldPaint)
            y += 28f

            val sorted = results.sortedByDescending { it.examDate }
            sorted.take(22).forEach { res ->
                canvas.drawText(res.testTitle.take(26), 48f, y, bodyPaint.apply { textSize = 10.5f })
                canvas.drawText(res.subject.take(26), 48f, y + 12f, mutedPaint.apply { textSize = 9.5f })
                canvas.drawText(AcademyFormat.formatDisplayDate(res.examDate), 280f, y + 4f, mutedPaint.apply { textSize = 10f })
                canvas.drawText("${trimZero(res.marksObtained)} / ${trimZero(res.maxMarks)}", 375f, y + 4f, bodyPaint)
                canvas.drawText("${res.percentage.roundToInt()}%", 455f, y + 4f, boldPaint)
                canvas.drawText(res.gradeLabel, 500f, y + 4f, boldPaint)
                y += 22f
                canvas.drawLine(40f, y, 555f, y, dividerPaint)
                y += 14f
            }

            if (results.isEmpty()) {
                canvas.drawText("No test results published yet.", 48f, y + 10f, mutedPaint)
            }

            val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#78909C")
                textSize = 10f
            }
            canvas.drawText("Generated on ${AcademyFormat.formatDisplayDate(AcademyFormat.todayIso())} • MIT Sir's Anadkat Academy", 40f, 800f, footerPaint)

            doc.finishPage(page)

            val safeName = AcademyFormat.sanitizeId(studentName.ifBlank { "student" })
            val file = writePdfToCache(context, doc, "Report_Card_${safeName}.pdf")
            doc.close()

            withContext(Dispatchers.Main) {
                sharePdfFile(context, file, "Report Card • $studentName")
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun buildSolutionPdfUpload(
        doubt: TeacherDoubt,
        solverName: String,
        solutionText: String
    ): Result<PreparedUploadFile> = withContext(Dispatchers.IO) {
        try {
            val cleanSolution = solutionText.trim()
            require(cleanSolution.isNotEmpty()) { "Write a solution explanation or attach a PDF file." }

            val pageW = 595
            val pageH = 842
            val marginX = 40f
            val contentW = pageW - (marginX * 2f)
            val footerY = 804f
            val maxBodyY = 770f

            val doc = PdfDocument()
            var pageNum = 1
            var page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
            var canvas = page.canvas

            val headerPaint = Paint().apply {
                color = Color.parseColor("#0C3740")
                style = Paint.Style.FILL
            }
            val whiteTitle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 20f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val whiteSub = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#DDEEEF")
                textSize = 10.5f
            }
            val accentSub = Paint(whiteSub).apply {
                color = Color.parseColor("#D4E157")
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#546E7A")
                textSize = 10f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#102027")
                textSize = 11.5f
            }
            val sectionTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0C3740")
                textSize = 13f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val boxBg = Paint().apply {
                color = Color.parseColor("#F1F5F7")
                style = Paint.Style.FILL
            }
            val qBoxBg = Paint().apply {
                color = Color.parseColor("#FFF8E1")
                style = Paint.Style.FILL
            }
            val dividerPaint = Paint().apply {
                color = Color.parseColor("#CFD8DC")
                strokeWidth = 1f
            }
            val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#78909C")
                textSize = 9.5f
            }

            fun drawFooter() {
                canvas.drawLine(marginX, footerY - 14f, pageW - marginX, footerY - 14f, dividerPaint)
                canvas.drawText(
                    "MIT Sir's Anadkat Academy • Doubt Solution Sheet • Page $pageNum",
                    marginX,
                    footerY,
                    footerPaint
                )
            }

            fun startNextPage(): Float {
                drawFooter()
                doc.finishPage(page)
                pageNum += 1
                page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
                canvas = page.canvas
                canvas.drawRect(0f, 0f, pageW.toFloat(), 54f, headerPaint)
                canvas.drawText("MIT Sir's Anadkat Academy • ${doubt.subject} Solution (cont.)", marginX, 34f, whiteSub)
                return 86f
            }

            fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
                val result = mutableListOf<String>()
                text.replace("\r\n", "\n").split("\n").forEach { rawLine ->
                    if (rawLine.isBlank()) {
                        result.add("")
                        return@forEach
                    }
                    val words = rawLine.trim().split(Regex("\\s+"))
                    var current = ""
                    words.forEach { word ->
                        val candidate = if (current.isEmpty()) word else "$current $word"
                        if (paint.measureText(candidate) <= maxWidth) {
                            current = candidate
                        } else {
                            if (current.isNotEmpty()) result.add(current)
                            // Break very long tokens gracefully
                            if (paint.measureText(word) > maxWidth) {
                                var chunk = ""
                                word.forEach { ch ->
                                    if (paint.measureText(chunk + ch) <= maxWidth) {
                                        chunk += ch
                                    } else {
                                        if (chunk.isNotEmpty()) result.add(chunk)
                                        chunk = ch.toString()
                                    }
                                }
                                current = chunk
                            } else {
                                current = word
                            }
                        }
                    }
                    if (current.isNotEmpty()) result.add(current)
                }
                return result
            }

            // Header banner
            canvas.drawRect(0f, 0f, pageW.toFloat(), 112f, headerPaint)
            canvas.drawText("MIT Sir's Anadkat Academy", marginX, 46f, whiteTitle)
            canvas.drawText("${doubt.subject} • ${doubt.batchLabel}", marginX, 68f, whiteSub)
            canvas.drawText("OFFICIAL DOUBT SOLUTION PDF", marginX, 92f, accentSub)

            // Metadata card
            var y = 132f
            canvas.drawRoundRect(marginX, y, pageW - marginX, y + 66f, 10f, 10f, boxBg)
            canvas.drawText("STUDENT", marginX + 14f, y + 20f, labelPaint)
            canvas.drawText(doubt.studentName.ifBlank { "Student" }.take(34), marginX + 14f, y + 36f, bodyPaint)
            canvas.drawText("SOLVED BY", 315f, y + 20f, labelPaint)
            canvas.drawText(solverName.ifBlank { "Faculty" }.take(30), 315f, y + 36f, bodyPaint)
            canvas.drawText(
                "DATE: ${AcademyFormat.formatDisplayDate(AcademyFormat.todayIso())}",
                marginX + 14f,
                y + 54f,
                labelPaint
            )
            if (doubt.hasQuestionAttachment) {
                canvas.drawText("ATTACHMENT: ${doubt.attachmentName.take(36)}", 230f, y + 54f, labelPaint)
            }
            y += 92f

            // Original Question
            canvas.drawText("Student's Doubt / Question", marginX, y, sectionTitlePaint)
            y += 10f
            val qText = doubt.message.ifBlank { "(See attached file: ${doubt.attachmentName})" }
            val qLines = wrapText(qText, bodyPaint, contentW - 28f).take(12)
            val qLineH = 16.5f
            val qBoxH = (qLines.size * qLineH) + 22f
            canvas.drawRoundRect(marginX, y, pageW - marginX, y + qBoxH, 8f, 8f, qBoxBg)
            var qy = y + 19f
            qLines.forEach { line ->
                canvas.drawText(line, marginX + 14f, qy, bodyPaint)
                qy += qLineH
            }
            y += qBoxH + 26f

            // Solution section
            canvas.drawText("Step-by-Step Solution", marginX, y, sectionTitlePaint)
            y += 10f
            canvas.drawLine(marginX, y, pageW - marginX, y, dividerPaint)
            y += 20f

            val sLines = wrapText(cleanSolution, bodyPaint, contentW)
            val lineH = 18f
            sLines.forEach { line ->
                if (y > maxBodyY) {
                    y = startNextPage()
                }
                if (line.isNotEmpty()) {
                    canvas.drawText(line, marginX, y, bodyPaint)
                }
                y += lineH
            }

            drawFooter()
            doc.finishPage(page)

            val out = ByteArrayOutputStream()
            doc.writeTo(out)
            doc.close()

            val pdfBytes = out.toByteArray()
            if (pdfBytes.size > MediaFileHelper.MAX_FILE_BYTES) {
                return@withContext Result.failure(
                    IllegalArgumentException("Generated PDF exceeds the 2 MB upload limit.")
                )
            }
            val chunks = MediaFileHelper.encodeToChunks(pdfBytes)
            val safeSubject = AcademyFormat.sanitizeId(doubt.subject.ifBlank { "Doubt" }).take(24)
            val safeStudent = AcademyFormat.sanitizeId(doubt.studentName.ifBlank { "Student" }).take(24)
            val fileName = "${safeSubject}_Solution_${safeStudent}.pdf"

            Result.success(
                PreparedUploadFile(
                    fileName = fileName,
                    mimeType = "application/pdf",
                    sizeBytes = pdfBytes.size.toLong(),
                    chunks = chunks
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun trimZero(value: Double): String =
        if (value == value.toLong().toDouble()) value.toLong().toString() else value.toString()

    private fun writePdfToCache(context: Context, doc: PdfDocument, fileName: String): File {
        val dir = File(context.cacheDir, "homework").apply { mkdirs() }
        val file = File(dir, fileName)
        FileOutputStream(file).use { out ->
            doc.writeTo(out)
        }
        return file
    }

    private fun sharePdfFile(context: Context, file: File, title: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(
            Intent.createChooser(shareIntent, "Share $title").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        )
    }

    suspend fun shareAttendanceSummaryPdf(
        context: Context,
        scopeLabel: String,
        students: List<StudentRecord>
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val pageW = 595
            val pageH = 842
            val marginX = 36f
            val doc = PdfDocument()
            val headerPaint = Paint().apply { color = Color.parseColor("#0C3740") }
            val whiteTitle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 20f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val whiteSub = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#DDEEEF")
                textSize = 10.5f
            }
            val bold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#102027")
                textSize = 10f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val body = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#102027")
                textSize = 9.5f
            }
            val muted = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#546E7A")
                textSize = 9f
            }
            val tableBg = Paint().apply { color = Color.parseColor("#ECEFF1") }
            val divider = Paint().apply { color = Color.parseColor("#CFD8DC"); strokeWidth = 0.8f }

            val sorted = students.sortedWith(compareBy({ it.branchEnum.name }, { it.gradeInt }, { it.fullName.lowercase() }))
            var pageNum = 1
            var page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
            var canvas = page.canvas

            fun drawHeader(first: Boolean): Float {
                val h = if (first) 104f else 52f
                canvas.drawRect(0f, 0f, pageW.toFloat(), h, headerPaint)
                if (first) {
                    canvas.drawText("MIT Sir's Anadkat Academy", marginX, 42f, whiteTitle)
                    canvas.drawText("Attendance Summary • $scopeLabel", marginX, 64f, whiteSub)
                    canvas.drawText(
                        "Generated ${AcademyFormat.formatDisplayDate(AcademyFormat.todayIso())} • ${sorted.size} Student(s)",
                        marginX, 84f, Paint(whiteSub).apply { color = Color.parseColor("#D4E157") }
                    )
                } else {
                    canvas.drawText("Attendance Summary • $scopeLabel (Page $pageNum)", marginX, 32f, whiteSub)
                }
                val ty = h + 24f
                canvas.drawRect(marginX, ty - 13f, pageW - marginX, ty + 9f, tableBg)
                canvas.drawText("Student", marginX + 6f, ty + 1f, bold)
                canvas.drawText("Class / Branch", 220f, ty + 1f, bold)
                canvas.drawText("Present", 378f, ty + 1f, bold)
                canvas.drawText("Total", 442f, ty + 1f, bold)
                canvas.drawText("Att %", 500f, ty + 1f, bold)
                return ty + 24f
            }

            var y = drawHeader(true)
            sorted.forEach { s ->
                if (y > 780f) {
                    canvas.drawText("Page $pageNum • MIT Sir's Anadkat Academy", marginX, 814f, muted)
                    doc.finishPage(page)
                    pageNum++
                    page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
                    canvas = page.canvas
                    y = drawHeader(false)
                }
                canvas.drawText(s.fullName.take(28), marginX + 6f, y, body)
                canvas.drawText(
                    "Cl ${s.gradeInt} ${s.boardEnum.shortLabel} • ${s.branchEnum.shortLabel}",
                    220f, y, muted
                )
                canvas.drawText("${s.attendancePresent}", 386f, y, body)
                canvas.drawText("${s.attendanceTotal}", 448f, y, body)
                val pctColor = if (s.attendanceTotal > 0 && s.attendancePercent < 75) "#B71C1C" else "#1B5E20"
                canvas.drawText(
                    if (s.attendanceTotal == 0L) "—" else "${s.attendancePercent}%",
                    502f, y, Paint(bold).apply { color = Color.parseColor(pctColor) }
                )
                y += 8f
                canvas.drawLine(marginX, y, pageW - marginX, y, divider)
                y += 16f
            }
            if (sorted.isEmpty()) {
                canvas.drawText("No students in selected scope.", marginX + 6f, y + 10f, muted)
            }
            canvas.drawText("Page $pageNum • MIT Sir's Anadkat Academy", marginX, 814f, muted)
            doc.finishPage(page)

            val file = writePdfToCache(context, doc, "Attendance_${AcademyFormat.sanitizeId(scopeLabel)}.pdf")
            doc.close()
            withContext(Dispatchers.Main) {
                sharePdfFile(context, file, "Attendance Summary • $scopeLabel")
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun shareFeeSummaryPdf(
        context: Context,
        scopeLabel: String,
        students: List<StudentRecord>
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val pageW = 595
            val pageH = 842
            val marginX = 36f
            val doc = PdfDocument()
            val headerPaint = Paint().apply { color = Color.parseColor("#0C3740") }
            val whiteTitle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 20f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val whiteSub = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#DDEEEF")
                textSize = 10.5f
            }
            val bold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#102027")
                textSize = 9.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val body = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#102027")
                textSize = 9.5f
            }
            val muted = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#546E7A")
                textSize = 8.8f
            }
            val tableBg = Paint().apply { color = Color.parseColor("#ECEFF1") }
            val divider = Paint().apply { color = Color.parseColor("#CFD8DC"); strokeWidth = 0.8f }

            val sorted = students.sortedWith(compareByDescending<StudentRecord> { it.pendingFee }.thenBy { it.fullName.lowercase() })
            val totalExpected = sorted.sumOf { it.totalAnnualFee }
            val totalPaid = sorted.sumOf { it.paidFee }
            val totalPending = (totalExpected - totalPaid).coerceAtLeast(0L)

            var pageNum = 1
            var page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
            var canvas = page.canvas

            fun drawHeader(first: Boolean): Float {
                val h = if (first) 114f else 52f
                canvas.drawRect(0f, 0f, pageW.toFloat(), h, headerPaint)
                if (first) {
                    canvas.drawText("MIT Sir's Anadkat Academy", marginX, 40f, whiteTitle)
                    canvas.drawText("Fee Register • $scopeLabel (${sorted.size} students)", marginX, 62f, whiteSub)
                    canvas.drawText(
                        "Collected: ${AcademyFormat.formatInr(totalPaid)}   •   Pending: ${AcademyFormat.formatInr(totalPending)}",
                        marginX, 84f, Paint(whiteSub).apply { color = Color.parseColor("#D4E157"); typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) }
                    )
                    canvas.drawText("Generated ${AcademyFormat.formatDisplayDate(AcademyFormat.todayIso())}", marginX, 102f, whiteSub)
                } else {
                    canvas.drawText("Fee Register • $scopeLabel (Page $pageNum)", marginX, 32f, whiteSub)
                }
                val ty = h + 24f
                canvas.drawRect(marginX, ty - 13f, pageW - marginX, ty + 9f, tableBg)
                canvas.drawText("Student", marginX + 6f, ty + 1f, bold)
                canvas.drawText("Class / Branch", 202f, ty + 1f, bold)
                canvas.drawText("Total", 336f, ty + 1f, bold)
                canvas.drawText("Paid", 404f, ty + 1f, bold)
                canvas.drawText("Pending", 472f, ty + 1f, bold)
                return ty + 24f
            }

            var y = drawHeader(true)
            sorted.forEach { s ->
                if (y > 780f) {
                    canvas.drawText("Page $pageNum • MIT Sir's Anadkat Academy", marginX, 814f, muted)
                    doc.finishPage(page)
                    pageNum++
                    page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
                    canvas = page.canvas
                    y = drawHeader(false)
                }
                canvas.drawText(s.fullName.take(24), marginX + 6f, y, body)
                canvas.drawText("Cl ${s.gradeInt} ${s.boardEnum.shortLabel} • ${s.branchEnum.shortLabel}", 202f, y, muted)
                canvas.drawText(AcademyFormat.formatInr(s.totalAnnualFee), 336f, y, body)
                canvas.drawText(AcademyFormat.formatInr(s.paidFee), 404f, y, body)
                val pendColor = if (s.pendingFee > 0L) "#B71C1C" else "#1B5E20"
                canvas.drawText(
                    AcademyFormat.formatInr(s.pendingFee),
                    472f, y, Paint(bold).apply { color = Color.parseColor(pendColor) }
                )
                y += 8f
                canvas.drawLine(marginX, y, pageW - marginX, y, divider)
                y += 16f
            }
            if (sorted.isEmpty()) {
                canvas.drawText("No students in selected scope.", marginX + 6f, y + 10f, muted)
            }
            canvas.drawText("Page $pageNum • MIT Sir's Anadkat Academy", marginX, 814f, muted)
            doc.finishPage(page)

            val file = writePdfToCache(context, doc, "Fees_${AcademyFormat.sanitizeId(scopeLabel)}.pdf")
            doc.close()
            withContext(Dispatchers.Main) {
                sharePdfFile(context, file, "Fee Register • $scopeLabel")
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun shareAttendanceCsv(
        context: Context,
        scopeLabel: String,
        students: List<StudentRecord>
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val sb = StringBuilder()
            sb.appendLine("Student Name,Roll No,Branch,Board,Class,Stream,Present,Total Sessions,Attendance %,Parent Phone")
            students.sortedBy { it.fullName.lowercase() }.forEach { s ->
                sb.appendLine(
                    listOf(
                        csvEscape(s.fullName),
                        csvEscape(s.rollNumber),
                        csvEscape(s.branchEnum.shortLabel),
                        csvEscape(s.boardEnum.shortLabel),
                        s.gradeInt.toString(),
                        csvEscape(s.streamEnum.label),
                        s.attendancePresent.toString(),
                        s.attendanceTotal.toString(),
                        "${s.attendancePercent}%",
                        csvEscape(s.parentPhone)
                    ).joinToString(",")
                )
            }
            val file = writeTextToCache(context, sb.toString(), "Attendance_${AcademyFormat.sanitizeId(scopeLabel)}.csv")
            withContext(Dispatchers.Main) {
                shareCsvFile(context, file, "Attendance CSV • $scopeLabel")
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun shareFeesCsv(
        context: Context,
        scopeLabel: String,
        students: List<StudentRecord>
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val sb = StringBuilder()
            sb.appendLine("Student Name,Roll No,Branch,Board,Class,Stream,Total Fee (INR),Paid Fee (INR),Pending Fee (INR),Status,Parent Phone")
            students.sortedByDescending { it.pendingFee }.forEach { s ->
                sb.appendLine(
                    listOf(
                        csvEscape(s.fullName),
                        csvEscape(s.rollNumber),
                        csvEscape(s.branchEnum.shortLabel),
                        csvEscape(s.boardEnum.shortLabel),
                        s.gradeInt.toString(),
                        csvEscape(s.streamEnum.label),
                        s.totalAnnualFee.toString(),
                        s.paidFee.toString(),
                        s.pendingFee.toString(),
                        csvEscape(s.feeStatusEnum.label),
                        csvEscape(s.parentPhone)
                    ).joinToString(",")
                )
            }
            val file = writeTextToCache(context, sb.toString(), "Fees_${AcademyFormat.sanitizeId(scopeLabel)}.csv")
            withContext(Dispatchers.Main) {
                shareCsvFile(context, file, "Fee Register CSV • $scopeLabel")
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun csvEscape(raw: String): String {
        val safe = raw.replace("\"", "\"\"")
        return "\"$safe\""
    }

    private fun writeTextToCache(context: Context, content: String, fileName: String): File {
        val dir = File(context.cacheDir, "homework").apply { mkdirs() }
        val file = File(dir, fileName)
        file.writeText(content)
        return file
    }

    private fun shareCsvFile(context: Context, file: File, title: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(
            Intent.createChooser(shareIntent, "Export $title").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        )
    }
}
