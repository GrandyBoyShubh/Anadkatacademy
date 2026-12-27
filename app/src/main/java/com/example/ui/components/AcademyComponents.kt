package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AcademicAmber
import com.example.ui.theme.AcademicAmberBright
import com.example.ui.theme.AcademicAmberDark
import com.example.ui.theme.AcademicAmberSoft
import com.example.ui.theme.AcademyNavy
import com.example.ui.theme.AcademyNavyDeep
import com.example.ui.theme.AcademyNavyElevated
import com.example.ui.theme.AcademyTheme
import com.example.ui.theme.LocalThemeController
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.theme.ScholarSurfaceWhite

/**
 * Architectural Obsidian Hero Card with custom Canvas dot-grid,
 * subtle radial emerald/volt-lime ambient glow, and crisp geometric typography.
 */
@Composable
fun AcademyHeroBanner(
    eyebrow: String,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    trailing: @Composable (() -> Unit)? = null
) {
    val isDark = LocalThemeController.current.isDark
    val bgBrush = if (isDark) {
        Brush.linearGradient(
            colors = listOf(
                AcademyNavyDeep.copy(alpha = 0.84f),
                AcademyNavy.copy(alpha = 0.80f),
                AcademyNavyElevated.copy(alpha = 0.84f)
            ),
            start = Offset(0f, 0f),
            end = Offset(1200f, 500f)
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                ScholarSurfaceWhite.copy(alpha = 0.86f),
                ScholarSurfaceWhite.copy(alpha = 0.80f),
                AcademicAmberSoft.copy(alpha = 0.78f)
            ),
            start = Offset(0f, 0f),
            end = Offset(1200f, 500f)
        )
    }
    val cardBorderColor = AcademyGlassTokens.borderColor(isDark, isElevated = true)
    val dotColor = if (isDark) Color.White.copy(alpha = 0.055f) else AcademyNavy.copy(alpha = 0.05f)
    val eyebrowBg = if (isDark) Color.White.copy(alpha = 0.08f) else AcademicAmberSoft.copy(alpha = 0.88f)
    val eyebrowBorder = if (isDark) Color.White.copy(alpha = 0.14f) else AcademicAmberBright.copy(alpha = 0.45f)
    val eyebrowTextColor = if (isDark) AcademicAmberBright else AcademicAmberDark
    val titleColor = if (isDark) Color.White else MaterialTheme.colorScheme.onSurface
    val subtitleColor = if (isDark) Color.White.copy(alpha = 0.74f) else MaterialTheme.colorScheme.onSurfaceVariant

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(bgBrush)
            .border(
                width = 1.dp,
                color = cardBorderColor,
                shape = RoundedCornerShape(26.dp)
            )
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            // Ambient olive-lime radial glow in top-right
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        AcademicAmberBright.copy(alpha = if (isDark) 0.22f else 0.18f),
                        AcademicAmber.copy(alpha = if (isDark) 0.08f else 0.04f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.92f, size.height * 0.08f),
                    radius = size.width * 0.65f
                ),
                center = Offset(size.width * 0.92f, size.height * 0.08f),
                radius = size.width * 0.65f
            )
            // Subtle secondary depth glow bottom-left
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        if (isDark) Color.White.copy(alpha = 0.08f) else AcademyNavy.copy(alpha = 0.04f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.08f, size.height * 1.1f),
                    radius = size.width * 0.55f
                ),
                center = Offset(size.width * 0.08f, size.height * 1.1f),
                radius = size.width * 0.55f
            )
            // Precision architectural dot matrix
            val step = 28.dp.toPx()
            var x = step * 0.6f
            while (x < size.width) {
                var y = step * 0.6f
                while (y < size.height) {
                    drawCircle(
                        color = dotColor,
                        radius = 1.25.dp.toPx(),
                        center = Offset(x, y)
                    )
                    y += step
                }
                x += step
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Sharp pill eyebrow badge with live signal dot
                Surface(
                    shape = RoundedCornerShape(50),
                    color = eyebrowBg,
                    border = BorderStroke(1.dp, eyebrowBorder),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(AcademicAmberBright)
                        )
                        Text(
                            text = eyebrow.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = eyebrowTextColor,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                letterSpacing = 0.9.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (trailing != null) {
                    Spacer(Modifier.width(8.dp))
                    trailing()
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineLarge.copy(
                        color = titleColor,
                        fontSize = 25.sp,
                        letterSpacing = (-0.6).sp
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = subtitleColor,
                        fontSize = 12.5.sp
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Hairline Bento Card with subtle Liquid Glass translucency and smooth spring size transitions.
 */
@Composable
fun AcademyCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val cardModifier = modifier
        .academyGlassSurface(
            isElevated = false,
            cornerRadius = 20.dp,
            showShadow = true
        )
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
        .animateContentSize(animationSpec = spring(stiffness = Spring.StiffnessMediumLow))
    Box(modifier = cardModifier) {
        CompositionLocalProvider(
            LocalContentColor provides MaterialTheme.colorScheme.onSurface
        ) {
            content()
        }
    }
}

/**
 * High-contrast Bento KPI Tile with bold Space Grotesk metric and colored signal icon well.
 */
@Composable
fun KpiMetricCard(
    label: String,
    value: String,
    caption: String,
    icon: ImageVector,
    accent: Color,
    accentContainer: Color,
    modifier: Modifier = Modifier
) {
    AcademyCard(modifier = modifier) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(accent)
                    )
                    Text(
                        text = label.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            letterSpacing = 0.6.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accentContainer)
                        .border(1.dp, accent.copy(alpha = 0.2f), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = accent,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = value,
                style = MonoMetricStyle.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 23.sp
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = caption,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Modern hairline status badge with a crisp indicator dot.
 */
@Composable
fun StatusPill(
    text: String,
    color: Color,
    containerColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = containerColor,
        border = BorderStroke(1.dp, color.copy(alpha = 0.24f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(5.5.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = color,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.5.sp
                ),
                maxLines = 1
            )
        }
    }
}

@Composable
fun AttendanceDonutRing(
    percentage: Int,
    modifier: Modifier = Modifier,
    size: Dp = 74.dp,
    trackColor: Color = Color.Unspecified,
    progressColor: Color = AcademicAmberBright,
    textColor: Color = Color.Unspecified
) {
    val isDark = LocalThemeController.current.isDark
    val resolvedTrack = if (trackColor != Color.Unspecified) trackColor
    else if (isDark) Color.White.copy(alpha = 0.14f) else AcademyTheme.semantic.cardBorder
    val resolvedText = if (textColor != Color.Unspecified) textColor
    else if (isDark) Color.White else MaterialTheme.colorScheme.onSurface

    val animatedSweep by animateFloatAsState(
        targetValue = (percentage.coerceIn(0, 100) / 100f) * 360f,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "donut_sweep"
    )
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = this.size.minDimension * 0.1f
            drawArc(
                color = resolvedTrack,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            drawArc(
                color = progressColor,
                startAngle = -90f,
                sweepAngle = animatedSweep,
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
        Text(
            text = "$percentage%",
            style = MonoMetricStyle.copy(
                fontSize = 16.sp,
                color = resolvedText,
                letterSpacing = (-0.5).sp
            )
        )
    }
}

data class BarChartDatum(
    val label: String,
    val value: Float,
    val maxValue: Float = 100f,
    val color: Color,
    val displayValue: String? = null
)

@Composable
fun BarComparisonChart(
    data: List<BarChartDatum>,
    modifier: Modifier = Modifier,
    chartHeight: Dp = 150.dp
) {
    if (data.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(chartHeight),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "Add student records or scores to see analytics",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }
    val gridColor = AcademyTheme.semantic.cardBorder
    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(chartHeight)
        ) {
            val count = data.size
            val gap = size.width * 0.06f
            val totalGap = gap * (count + 1)
            val barWidth = ((size.width - totalGap) / count).coerceAtLeast(16f)

            listOf(0.25f, 0.5f, 0.75f, 1f).forEach { level ->
                val y = size.height * (1f - level)
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.5f,
                    pathEffect = dashEffect
                )
            }

            data.forEachIndexed { idx, item ->
                val ratio = if (item.maxValue <= 0f) 0f else (item.value / item.maxValue).coerceIn(0f, 1f)
                val barHeight = (size.height * ratio).coerceAtLeast(8f)
                val x = gap + idx * (barWidth + gap)
                val y = size.height - barHeight
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(item.color, item.color.copy(alpha = 0.65f)),
                        startY = y,
                        endY = size.height
                    ),
                    topLeft = Offset(x, y),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(18f, 18f)
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            data.forEach { item ->
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = item.displayValue ?: "${item.value.toInt()}%",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun ScoreTrendLineChart(
    percentages: List<Pair<String, Double>>,
    modifier: Modifier = Modifier,
    chartHeight: Dp = 140.dp
) {
    if (percentages.isEmpty()) return
    val lineColor = AcademyTheme.semantic.goldAccent
    val dotCenterColor = MaterialTheme.colorScheme.surface
    val gridColor = AcademyTheme.semantic.cardBorder
    val fillTop = lineColor.copy(alpha = 0.28f)
    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(chartHeight)
        ) {
            val h = size.height
            val w = size.width
            val padH = 24f
            val usableW = (w - padH * 2).coerceAtLeast(1f)
            val usableH = (h - 24f).coerceAtLeast(1f)

            listOf(0f, 0.5f, 1f).forEach { level ->
                val y = 12f + usableH * (1f - level)
                drawLine(gridColor, Offset(padH, y), Offset(w - padH, y), strokeWidth = 1.5f, pathEffect = dashEffect)
            }

            val points = percentages.mapIndexed { i, pair ->
                val x = if (percentages.size == 1) w / 2f
                else padH + (i.toFloat() / (percentages.size - 1)) * usableW
                val y = 12f + usableH * (1f - (pair.second.toFloat() / 100f).coerceIn(0f, 1f))
                Offset(x, y)
            }

            if (points.size >= 2) {
                val fillPath = Path().apply {
                    moveTo(points.first().x, h - 12f)
                    points.forEach { lineTo(it.x, it.y) }
                    lineTo(points.last().x, h - 12f)
                    close()
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(listOf(fillTop, Color.Transparent))
                )
                val linePath = Path().apply {
                    moveTo(points.first().x, points.first().y)
                    points.drop(1).forEach { lineTo(it.x, it.y) }
                }
                drawPath(
                    path = linePath,
                    color = lineColor,
                    style = Stroke(width = 6f, cap = StrokeCap.Round)
                )
            }

            points.forEach { p ->
                drawCircle(color = lineColor, radius = 11f, center = p)
                drawCircle(color = dotCenterColor, radius = 5.5f, center = p)
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            percentages.forEach { (label, score) ->
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    Text(
                        "${score.toInt()}%",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        label,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun FeeCollectionProgressBar(
    collected: Long,
    total: Long,
    modifier: Modifier = Modifier
) {
    val ratio = if (total <= 0L) 0f else (collected.toFloat() / total.toFloat()).coerceIn(0f, 1f)
    val animatedRatio by animateFloatAsState(
        targetValue = ratio,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "fee_progress"
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(10.dp)
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(animatedRatio)
                .height(10.dp)
                .clip(RoundedCornerShape(50))
                .background(
                    Brush.horizontalGradient(
                        listOf(AcademyTheme.semantic.success, AcademicAmberBright)
                    )
                )
        )
    }
}

@Composable
fun AttachmentPreviewChip(
    fileName: String,
    mimeType: String,
    sizeLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isImage = mimeType.startsWith("image/")
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, AcademyTheme.semantic.cardBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        if (isImage) AcademyTheme.semantic.infoContainer else AcademyTheme.semantic.dangerContainer
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isImage) Icons.Rounded.Image else Icons.Rounded.Description,
                    contentDescription = if (isImage) "Image attachment" else "PDF attachment",
                    tint = if (isImage) AcademyTheme.semantic.info else AcademyTheme.semantic.danger,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = fileName,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$sizeLabel • Tap to open",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun EmptyStateView(
    title: String,
    subtitle: String,
    icon: ImageVector = Icons.Rounded.Inbox,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    AcademyCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(62.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .border(1.dp, AcademyTheme.semantic.cardBorder, RoundedCornerShape(20.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = onAction,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.heightIn(min = 48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@Composable
fun LoadingCenter(modifier: Modifier = Modifier, label: String = "Syncing workspace...") {
    Box(modifier = modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(strokeWidth = 3.dp, color = AcademyTheme.semantic.goldAccent)
            Spacer(Modifier.height(12.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun ErrorNoticeCard(message: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = AcademyTheme.semantic.dangerContainer,
        border = BorderStroke(1.dp, AcademyTheme.semantic.danger.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = "Error",
                tint = AcademyTheme.semantic.danger,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall.copy(color = AcademyTheme.semantic.danger)
            )
        }
    }
}

/**
 * Modern Floating Obsidian Pill Dock — replaces standard Google M3 NavigationBar.
 * Respects WindowInsets.navigationBars explicitly so nothing overlaps system gesture pills.
 */
data class FloatingDockItem(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val badgeCount: Int = 0,
    val testTag: String = ""
)

@Composable
fun AcademyFloatingDock(
    items: List<FloatingDockItem>,
    selectedId: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalThemeController.current.isDark
    val inactiveContent = if (isDark) Color.White.copy(alpha = 0.74f) else MaterialTheme.colorScheme.onSurfaceVariant
    val dotBorder = if (isDark) AcademyNavyDeep else ScholarSurfaceWhite

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        AcademyGlassCard(
            isElevated = true,
            cornerRadius = 30.dp,
            enableBlurBacking = true,
            modifier = Modifier.testTag("glass_bottom_dock")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                items.forEach { item ->
                    val selected = item.id == selectedId
                    val pillColor by animateColorAsState(
                        targetValue = if (selected) AcademicAmberBright else Color.Transparent,
                        animationSpec = spring(stiffness = Spring.StiffnessMedium),
                        label = "dock_pill"
                    )
                    val contentColor by animateColorAsState(
                        targetValue = if (selected) AcademyNavyDeep else inactiveContent,
                        animationSpec = spring(stiffness = Spring.StiffnessMedium),
                        label = "dock_content"
                    )
                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(pillColor)
                            .clickable { onSelect(item.id) }
                            .padding(horizontal = if (selected) 14.dp else 12.dp, vertical = 10.dp)
                            .let { if (item.testTag.isNotBlank()) it.testTag(item.testTag) else it },
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = item.label,
                                    tint = contentColor,
                                    modifier = Modifier.size(21.dp)
                                )
                                if (item.badgeCount > 0 && !selected) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .align(Alignment.TopEnd)
                                            .clip(CircleShape)
                                            .background(AcademicAmberBright)
                                            .border(1.dp, dotBorder, CircleShape)
                                    )
                                }
                            }
                            AnimatedVisibility(
                                visible = selected,
                                enter = fadeIn() + expandHorizontally(),
                                exit = fadeOut() + shrinkHorizontally()
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = item.label,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            color = contentColor,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (item.badgeCount > 0) {
                                        Spacer(Modifier.width(5.dp))
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .background(AcademyNavyDeep)
                                                .padding(horizontal = 5.dp, vertical = 1.dp)
                                        ) {
                                            Text(
                                                text = if (item.badgeCount > 9) "9+" else "${item.badgeCount}",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    color = AcademicAmberBright,
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Slim Navigation Rail for tablets & unfolded foldables (>= 700dp).
 */
@Composable
fun AcademyModernRail(
    items: List<FloatingDockItem>,
    selectedId: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalThemeController.current.isDark
    val inactiveTint = if (isDark) Color.White.copy(alpha = 0.74f) else MaterialTheme.colorScheme.onSurfaceVariant

    AcademyGlassCard(
        isElevated = true,
        cornerRadius = 26.dp,
        enableBlurBacking = true,
        modifier = modifier
            .fillMaxHeight()
            .padding(start = 10.dp, top = 12.dp, bottom = 12.dp)
            .testTag("glass_nav_rail")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items.forEach { item ->
                val selected = item.id == selectedId
                Box(
                    modifier = Modifier
                        .size(width = 64.dp, height = 56.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (selected) AcademicAmberBright else Color.Transparent)
                        .clickable { onSelect(item.id) }
                        .let { if (item.testTag.isNotBlank()) it.testTag(item.testTag) else it },
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Box {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.label,
                                tint = if (selected) AcademyNavyDeep else inactiveTint,
                                modifier = Modifier.size(20.dp)
                            )
                            if (item.badgeCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .align(Alignment.TopEnd)
                                        .clip(CircleShape)
                                        .background(if (selected) AcademyNavyDeep else AcademicAmberBright)
                                )
                            }
                        }
                        Text(
                            text = item.label.substringBefore(" "),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.5.sp,
                                color = if (selected) AcademyNavyDeep else inactiveTint,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
