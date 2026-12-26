package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.auth.GoogleSignInButton
import com.example.auth.attemptAutoSignIn
import com.example.auth.registerWithUsernamePassword
import com.example.auth.signInWithUsernamePassword
import com.example.ui.components.ErrorNoticeCard
import com.example.ui.theme.AcademicAmber
import com.example.ui.theme.AcademicAmberBright
import com.example.ui.theme.AcademicAmberDark
import com.example.ui.theme.AcademicAmberSoft
import com.example.ui.theme.AcademyNavy
import com.example.ui.theme.AcademyNavyDeep
import com.example.ui.theme.AcademyTheme
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.LocalThemeController
import com.example.ui.theme.ScholarIvory
import com.example.ui.theme.ScholarSurfaceMuted
import com.example.ui.theme.ScholarSurfaceWhite
import com.example.ui.theme.ThemeModeIconButton

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isRegisterMode by remember { mutableStateOf(false) }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }
    var showAbout by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = {},
            scope = scope
        )
    }

    val submitCredentials: () -> Unit = {
        focusManager.clearFocus()
        errorMessage = null
        isSubmitting = true
        if (isRegisterMode) {
            registerWithUsernamePassword(
                username = username,
                password = password,
                confirmPassword = confirmPassword,
                onAuthSuccess = {
                    isSubmitting = false
                    onAuthSuccess()
                },
                onAuthError = { msg ->
                    isSubmitting = false
                    errorMessage = msg
                },
                scope = scope
            )
        } else {
            signInWithUsernamePassword(
                username = username,
                password = password,
                onAuthSuccess = {
                    isSubmitting = false
                    onAuthSuccess()
                },
                onAuthError = { msg ->
                    isSubmitting = false
                    errorMessage = msg
                },
                scope = scope
            )
        }
    }

    val isDark = LocalThemeController.current.isDark
    val bgBrush = if (isDark) {
        Brush.verticalGradient(listOf(AcademyNavyDeep, AcademyNavy, AcademyNavyDeep))
    } else {
        Brush.verticalGradient(listOf(ScholarIvory, ScholarSurfaceWhite, AcademicAmberSoft.copy(alpha = 0.55f)))
    }
    val topBadgeBg = if (isDark) Color.White.copy(alpha = 0.07f) else AcademicAmberSoft
    val topBadgeBorder = if (isDark) Color.White.copy(alpha = 0.12f) else AcademicAmberBright.copy(alpha = 0.45f)
    val accentTextColor = if (isDark) AcademicAmberBright else AcademicAmberDark
    val iconToggleBg = if (isDark) Color.White.copy(alpha = 0.07f) else ScholarSurfaceWhite
    val iconToggleBorder = if (isDark) Color.White.copy(alpha = 0.12f) else AcademyTheme.semantic.cardBorder
    val iconToggleTint = if (isDark) AcademicAmberBright else AcademyNavy
    val titleColor = if (isDark) Color.White else AcademyNavy
    val subtitleColor = if (isDark) Color.White.copy(alpha = 0.78f) else InkSecondary
    val cardBg = if (isDark) Color.White.copy(alpha = 0.08f) else ScholarSurfaceWhite
    val cardBorder = if (isDark) Color.White.copy(alpha = 0.14f) else AcademyTheme.semantic.cardBorder
    val segBg = if (isDark) AcademyNavyDeep.copy(alpha = 0.7f) else ScholarSurfaceMuted
    val placeholderColor = if (isDark) Color.White.copy(alpha = 0.4f) else InkMuted
    val subtleTextColor = if (isDark) Color.White.copy(alpha = 0.65f) else InkSecondary
    val footerTextColor = if (isDark) Color.White.copy(alpha = 0.45f) else InkMuted
    val dividerColor = if (isDark) Color.White.copy(alpha = 0.18f) else AcademyTheme.semantic.cardBorder

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush)
    ) {
        // Subtle architectural dot-grid + ambient olive-green orb backdrop
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        AcademicAmberBright.copy(alpha = if (isDark) 0.22f else 0.16f),
                        AcademicAmber.copy(alpha = if (isDark) 0.08f else 0.04f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.88f, size.height * 0.06f),
                    radius = size.width * 0.9f
                ),
                center = Offset(size.width * 0.88f, size.height * 0.06f),
                radius = size.width * 0.9f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        if (isDark) Color.White.copy(alpha = 0.07f) else AcademyNavy.copy(alpha = 0.04f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.1f, size.height * 0.82f),
                    radius = size.width * 0.85f
                ),
                center = Offset(size.width * 0.1f, size.height * 0.82f),
                radius = size.width * 0.85f
            )
            val step = 30.dp.toPx()
            var x = step * 0.5f
            while (x < size.width) {
                var y = step * 0.5f
                while (y < size.height) {
                    drawCircle(
                        color = if (isDark) Color.White.copy(alpha = 0.045f) else AcademyNavy.copy(alpha = 0.05f),
                        radius = 1.2.dp.toPx(),
                        center = Offset(x, y)
                    )
                    y += step
                }
                x += step
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Brand Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = topBadgeBg,
                    border = BorderStroke(1.dp, topBadgeBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(AcademicAmberBright)
                        )
                        Text(
                            text = "AHMEDABAD • EST. 2010",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = accentTextColor,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.9.sp
                            )
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = iconToggleBg,
                    border = BorderStroke(1.dp, iconToggleBorder)
                ) {
                    ThemeModeIconButton(tint = iconToggleTint)
                }
            }

            Spacer(Modifier.height(26.dp))

            Column(
                modifier = Modifier.widthIn(max = 520.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color.White,
                    border = BorderStroke(2.dp, AcademicAmberBright.copy(alpha = 0.65f)),
                    shadowElevation = if (isDark) 10.dp else 4.dp,
                    modifier = Modifier.size(68.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_academy_mark),
                        contentDescription = "MIT Sir's Anadkat Academy official logo",
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(5.dp),
                        contentScale = ContentScale.Fit
                    )
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "MIT SIR'S",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = accentTextColor,
                        letterSpacing = 3.2.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Anadkat Academy",
                    style = MaterialTheme.typography.displayLarge.copy(
                        color = titleColor,
                        fontSize = 33.sp,
                        letterSpacing = (-1.0).sp
                    ),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Sign in with a username & password or continue with Google.",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = subtitleColor
                    ),
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(18.dp))

                // Username & Password Auth Card
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = cardBg,
                    border = BorderStroke(1.dp, cardBorder),
                    shadowElevation = if (isDark) 0.dp else 2.dp
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Sign In / Create Account toggle
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = segBg,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                AuthModeTab(
                                    label = "Sign In",
                                    selected = !isRegisterMode,
                                    isDark = isDark,
                                    onClick = {
                                        isRegisterMode = false
                                        errorMessage = null
                                    },
                                    modifier = Modifier.weight(1f).testTag("auth_mode_sign_in")
                                )
                                AuthModeTab(
                                    label = "Create Account",
                                    selected = isRegisterMode,
                                    isDark = isDark,
                                    onClick = {
                                        isRegisterMode = true
                                        errorMessage = null
                                    },
                                    modifier = Modifier.weight(1f).testTag("auth_mode_register")
                                )
                            }
                        }

                        val fieldColors = if (isDark) {
                            OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                cursorColor = AcademicAmberBright,
                                focusedBorderColor = AcademicAmberBright,
                                unfocusedBorderColor = Color.White.copy(alpha = 0.30f),
                                focusedLabelColor = AcademicAmberBright,
                                unfocusedLabelColor = Color.White.copy(alpha = 0.70f),
                                focusedLeadingIconColor = AcademicAmberBright,
                                unfocusedLeadingIconColor = Color.White.copy(alpha = 0.70f),
                                focusedTrailingIconColor = Color.White.copy(alpha = 0.85f),
                                unfocusedTrailingIconColor = Color.White.copy(alpha = 0.65f),
                                focusedContainerColor = AcademyNavyDeep.copy(alpha = 0.38f),
                                unfocusedContainerColor = AcademyNavyDeep.copy(alpha = 0.25f)
                            )
                        } else {
                            OutlinedTextFieldDefaults.colors(
                                focusedTextColor = AcademyNavy,
                                unfocusedTextColor = AcademyNavy,
                                cursorColor = AcademicAmberDark,
                                focusedBorderColor = AcademicAmberBright,
                                unfocusedBorderColor = AcademyTheme.semantic.cardBorder,
                                focusedLabelColor = AcademicAmberDark,
                                unfocusedLabelColor = InkSecondary,
                                focusedLeadingIconColor = AcademicAmberDark,
                                unfocusedLeadingIconColor = InkSecondary,
                                focusedTrailingIconColor = AcademyNavy,
                                unfocusedTrailingIconColor = InkSecondary,
                                focusedContainerColor = ScholarSurfaceWhite,
                                unfocusedContainerColor = ScholarIvory
                            )
                        }

                        OutlinedTextField(
                            value = username,
                            onValueChange = {
                                username = it.filter { ch ->
                                    ch.isLetterOrDigit() || ch == '.' || ch == '_' || ch == '-'
                                }.take(24)
                                errorMessage = null
                            },
                            label = { Text("Username") },
                            placeholder = { Text("e.g. aarav.patel", color = placeholderColor) },
                            leadingIcon = {
                                Icon(Icons.Rounded.AlternateEmail, contentDescription = null)
                            },
                            singleLine = true,
                            colors = fieldColors,
                            shape = RoundedCornerShape(14.dp),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Ascii,
                                imeAction = ImeAction.Next,
                                autoCorrectEnabled = false
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("username_input")
                        )

                        OutlinedTextField(
                            value = password,
                            onValueChange = {
                                password = it
                                errorMessage = null
                            },
                            label = { Text("Password") },
                            placeholder = { Text("Min 6 characters", color = placeholderColor) },
                            leadingIcon = {
                                Icon(Icons.Rounded.Lock, contentDescription = null)
                            },
                            trailingIcon = {
                                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                    Icon(
                                        imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = if (passwordVisible) "Hide password" else "Show password"
                                    )
                                }
                            },
                            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            singleLine = true,
                            colors = fieldColors,
                            shape = RoundedCornerShape(14.dp),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = if (isRegisterMode) ImeAction.Next else ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = { if (!isRegisterMode && !isSubmitting) submitCredentials() }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("password_input")
                        )

                        if (isRegisterMode) {
                            OutlinedTextField(
                                value = confirmPassword,
                                onValueChange = {
                                    confirmPassword = it
                                    errorMessage = null
                                },
                                label = { Text("Confirm Password") },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Lock, contentDescription = null)
                                },
                                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                singleLine = true,
                                colors = fieldColors,
                                shape = RoundedCornerShape(14.dp),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Password,
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(
                                    onDone = { if (!isSubmitting) submitCredentials() }
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("confirm_password_input")
                            )
                        }

                        if (errorMessage != null) {
                            ErrorNoticeCard(message = errorMessage!!)
                        }

                        Button(
                            onClick = submitCredentials,
                            enabled = !isSubmitting,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AcademicAmberBright,
                                contentColor = AcademyNavyDeep,
                                disabledContainerColor = AcademicAmberBright.copy(alpha = 0.6f),
                                disabledContentColor = AcademyNavyDeep.copy(alpha = 0.6f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("username_auth_submit_button")
                        ) {
                            if (isSubmitting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    color = AcademyNavyDeep,
                                    strokeWidth = 2.5.dp
                                )
                            } else {
                                Text(
                                    text = if (isRegisterMode) "Create Account" else "Sign In",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }

                        if (isRegisterMode) {
                            Text(
                                text = "No email required. Pick a unique username and fill in your full student profile after signing up.",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = subtleTextColor
                                ),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HorizontalDivider(
                        modifier = Modifier.weight(1f),
                        color = dividerColor
                    )
                    Text(
                        text = "  OR  ",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = subtleTextColor,
                            letterSpacing = 1.4.sp
                        )
                    )
                    HorizontalDivider(
                        modifier = Modifier.weight(1f),
                        color = dividerColor
                    )
                }

                Spacer(Modifier.height(16.dp))

                GoogleSignInButton(
                    onAuthSuccess = {
                        errorMessage = null
                        onAuthSuccess()
                    },
                    onAuthError = { msg -> errorMessage = msg }
                )

                Spacer(Modifier.height(14.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = "Secure sign-in",
                        tint = accentTextColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Role-gated portals • Main Admin via Google Sign-In",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = subtleTextColor
                        )
                    )
                }

                Spacer(Modifier.height(10.dp))
                TextButton(
                    onClick = { showAbout = true },
                    modifier = Modifier.testTag("auth_about_academy_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = accentTextColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "About MIT Sir's Anadkat Academy",
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = accentTextColor,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }

                Spacer(Modifier.height(4.dp))
                Text(
                    text = "City Square Mall, Godrej Garden City, Jagatpur, Ahmedabad",
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = footerTextColor
                    ),
                    textAlign = TextAlign.Center
                )
            }
        }
    }

    if (showAbout) {
        AboutAcademyDialog(onDismiss = { showAbout = false })
    }
}

@Composable
private fun AuthModeTab(
    label: String,
    selected: Boolean,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val unselectedColor = if (isDark) Color.White.copy(alpha = 0.72f) else InkSecondary
    Surface(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) AcademicAmberBright else Color.Transparent
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) AcademyNavyDeep else unselectedColor
                )
            )
        }
    }
}
