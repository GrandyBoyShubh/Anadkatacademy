package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarViewWeek
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.unit.dp
import com.example.data.AcademyBranch
import com.example.data.AcademicBoard
import com.example.data.AcademicStream
import com.example.data.DayOfWeekSlot
import com.example.data.StudentRecord
import com.example.data.TimetableSlot
import com.example.data.UserProfile
import com.example.ui.components.AcademyCard
import com.example.ui.components.EmptyStateView
import com.example.ui.components.StatusPill
import com.example.ui.components.academyGlassTopAppBarColors
import com.example.ui.theme.AcademyTheme

/**
 * Operable Class Timetable with strict role-based access:
 * - Admin ONLY: create, edit, move day/time, and delete class slots, subjects, teachers, and rooms.
 * - Students & Teachers: read-only schedule view with all edit controls completely hidden/disabled.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClassTimetableScreen(
    profile: UserProfile,
    studentRecord: StudentRecord?,
    slots: List<TimetableSlot>,
    canEdit: Boolean, // Strictly isMainAdmin!
    onUpsertSlot: (
        slotId: String?,
        day: DayOfWeekSlot,
        startTime: String,
        endTime: String,
        subject: String,
        teacherName: String,
        room: String,
        board: AcademicBoard,
        grade: Int,
        stream: AcademicStream,
        branch: AcademyBranch,
        notes: String,
        targetStreamOverride: String?,
        targetStreams: List<String>
    ) -> Unit,
    onDeleteSlot: (slotId: String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    var selectedDay by remember { mutableStateOf<DayOfWeekSlot?>(null) }
    var editingSlot by remember { mutableStateOf<TimetableSlot?>(null) }
    var showSlotDialog by remember { mutableStateOf(false) }

    val visibleSlots = remember(slots, canEdit, profile, studentRecord, selectedDay) {
        val base = if (canEdit || studentRecord == null && profile.roleEnum.name == "TEACHER") slots
        else slots.filter { it.matchesStudent(profile, studentRecord) }
        if (selectedDay == null) base else base.filter { it.dayEnum == selectedDay }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        topBar = {
            TopAppBar(
                colors = academyGlassTopAppBarColors(),
                title = {
                    Column {
                        Text("Class Timetable")
                        Text(
                            if (canEdit) "Admin Mode • Tap any slot to edit or move" else "Read-only schedule",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            if (canEdit) {
                FloatingActionButton(
                    onClick = {
                        editingSlot = null
                        showSlotDialog = true
                    },
                    modifier = Modifier.testTag("add_timetable_slot_fab")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add class slot")
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .widthIn(max = 840.dp)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(selected = selectedDay == null, onClick = { selectedDay = null }, label = { Text("All Days") })
                DayOfWeekSlot.entries.forEach { d ->
                    FilterChip(
                        selected = selectedDay == d,
                        onClick = { selectedDay = if (selectedDay == d) null else d },
                        label = { Text(d.shortLabel) }
                    )
                }
            }

            if (visibleSlots.isEmpty()) {
                EmptyStateView(
                    title = "No classes scheduled",
                    subtitle = if (canEdit) "Tap + to add subjects, teachers, rooms, and timings."
                    else "Your weekly class timetable will appear here once published by Admin.",
                    icon = Icons.Rounded.CalendarViewWeek
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 88.dp)
                ) {
                    items(visibleSlots, key = { it.id }) { slot ->
                        AcademyCard(
                            onClick = if (canEdit) ({
                                editingSlot = slot
                                showSlotDialog = true
                            }) else null,
                            modifier = Modifier.fillMaxWidth().testTag("timetable_slot_${slot.id}")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    StatusPill(
                                        slot.dayEnum.shortLabel,
                                        AcademyTheme.semantic.goldAccent,
                                        AcademyTheme.semantic.goldContainer
                                    )
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(slot.subject, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        "${slot.startTime} – ${slot.endTime} • ${slot.teacherName.ifBlank { "Faculty" }}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        "Class ${slot.gradeInt} ${slot.boardEnum.shortLabel} • ${slot.branchEnum.shortLabel}${if (slot.room.isNotBlank()) " • Room ${slot.room}" else ""}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (canEdit) {
                                    IconButton(onClick = { editingSlot = slot; showSlotDialog = true }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Edit slot")
                                    }
                                    IconButton(onClick = { onDeleteSlot(slot.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete slot", tint = AcademyTheme.semantic.danger)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (canEdit && showSlotDialog) {
        TimetableSlotEditorDialog(
            existing = editingSlot,
            defaultBranch = profile.branchEnum,
            onDismiss = { showSlotDialog = false },
            onSave = { day, start, end, subject, teacher, room, board, grade, stream, branch, notes, targetStreamOverride, targetStreams ->
                showSlotDialog = false
                onUpsertSlot(editingSlot?.id, day, start, end, subject, teacher, room, board, grade, stream, branch, notes, targetStreamOverride, targetStreams)
            }
        )
    }
}

@Composable
private fun TimetableSlotEditorDialog(
    existing: TimetableSlot?,
    defaultBranch: AcademyBranch,
    onDismiss: () -> Unit,
    onSave: (
        day: DayOfWeekSlot,
        startTime: String,
        endTime: String,
        subject: String,
        teacherName: String,
        room: String,
        board: AcademicBoard,
        grade: Int,
        stream: AcademicStream,
        branch: AcademyBranch,
        notes: String,
        targetStreamOverride: String?,
        targetStreams: List<String>
    ) -> Unit
) {
    var day by remember { mutableStateOf(existing?.dayEnum ?: DayOfWeekSlot.MON) }
    var startTime by remember { mutableStateOf(existing?.startTime ?: "04:00 PM") }
    var endTime by remember { mutableStateOf(existing?.endTime ?: "05:00 PM") }
    var subject by remember { mutableStateOf(existing?.subject ?: "") }
    var teacherName by remember { mutableStateOf(existing?.teacherName ?: "") }
    var room by remember { mutableStateOf(existing?.room ?: "") }
    var grade by remember { mutableIntStateOf(existing?.gradeInt ?: 10) }
    var slotStream by remember {
        mutableStateOf(
            existing?.stream?.let { AcademicStream.fromRawOrNull(it) }?.takeIf { it != AcademicStream.FOUNDATION }
                ?: AcademicStream.SCIENCE
        )
    }
    var slotAllStreams by remember { mutableStateOf(existing?.stream?.equals("ALL", ignoreCase = true) == true) }
    var slotSelectedStreams by remember {
        val initial = existing?.targetStreams.orEmpty().mapNotNull { AcademicStream.fromRawOrNull(it) }.toSet()
        mutableStateOf(
            when {
                initial.isNotEmpty() -> initial
                existing != null && existing.gradeInt in 11..12 && !existing.stream.equals("ALL", ignoreCase = true) ->
                    setOf(existing.streamEnum.takeIf { it != AcademicStream.FOUNDATION } ?: AcademicStream.SCIENCE)
                else -> emptySet()
            }
        )
    }
    var board by remember { mutableStateOf(existing?.boardEnum ?: AcademicBoard.CBSE) }
    var branch by remember { mutableStateOf(existing?.branchEnum ?: defaultBranch) }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add Class Slot" else "Edit / Move Slot") },
        text = {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        DayOfWeekSlot.entries.forEach { d ->
                            FilterChip(selected = day == d, onClick = { day = d }, label = { Text(d.shortLabel) })
                        }
                    }
                }
                item { OutlinedTextField(subject, { subject = it }, label = { Text("Subject") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(startTime, { startTime = it }, label = { Text("Start") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(endTime, { endTime = it }, label = { Text("End") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(teacherName, { teacherName = it }, label = { Text("Teacher") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(room, { room = it }, label = { Text("Room") }, singleLine = true, modifier = Modifier.weight(0.7f))
                    }
                }
                item {
                    com.example.ui.components.StandardAndStreamSelector(
                        selectedGrade = grade,
                        onGradeChange = { grade = it },
                        selectedStream = slotStream,
                        onStreamChange = { slotStream = it },
                        allowAllStreams = true,
                        allStreamsSelected = slotAllStreams,
                        onAllStreamsToggle = { slotAllStreams = it },
                        multiSelectStreams = true,
                        selectedStreams = slotSelectedStreams,
                        onSelectedStreamsChange = { slotSelectedStreams = it },
                        gradeLabel = "Class / Standard",
                        streamLabel = "Stream(s) (Class 11–12)"
                    )
                }
                item {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AcademyBranch.entries.forEach { b ->
                            FilterChip(selected = branch == b, onClick = { branch = b }, label = { Text(b.shortLabel) })
                        }
                    }
                }
                item { OutlinedTextField(notes, { notes = it }, label = { Text("Notes (optional)") }, modifier = Modifier.fillMaxWidth()) }
            }
        },
        confirmButton = {
            Button(
                enabled = subject.isNotBlank(),
                onClick = {
                    val normalized = if (grade in 11..12 && !slotAllStreams) {
                        AcademicStream.normalizeTargets(slotSelectedStreams)
                    } else emptyList()
                    val singleOverride = when {
                        grade in 6..10 -> null
                        slotAllStreams || normalized.isEmpty() -> "ALL"
                        normalized.size == 1 -> normalized.first()
                        else -> "ALL"
                    }
                    val stream = if (grade in 6..10) AcademicStream.FOUNDATION else slotStream
                    onSave(day, startTime, endTime, subject, teacherName, room, board, grade, stream, branch, notes, singleOverride, normalized)
                }
            ) { Text(if (existing == null) "Add Slot" else "Save Changes") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
