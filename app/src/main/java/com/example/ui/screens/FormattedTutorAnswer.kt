package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AcademyTheme

private sealed interface TutorBlock {
    data object Divider : TutorBlock
    data class SectionHeader(val title: String) : TutorBlock
    data class StepHeader(val number: String, val text: String) : TutorBlock
    data class FinalAnswer(val text: String) : TutorBlock
    data class Equation(val formula: String) : TutorBlock
    data class Bullet(val label: String?, val content: String) : TutorBlock
    data class Paragraph(val text: String) : TutorBlock
}

/**
 * Clean single-line preview string for history cards (strips markdown and LaTeX noise).
 */
fun formatTutorPreviewText(raw: String): String {
    return raw.lines()
        .map { it.trim() }
        .filter { it.isNotEmpty() && !DIVIDER_REGEX.matches(it) }
        .joinToString(" ") { line ->
            line.replace(HEADING_PREFIX_REGEX, "")
                .replace(BULLET_PREFIX_REGEX, "")
                .replace("**", "")
                .let { cleanLatexAndMath(it) }
        }
        .replace(Regex("\\s+"), " ")
        .trim()
}

/**
 * Converts a single math/LaTeX string (like MCQ option or prompt) into crisp Unicode text.
 */
fun formatInlineMathText(raw: String): String =
    cleanLatexAndMath(raw.replace("**", "").trim())

