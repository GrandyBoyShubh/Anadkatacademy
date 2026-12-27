package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AcademicStream

/**
 * Reusable Class (6–12) and conditional Stream (Science / Commerce / Arts) selector.
 * Stream chips ONLY appear when Class 11 or Class 12 is selected.
 * Supports:
 * - Single-select enrollment mode (`allowAllStreams = false`, `multiSelectStreams = false`)
 * - Single-select targeting with "All Streams" (`allowAllStreams = true`, `multiSelectStreams = false`)
 * - Multi-select targeting for broadcasts (`allowAllStreams = true`, `multiSelectStreams = true`)
 */
@Composable
fun StandardAndStreamSelector(
    selectedGrade: Int,
    onGradeChange: (Int) -> Unit,
    selectedStream: AcademicStream,
    onStreamChange: (AcademicStream) -> Unit,
    modifier: Modifier = Modifier,
    includeAllGrades: Boolean = false,
    allowAllStreams: Boolean = false,
    allStreamsSelected: Boolean = false,
    onAllStreamsToggle: ((Boolean) -> Unit)? = null,
    multiSelectStreams: Boolean = false,
    selectedStreams: Set<AcademicStream> = emptySet(),
    onSelectedStreamsChange: ((Set<AcademicStream>) -> Unit)? = null,
    gradeLabel: String = "Class / Standard",
    streamLabel: String = "Stream (Class 11–12)"
) {
    val isSeniorGrade = selectedGrade == 11 || selectedGrade == 12
    val seniorStreams = listOf(
        AcademicStream.SCIENCE,
        AcademicStream.COMMERCE,
        AcademicStream.HUMANITIES
    )

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = gradeLabel,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (includeAllGrades) {
                val allSelected = selectedGrade == 0
                FilterChip(
                    selected = allSelected,
                    onClick = { onGradeChange(0) },
                    label = { Text("All Classes") },
                    colors = academyGlassFilterChipColors(),
                    border = academyGlassFilterChipBorder(allSelected),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("grade_selector_chip_0")
                        .semantics { contentDescription = "Select all classes" }
                )
            }
            (6..12).forEach { g ->
                val isSelected = selectedGrade == g
                FilterChip(
                    selected = isSelected,
                    onClick = {
                        onGradeChange(g)
                        if (g in 6..10) {
                            onStreamChange(AcademicStream.FOUNDATION)
                            onAllStreamsToggle?.invoke(false)
                            onSelectedStreamsChange?.invoke(emptySet())
                        } else if (selectedStream == AcademicStream.FOUNDATION && !allowAllStreams) {
                            onStreamChange(AcademicStream.SCIENCE)
                        }
                    },
                    label = { Text("Class $g") },
                    colors = academyGlassFilterChipColors(),
                    border = academyGlassFilterChipBorder(isSelected),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("grade_selector_chip_$g")
                        .semantics { contentDescription = "Select Class $g" }
                )
            }
        }

        AnimatedVisibility(visible = isSeniorGrade) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = streamLabel,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (allowAllStreams) {
                        val isAllSelected = if (multiSelectStreams) {
                            allStreamsSelected || selectedStreams.isEmpty() || selectedStreams.size == seniorStreams.size
                        } else {
                            allStreamsSelected
                        }
                        FilterChip(
                            selected = isAllSelected,
                            onClick = {
                                onAllStreamsToggle?.invoke(true)
                                if (multiSelectStreams) {
                                    onSelectedStreamsChange?.invoke(emptySet())
                                }
                            },
                            label = { Text("All Streams") },
                            colors = academyGlassFilterChipColors(),
                            border = academyGlassFilterChipBorder(isAllSelected),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("stream_selector_chip_All")
                                .semantics { contentDescription = "Target all streams" }
                        )
                    }
                    seniorStreams.forEach { s ->
                        val chipTagName = s.label // "Science", "Commerce", "Arts"
                        val isChipSelected = if (multiSelectStreams) {
                            !allStreamsSelected && s in selectedStreams
                        } else {
                            !allStreamsSelected && selectedStream == s
                        }
                        FilterChip(
                            selected = isChipSelected,
                            onClick = {
                                if (multiSelectStreams && onSelectedStreamsChange != null) {
                                    val next = if (allStreamsSelected) {
                                        setOf(s)
                                    } else if (s in selectedStreams) {
                                        selectedStreams - s
                                    } else {
                                        selectedStreams + s
                                    }
                                    if (next.isEmpty() || next.size == seniorStreams.size) {
                                        onAllStreamsToggle?.invoke(true)
                                        onSelectedStreamsChange(emptySet())
                                    } else {
                                        onAllStreamsToggle?.invoke(false)
                                        onSelectedStreamsChange(next)
                                        onStreamChange(next.first())
                                    }
                                } else {
                                    onAllStreamsToggle?.invoke(false)
                                    onStreamChange(s)
                                }
                            },
                            label = { Text(s.label) },
                            colors = academyGlassFilterChipColors(),
                            border = academyGlassFilterChipBorder(isChipSelected),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("stream_selector_chip_$chipTagName")
                                .semantics { contentDescription = "Select $chipTagName stream" }
                        )
                    }
                }
            }
        }
    }
}

