package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ClearAll
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.SortByAlpha
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AcademyBatch
import com.example.data.AcademyBranch
import com.example.data.AcademyFormat
import com.example.data.AcademicBoard
import com.example.data.AcademicStream
import com.example.data.AttendanceRecord
import com.example.data.AttendanceStatus
import com.example.data.StudentRecord
import com.example.ui.components.AcademyCard
import com.example.ui.components.AcademyGlassTokens
import com.example.ui.components.EmptyStateView
import com.example.ui.components.StatusPill
import com.example.ui.components.academyGlassDialogContainerColor
import com.example.ui.components.academyGlassFilterChipBorder
import com.example.ui.components.academyGlassFilterChipColors
import com.example.ui.theme.AcademicAmberBright
import com.example.ui.theme.AcademicAmberDark
import com.example.ui.theme.AcademicAmberSoft
import com.example.ui.theme.AcademyNavy
import com.example.ui.theme.AcademyNavyDeep
import com.example.ui.theme.AcademyTheme
import com.example.ui.theme.LocalThemeController
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private enum class AttendanceSortMode(val label: String) {
    NAME("Name A–Z"),
    ROLL("Roll No")
}

private data class AttendanceSectionPayload(
    val standard: Int,
    val title: String,
    val batchId: String,
    val students: List<StudentRecord>,
    val presentCount: Int,
    val absentCount: Int
)

/**
 * Upgraded Attendance Tracker:
 * - Standard-wise collapsible sections (Class 6..12) sorted numerically
 * - Class 11 & 12 stream filter chips (All Streams / Science / Commerce / Arts + Unassigned fallback)
 * - Present-Only single-tap marking (unchecked students auto-record as Absent on Save)
 * - Mark All Present & Clear All per section
 * - Save confirmation summary before & after saving
 * - Responsive 2-column student grid on wide screens (>= 700dp)
 */