@Composable
fun FormattedTutorAnswer(
    answerText: String,
    modifier: Modifier = Modifier
) {
    val blocks = remember(answerText) { parseTutorBlocks(answerText) }
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        blocks.forEachIndexed { index, block ->
            when (block) {
                is TutorBlock.Divider -> {
                    if (index > 0 && index < blocks.lastIndex) {
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 4.dp),
                            color = AcademyTheme.semantic.cardBorder.copy(alpha = 0.7f)
                        )
                    }
                }

                is TutorBlock.SectionHeader -> {
                    val isGiven = block.title.contains("given", ignoreCase = true) ||
                        block.title.contains("concept", ignoreCase = true) ||
                        block.title.contains("formula", ignoreCase = true)
                    Spacer(Modifier.height(if (index == 0) 0.dp else 4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (isGiven) AcademyTheme.semantic.infoContainer
                                    else MaterialTheme.colorScheme.primaryContainer
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isGiven) Icons.Rounded.MenuBook else Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = if (isGiven) AcademyTheme.semantic.info else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        Text(
                            text = cleanLatexAndMath(block.title).trimEnd(':'),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.1.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                is TutorBlock.StepHeader -> {
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = block.number,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            )
                        }
                        Text(
                            text = buildFormattedSpan(block.text),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                lineHeight = 22.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                is TutorBlock.Equation -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, AcademyTheme.semantic.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = block.formula,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                    lineHeight = 21.sp
                                ),
                                color = AcademyTheme.semantic.goldAccent
                            )
                        }
                    }
                }

                is TutorBlock.Bullet -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 8.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 8.dp)
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.75f))
                        )
                        val bodyText = if (block.label != null) {
                            buildAnnotatedString {
                                withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
                                    append(cleanLatexAndMath(block.label))
                                    append(": ")
                                }
                                append(buildFormattedSpan(block.content))
                            }
                        } else {
                            buildFormattedSpan(block.content)
                        }
                        Text(
                            text = bodyText,
                            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                is TutorBlock.FinalAnswer -> {
                    Spacer(Modifier.height(4.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = AcademyTheme.semantic.successContainer.copy(alpha = 0.85f),
                        border = BorderStroke(1.5.dp, AcademyTheme.semantic.success.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Final Answer",
                                tint = AcademyTheme.semantic.success,
                                modifier = Modifier.padding(top = 2.dp).size(20.dp)
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "FINAL ANSWER",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.8.sp
                                    ),
                                    color = AcademyTheme.semantic.success
                                )
                                Text(
                                    text = buildFormattedSpan(block.text),
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        lineHeight = 24.sp
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                is TutorBlock.Paragraph -> {
                    Text(
                        text = buildFormattedSpan(block.text),
                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

private val DIVIDER_REGEX = Regex("^[-*_]{3,}$")
private val HEADING_PREFIX_REGEX = Regex("^#{1,4}\\s+")
private val BULLET_PREFIX_REGEX = Regex("^[\\*\\-•]\\s+")
private val STEP_REGEX = Regex("^(?:\\*\\*)?(?:Step\\s+(\\d+)|(\\d+)\\.)(?:\\*\\*)?\\s*[:\\-–]?\\s*(.*)$", RegexOption.IGNORE_CASE)
private val FINAL_ANSWER_REGEX = Regex("^(?:#{1,4}\\s*)?(?:\\*\\*)?(?:Final\\s+Answer|Answer)(?:\\*\\*)?\\s*:?\\s*(.*)$", RegexOption.IGNORE_CASE)
private val BOLD_ONLY_HEADING_REGEX = Regex("^\\*\\*([^*]{2,60})\\*\\*:?$")
private val PLAIN_SECTION_HEADER_REGEX = Regex("^(Given\\s*/\\s*Concept|Given|Concept|Formula|Key\\s+Formula|Step-by-Step\\s+Solution|Solution)\\s*:$", RegexOption.IGNORE_CASE)

private fun parseTutorBlocks(raw: String): List<TutorBlock> {
    val lines = raw.lines()
    val result = mutableListOf<TutorBlock>()
    var i = 0
    while (i < lines.size) {
        val rawLine = lines[i].trim()
        if (rawLine.isEmpty()) {
            i++
            continue
        }

        // Skip horizontal divider lines (collapse consecutive dividers)
        if (DIVIDER_REGEX.matches(rawLine)) {
            if (result.isNotEmpty() && result.last() !is TutorBlock.Divider) {
                result.add(TutorBlock.Divider)
            }
            i++
            continue
        }

        // Final Answer block (also consumes next line if the header stood alone)
        val finalMatch = FINAL_ANSWER_REGEX.matchEntire(rawLine)
        if (finalMatch != null && (rawLine.contains("Final Answer", ignoreCase = true) || rawLine.startsWith("###"))) {
            var body = finalMatch.groupValues[1].replace("**", "").trim()
            if (body.isEmpty()) {
                val collected = mutableListOf<String>()
                var j = i + 1
                while (j < lines.size && lines[j].trim().isNotEmpty() && !DIVIDER_REGEX.matches(lines[j].trim())) {
                    collected.add(lines[j].trim().replace(BULLET_PREFIX_REGEX, ""))
                    j++
                }
                if (collected.isNotEmpty()) {
                    body = collected.joinToString("\n")
                    i = j - 1
                }
            }
            if (body.isNotEmpty()) {
                result.add(TutorBlock.FinalAnswer(body))
                i++
                continue
            }
        }

        // Markdown heading (#, ##, ###)
        if (HEADING_PREFIX_REGEX.containsMatchIn(rawLine)) {
            val title = rawLine.replace(HEADING_PREFIX_REGEX, "").replace("**", "").trim()
            if (title.isNotEmpty()) {
                result.add(TutorBlock.SectionHeader(title))
            }
            i++
            continue
        }

        // Standalone bold heading like "**Given / Concept:**"
        val boldHeading = BOLD_ONLY_HEADING_REGEX.matchEntire(rawLine)
        if (boldHeading != null) {
            val inner = boldHeading.groupValues[1].trim()
            val stepInside = STEP_REGEX.matchEntire(inner)
            if (stepInside != null) {
                val num = stepInside.groupValues[1].ifEmpty { stepInside.groupValues[2] }
                result.add(TutorBlock.StepHeader(num, stepInside.groupValues[3].trim()))
            } else {
                result.add(TutorBlock.SectionHeader(inner))
            }
            i++
            continue
        }

        // Plain section headers like "Given / Concept:" or "Step-by-Step Solution:"
        val plainSection = PLAIN_SECTION_HEADER_REGEX.matchEntire(rawLine)
        if (plainSection != null) {
            result.add(TutorBlock.SectionHeader(plainSection.groupValues[1].trim()))
            i++
            continue
        }

        // Step 1: ... / 1. ...
        val stepMatch = STEP_REGEX.matchEntire(rawLine)
        if (stepMatch != null) {
            val num = stepMatch.groupValues[1].ifEmpty { stepMatch.groupValues[2] }
            val body = stepMatch.groupValues[3].trim()
            if (body.isNotEmpty()) {
                result.add(TutorBlock.StepHeader(num, body))
                i++
                continue
            }
        }

        // Bullet line (* ..., - ..., • ...)
        if (BULLET_PREFIX_REGEX.containsMatchIn(rawLine)) {
            val item = rawLine.replace(BULLET_PREFIX_REGEX, "").trim()
            if (isPureMathLine(item)) {
                val cleaned = cleanLatexAndMath(item)
                if (isSubstantialEquation(cleaned)) {
                    result.add(TutorBlock.Equation(cleaned))
                } else {
                    result.add(TutorBlock.Bullet(null, cleaned))
                }
            } else {
                val colonIdx = item.indexOf(':')
                if (colonIdx in 2..36 && !item.substring(0, colonIdx).contains('$')) {
                    val label = item.substring(0, colonIdx).replace("**", "").trim()
                    val rest = item.substring(colonIdx + 1).trim()
                    if (isPureMathLine(rest)) {
                        val cleanedRest = cleanLatexAndMath(rest)
                        if (isSubstantialEquation(cleanedRest)) {
                            result.add(TutorBlock.Bullet(label, ""))
                            result.add(TutorBlock.Equation(cleanedRest))
                        } else {
                            result.add(TutorBlock.Bullet(label, cleanedRest))
                        }
                    } else {
                        result.add(TutorBlock.Bullet(label, rest))
                    }
                } else {
                    result.add(TutorBlock.Bullet(null, item))
                }
            }
            i++
            continue
        }

        // Standalone display/inline equation line ($$...$$, \[...\], or purely $...$)
        if (isPureMathLine(rawLine)) {
            result.add(TutorBlock.Equation(cleanLatexAndMath(rawLine)))
            i++
            continue
        }

        // Default paragraph
        result.add(TutorBlock.Paragraph(rawLine))
        i++
    }
    return result
}

private fun isSubstantialEquation(cleaned: String): Boolean =
    cleaned.length >= 12 || cleaned.contains('/') || cleaned.contains('√') ||
        cleaned.contains('±') || cleaned.contains('∛') || cleaned.contains('Δ')

private fun isPureMathLine(line: String): Boolean {
    val t = line.trim()
    if (t.isEmpty()) return false
    if ((t.startsWith("$$") && t.endsWith("$$")) ||
        (t.startsWith("\\[") && t.endsWith("\\]")) ||
        (t.startsWith("\\(") && t.endsWith("\\)"))
    ) {
        return true
    }
    if (t.startsWith("$") && t.endsWith("$") && t.length > 2) {
        // Ensure there are no other prose words outside the single $...$ pair
        val middle = t.substring(1, t.length - 1)
        if (!middle.contains('$')) return true
    }
    return false
}

private fun buildFormattedSpan(raw: String): AnnotatedString = buildAnnotatedString {
    val cleaned = cleanLatexAndMath(raw)
    var cursor = 0
    while (cursor < cleaned.length) {
        val boldStart = cleaned.indexOf("**", cursor)
        val italicStart = findSingleAsterisk(cleaned, cursor)
        val nextStart = listOfNotNull(
            boldStart.takeIf { it >= 0 },
            italicStart.takeIf { it >= 0 }
        ).minOrNull()

        if (nextStart == null) {
            append(cleaned.substring(cursor))
            break
        }

        append(cleaned.substring(cursor, nextStart))
        if (nextStart == boldStart) {
            val end = cleaned.indexOf("**", boldStart + 2)
            if (end == -1) {
                append(cleaned.substring(boldStart))
                break
            }
            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                append(cleaned.substring(boldStart + 2, end))
            }
            cursor = end + 2
        } else {
            val end = findSingleAsterisk(cleaned, italicStart + 1)
            if (end == -1) {
                append(cleaned.substring(italicStart))
                break
            }
            withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                append(cleaned.substring(italicStart + 1, end))
            }
            cursor = end + 1
        }
    }
}

private fun findSingleAsterisk(text: String, fromIndex: Int): Int {
    var idx = text.indexOf('*', fromIndex)
    while (idx != -1) {
        val prevIsStar = idx > 0 && text[idx - 1] == '*'
        val nextIsStar = idx + 1 < text.length && text[idx + 1] == '*'
        val nextIsSpace = idx + 1 < text.length && text[idx + 1].isWhitespace()
        if (!prevIsStar && !nextIsStar && !nextIsSpace) return idx
        idx = text.indexOf('*', idx + 1)
    }
    return -1
}

private fun cleanLatexAndMath(input: String): String {
    var s = input
        .replace("`", "")
        .replace("$$", "")
        .replace("\\[", "")
        .replace("\\]", "")
        .replace("\\(", "")
        .replace("\\)", "")
        .replace("$", "")
        .replace("\\left", "")
        .replace("\\right", "")
        .replace("\\quad", "  ")
        .replace("\\qquad", "   ")
        .replace("\\,", " ")
        .replace("\\;", " ")
        .replace("\\!", "")
        .replace("\\%", "%")

    // Unwrap \text{...}, \mathrm{...}, \mathbf{...}, \mathit{...}, \boxed{...}, \overline{...}
    val wrappers = listOf("\\text", "\\mathrm", "\\mathbf", "\\mathit", "\\textbf", "\\boxed", "\\operatorname", "\\overline")
    wrappers.forEach { cmd ->
        s = replaceUnaryCommand(s, cmd) { inner -> inner }
    }

    // Replace \frac{a}{b} and \dfrac{a}{b} and \tfrac{a}{b}
    listOf("\\dfrac", "\\tfrac", "\\frac").forEach { cmd ->
        s = replaceBinaryCommand(s, cmd) { num, den ->
            val n = num.trim()
            val d = den.trim()
            val nOut = if (needsParens(n)) "($n)" else n
            val dOut = if (needsParens(d)) "($d)" else d
            "$nOut / $dOut"
        }
    }

    // Replace \sqrt[3]{x} and \sqrt{x}
    s = replaceSqrtWithRoot(s)
    s = replaceUnaryCommand(s, "\\sqrt") { inner ->
        val t = inner.trim()
        if (t.length <= 4 && !t.contains(' ') && !t.contains('+') && !t.contains('-')) "√$t"
        else "√($t)"
    }

    // Replace common LaTeX symbols & Greek letters
    val symbolReplacements = listOf(
        "\\leftrightarrow" to "↔",
        "\\Leftrightarrow" to "⇔",
        "\\rightarrow" to "→",
        "\\Rightarrow" to "⇒",
        "\\leftarrow" to "←",
        "\\Leftarrow" to "⇐",
        "\\implies" to "⇒",
        "\\therefore" to "∴",
        "\\because" to "∵",
        "\\triangle" to "△",
        "\\parallel" to "∥",
        "\\degree" to "°",
        "\\approx" to "≈",
        "\\propto" to "∝",
        "\\notin" to "∉",
        "\\subset" to "⊂",
        "\\subseteq" to "⊆",
        "\\infty" to "∞",
        "\\times" to "×",
        "\\cdot" to "·",
        "\\equiv" to "≡",
        "\\angle" to "∠",
        "\\Delta" to "Δ",
        "\\delta" to "δ",
        "\\alpha" to "α",
        "\\theta" to "θ",
        "\\gamma" to "γ",
        "\\sigma" to "σ",
        "\\omega" to "ω",
        "\\Omega" to "Ω",
        "\\lambda" to "λ",
        "\\beta" to "β",
        "\\perp" to "⊥",
        "\\neq" to "≠",
        "\\leq" to "≤",
        "\\geq" to "≥",
        "\\div" to "÷",
        "\\sum" to "∑",
        "\\int" to "∫",
        "\\cup" to "∪",
        "\\cap" to "∩",
        "\\pm" to "±",
        "\\mp" to "∓",
        "\\le" to "≤",
        "\\ge" to "≥",
        "\\ne" to "≠",
        "\\pi" to "π",
        "\\mu" to "μ",
        "\\to" to "→",
        "\\in" to "∈",
        "\\sin" to "sin",
        "\\cos" to "cos",
        "\\tan" to "tan",
        "\\cot" to "cot",
        "\\sec" to "sec",
        "\\csc" to "cosec",
        "\\log" to "log",
        "\\ln" to "ln",
        "\\lim" to "lim",
        "\\circ" to "°"
    )
    symbolReplacements.forEach { (latex, unicode) ->
        s = s.replace(latex, unicode)
    }

    // Degree shorthand like ^° or ^{\circ}
    s = s.replace("^°", "°").replace("^{°}", "°")

    // Superscripts ^{...} and ^x
    s = replaceSupSub(s, '^', SUPERSCRIPT_MAP)
    // Subscripts _{...} and _x
    s = replaceSupSub(s, '_', SUBSCRIPT_MAP)

    // Remove any leftover stray braces around simple math expressions
    s = s.replace(Regex("\\s{2,}"), " ").trim()
    return s
}

private fun needsParens(expr: String): Boolean {
    return expr.contains('+') || expr.contains('-') || expr.contains(' ') ||
        expr.contains('×') || expr.contains('±') || expr.contains('/')
}

private fun readBracedArg(text: String, startIndex: Int): Pair<String, Int>? {
    var idx = startIndex
    while (idx < text.length && text[idx].isWhitespace()) idx++
    if (idx >= text.length || text[idx] != '{') return null
    var depth = 0
    val start = idx + 1
    while (idx < text.length) {
        when (text[idx]) {
            '{' -> depth++
            '}' -> {
                depth--
                if (depth == 0) {
                    return text.substring(start, idx) to (idx + 1)
                }
            }
        }
        idx++
    }
    return null
}

private fun replaceUnaryCommand(
    text: String,
    command: String,
    transform: (String) -> String
): String {
    var current = text
    var guard = 0
    while (guard++ < 30) {
        val pos = current.indexOf(command)
        if (pos == -1) break
        val afterCmd = pos + command.length
        if (afterCmd < current.length && current[afterCmd].isLetter()) break
        val arg = readBracedArg(current, afterCmd) ?: break
        current = current.substring(0, pos) + transform(arg.first) + current.substring(arg.second)
    }
    return current
}

private fun replaceBinaryCommand(
    text: String,
    command: String,
    transform: (String, String) -> String
): String {
    var current = text
    var guard = 0
    while (guard++ < 30) {
        val pos = current.indexOf(command)
        if (pos == -1) break
        val first = readBracedArg(current, pos + command.length) ?: break
        val second = readBracedArg(current, first.second) ?: break
        current = current.substring(0, pos) + transform(first.first, second.first) + current.substring(second.second)
    }
    return current
}

private fun replaceSqrtWithRoot(text: String): String {
    val regex = Regex("""\\sqrt\[(\d+)\]""")
    var current = text
    var guard = 0
    while (guard++ < 15) {
        val match = regex.find(current) ?: break
        val degree = match.groupValues[1]
        val arg = readBracedArg(current, match.range.last + 1) ?: break
        val prefix = when (degree) {
            "2" -> "√"
            "3" -> "∛"
            "4" -> "∜"
            else -> "${toScript(degree, SUPERSCRIPT_MAP)}√"
        }
        val inner = arg.first.trim()
        val formatted = if (inner.length <= 3) "$prefix$inner" else "$prefix($inner)"
        current = current.substring(0, match.range.first) + formatted + current.substring(arg.second)
    }
    return current
}

private fun replaceSupSub(text: String, marker: Char, scriptMap: Map<Char, Char>): String {
    val braced = Regex("""\${marker}\{([^}]+)\}""")
    var s = braced.replace(text) { m ->
        val inner = m.groupValues[1]
        val converted = inner.map { scriptMap[it] ?: return@replace m.value }.joinToString("")
        converted
    }
    val single = Regex("""\${marker}([0-9a-zA-Z+\-])""")
    s = single.replace(s) { m ->
        val ch = m.groupValues[1][0]
        scriptMap[ch]?.toString() ?: m.value
    }
    return s
}

private fun toScript(value: String, scriptMap: Map<Char, Char>): String =
    value.map { scriptMap[it] ?: it }.joinToString("")

private val SUPERSCRIPT_MAP = mapOf(
    '0' to '⁰', '1' to '¹', '2' to '²', '3' to '³', '4' to '⁴',
    '5' to '⁵', '6' to '⁶', '7' to '⁷', '8' to '⁸', '9' to '⁹',
    '+' to '⁺', '-' to '⁻', '=' to '⁼', '(' to '⁽', ')' to '⁾',
    'n' to 'ⁿ', 'i' to 'ⁱ', 'x' to 'ˣ', 'y' to 'ʸ'
)

private val SUBSCRIPT_MAP = mapOf(
    '0' to '₀', '1' to '₁', '2' to '₂', '3' to '₃', '4' to '₄',
    '5' to '₅', '6' to '₆', '7' to '₇', '8' to '₈', '9' to '₉',
    '+' to '₊', '-' to '₋', '=' to '₌', '(' to '₍', ')' to '₎',
    'a' to 'ₐ', 'e' to 'ₑ', 'i' to 'ᵢ', 'n' to 'ₙ', 'o' to 'ₒ',
    'x' to 'ₓ'
)
