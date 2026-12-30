package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddModerator
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AcademyBranch
import com.example.data.AcademyFormat
import com.example.data.AdminAccount
import com.example.ui.components.AcademyCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.AcademyTheme

@Composable
fun AdminAccountsCard(
    adminAccounts: List<AdminAccount>,
    busy: Boolean,
    onCreateAdmin: () -> Unit,
    onToggleActive: (AdminAccount, Boolean) -> Unit,
    onDeleteAdmin: (AdminAccount) -> Unit,
    modifier: Modifier = Modifier
) {
    val sorted = remember(adminAccounts) {
        adminAccounts
            .filterNot { AcademyFormat.isHiddenDevAdminEmail(it.email) }
            .sortedWith(
                compareByDescending<AdminAccount> { it.active }
                    .thenBy { it.displayName.lowercase() }
            )
    }
    val activeCount = remember(sorted) { sorted.count { it.active } }
    var pendingDelete by remember { mutableStateOf<AdminAccount?>(null) }

    AcademyCard(modifier = modifier.fillMaxWidth().testTag("admin_accounts_card")) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = "Admin accounts",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("Admin Accounts", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Owner + $activeCount active co-admin${if (activeCount == 1) "" else "s"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Button(
                onClick = onCreateAdmin,
                enabled = !busy,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("create_new_admin_btn")
            ) {
                Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Create New Admin Account")
            }

            // Primary Owner Admin (immutable)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = "Owner Admin",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Primary Owner Admin",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = AcademyFormat.MAIN_ADMIN_EMAIL,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    StatusPill(
                        text = "Owner",
                        color = AcademyTheme.semantic.goldAccent,
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                }
            }

            if (sorted.isEmpty()) {
                Text(
                    text = "No co-admins added yet. Tap \"Create New Admin Account\" to give another trusted Google account full Admin access to fees, students & approvals.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                sorted.forEach { acc ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = acc.displayName.ifBlank { "Co-Admin" },
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = AcademyFormat.formatAccountLabel(acc.email),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = buildString {
                                            append("Scope: ${acc.branchLabel}")
                                            if (acc.note.isNotBlank()) append(" • ${acc.note}")
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                StatusPill(
                                    text = if (acc.active) "Active Admin" else "Revoked",
                                    color = if (acc.active) AcademyTheme.semantic.success else AcademyTheme.semantic.danger,
                                    containerColor = if (acc.active) AcademyTheme.semantic.successContainer else AcademyTheme.semantic.dangerContainer
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = { onToggleActive(acc, !acc.active) },
                                    enabled = !busy,
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = if (acc.active) AcademyTheme.semantic.warning else AcademyTheme.semantic.success
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("toggle_admin_${acc.id}")
                                ) {
                                    Text(if (acc.active) "Revoke Access" else "Restore Access")
                                }
                                IconButton(
                                    onClick = { pendingDelete = acc },
                                    enabled = !busy,
                                    modifier = Modifier.testTag("delete_admin_${acc.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Remove admin account",
                                        tint = AcademyTheme.semantic.danger
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (pendingDelete != null) {
        val target = pendingDelete!!
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Remove Admin Account?") },
            text = {
                Text("Remove Admin access for ${target.displayName} (${target.email})? They will no longer be able to view fees or manage students.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDelete = null
                        onDeleteAdmin(target)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AcademyTheme.semantic.danger),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Remove")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDelete = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun CreateAdminAccountDialog(
    prefillName: String = "",
    prefillEmail: String = "",
    prefillBranch: String = "ALL",
    busy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (email: String, displayName: String, branchScope: String, note: String) -> Unit
) {
    var displayName by remember { mutableStateOf(prefillName) }
    var email by remember { mutableStateOf(prefillEmail) }
    var branchScope by remember { mutableStateOf(prefillBranch.ifBlank { "ALL" }) }
    var note by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.AddModerator,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(8.dp))
                Text("New Admin Account")
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Grant full Admin Dashboard access (fees, student directory, teacher approvals & test broadcasts) to a trusted Google account or academy username/password login. Only you, the Primary Owner, can add or revoke admins.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = displayName,
                    onValueChange = {
                        displayName = it
                        localError = null
                    },
                    label = { Text("Full Name") },
                    placeholder = { Text("e.g., Rakesh Patel") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_admin_name_input")
                )

                OutlinedTextField(
                    value = email,
                    onValueChange = {
                        email = it
                        localError = null
                    },
                    label = { Text("Google Email or Username") },
                    placeholder = { Text("e.g., name@gmail.com or desk1") },
                    leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_admin_email_input")
                )

                Text("Assigned Branch", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = branchScope == "ALL",
                        onClick = { branchScope = "ALL" },
                        label = { Text("All Branches") }
                    )
                    AcademyBranch.entries.forEach { b ->
                        FilterChip(
                            selected = branchScope == b.name,
                            onClick = { branchScope = b.name },
                            label = { Text(b.shortLabel) }
                        )
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Role / Note (optional)") },
                    placeholder = { Text("e.g., Branch Coordinator") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_admin_note_input")
                )

                Text(
                    text = "Once added, they sign in with that Google email or username/password to open the Admin Dashboard.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (localError != null) {
                    Text(
                        text = localError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = AcademyTheme.semantic.danger
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanName = displayName.trim()
                    val cleanEmail = AcademyFormat.normalizeAdminIdentifier(email)
                    when {
                        cleanName.length < 2 -> localError = "Enter a full name (at least 2 characters)."
                        !AcademyFormat.isValidEmail(cleanEmail) ->
                            localError = "Enter a valid Google email or academy username (3–24 chars)."
                        AcademyFormat.isPrimaryAdminEmail(cleanEmail) ->
                            localError = "That email is already a Primary Owner Admin."
                        else -> onSubmit(cleanEmail, cleanName, branchScope, note.trim())
                    }
                },
                enabled = !busy,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("confirm_create_admin_btn")
            ) {
                Text(if (busy) "Creating..." else "Grant Admin Access")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !busy,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Cancel")
            }
        }
    )
}
