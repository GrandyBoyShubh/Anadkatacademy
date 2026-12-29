package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import com.example.ui.theme.AcademicAmberBright
import com.example.ui.theme.AcademyNavy
import com.example.ui.theme.LocalThemeController
import com.example.ui.theme.MidnightCanvas
import com.example.ui.theme.ScholarIvory

/**
 * Lite-Motion editorial backdrop using cached static radial gradients (0% idle GPU redraw).
 * Keeps the exact Olive Lime & Deep Petrol Teal ambient depth while staying silky smooth
 * on older/budget Android phones.
 */
@Composable
fun AcademyGradientBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = LocalThemeController.current.isDark
    val baseColor = if (isDark) MidnightCanvas else ScholarIvory
    val oliveAlpha = if (isDark) 0.14f else 0.10f
    val tealAlpha = if (isDark) 0.48f else 0.05f
    val bottomAlpha = if (isDark) 0.06f else 0.045f

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(baseColor)
            .testTag("academy_gradient_background")
    ) {
        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val oliveCenter = Offset(size.width * 0.92f, size.height * 0.04f)
                    val oliveRadius = size.width * 0.88f
                    val oliveBrush = Brush.radialGradient(
                        colors = listOf(AcademicAmberBright.copy(alpha = oliveAlpha), Color.Transparent),
                        center = oliveCenter,
                        radius = oliveRadius
                    )

                    val tealCenter = Offset(size.width * 0.06f, size.height * 0.09f)
                    val tealRadius = size.width * 0.76f
                    val tealBrush = Brush.radialGradient(
                        colors = listOf(AcademyNavy.copy(alpha = tealAlpha), Color.Transparent),
                        center = tealCenter,
                        radius = tealRadius
                    )

                    val bottomCenter = Offset(size.width * 0.14f, size.height * 0.92f)
                    val bottomRadius = size.width * 0.65f
                    val bottomBrush = Brush.radialGradient(
                        colors = listOf(AcademicAmberBright.copy(alpha = bottomAlpha), Color.Transparent),
                        center = bottomCenter,
                        radius = bottomRadius
                    )

                    onDrawBehind {
                        drawCircle(brush = oliveBrush, center = oliveCenter, radius = oliveRadius)
                        drawCircle(brush = tealBrush, center = tealCenter, radius = tealRadius)
                        drawCircle(brush = bottomBrush, center = bottomCenter, radius = bottomRadius)
                    }
                }
        )
        CompositionLocalProvider(
            LocalContentColor provides MaterialTheme.colorScheme.onBackground
        ) {
            content()
        }
    }
}