@Composable
fun TeacherAttendanceSection(
    batches: List<AcademyBatch>,
    students: List<StudentRecord>,
    attendance: List<AttendanceRecord>,
    busy: Boolean,
    onSave: (batchId: String, date: String, subject: String, marks: List<Pair<StudentRecord, AttendanceStatus>>) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalThemeController.current.isDark
    var selectedBranch by remember { mutableStateOf<AcademyBranch?>(null) }
    var selectedBoard by remember { mutableStateOf<AcademicBoard?>(null) }
    var selectedBatchId by remember { mutableStateOf<String?>(null) }
    var sortMode by remember { mutableStateOf(AttendanceSortMode.NAME) }
    var dateIso by remember { mutableStateOf(AcademyFormat.todayIso()) }
    var subject by remember { mutableStateOf("General Session") }

    // Present-only map: true = Present, false = Absent (unmarked)
    val presentDraft = remember { mutableStateMapOf<String, Boolean>() }
    val expandedMap = remember {
        mutableStateMapOf<Int, Boolean>().apply {
            (6..12).forEach { put(it, true) }
        }
    }
    // Per-standard stream filter for Class 11 & 12 ("ALL", "SCIENCE", "COMMERCE", "HUMANITIES", "UNASSIGNED")
    val streamFilterMap = remember {
        mutableStateMapOf(11 to "ALL", 12 to "ALL")
    }
    var pendingSave by remember { mutableStateOf<AttendanceSectionPayload?>(null) }
    var lastSavedBanner by remember { mutableStateOf<String?>(null) }

    val availableBatches = remember(batches, selectedBranch, selectedBoard) {
        batches.filter { b ->
            (selectedBranch == null || b.branchEnum == selectedBranch) &&
                (selectedBoard == null || b.boardEnum == selectedBoard)
        }.sortedWith(compareBy({ it.gradeInt }, { it.name.lowercase(Locale.US) }))
    }

    val filteredStudents = remember(students, selectedBranch, selectedBoard, selectedBatchId) {
        students.filter { s ->
            val branchOk = selectedBranch == null || s.branchEnum == selectedBranch
            val boardOk = selectedBoard == null || s.boardEnum == selectedBoard
            val batchOk = selectedBatchId.isNullOrBlank() || s.batchId == selectedBatchId
            branchOk && boardOk && batchOk
        }
    }

    // Seed draft Present-only state from saved attendance for selected date
    LaunchedEffect(dateIso, attendance, filteredStudents) {
        filteredStudents.forEach { s ->
            val saved = attendance.firstOrNull { it.studentId == s.id && it.date == dateIso }
            if (saved != null) {
                presentDraft[s.id] = saved.statusEnum == AttendanceStatus.PRESENT || saved.statusEnum == AttendanceStatus.LATE
            } else if (!presentDraft.containsKey(s.id)) {
                // Default unchecked in Present-Only mode so teachers actively tap who is present
                presentDraft[s.id] = false
            }
        }
    }

    fun sortRoster(list: List<StudentRecord>): List<StudentRecord> = when (sortMode) {
        AttendanceSortMode.NAME -> list.sortedBy { it.fullName.lowercase(Locale.US) }
        AttendanceSortMode.ROLL -> list.sortedWith(
            compareBy(
                { it.rollNumber.trim().toIntOrNull() ?: Int.MAX_VALUE },
                { it.rollNumber.trim().lowercase(Locale.US) },
                { it.fullName.lowercase(Locale.US) }
            )
        )
    }

    fun resolveBatchKey(standard: Int?): String {
        if (!selectedBatchId.isNullOrBlank()) return selectedBatchId!!
        return when {
            selectedBranch != null && selectedBoard != null && standard != null ->
                batches.firstOrNull {
                    it.branchEnum == selectedBranch && it.boardEnum == selectedBoard && it.gradeInt == standard
                }?.id ?: "${selectedBoard!!.name}_${standard}_${selectedBranch!!.name.lowercase(Locale.US)}"
            selectedBranch != null && selectedBoard != null ->
                batches.firstOrNull { it.branchEnum == selectedBranch && it.boardEnum == selectedBoard }?.id
                    ?: "${selectedBoard!!.name}_${selectedBranch!!.name.lowercase(Locale.US)}"
            selectedBranch != null -> "branch_${selectedBranch!!.name.lowercase(Locale.US)}"
            selectedBoard != null ->
                batches.firstOrNull { it.boardEnum == selectedBoard }?.id ?: "board_${selectedBoard!!.name}"
            else -> "all_batches"
        }
    }

    val groupedByStandard = remember(filteredStudents, sortMode) {
        filteredStudents
            .groupBy { it.gradeInt }
            .toSortedMap()
            .mapValues { (_, list) -> sortRoster(list) }
    }

    val totalPresent = filteredStudents.count { presentDraft[it.id] == true }
    val totalAbsent = (filteredStudents.size - totalPresent).coerceAtLeast(0)

    fun shiftDate(days: Int) {
        try {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val cal = Calendar.getInstance()
            cal.time = fmt.parse(dateIso) ?: cal.time
            cal.add(Calendar.DAY_OF_MONTH, days)
            dateIso = fmt.format(cal.time)
        } catch (_: Exception) {
            dateIso = AcademyFormat.todayIso()
        }
    }

    fun prepareSectionSave(standard: Int, sectionTitle: String, sectionStudents: List<StudentRecord>) {
        val presentCount = sectionStudents.count { presentDraft[it.id] == true }
        val absentCount = (sectionStudents.size - presentCount).coerceAtLeast(0)
        pendingSave = AttendanceSectionPayload(
            standard = standard,
            title = sectionTitle,
            batchId = resolveBatchKey(if (standard > 0) standard else null),
            students = sectionStudents,
            presentCount = presentCount,
            absentCount = absentCount
        )
    }

    BoxWithConstraints(modifier = modifier) {
        val useTwoColumns = maxWidth >= 700.dp

        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Attendance Tracker", style = MaterialTheme.typography.headlineLarge)
                    Text(
                        "Present-only mode: tap students who are Present. Everyone unchecked is saved as Absent.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (lastSavedBanner != null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isDark) AcademicAmberBright.copy(alpha = 0.16f) else AcademicAmberSoft,
                        border = BorderStroke(1.dp, AcademicAmberBright.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Rounded.CheckCircle,
                                contentDescription = "Attendance saved",
                                tint = if (isDark) AcademicAmberBright else AcademicAmberDark,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = lastSavedBanner!!,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (isDark) Color.White else AcademyNavy,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { lastSavedBanner = null }) {
                                Text("OK")
                            }
                        }
                    }
                }
            }

            item {
                AcademyCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Date switcher
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { shiftDate(-1) }) {
                                Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous day")
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(AcademyFormat.formatDisplayDate(dateIso), style = MaterialTheme.typography.titleMedium)
                                Text(
                                    dateIso,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { shiftDate(1) }) {
                                Icon(Icons.Rounded.ChevronRight, contentDescription = "Next day")
                            }
                        }

                        OutlinedTextField(
                            value = subject,
                            onValueChange = { subject = it },
                            label = { Text("Lecture / Subject") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Branch filters
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = selectedBranch == null,
                                onClick = { selectedBranch = null; selectedBatchId = null },
                                label = { Text("All Branches") },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                            AcademyBranch.entries.forEach { br ->
                                FilterChip(
                                    selected = selectedBranch == br,
                                    onClick = { selectedBranch = br; selectedBatchId = null },
                                    label = { Text(br.shortLabel) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }

                        // Board filters
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = selectedBoard == null,
                                onClick = { selectedBoard = null; selectedBatchId = null },
                                label = { Text("All Boards") },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                            AcademicBoard.entries.forEach { b ->
                                FilterChip(
                                    selected = selectedBoard == b,
                                    onClick = { selectedBoard = b; selectedBatchId = null },
                                    label = { Text(b.shortLabel) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }

                        // Optional Batch filter
                        if (availableBatches.isNotEmpty()) {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FilterChip(
                                    selected = selectedBatchId == null,
                                    onClick = { selectedBatchId = null },
                                    label = { Text("All Batches") },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                                availableBatches.forEach { batch ->
                                    FilterChip(
                                        selected = selectedBatchId == batch.id,
                                        onClick = { selectedBatchId = batch.id },
                                        label = { Text(batch.name) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }
                        }

                        // Sort toggle + live summary pills
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StatusPill(
                                    text = "$totalPresent Present",
                                    color = if (isDark) AcademyNavyDeep else AcademyNavy,
                                    containerColor = AcademicAmberBright.copy(alpha = if (isDark) 0.9f else 0.35f)
                                )
                                StatusPill(
                                    text = "$totalAbsent Absent",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                            }
                            FilterChip(
                                selected = sortMode == AttendanceSortMode.ROLL,
                                onClick = {
                                    sortMode = if (sortMode == AttendanceSortMode.NAME) {
                                        AttendanceSortMode.ROLL
                                    } else {
                                        AttendanceSortMode.NAME
                                    }
                                },
                                leadingIcon = {
                                    Icon(Icons.Rounded.SortByAlpha, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                label = { Text(sortMode.label) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }

                        // Global Save All
                        Button(
                            onClick = {
                                prepareSectionSave(0, "All Filtered Classes", filteredStudents)
                            },
                            enabled = !busy && filteredStudents.isNotEmpty(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("save_attendance_button")
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Save All ($totalPresent Present, $totalAbsent Absent)")
                        }
                    }
                }
            }

            if (filteredStudents.isEmpty()) {
                item {
                    EmptyStateView(
                        title = "No students in this filter",
                        subtitle = "Enroll students or adjust the branch, board, or batch filter above.",
                        icon = Icons.Rounded.EventAvailable
                    )
                }
            } else {
                groupedByStandard.forEach { (standard, classStudents) ->
                    item(key = "std_section_$standard") {
                        val isSenior = standard == 11 || standard == 12
                        val activeStreamKey = streamFilterMap[standard] ?: "ALL"
                        val hasUnassigned = isSenior && classStudents.any { it.seniorStreamOrNull == null }

                        val visibleStudents = if (!isSenior || activeStreamKey == "ALL") {
                            classStudents
                        } else if (activeStreamKey == "UNASSIGNED") {
                            classStudents.filter { it.seniorStreamOrNull == null }
                        } else {
                            val targetEnum = AcademicStream.fromRawOrNull(activeStreamKey)
                            classStudents.filter { it.seniorStreamOrNull == targetEnum }
                        }

                        val sectionPresent = visibleStudents.count { presentDraft[it.id] == true }
                        val sectionAbsent = (visibleStudents.size - sectionPresent).coerceAtLeast(0)
                        val isExpanded = expandedMap[standard] ?: true

                        val streamTitleSuffix = when {
                            !isSenior || activeStreamKey == "ALL" -> ""
                            activeStreamKey == "UNASSIGNED" -> " – Unassigned / All"
                            else -> " – ${AcademicStream.fromRaw(activeStreamKey).label}"
                        }
                        val headerTitle = "Class $standard$streamTitleSuffix"

                        AcademyCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("attendance_standard_section_$standard")
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                // Expandable Header
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 56.dp)
                                        .clickable { expandedMap[standard] = !isExpanded }
                                        .padding(horizontal = 14.dp, vertical = 12.dp)
                                        .testTag("attendance_standard_header_$standard")
                                        .semantics {
                                            contentDescription = "$headerTitle, $sectionPresent of ${visibleStudents.size} present. Tap to ${if (isExpanded) "collapse" else "expand"}."
                                        },
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "$headerTitle • $sectionPresent/${visibleStudents.size} Present",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (sectionAbsent == 0 && visibleStudents.isNotEmpty()) {
                                                "All present"
                                            } else {
                                                "$sectionAbsent unmarked (will save as Absent)"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Icon(
                                        imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = if (isExpanded) "Collapse section" else "Expand section",
                                        tint = if (isDark) AcademicAmberBright else AcademyNavy
                                    )
                                }

                                AnimatedVisibility(visible = isExpanded) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        HorizontalDivider()

                                        // Stream filter chips ONLY for Class 11 and Class 12
                                        if (isSenior) {
                                            val streamOptions = buildList {
                                                add("ALL" to "All Streams")
                                                add(AcademicStream.SCIENCE.name to "Science")
                                                add(AcademicStream.COMMERCE.name to "Commerce")
                                                add(AcademicStream.HUMANITIES.name to "Arts")
                                                if (hasUnassigned) add("UNASSIGNED" to "Unassigned / All")
                                            }
                                            Row(
                                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                streamOptions.forEach { (key, label) ->
                                                    val tagSuffix = when (key) {
                                                        "ALL" -> "All"
                                                        "UNASSIGNED" -> "Unassigned"
                                                        else -> AcademicStream.fromRaw(key).label
                                                    }
                                                    val chipSelected = activeStreamKey == key
                                                    FilterChip(
                                                        selected = chipSelected,
                                                        onClick = { streamFilterMap[standard] = key },
                                                        label = { Text(label) },
                                                        colors = academyGlassFilterChipColors(),
                                                        border = academyGlassFilterChipBorder(chipSelected),
                                                        modifier = Modifier
                                                            .heightIn(min = 48.dp)
                                                            .testTag("attendance_stream_filter_$tagSuffix")
                                                    )
                                                }
                                            }
                                        }

                                        // Section actions: Mark All Present / Clear All / Save Section
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            OutlinedButton(
                                                onClick = {
                                                    visibleStudents.forEach { presentDraft[it.id] = true }
                                                },
                                                enabled = visibleStudents.isNotEmpty(),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                                    .testTag("attendance_mark_all_present_$standard")
                                            ) {
                                                Icon(Icons.Rounded.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("All Present", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    visibleStudents.forEach { presentDraft[it.id] = false }
                                                },
                                                enabled = visibleStudents.isNotEmpty(),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                            ) {
                                                Icon(Icons.Rounded.ClearAll, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Clear All", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                        }

                                        if (visibleStudents.isEmpty()) {
                                            Text(
                                                text = "No students in this stream filter.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(vertical = 8.dp)
                                            )
                                        } else if (useTwoColumns) {
                                            visibleStudents.chunked(2).forEach { pair ->
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    pair.forEach { st ->
                                                        PresentOnlyStudentRow(
                                                            student = st,
                                                            isPresent = presentDraft[st.id] == true,
                                                            isDark = isDark,
                                                            onToggle = {
                                                                presentDraft[st.id] = !(presentDraft[st.id] == true)
                                                            },
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                    }
                                                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                                                }
                                            }
                                        } else {
                                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                visibleStudents.forEach { st ->
                                                    PresentOnlyStudentRow(
                                                        student = st,
                                                        isPresent = presentDraft[st.id] == true,
                                                        isDark = isDark,
                                                        onToggle = {
                                                            presentDraft[st.id] = !(presentDraft[st.id] == true)
                                                        },
                                                        modifier = Modifier.fillMaxWidth()
                                                    )
                                                }
                                            }
                                        }

                                        if (visibleStudents.isNotEmpty()) {
                                            Button(
                                                onClick = {
                                                    prepareSectionSave(standard, headerTitle, visibleStudents)
                                                },
                                                enabled = !busy,
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = AcademicAmberBright,
                                                    contentColor = AcademyNavyDeep
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 48.dp)
                                                    .testTag("attendance_save_section_$standard")
                                            ) {
                                                Text("Save $headerTitle ($sectionPresent Present, $sectionAbsent Absent)")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingSave?.let { payload ->
        AlertDialog(
            onDismissRequest = { pendingSave = null },
            containerColor = academyGlassDialogContainerColor(),
            title = { Text("Confirm Attendance Save") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${payload.title} • ${AcademyFormat.formatDisplayDate(dateIso)}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${payload.presentCount} Present, ${payload.absentCount} Absent",
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                        color = if (isDark) AcademicAmberBright else AcademyNavy
                    )
                    Text(
                        text = "Unchecked students are automatically recorded as Absent. Alerts are sent only after you confirm.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val marks = payload.students.map { st ->
                            val status = if (presentDraft[st.id] == true) {
                                AttendanceStatus.PRESENT
                            } else {
                                AttendanceStatus.ABSENT
                            }
                            st to status
                        }
                        onSave(payload.batchId, dateIso, subject, marks)
                        lastSavedBanner = "Saved ${payload.title}: ${payload.presentCount} Present, ${payload.absentCount} Absent"
                        pendingSave = null
                    },
                    enabled = !busy,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("attendance_save_button")
                ) {
                    Text("Confirm & Save")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingSave = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun PresentOnlyStudentRow(
    student: StudentRecord,
    isPresent: Boolean,
    isDark: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor by animateColorAsState(
        targetValue = when {
            isPresent && isDark -> AcademicAmberBright.copy(alpha = 0.24f)
            isPresent -> AcademicAmberSoft
            else -> AcademyGlassTokens.denseRowColor(isDark)
        },
        label = "att_row_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            isPresent -> AcademicAmberBright
            else -> AcademyTheme.semantic.cardBorder
        },
        label = "att_row_border"
    )
    val checkBg by animateColorAsState(
        targetValue = if (isPresent) AcademicAmberBright else Color.Transparent,
        label = "att_check_bg"
    )

    Surface(
        modifier = modifier
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onToggle)
            .testTag("attendance_present_toggle_${student.id}")
            .semantics {
                contentDescription = "${student.fullName}, ${if (isPresent) "Present" else "Not marked, will save as Absent"}. Tap to toggle."
            },
        color = bgColor,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(if (isPresent) 1.5.dp else 1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(checkBg)
                    .then(
                        if (!isPresent) {
                            Modifier.background(MaterialTheme.colorScheme.surfaceVariant)
                        } else Modifier
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (isPresent) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = AcademyNavyDeep,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = student.fullName,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val rollLabel = if (student.rollNumber.isNotBlank()) "Roll ${student.rollNumber} • " else ""
                val streamInfo = if (student.gradeInt in 11..12) "${student.streamDisplayLabel} • " else ""
                Text(
                    text = "$rollLabel$streamInfo${student.branchEnum.shortLabel} • ${student.boardEnum.shortLabel} • ${student.attendancePercent}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = if (isPresent) AcademicAmberBright else MaterialTheme.colorScheme.surfaceVariant
            ) {
                Text(
                    text = if (isPresent) "Present" else "Absent",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = if (isPresent) AcademyNavyDeep else MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}
