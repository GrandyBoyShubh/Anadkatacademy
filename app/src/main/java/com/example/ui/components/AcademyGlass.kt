package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableChipColors
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AcademicAmberBright
import com.example.ui.theme.AcademyNavy
import com.example.ui.theme.AcademyNavyDeep
import com.example.ui.theme.LocalThemeController
import com.example.ui.theme.MidnightBorder
import com.example.ui.theme.MidnightCard
import com.example.ui.theme.MidnightCardHigh
import com.example.ui.theme.ScholarBorder
import com.example.ui.theme.ScholarSurfaceWhite

/**
 * Clean, high-contrast surface tokens:
 * - Content cards use crisp near-opaque surfaces (98–100%) so text stays razor-sharp.
 * - Floating chrome (top bar, bottom pill dock, dialogs) uses subtle frosted translucency.
 */
object AcademyGlassTokens {
    fun surfaceColor(isDark: Boolean, isElevated: Boolean = false): Color = when {
        isDark && isElevated -> MidnightCardHigh
        isDark -> MidnightCard
        isElevated -> ScholarSurfaceWhite
        else -> ScholarSurfaceWhite
    }

    fun chromeColor(isDark: Boolean): Color =
        if (isDark) MidnightCard.copy(alpha = 0.94f) else ScholarSurfaceWhite.copy(alpha = 0.94f)

    fun topBarColor(isDark: Boolean): Color =
        if (isDark) MidnightCard.copy(alpha = 0.92f) else ScholarSurfaceWhite.copy(alpha = 0.92f)

    fun dialogColor(isDark: Boolean): Color =
        if (isDark) MidnightCardHigh else ScholarSurfaceWhite

    fun borderColor(isDark: Boolean, isElevated: Boolean = false): Color = when {
        isDark && isElevated -> Color.White.copy(alpha = 0.14f)
        isDark -> MidnightBorder
        isElevated -> Color(0xFFCCD6DC)
        else -> ScholarBorder
    }

    fun subtleWash(isDark: Boolean, isElevated: Boolean = false): Brush {
        val base = surfaceColor(isDark, isElevated)
        val topTint = if (isDark) {
            Color.White.copy(alpha = if (isElevated) 0.03f else 0.015f)
        } else {
            ScholarSurfaceWhite
        }
        return Brush.verticalGradient(colors = listOf(compositeOver(topTint, base), base))
    }

    fun elevationShadow(isDark: Boolean, isElevated: Boolean): Dp = when {
        isElevated && isDark -> 10.dp
        isElevated -> 6.dp
        isDark -> 2.dp
        else -> 1.dp
    }

    fun ambientShadowColor(isDark: Boolean): Color =
        if (isDark) Color.Black.copy(alpha = 0.36f) else AcademyNavy.copy(alpha = 0.07f)

    fun denseRowColor(isDark: Boolean): Color =
        if (isDark) MidnightCardHigh else ScholarSurfaceWhite

    private fun compositeOver(foreground: Color, background: Color): Color {
        val a = foreground.alpha + background.alpha * (1f - foreground.alpha)
        if (a <= 0f) return Color.Transparent
        val r = (foreground.red * foreground.alpha + background.red * background.alpha * (1f - foreground.alpha)) / a
        val g = (foreground.green * foreground.alpha + background.green * background.alpha * (1f - foreground.alpha)) / a
        val b = (foreground.blue * foreground.alpha + background.blue * background.alpha * (1f - foreground.alpha)) / a
        return Color(r, g, b, a.coerceIn(0f, 1f))
    }
}

