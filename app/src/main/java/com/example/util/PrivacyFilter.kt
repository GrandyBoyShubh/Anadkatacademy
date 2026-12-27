package com.example.util

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AcademyTheme

/**
 * Role-aware privacy filter settings for student–teacher messaging and Ask a Doubt threads.
 */
data class PrivacyFilterState(
    val maskPhone: Boolean = true,
    val maskEmail: Boolean = true,
    val maskAddress: Boolean = true
) {
    val anyActive: Boolean get() = maskPhone || maskEmail || maskAddress

    fun sanitizeMessage(raw: String): String {
        if (raw.isBlank()) return raw
        var out = raw
        if (maskEmail) {
            out = PrivacyFilter.EMAIL_REGEX.replace(out) { m ->
                PrivacyFilter.maskEmail(m.value)
            }
        }
        if (maskPhone) {
            out = PrivacyFilter.PHONE_REGEX.replace(out) { m ->
                PrivacyFilter.maskPhone(m.value)
            }
        }
        if (maskAddress) {
            out = PrivacyFilter.ADDRESS_PIN_REGEX.replace(out, "[Address Protected]")
        }
        return out
    }
}

object PrivacyFilter {
    val EMAIL_REGEX = Regex("[a-zA-Z0-9._%+\\-]+@[a-zA-Z0-9.\\-]+\\.[a-zA-Z]{2,}")
    val PHONE_REGEX = Regex("(?:\\+?91[\\s\\-]?)?[6-9]\\d{2}[\\s\\-]?\\d{3}[\\s\\-]?\\d{4}")
    val ADDRESS_PIN_REGEX = Regex(
        "\\b(?:flat|house|bldg|building|block|sector|road|rd|nagar|society|apt|apartment|city|mall)\\b[^\\n]{0,60}\\b\\d{6}\\b",
        RegexOption.IGNORE_CASE
    )

    fun defaultsForRole(isMainAdmin: Boolean, isTeacher: Boolean): PrivacyFilterState = when {
        // Admins can toggle freely, still default ON to prevent accidental exposure during screen shares.
        isMainAdmin -> PrivacyFilterState(maskPhone = true, maskEmail = true, maskAddress = true)
        isTeacher -> PrivacyFilterState(maskPhone = true, maskEmail = true, maskAddress = true)
        else -> PrivacyFilterState(maskPhone = true, maskEmail = true, maskAddress = true)
    }

    fun maskPhone(phone: String): String {
        val digits = phone.filter { it.isDigit() }
        if (digits.length < 6) return "••••••"
        val tail = digits.takeLast(3)
        val prefix = if (phone.trim().startsWith("+91")) "+91 " else ""
        return "${prefix}•••••••$tail"
    }

    fun maskEmail(email: String): String {
        val parts = email.split("@")
        if (parts.size != 2) return "•••@•••"
        val name = parts[0]
        val maskedName = if (name.length <= 2) "••" else "${name.first()}•••${name.last()}"
        return "$maskedName@${parts[1]}"
    }

    fun maskAddress(address: String): String {
        if (address.isBlank()) return "Hidden"
        val lastToken = address.split(",").lastOrNull()?.trim().orEmpty()
        return if (lastToken.length in 3..24) "••••, $lastToken" else "Address Hidden"
    }

    fun displayPhone(phone: String, filter: PrivacyFilterState): String =
        if (phone.isBlank()) "" else if (filter.maskPhone) maskPhone(phone) else phone

    fun displayEmail(email: String, filter: PrivacyFilterState): String =
        if (email.isBlank()) "" else if (filter.maskEmail) maskEmail(email) else email

    fun displayAddress(address: String, filter: PrivacyFilterState): String =
        if (address.isBlank()) "" else if (filter.maskAddress) maskAddress(address) else address
}

/**
 * Compact privacy filter bar shared across Ask a Doubt and messaging threads.
 * Students cannot unmask teacher personal details; only Admins can reveal masked PII.
 */
@Composable
fun PrivacyFilterBar(
    state: PrivacyFilterState,
    canRevealPii: Boolean,
    onUpdate: (PrivacyFilterState) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
        modifier = modifier.fillMaxWidth().testTag("privacy_filter_bar")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = "Privacy protection",
                    tint = AcademyTheme.semantic.goldAccent,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = if (canRevealPii) {
                        if (state.anyActive) "Privacy Filter ON • Personal details masked" else "Privacy Filter OFF • Admin view"
                    } else {
                        "Privacy Protected • Phone, email & address masked"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = state.maskPhone,
                    onClick = { if (canRevealPii) onUpdate(state.copy(maskPhone = !state.maskPhone)) },
                    enabled = canRevealPii,
                    leadingIcon = {
                        Icon(
                            if (state.maskPhone) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                    },
                    label = { Text("Phone") },
                    modifier = Modifier.testTag("privacy_toggle_phone")
                )
                FilterChip(
                    selected = state.maskEmail,
                    onClick = { if (canRevealPii) onUpdate(state.copy(maskEmail = !state.maskEmail)) },
                    enabled = canRevealPii,
                    leadingIcon = {
                        Icon(
                            if (state.maskEmail) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                    },
                    label = { Text("Email") },
                    modifier = Modifier.testTag("privacy_toggle_email")
                )
                FilterChip(
                    selected = state.maskAddress,
                    onClick = { if (canRevealPii) onUpdate(state.copy(maskAddress = !state.maskAddress)) },
                    enabled = canRevealPii,
                    leadingIcon = {
                        Icon(
                            if (state.maskAddress) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                    },
                    label = { Text("Address") },
                    modifier = Modifier.testTag("privacy_toggle_address")
                )
            }
        }
    }
}
