package com.example.ui.components

import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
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
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AcademicAmberBright
import com.example.ui.theme.AcademyNavy
import com.example.ui.theme.AcademyNavyDeep
import com.example.ui.theme.AcademyNavyElevated
import com.example.ui.theme.LocalThemeController
import com.example.ui.theme.ScholarSurfaceWhite

/**
 * Single source of truth for the subtle, sober "Liquid Glass" academic surface tokens.
 * Strictly adheres to the 3-color brand palette: Deep Teal (#0C3540), Olive/Lime (#98B22D), White (#FFFFFF).
 *
 * Opacity targets (72–88%) prioritize reading clarity and crisp contrast over the ambient gradient background.
 */
object AcademyGlassTokens {
    fun surfaceColor(isDark: Boolean, isElevated: Boolean = false): Color = when {
        isDark && isElevated -> AcademyNavyElevated.copy(alpha = 0.86f)
        isDark -> AcademyNavy.copy(alpha = 0.78f)
        isElevated -> ScholarSurfaceWhite.copy(alpha = 0.88f)
        else -> ScholarSurfaceWhite.copy(alpha = 0.82f)
    }

    fun chromeColor(isDark: Boolean): Color =
        if (isDark) AcademyNavy.copy(alpha = 0.84f) else ScholarSurfaceWhite.copy(alpha = 0.86f)

    fun topBarColor(isDark: Boolean): Color =
        if (isDark) AcademyNavyDeep.copy(alpha = 0.80f) else ScholarSurfaceWhite.copy(alpha = 0.82f)

    fun dialogColor(isDark: Boolean): Color =
        if (isDark) AcademyNavyElevated.copy(alpha = 0.94f) else ScholarSurfaceWhite.copy(alpha = 0.95f)

    fun borderColor(isDark: Boolean, isElevated: Boolean = false): Color = when {
        isDark && isElevated -> Color.White.copy(alpha = 0.14f)
        isDark -> Color.White.copy(alpha = 0.10f)
        isElevated -> AcademyNavy.copy(alpha = 0.10f)
        else -> AcademyNavy.copy(alpha = 0.08f)
    }

    /**
     * Very restrained top-edge ambient sheen (no flashy specular glare or corner sweeps).
     */
    fun subtleWash(isDark: Boolean, isElevated: Boolean = false): Brush {
        val base = surfaceColor(isDark, isElevated)
        val topTint = if (isDark) {
            Color.White.copy(alpha = if (isElevated) 0.06f else 0.04f)
        } else {
            ScholarSurfaceWhite.copy(alpha = if (isElevated) 0.08f else 0.05f)
        }
        return Brush.verticalGradient(
            colors = listOf(
                compositeOver(topTint, base),
                base
            )
        )
    }

    fun elevationShadow(isDark: Boolean, isElevated: Boolean): Dp = when {
        isElevated && isDark -> 8.dp
        isElevated -> 5.dp
        isDark -> 2.dp
        else -> 1.5.dp
    }

    fun ambientShadowColor(isDark: Boolean): Color =
        if (isDark) AcademyNavyDeep.copy(alpha = 0.42f) else AcademyNavy.copy(alpha = 0.08f)

    fun denseRowColor(isDark: Boolean): Color =
        if (isDark) AcademyNavyElevated.copy(alpha = 0.90f) else ScholarSurfaceWhite.copy(alpha = 0.94f)

    private fun compositeOver(foreground: Color, background: Color): Color {
        val a = foreground.alpha + background.alpha * (1f - foreground.alpha)
        if (a <= 0f) return Color.Transparent
        val r = (foreground.red * foreground.alpha + background.red * background.alpha * (1f - foreground.alpha)) / a
        val g = (foreground.green * foreground.alpha + background.green * background.alpha * (1f - foreground.alpha)) / a
        val b = (foreground.blue * foreground.alpha + background.blue * background.alpha * (1f - foreground.alpha)) / a
        return Color(r, g, b, a.coerceIn(0f, 1f))
    }
}

/**
 * Reusable Modifier applying a calm, sober Liquid Glass surface finish:
 * - Translucent vertical tint fill (78–88% opacity for high legibility)
 * - Ultra-thin 1.dp hairline border
 * - Restrained ambient shadow (no harsh drop shadows or bright corner glare)
 * - Uses hardware-friendly translucent layering to preserve 60fps in LazyColumn/LazyVerticalGrid
 */
fun Modifier.academyGlassSurface(
    isElevated: Boolean = false,
    cornerRadius: Dp = 20.dp,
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
 * Reusable Liquid Glass Card with optional Android 12+ RenderEffect backdrop softening
 * applied strictly to a non-text backing layer (so child text/icons stay razor-sharp).
 */
@Composable
fun AcademyGlassCard(
    modifier: Modifier = Modifier,
    isElevated: Boolean = false,
    cornerRadius: Dp = 20.dp,
    enableBlurBacking: Boolean = false,
    customBorder: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = LocalThemeController.current.isDark
    val shape = RoundedCornerShape(cornerRadius)
    val borderColor = customBorder ?: AcademyGlassTokens.borderColor(isDark, isElevated)
    val shadowDp = if (isElevated) AcademyGlassTokens.elevationShadow(isDark, isElevated = true) else 1.5.dp
    val shadowTint = AcademyGlassTokens.ambientShadowColor(isDark)
    val fillBrush = AcademyGlassTokens.subtleWash(isDark, isElevated)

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
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        // Dedicated non-text backing layer so RenderEffect blur (Android 12+) never softens typography
        Box(
            modifier = Modifier
                .matchParentSize()
                .then(
                    if (enableBlurBacking && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        Modifier.graphicsLayer {
                            renderEffect = RenderEffect
                                .createBlurEffect(10f, 10f, Shader.TileMode.CLAMP)
                                .asComposeRenderEffect()
                        }
                    } else {
                        Modifier
                    }
                )
                .background(fillBrush, shape)
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .border(BorderStroke(1.dp, borderColor), shape)
        )
        CompositionLocalProvider(
            LocalContentColor provides MaterialTheme.colorScheme.onSurface
        ) {
            content()
        }
    }
}

/**
 * Glass-styled TopAppBar colors matching Light/Dark mode parity.
 */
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

/**
 * Subtle translucent container color for AlertDialogs, ModalBottomSheets, and Admin popups.
 */
@Composable
fun academyGlassDialogContainerColor(): Color {
    val isDark = LocalThemeController.current.isDark
    return AcademyGlassTokens.dialogColor(isDark)
}

/**
 * Sovereign Olive/Lime active highlight paired with frosted translucent unselected chip surface.
 */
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

/**
 * Hairline border for glass filter chips (olive border when selected, ultra-thin hairline otherwise).
 */
@Composable
fun academyGlassFilterChipBorder(selected: Boolean): BorderStroke {
    val isDark = LocalThemeController.current.isDark
    return BorderStroke(
        width = 1.dp,
        color = if (selected) AcademicAmberBright else AcademyGlassTokens.borderColor(isDark, isElevated = false)
    )
}
