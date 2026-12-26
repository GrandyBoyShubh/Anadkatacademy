package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

data class ThemeController(
    val isDark: Boolean,
    val onToggle: () -> Unit,
    val onSetDark: (Boolean) -> Unit
)

val LocalThemeController = staticCompositionLocalOf {
    ThemeController(
        isDark = false,
        onToggle = {},
        onSetDark = {}
    )
}

data class SemanticColors(
    val success: Color,
    val successContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val danger: Color,
    val dangerContainer: Color,
    val info: Color,
    val infoContainer: Color,
    val cardBorder: Color,
    val goldAccent: Color,
    val goldContainer: Color
)

private val LightSemanticColors = SemanticColors(
    success = ScholarEmerald,
    successContainer = ScholarEmeraldContainer,
    warning = ScholarWarning,
    warningContainer = ScholarWarningContainer,
    danger = ScholarCrimson,
    dangerContainer = ScholarCrimsonContainer,
    info = ScholarIndigo,
    infoContainer = ScholarIndigoContainer,
    cardBorder = ScholarBorder,
    goldAccent = AcademicAmber,
    goldContainer = AcademicAmberSoft
)

private val DarkSemanticColors = SemanticColors(
    success = ScholarEmeraldDark,
    successContainer = ScholarEmeraldDarkContainer,
    warning = ScholarWarningDark,
    warningContainer = ScholarWarningDarkContainer,
    danger = ScholarCrimsonDark,
    dangerContainer = ScholarCrimsonDarkContainer,
    info = Color(0xFFFFFFFF),
    infoContainer = Color(0xFF1A4B57),
    cardBorder = MidnightBorder,
    goldAccent = AcademicAmberBright,
    goldContainer = Color(0xFF254C3D)
)

val LocalSemanticColors = staticCompositionLocalOf { LightSemanticColors }

private val AcademyLightColorScheme = lightColorScheme(
    primary = AcademicAmberBright,
    onPrimary = AcademyNavyDeep,
    primaryContainer = AcademicAmberSoft,
    onPrimaryContainer = AcademyNavy,
    secondary = AcademyNavy,
    onSecondary = Color.White,
    secondaryContainer = ScholarIndigoContainer,
    onSecondaryContainer = AcademyNavy,
    tertiary = ScholarWarning,
    onTertiary = Color.White,
    tertiaryContainer = ScholarWarningContainer,
    onTertiaryContainer = AcademyNavy,
    background = ScholarIvory,
    onBackground = InkPrimary,
    surface = ScholarSurfaceWhite,
    onSurface = InkPrimary,
    surfaceVariant = ScholarSurfaceMuted,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = ScholarSurfaceWhite,
    surfaceContainerLow = Color(0xFFF8FAFA),
    surfaceContainer = ScholarSurfaceMuted,
    surfaceContainerHigh = Color(0xFFE3EAEB),
    surfaceContainerHighest = Color(0xFFD5DFE1),
    outline = ScholarBorder,
    outlineVariant = Color(0xFFE6ECEE),
    error = ScholarCrimson,
    onError = Color.White,
    errorContainer = ScholarCrimsonContainer,
    onErrorContainer = AcademyNavy
)

private val AcademyDarkColorScheme = darkColorScheme(
    primary = AcademicAmberBright,
    onPrimary = AcademyNavyDeep,
    primaryContainer = AcademyNavyElevated,
    onPrimaryContainer = MidnightInk,
    secondary = ScholarWarningDark,
    onSecondary = AcademyNavyDeep,
    secondaryContainer = ScholarEmeraldDarkContainer,
    onSecondaryContainer = MidnightInk,
    tertiary = Color.White,
    onTertiary = AcademyNavy,
    background = MidnightCanvas,
    onBackground = MidnightInk,
    surface = MidnightCard,
    onSurface = MidnightInk,
    surfaceVariant = MidnightCardHigh,
    onSurfaceVariant = MidnightInkSecondary,
    surfaceContainerLowest = Color(0xFF051A20),
    surfaceContainerLow = Color(0xFF0A2A33),
    surfaceContainer = MidnightCard,
    surfaceContainerHigh = MidnightCardHigh,
    surfaceContainerHighest = Color(0xFF1F4E5A),
    outline = MidnightBorder,
    outlineVariant = Color(0xFF17404A),
    error = ScholarCrimsonDark,
    onError = AcademyNavyDeep,
    errorContainer = ScholarCrimsonDarkContainer,
    onErrorContainer = Color.White
)

val AcademyShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun AnadkatAcademyTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    onSetDark: (Boolean) -> Unit = {},
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) AcademyDarkColorScheme else AcademyLightColorScheme
    val semanticColors = if (darkTheme) DarkSemanticColors else LightSemanticColors
    val controller = ThemeController(
        isDark = darkTheme,
        onToggle = { onSetDark(!darkTheme) },
        onSetDark = onSetDark
    )

    CompositionLocalProvider(
        LocalSemanticColors provides semanticColors,
        LocalThemeController provides controller
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AcademyTypography,
            shapes = AcademyShapes,
            content = content
        )
    }
}

@Composable
fun ThemeModeIconButton(
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onSurface
) {
    val controller = LocalThemeController.current
    IconButton(
        onClick = controller.onToggle,
        modifier = modifier.testTag("theme_mode_toggle")
    ) {
        Icon(
            imageVector = if (controller.isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
            contentDescription = if (controller.isDark) "Switch to light mode" else "Switch to dark mode",
            tint = tint
        )
    }
}

object AcademyTheme {
    val semantic: SemanticColors
        @Composable get() = LocalSemanticColors.current
}