fun Modifier.academyGlassSurface(
    isElevated: Boolean = false,
    cornerRadius: Dp = 18.dp,
    shape: Shape = RoundedCornerShape(cornerRadius),
    borderStroke: Dp = 1.dp,
    customBackground: Color? = null,
    customBorder: Color? = null,
    showShadow: Boolean = isElevated
): Modifier = composed {
    val isDark = LocalThemeController.current.isDark
    val resolvedBorder = customBorder ?: AcademyGlassTokens.borderColor(isDark, isElevated)
    val shadowDp = if (showShadow) AcademyGlassTokens.elevationShadow(isDark, isElevated) else 0.dp
    val shadowTint = AcademyGlassTokens.ambientShadowColor(isDark)

    this
        .then(
            if (shadowDp > 0.dp) {
                Modifier.shadow(
                    elevation = shadowDp,
                    shape = shape,
                    ambientColor = shadowTint,
                    spotColor = shadowTint,
                    clip = false
                )
            } else {
                Modifier
            }
        )
        .clip(shape)
        .then(
            if (customBackground != null) {
                Modifier.background(customBackground, shape)
            } else {
                Modifier.background(AcademyGlassTokens.subtleWash(isDark, isElevated), shape)
            }
        )
        .border(BorderStroke(borderStroke, resolvedBorder), shape)
}

/**
 * Clean elevated card surface without wasteful self-blur (razor-sharp edges & smooth 60fps scroll).
 */
@Composable
fun AcademyGlassCard(
    modifier: Modifier = Modifier,
    isElevated: Boolean = false,
    cornerRadius: Dp = 20.dp,
    @Suppress("UNUSED_PARAMETER") enableBlurBacking: Boolean = false,
    customBorder: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = LocalThemeController.current.isDark
    val shape = RoundedCornerShape(cornerRadius)
    val borderColor = customBorder ?: AcademyGlassTokens.borderColor(isDark, isElevated)
    val shadowDp = if (isElevated) AcademyGlassTokens.elevationShadow(isDark, isElevated = true) else 1.dp
    val shadowTint = AcademyGlassTokens.ambientShadowColor(isDark)
    val bgColor = if (isElevated) AcademyGlassTokens.chromeColor(isDark) else AcademyGlassTokens.surfaceColor(isDark)

    Box(
        modifier = modifier
            .shadow(
                elevation = shadowDp,
                shape = shape,
                ambientColor = shadowTint,
                spotColor = shadowTint,
                clip = false
            )
            .clip(shape)
            .background(bgColor, shape)
            .border(BorderStroke(1.dp, borderColor), shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        CompositionLocalProvider(
            LocalContentColor provides MaterialTheme.colorScheme.onSurface
        ) {
            content()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun academyGlassTopAppBarColors(): TopAppBarColors {
    val isDark = LocalThemeController.current.isDark
    val bg = AcademyGlassTokens.topBarColor(isDark)
    val onBg = MaterialTheme.colorScheme.onSurface
    return TopAppBarDefaults.topAppBarColors(
        containerColor = bg,
        scrolledContainerColor = AcademyGlassTokens.chromeColor(isDark),
        titleContentColor = onBg,
        navigationIconContentColor = onBg,
        actionIconContentColor = onBg
    )
}

@Composable
fun academyGlassDialogContainerColor(): Color {
    val isDark = LocalThemeController.current.isDark
    return AcademyGlassTokens.dialogColor(isDark)
}

@Composable
fun academyGlassFilterChipColors(): SelectableChipColors {
    val isDark = LocalThemeController.current.isDark
    return FilterChipDefaults.filterChipColors(
        containerColor = AcademyGlassTokens.surfaceColor(isDark, isElevated = false),
        labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
        iconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        selectedContainerColor = AcademicAmberBright,
        selectedLabelColor = AcademyNavyDeep,
        selectedLeadingIconColor = AcademyNavyDeep
    )
}

@Composable
fun academyGlassFilterChipBorder(selected: Boolean): BorderStroke {
    val isDark = LocalThemeController.current.isDark
    return BorderStroke(
        width = 1.dp,
        color = if (selected) AcademicAmberBright else AcademyGlassTokens.borderColor(isDark, isElevated = false)
    )
}
