package com.example.ui.screens

import android.app.DatePickerDialog
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.AcademyPopup
import com.example.data.FeatureFormat
import com.example.data.PopupAudience
import com.example.data.PopupFrequency
import com.example.data.PopupKind
import com.example.data.UserRole
import com.example.ui.components.AcademyCard
import com.example.ui.components.EmptyStateView
import com.example.ui.components.StatusPill
import com.example.ui.components.academyGlassDialogContainerColor
import com.example.ui.components.academyGlassTopAppBarColors
import com.example.ui.theme.AcademyTheme
import com.google.firebase.Timestamp
import java.util.Calendar
import java.util.Date

private object PopupSessionCache {
    val seenThisSession = mutableSetOf<String>()
}

/**
 * Reusable non-intrusive popup/modal host shown when users open the app.
 * Honors active/expiry controls, role targeting, and frequency caps (once per user or once per session).
 */
@Composable
fun AcademyPopupHost(
    popups: List<AcademyPopup>,
    role: UserRole,
    userUid: String,
    studentGrade: Int? = null,
    studentStreamRaw: String? = null
) {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("academy_popup_prefs", Context.MODE_PRIVATE) }
    var activePopup by remember { mutableStateOf<AcademyPopup?>(null) }

    LaunchedEffect(popups, role, userUid, studentGrade, studentStreamRaw) {
        if (activePopup != null || userUid.isBlank()) return@LaunchedEffect
        val eligible = popups.firstOrNull { p ->
            if (!p.active || p.expired || !p.matchesTarget(role, studentGrade, studentStreamRaw)) return@firstOrNull false
            when (p.frequencyEnum) {
                PopupFrequency.ONCE_PER_USER -> !prefs.getBoolean("seen_${userUid}_${p.id}", false)
                PopupFrequency.ONCE_PER_SESSION -> !PopupSessionCache.seenThisSession.contains("${userUid}_${p.id}")
            }
        }
        if (eligible != null) {
            activePopup = eligible
        }
    }

    val popup = activePopup ?: return
    val dismiss: () -> Unit = {
        val key = "${userUid}_${popup.id}"
        when (popup.frequencyEnum) {
            PopupFrequency.ONCE_PER_USER -> prefs.edit().putBoolean("seen_$key", true).apply()
            PopupFrequency.ONCE_PER_SESSION -> PopupSessionCache.seenThisSession.add(key)
        }
        activePopup = null
    }

    AlertDialog(
        onDismissRequest = dismiss,
        containerColor = academyGlassDialogContainerColor(),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(
                    popup.kindEnum.label,
                    AcademyTheme.semantic.goldAccent,
                    AcademyTheme.semantic.goldContainer
                )
                IconButton(onClick = dismiss, modifier = Modifier.testTag("popup_close_btn")) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close popup")
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (FeatureFormat.isSafeHttpsUrl(popup.imageUrl)) {
                    AsyncImage(
                        model = popup.imageUrl,
                        contentDescription = popup.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 180.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                }
                Text(popup.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(popup.message, style = MaterialTheme.typography.bodyMedium)
            }
        },
        confirmButton = {
            if (popup.ctaLabel.isNotBlank() && FeatureFormat.isSafeHttpsUrl(popup.ctaUrl)) {
                Button(onClick = {
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(popup.ctaUrl)))
                    }
                    dismiss()
                }) { Text(popup.ctaLabel) }
            } else {
                Button(onClick = dismiss) { Text("Got it") }
            }
        },
        dismissButton = {
            if (popup.ctaLabel.isNotBlank() && FeatureFormat.isSafeHttpsUrl(popup.ctaUrl)) {
                TextButton(onClick = dismiss) { Text("Close") }
            }
        }
    )
}