/**
 * Compact conditional Stream selector for forms that already render their own Class 6–12 chip row.
 * Renders nothing for Classes 6–10.
 */
@Composable
fun ConditionalStreamChipsRow(
    grade: Int,
    selectedStream: AcademicStream,
    onStreamChange: (AcademicStream) -> Unit,
    modifier: Modifier = Modifier,
    allowAllStreams: Boolean = false,
    allStreamsSelected: Boolean = false,
    onAllStreamsToggle: ((Boolean) -> Unit)? = null,
    multiSelectStreams: Boolean = false,
    selectedStreams: Set<AcademicStream> = emptySet(),
    onSelectedStreamsChange: ((Set<AcademicStream>) -> Unit)? = null,
    label: String = "Stream (Class 11–12)"
) {
    if (grade != 11 && grade != 12) return
    val seniorStreams = listOf(
        AcademicStream.SCIENCE,
        AcademicStream.COMMERCE,
        AcademicStream.HUMANITIES
    )
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (allowAllStreams) {
                val isAllSelected = if (multiSelectStreams) {
                    allStreamsSelected || selectedStreams.isEmpty() || selectedStreams.size == seniorStreams.size
                } else {
                    allStreamsSelected
                }
                FilterChip(
                    selected = isAllSelected,
                    onClick = {
                        onAllStreamsToggle?.invoke(true)
                        if (multiSelectStreams) {
                            onSelectedStreamsChange?.invoke(emptySet())
                        }
                    },
                    label = { Text("All Streams") },
                    colors = academyGlassFilterChipColors(),
                    border = academyGlassFilterChipBorder(isAllSelected),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("stream_selector_chip_All")
                        .semantics { contentDescription = "Target all streams" }
                )
            }
            seniorStreams.forEach { s ->
                val chipTagName = s.label
                val isChipSelected = if (multiSelectStreams) {
                    !allStreamsSelected && s in selectedStreams
                } else {
                    !allStreamsSelected && selectedStream == s
                }
                FilterChip(
                    selected = isChipSelected,
                    onClick = {
                        if (multiSelectStreams && onSelectedStreamsChange != null) {
                            val next = if (allStreamsSelected) {
                                setOf(s)
                            } else if (s in selectedStreams) {
                                selectedStreams - s
                            } else {
                                selectedStreams + s
                            }
                            if (next.isEmpty() || next.size == seniorStreams.size) {
                                onAllStreamsToggle?.invoke(true)
                                onSelectedStreamsChange(emptySet())
                            } else {
                                onAllStreamsToggle?.invoke(false)
                                onSelectedStreamsChange(next)
                                onStreamChange(next.first())
                            }
                        } else {
                            onAllStreamsToggle?.invoke(false)
                            onStreamChange(s)
                        }
                    },
                    label = { Text(s.label) },
                    colors = academyGlassFilterChipColors(),
                    border = academyGlassFilterChipBorder(isChipSelected),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("stream_selector_chip_$chipTagName")
                        .semantics { contentDescription = "Select $chipTagName stream" }
                )
            }
        }
    }
}
