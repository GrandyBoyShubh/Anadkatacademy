package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.viewmodel.NcertQuestionSource
import com.example.viewmodel.PaperQuestion
import com.example.viewmodel.PaperQuestionType

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditPaperQuestionDialog(
    initial: PaperQuestion?,
    onDismiss: () -> Unit,
    onSave: (PaperQuestion) -> Unit
) {
    var sectionType by remember(initial) { mutableStateOf(initial?.sectionType ?: PaperQuestionType.SA) }
    var source by remember(initial) { mutableStateOf(initial?.source ?: NcertQuestionSource.EXERCISE) }
    var sourceRef by remember(initial) { mutableStateOf(initial?.sourceRef ?: "") }
    var marksText by remember(initial) { mutableStateOf((initial?.marks ?: sectionType.defaultMarks).toString()) }
    var questionText by remember(initial) { mutableStateOf(initial?.questionText ?: "") }
    var optA by remember(initial) { mutableStateOf(initial?.options?.getOrNull(0) ?: "") }
    var optB by remember(initial) { mutableStateOf(initial?.options?.getOrNull(1) ?: "") }
    var optC by remember(initial) { mutableStateOf(initial?.options?.getOrNull(2) ?: "") }
    var optD by remember(initial) { mutableStateOf(initial?.options?.getOrNull(3) ?: "") }
    var correctIdx by remember(initial) { mutableIntStateOf(initial?.correctOptionIndex ?: 0) }
    var answerKey by remember(initial) { mutableStateOf(initial?.answerKey ?: "") }
    var solutionSteps by remember(initial) { mutableStateOf(initial?.solutionSteps ?: "") }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (initial == null) "Add NCERT Question" else "Edit Question",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Question Type", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PaperQuestionType.entries.forEach { t ->
                        FilterChip(
                            selected = sectionType == t,
                            onClick = {
                                sectionType = t
                                if (initial == null) marksText = t.defaultMarks.toString()
                            },
                            label = { Text(t.shortLabel) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                Text("NCERT Source", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    NcertQuestionSource.entries.forEach { s ->
                        FilterChip(
                            selected = source == s,
                            onClick = { source = s },
                            label = { Text(s.badge) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = sourceRef,
                        onValueChange = { sourceRef = it },
                        label = { Text("Ref (e.g. Ex 4.3 Q5)") },
                        singleLine = true,
                        modifier = Modifier.weight(1.6f)
                    )
                    OutlinedTextField(
                        value = marksText,
                        onValueChange = { marksText = it.filter(Char::isDigit).take(2) },
                        label = { Text("Marks") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(0.8f)
                    )
                }

                OutlinedTextField(
                    value = questionText,
                    onValueChange = { questionText = it },
                    label = { Text("Question Wording") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth().testTag("paper_edit_question_input")
                )

                if (sectionType == PaperQuestionType.MCQ) {
                    Text("MCQ Options (Tap letter to mark correct)", style = MaterialTheme.typography.labelMedium)
                    val opts = listOf("A" to optA, "B" to optB, "C" to optC, "D" to optD)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("A", "B", "C", "D").forEachIndexed { idx, letter ->
                            FilterChip(
                                selected = correctIdx == idx,
                                onClick = { correctIdx = idx },
                                label = { Text("Ans: $letter") },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                    OutlinedTextField(value = opts[0].second, onValueChange = { optA = it }, label = { Text("Option A") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = opts[1].second, onValueChange = { optB = it }, label = { Text("Option B") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = opts[2].second, onValueChange = { optC = it }, label = { Text("Option C") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = opts[3].second, onValueChange = { optD = it }, label = { Text("Option D") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }

                OutlinedTextField(
                    value = answerKey,
                    onValueChange = { answerKey = it },
                    label = { Text("Answer Key") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = solutionSteps,
                    onValueChange = { solutionSteps = it },
                    label = { Text("Detailed Solution / Marking Steps") },
                    minLines = 2,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )

                validationError?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val q = questionText.trim()
                    if (q.isEmpty()) {
                        validationError = "Please enter question wording."
                        return@Button
                    }
                    val opts = if (sectionType == PaperQuestionType.MCQ) {
                        listOf(optA.trim(), optB.trim(), optC.trim(), optD.trim())
                    } else emptyList()
                    if (sectionType == PaperQuestionType.MCQ && opts.any { it.isEmpty() }) {
                        validationError = "Please fill all 4 MCQ options."
                        return@Button
                    }
                    val marks = marksText.toIntOrNull()?.coerceIn(1, 10) ?: sectionType.defaultMarks
                    val safeAns = answerKey.trim().ifBlank {
                        if (opts.size == 4) "${('A' + correctIdx)}) ${opts[correctIdx]}" else ""
                    }
                    onSave(
                        (initial ?: PaperQuestion()).copy(
                            sectionType = sectionType,
                            source = source,
                            sourceRef = sourceRef.trim(),
                            marks = marks,
                            questionText = q,
                            options = opts,
                            correctOptionIndex = if (opts.size == 4) correctIdx else 0,
                            answerKey = safeAns,
                            solutionSteps = solutionSteps.trim()
                        )
                    )
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.heightIn(min = 48.dp).testTag("paper_edit_question_save")
            ) {
                Text("Save Question")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Cancel")
            }
        }
    )
}
