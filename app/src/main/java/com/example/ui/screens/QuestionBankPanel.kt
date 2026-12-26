package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AcademicBoard
import com.example.data.BankQuestion
import com.example.data.DoubtLanguage
import com.example.data.QuestionBankRepository
import com.example.ui.components.AcademyCard
import com.example.ui.components.EmptyStateView
import com.example.ui.components.StatusPill
import com.example.ui.theme.AcademyTheme
import com.example.viewmodel.NcertQuestionSource
import com.example.viewmodel.PaperQuestionType

private val BANK_SUBJECTS = listOf(
    "Mathematics", "Science", "Physics", "Chemistry", "Biology",
    "English", "Accountancy", "Economics", "Business Studies", "Social Studies"
)

@OptIn(ExperimentalLayoutApi::class)
fun LazyListScope.questionBankItems(
    questions: List<BankQuestion>,
    selectedIds: Set<String>,
    filterGrade: Int?,
    filterSubject: String?,
    filterChapter: String?,
    filterSource: NcertQuestionSource?,
    filterType: PaperQuestionType?,
    searchQuery: String,
    canDeleteAny: Boolean,
    currentUid: String,
    onFilterGrade: (Int?) -> Unit,
    onFilterSubject: (String?) -> Unit,
    onFilterChapter: (String?) -> Unit,
    onFilterSource: (NcertQuestionSource?) -> Unit,
    onFilterType: (PaperQuestionType?) -> Unit,
    onSearchChange: (String) -> Unit,
    onToggleSelect: (String) -> Unit,
    onSelectAllFiltered: (List<BankQuestion>) -> Unit,
    onClearSelection: () -> Unit,
    onAddClick: () -> Unit,
    onImportClick: () -> Unit,
    onEditClick: (BankQuestion) -> Unit,
    onDeleteClick: (BankQuestion) -> Unit
) {
    val availableChapters = questions
        .filter { (filterGrade == null || it.gradeInt == filterGrade) && (filterSubject == null || it.subject.equals(filterSubject, true)) }
        .map { it.chapter.trim() }
        .filter { it.isNotEmpty() }
        .distinct()
        .sorted()

    val qLower = searchQuery.trim().lowercase()
    val filtered = questions.filter { q ->
        (filterGrade == null || q.gradeInt == filterGrade) &&
            (filterSubject == null || q.subject.equals(filterSubject, true)) &&
            (filterChapter == null || q.chapter.equals(filterChapter, true)) &&
            (filterSource == null || q.sourceEnum == filterSource) &&
            (filterType == null || q.sectionEnum == filterType) &&
            (qLower.isEmpty() || "${q.questionText} ${q.chapter} ${q.sourceRef} ${q.subject}".lowercase().contains(qLower))
    }

    item {
        AcademyCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "YOUR QUESTION BANK (${questions.size})",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = AcademyTheme.semantic.goldAccent
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = onImportClick,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("bank_import_btn")
                        ) {
                            Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Import")
                        }
                        Button(
                            onClick = onAddClick,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("bank_add_btn")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add Q")
                        }
                    }
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    placeholder = { Text("Search chapter, Ex 4.3, or wording…") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("bank_search_input")
                )

                Text("Class", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = filterGrade == null,
                        onClick = { onFilterGrade(null) },
                        label = { Text("All") },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                    (6..12).forEach { g ->
                        FilterChip(
                            selected = filterGrade == g,
                            onClick = { onFilterGrade(if (filterGrade == g) null else g) },
                            label = { Text("$g") },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                Text("Subject", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = filterSubject == null,
                        onClick = { onFilterSubject(null) },
                        label = { Text("All") },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                    BANK_SUBJECTS.forEach { subj ->
                        FilterChip(
                            selected = filterSubject == subj,
                            onClick = { onFilterSubject(if (filterSubject == subj) null else subj) },
                            label = { Text(subj) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                if (availableChapters.isNotEmpty()) {
                    Text("Chapter", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = filterChapter == null,
                            onClick = { onFilterChapter(null) },
                            label = { Text("All Chapters") },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                        availableChapters.forEach { ch ->
                            FilterChip(
                                selected = filterChapter == ch,
                                onClick = { onFilterChapter(if (filterChapter == ch) null else ch) },
                                label = { Text(ch, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                }

                Text("Source & Type", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    NcertQuestionSource.entries.forEach { src ->
                        FilterChip(
                            selected = filterSource == src,
                            onClick = { onFilterSource(if (filterSource == src) null else src) },
                            label = { Text(src.badge) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                    PaperQuestionType.entries.forEach { t ->
                        FilterChip(
                            selected = filterType == t,
                            onClick = { onFilterType(if (filterType == t) null else t) },
                            label = { Text(t.shortLabel) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "${filtered.size} matching • ${selectedIds.size} ticked",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row {
                        if (filtered.isNotEmpty()) {
                            TextButton(onClick = { onSelectAllFiltered(filtered) }, modifier = Modifier.heightIn(min = 48.dp)) {
                                Text("Select All")
                            }
                        }
                        if (selectedIds.isNotEmpty()) {
                            TextButton(onClick = onClearSelection, modifier = Modifier.heightIn(min = 48.dp)) {
                                Text("Clear")
                            }
                        }
                    }
                }
            }
        }
    }

    if (filtered.isEmpty()) {
        item {
            EmptyStateView(
                title = if (questions.isEmpty()) "Your Question Bank is empty" else "No matching questions",
                subtitle = if (questions.isEmpty()) "Tap '+ Add Q' to save a question, 'Import' to bulk-load CSV/JSON, or scan an NCERT PDF/Photo and save it permanently here." else "Adjust your filters or search query.",
                icon = Icons.Rounded.Search
            )
        }
    } else {
        items(filtered, key = { it.id }) { q ->
            val checked = q.id in selectedIds
            val srcColor = when (q.sourceEnum) {
                NcertQuestionSource.EXEMPLAR -> AcademyTheme.semantic.info
                NcertQuestionSource.EXERCISE -> AcademyTheme.semantic.success
                NcertQuestionSource.EXAMPLE -> AcademyTheme.semantic.warning
                NcertQuestionSource.MANUAL -> MaterialTheme.colorScheme.onSurfaceVariant
            }
            val srcBg = when (q.sourceEnum) {
                NcertQuestionSource.EXEMPLAR -> AcademyTheme.semantic.infoContainer
                NcertQuestionSource.EXERCISE -> AcademyTheme.semantic.successContainer
                NcertQuestionSource.EXAMPLE -> AcademyTheme.semantic.warningContainer
                NcertQuestionSource.MANUAL -> MaterialTheme.colorScheme.surfaceVariant
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = if (checked) AcademyTheme.semantic.successContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    width = if (checked) 1.5.dp else 1.dp,
                    color = if (checked) AcademyTheme.semantic.success else AcademyTheme.semantic.cardBorder
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleSelect(q.id) }
                    .testTag("bank_q_card_${q.id}")
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Checkbox(
                        checked = checked,
                        onCheckedChange = { onToggleSelect(q.id) }
                    )
                    Column(
                        modifier = Modifier.weight(1f).padding(top = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StatusPill(
                                text = "Class ${q.gradeInt} • ${q.chapter.take(18)}",
                                color = MaterialTheme.colorScheme.onSurface,
                                containerColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                            StatusPill(
                                text = if (q.sourceRef.isNotBlank()) "${q.sourceEnum.badge} • ${q.sourceRef}" else q.sourceEnum.badge,
                                color = srcColor,
                                containerColor = srcBg
                            )
                            StatusPill(
                                text = "${q.sectionEnum.shortLabel} • ${q.marksInt}M",
                                color = AcademyTheme.semantic.goldAccent,
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                            )
                        }
                        Text(q.questionText, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        if (q.options.size == 4) {
                            val letters = listOf("a", "b", "c", "d")
                            Text(
                                q.options.mapIndexed { i, opt -> "(${letters[i]}) $opt" }.joinToString("   "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Column {
                        IconButton(onClick = { onEditClick(q) }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit bank question", modifier = Modifier.size(18.dp))
                        }
                        if (canDeleteAny || q.createdByUid == currentUid) {
                            IconButton(onClick = { onDeleteClick(q) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete bank question", modifier = Modifier.size(18.dp), tint = AcademyTheme.semantic.danger)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditBankQuestionDialog(
    initial: BankQuestion?,
    defaultBoard: AcademicBoard,
    defaultGrade: Int,
    defaultSubject: String,
    defaultLanguage: DoubtLanguage,
    onDismiss: () -> Unit,
    onSave: (BankQuestion) -> Unit
) {
    var board by remember(initial) { mutableStateOf(initial?.boardEnum ?: defaultBoard) }
    var grade by remember(initial) { mutableIntStateOf(initial?.gradeInt ?: defaultGrade) }
    var subject by remember(initial) { mutableStateOf(initial?.subject ?: defaultSubject) }
    var chapter by remember(initial) { mutableStateOf(initial?.chapter ?: "") }
    var sectionType by remember(initial) { mutableStateOf(initial?.sectionEnum ?: PaperQuestionType.SA) }
    var source by remember(initial) { mutableStateOf(initial?.sourceEnum ?: NcertQuestionSource.EXERCISE) }
    var sourceRef by remember(initial) { mutableStateOf(initial?.sourceRef ?: "") }
    var marksText by remember(initial) { mutableStateOf((initial?.marksInt ?: sectionType.defaultMarks).toString()) }
    var questionText by remember(initial) { mutableStateOf(initial?.questionText ?: "") }
    var optA by remember(initial) { mutableStateOf(initial?.options?.getOrNull(0) ?: "") }
    var optB by remember(initial) { mutableStateOf(initial?.options?.getOrNull(1) ?: "") }
    var optC by remember(initial) { mutableStateOf(initial?.options?.getOrNull(2) ?: "") }
    var optD by remember(initial) { mutableStateOf(initial?.options?.getOrNull(3) ?: "") }
    var correctIdx by remember(initial) { mutableIntStateOf(initial?.correctOptionIndex?.toInt() ?: 0) }
    var answerKey by remember(initial) { mutableStateOf(initial?.answerKey ?: "") }
    var solutionSteps by remember(initial) { mutableStateOf(initial?.solutionSteps ?: "") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Save Question to Bank" else "Edit Bank Question", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (6..12).forEach { g ->
                        FilterChip(selected = grade == g, onClick = { grade = g }, label = { Text("$g") }, modifier = Modifier.heightIn(min = 48.dp))
                    }
                }
                OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = chapter, onValueChange = { chapter = it }, label = { Text("Chapter Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    NcertQuestionSource.entries.forEach { s ->
                        FilterChip(selected = source == s, onClick = { source = s }, label = { Text(s.badge) }, modifier = Modifier.heightIn(min = 48.dp))
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PaperQuestionType.entries.forEach { t ->
                        FilterChip(
                            selected = sectionType == t,
                            onClick = { sectionType = t; if (initial == null) marksText = t.defaultMarks.toString() },
                            label = { Text(t.shortLabel) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = sourceRef, onValueChange = { sourceRef = it }, label = { Text("Ref (Ex 4.3 Q5)") }, singleLine = true, modifier = Modifier.weight(1.5f))
                    OutlinedTextField(
                        value = marksText,
                        onValueChange = { marksText = it.filter(Char::isDigit).take(2) },
                        label = { Text("Marks") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(0.8f)
                    )
                }
                OutlinedTextField(value = questionText, onValueChange = { questionText = it }, label = { Text("Question Wording *") }, minLines = 3, maxLines = 6, modifier = Modifier.fillMaxWidth())
                if (sectionType == PaperQuestionType.MCQ) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("A", "B", "C", "D").forEachIndexed { idx, l ->
                            FilterChip(selected = correctIdx == idx, onClick = { correctIdx = idx }, label = { Text("Ans: $l") }, modifier = Modifier.heightIn(min = 48.dp))
                        }
                    }
                    OutlinedTextField(value = optA, onValueChange = { optA = it }, label = { Text("Option A") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = optB, onValueChange = { optB = it }, label = { Text("Option B") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = optC, onValueChange = { optC = it }, label = { Text("Option C") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = optD, onValueChange = { optD = it }, label = { Text("Option D") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                OutlinedTextField(value = answerKey, onValueChange = { answerKey = it }, label = { Text("Answer Key") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = solutionSteps, onValueChange = { solutionSteps = it }, label = { Text("Detailed Solution") }, minLines = 2, maxLines = 5, modifier = Modifier.fillMaxWidth())
                errorMsg?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (chapter.isBlank() || questionText.trim().length < 2) {
                        errorMsg = "Enter both Chapter Name and Question Wording."
                        return@Button
                    }
                    val opts = if (sectionType == PaperQuestionType.MCQ) {
                        listOf(optA.trim(), optB.trim(), optC.trim(), optD.trim())
                    } else emptyList()
                    if (sectionType == PaperQuestionType.MCQ && opts.any { it.isEmpty() }) {
                        errorMsg = "Please fill all 4 MCQ options."
                        return@Button
                    }
                    onSave(
                        (initial ?: BankQuestion()).copy(
                            board = board.name,
                            grade = grade.toLong(),
                            subject = subject.trim().ifBlank { defaultSubject },
                            chapter = chapter.trim(),
                            sectionType = sectionType.name,
                            source = source.name,
                            sourceRef = sourceRef.trim(),
                            marks = (marksText.toIntOrNull() ?: sectionType.defaultMarks).coerceIn(1, 10).toLong(),
                            questionText = questionText.trim(),
                            options = opts,
                            correctOptionIndex = (if (opts.size == 4) correctIdx else 0).toLong(),
                            answerKey = answerKey.trim().ifBlank {
                                if (opts.size == 4) "(${('a' + correctIdx)}) ${opts[correctIdx]}" else ""
                            },
                            solutionSteps = solutionSteps.trim(),
                            language = initial?.language ?: defaultLanguage.name
                        )
                    )
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Save to Bank")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") }
        }
    )
}

@Composable
fun ImportQuestionBankDialog(
    context: Context,
    busy: Boolean,
    onDismiss: () -> Unit,
    onPickFile: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Bulk Import CSV / JSON", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Load dozens or hundreds of NCERT Exemplar, Exercise & Example questions from a spreadsheet (.csv) or .json file directly into your Firestore Question Bank.",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    "Required CSV header:\nchapter,source,sourceRef,type,marks,question,optA,optB,optC,optD,correct,answer,solution",
                    style = MaterialTheme.typography.labelSmall,
                    color = AcademyTheme.semantic.goldAccent
                )
                OutlinedButton(
                    onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("CSV Template", QuestionBankRepository.CSV_TEMPLATE))
                        Toast.makeText(context, "CSV template copied!", Toast.LENGTH_SHORT).show()
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Copy Sample CSV Template")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onPickFile,
                enabled = !busy,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(if (busy) "Importing…" else "Choose CSV / JSON File")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Close") }
        }
    )
}