/**
 * Admin manager to create, schedule, toggle, and delete occasional advertisements, events & announcements.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPopupsScreen(
    popups: List<AcademyPopup>,
    onSavePopup: (
        popupId: String?,
        kind: PopupKind,
        title: String,
        message: String,
        imageUrl: String,
        ctaLabel: String,
        ctaUrl: String,
        audience: PopupAudience,
        frequency: PopupFrequency,
        active: Boolean,
        expiresAt: Timestamp?,
        targetGrade: Int,
        targetStream: String,
        targetStreams: List<String>
    ) -> Unit,
    onToggleActive: (popupId: String, active: Boolean) -> Unit,
    onDeletePopup: (popupId: String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    var showDialog by remember { mutableStateOf(false) }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text("Popups & Announcements") },
                colors = academyGlassTopAppBarColors(),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showDialog = true },
                modifier = Modifier.testTag("create_popup_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Create popup")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .widthIn(max = 840.dp)
                .padding(horizontal = 16.dp)
        ) {
            if (popups.isEmpty()) {
                EmptyStateView(
                    title = "No active popups",
                    subtitle = "Create targeted event, announcement, or highlight popups with frequency caps.",
                    icon = Icons.Rounded.Campaign,
                    actionLabel = "Create Popup",
                    onAction = { showDialog = true }
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 88.dp)
                ) {
                    items(popups, key = { it.id }) { popup ->
                        AcademyCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    StatusPill(popup.kindEnum.label, AcademyTheme.semantic.goldAccent, AcademyTheme.semantic.goldContainer)
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Switch(
                                            checked = popup.active,
                                            onCheckedChange = { onToggleActive(popup.id, it) }
                                        )
                                        IconButton(onClick = { onDeletePopup(popup.id) }) {
                                            Icon(Icons.Rounded.DeleteOutline, "Delete popup", tint = AcademyTheme.semantic.danger)
                                        }
                                    }
                                }
                                Text(popup.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(popup.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                val targetBadge = if (popup.targetGradeInt in 6..12) {
                                    val st = if (popup.targetGradeInt in 11..12) " (${com.example.data.AcademicStream.formatTargetLabel(popup.targetStream, popup.targetStreams)})" else ""
                                    " • Class ${popup.targetGradeInt}$st"
                                } else ""
                                Text(
                                    "${popup.audienceEnum.label}$targetBadge • ${popup.frequencyEnum.label}${if (popup.expiresAt != null) " • Ends ${FeatureFormat.formatDateTime(popup.expiresAt)}" else ""}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        val context = LocalContext.current
        var kind by remember { mutableStateOf(PopupKind.ANNOUNCEMENT) }
        var audience by remember { mutableStateOf(PopupAudience.ALL) }
        var frequency by remember { mutableStateOf(PopupFrequency.ONCE_PER_USER) }
        var title by remember { mutableStateOf("") }
        var message by remember { mutableStateOf("") }
        var imageUrl by remember { mutableStateOf("") }
        var ctaLabel by remember { mutableStateOf("") }
        var ctaUrl by remember { mutableStateOf("") }
        var expiryMillis by remember { mutableStateOf<Long?>(null) }
        var targetGrade by remember { mutableStateOf(0) }
        var targetStream by remember { mutableStateOf(com.example.data.AcademicStream.SCIENCE) }
        var allStreams by remember { mutableStateOf(true) }
        var selectedStreams by remember { mutableStateOf(emptySet<com.example.data.AcademicStream>()) }

        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text("Create Popup") },
            text = {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            PopupKind.entries.forEach { k ->
                                FilterChip(selected = kind == k, onClick = { kind = k }, label = { Text(k.label) })
                            }
                        }
                    }
                    item { OutlinedTextField(title, { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                    item { OutlinedTextField(message, { message = it }, label = { Text("Message") }, minLines = 2, modifier = Modifier.fillMaxWidth()) }
                    item { OutlinedTextField(imageUrl, { imageUrl = it }, label = { Text("Image HTTPS URL (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(ctaLabel, { ctaLabel = it }, label = { Text("CTA Label") }, singleLine = true, modifier = Modifier.weight(0.45f))
                            OutlinedTextField(ctaUrl, { ctaUrl = it }, label = { Text("CTA Link") }, singleLine = true, modifier = Modifier.weight(0.55f))
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            PopupAudience.entries.forEach { a ->
                                FilterChip(selected = audience == a, onClick = { audience = a }, label = { Text(a.label) })
                            }
                        }
                    }
                    if (audience != PopupAudience.TEACHERS) {
                        item {
                            com.example.ui.components.StandardAndStreamSelector(
                                selectedGrade = targetGrade,
                                onGradeChange = { targetGrade = it },
                                selectedStream = targetStream,
                                onStreamChange = { targetStream = it },
                                includeAllGrades = true,
                                allowAllStreams = true,
                                allStreamsSelected = allStreams,
                                onAllStreamsToggle = { allStreams = it },
                                multiSelectStreams = true,
                                selectedStreams = selectedStreams,
                                onSelectedStreamsChange = { selectedStreams = it },
                                gradeLabel = "Target Class (optional)",
                                streamLabel = "Target Stream(s) (Class 11–12)"
                            )
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            PopupFrequency.entries.forEach { f ->
                                FilterChip(selected = frequency == f, onClick = { frequency = f }, label = { Text(f.label) })
                            }
                        }
                    }
                    item {
                        OutlinedButton(
                            onClick = {
                                val cal = Calendar.getInstance()
                                DatePickerDialog(context, { _, y, m, d ->
                                    cal.set(y, m, d, 23, 59, 0)
                                    expiryMillis = cal.timeInMillis
                                }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Text(
                                expiryMillis?.let { "Expires: ${FeatureFormat.formatDateTimeMillis(it)}" }
                                    ?: "Set Expiry Date (optional)"
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = title.trim().length >= 2 && message.trim().length >= 2,
                    onClick = {
                        showDialog = false
                        val normalized = if (audience != PopupAudience.TEACHERS && targetGrade in 11..12 && !allStreams) {
                            com.example.data.AcademicStream.normalizeTargets(selectedStreams)
                        } else emptyList()
                        val singleStream = when {
                            audience == PopupAudience.TEACHERS || targetGrade !in 11..12 -> "ALL"
                            allStreams || normalized.isEmpty() -> "ALL"
                            normalized.size == 1 -> normalized.first()
                            else -> "ALL"
                        }
                        onSavePopup(
                            null, kind, title, message, imageUrl, ctaLabel, ctaUrl,
                            audience, frequency, true, expiryMillis?.let { Timestamp(Date(it)) },
                            if (audience == PopupAudience.TEACHERS) 0 else targetGrade,
                            singleStream,
                            normalized
                        )
                    }
                ) { Text("Publish Popup") }
            },
            dismissButton = { TextButton(onClick = { showDialog = false }) { Text("Cancel") } }
        )
    }
}
