package com.example.ui.theme

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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
    val goldContainer: Color,
    // Three harmonious brand accents
    val accentPrimary: Color,
    val accentPrimaryContainer: Color,
    val accentSecondary: Color,
    val accentSecondaryContainer: Color,
    val accentTertiary: Color,
    val accentTertiaryContainer: Color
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
    goldContainer = AcademicAmberSoft,
    accentPrimary = AcademicAmber,
    accentPrimaryContainer = AcademicAmberSoft,
    accentSecondary = AccentCerulean,
    accentSecondaryContainer = AccentCeruleanContainer,
    accentTertiary = AccentTerracotta,
    accentTertiaryContainer = AccentTerracottaContainer
)

private val DarkSemanticColors = SemanticColors(
    success = ScholarEmeraldDark,
    successContainer = ScholarEmeraldDarkContainer,
    warning = ScholarWarningDark,
    warningContainer = ScholarWarningDarkContainer,
    danger = ScholarCrimsonDark,
    dangerContainer = ScholarCrimsonDarkContainer,
    info = AccentCeruleanDark,
    infoContainer = AccentCeruleanDarkContainer,
    cardBorder = MidnightBorder,
    goldAccent = AcademicAmberBright,
    goldContainer = Color(0xFF1E3A2A),
    accentPrimary = AcademicAmberBright,
    accentPrimaryContainer = Color(0xFF1E3A2A),
    accentSecondary = AccentCeruleanDark,
    accentSecondaryContainer = AccentCeruleanDarkContainer,
    accentTertiary = AccentTerracottaDark,
    accentTertiaryContainer = AccentTerracottaDarkContainer
)

val LocalSemanticColors = staticCompositionLocalOf { LightSemanticColors }

private val AcademyLightColorScheme = lightColorScheme(
    primary = AcademicAmberBright,
    onPrimary = AcademyNavyDeep,
    primaryContainer = AcademicAmberSoft,
    onPrimaryContainer = AcademyNavy,
    secondary = AcademyNavy,
    onSecondary = Color.White,
    secondaryContainer = AccentCeruleanContainer,
    onSecondaryContainer = AcademyNavy,
    tertiary = AccentTerracotta,
    onTertiary = Color.White,
    tertiaryContainer = AccentTerracottaContainer,
    onTertiaryContainer = InkPrimary,
    background = ScholarIvory,
    onBackground = InkPrimary,
    surface = ScholarSurfaceWhite,
    onSurface = InkPrimary,
    surfaceVariant = ScholarSurfaceMuted,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = ScholarSurfaceWhite,
    surfaceContainerLow = Color(0xFFF9FBFC),
    surfaceContainer = ScholarSurfaceMuted,
    surfaceContainerHigh = Color(0xFFE5EBEE),
    surfaceContainerHighest = Color(0xFFD6DFE4),
    outline = ScholarBorder,
    outlineVariant = Color(0xFFE8EDF0),
    error = ScholarCrimson,
    onError = Color.White,
    errorContainer = ScholarCrimsonContainer,
    onErrorContainer = Color(0xFF6F1616)
)

private val AcademyDarkColorScheme = darkColorScheme(
    primary = AcademicAmberBright,
    onPrimary = AcademyNavyDeep,
    primaryContainer = AcademyNavyElevated,
    onPrimaryContainer = MidnightInk,
    secondary = AccentCeruleanDark,
    onSecondary = AcademyNavyDeep,
    secondaryContainer = AccentCeruleanDarkContainer,
    onSecondaryContainer = MidnightInk,
    tertiary = AccentTerracottaDark,
    onTertiary = Color(0xFF2E1807),
    tertiaryContainer = AccentTerracottaDarkContainer,
    onTertiaryContainer = AccentTerracottaDark,
    background = MidnightCanvas,
    onBackground = MidnightInk,
    surface = MidnightCard,
    onSurface = MidnightInk,
    surfaceVariant = MidnightCardHigh,
    onSurfaceVariant = MidnightInkSecondary,
    surfaceContainerLowest = Color(0xFF041318),
    surfaceContainerLow = Color(0xFF0B242B),
    surfaceContainer = MidnightCard,
    surfaceContainerHigh = MidnightCardHigh,
    surfaceContainerHighest = Color(0xFF1D4956),
    outline = MidnightBorder,
    outlineVariant = Color(0xFF163A44),
    error = ScholarCrimsonDark,
    onError = Color(0xFF3A0E0E),
    errorContainer = ScholarCrimsonDarkContainer,
    onErrorContainer = ScholarCrimsonDark
)

val AcademyShapes = Shapes(
    small = RoundedCornerShape(12.dp),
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
    tint: Color = LocalContentColor.current
) {
    val controller = LocalThemeController.current
    val rotation by animateFloatAsState(
        targetValue = if (controller.isDark) 180f else 0f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow),
        label = "theme_toggle_spin"
    )
    IconButton(
        onClick = controller.onToggle,
        modifier = modifier.testTag("theme_mode_toggle")
    ) {
        Icon(
            imageVector = if (controller.isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
            contentDescription = if (controller.isDark) "Switch to light mode" else "Switch to dark mode",
            tint = tint,
            modifier = Modifier.graphicsLayer { rotationZ = rotation }
        )
    }
}

object AcademyTheme {
    val semantic: SemanticColors
        @Composable get() = LocalSemanticColors.current
}
