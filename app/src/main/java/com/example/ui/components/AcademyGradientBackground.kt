package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AcademicAmber
import com.example.ui.theme.AcademicAmberBright
import com.example.ui.theme.AcademicAmberSoft
import com.example.ui.theme.AcademyNavy
import com.example.ui.theme.AcademyNavyDeep
import com.example.ui.theme.LocalThemeController
import com.example.ui.theme.ScholarIvory
import com.example.ui.theme.ScholarSurfaceWhite

/**
 * Shared login-style ambient gradient & architectural 30dp dot-matrix backdrop
 * used across every screen in MIT Sir's Anadkat Academy (Light & Dark parity).
 * Strictly uses the 3-color brand palette: Deep Teal (#0C3540), Olive/Lime (#98B22D), White (#FFFFFF).
 */
@Composable
fun AcademyGradientBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = LocalThemeController.current.isDark
    val bgBrush = if (isDark) {
        Brush.verticalGradient(listOf(AcademyNavyDeep, AcademyNavy, AcademyNavyDeep))
    } else {
        Brush.verticalGradient(
            listOf(
                ScholarIvory,
                ScholarSurfaceWhite,
                AcademicAmberSoft.copy(alpha = 0.55f)
            )
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgBrush)
            .testTag("academy_gradient_background")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Top-right olive/lime radial glow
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
            // Bottom-left soft secondary radial glow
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
            // Subtle 30dp dot matrix
            val step = 30.dp.toPx()
            val dotRadius = 1.2.dp.toPx()
            val dotColor = if (isDark) Color.White.copy(alpha = 0.045f) else AcademyNavy.copy(alpha = 0.05f)
            var x = step * 0.5f
            while (x < size.width) {
                var y = step * 0.5f
                while (y < size.height) {
                    drawCircle(
                        color = dotColor,
                        radius = dotRadius,
                        center = Offset(x, y)
                    )
                    y += step
                }
                x += step
            }
        }
        CompositionLocalProvider(
            LocalContentColor provides MaterialTheme.colorScheme.onBackground
        ) {
            content()
        }
    }
}
