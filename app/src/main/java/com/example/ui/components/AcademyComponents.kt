package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import com.example.R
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
    extraBottomPadding: Dp = 0.dp,
    trailing: @Composable (() -> Unit)? = null
) {
    val isDark = LocalThemeController.current.isDark
    val heroShape = RoundedCornerShape(30.dp)
    val bgBrush = if (isDark) {
        Brush.linearGradient(
            colors = listOf(
                Color(0xFF0E3E4B),
                Color(0xFF0A2A33),
                Color(0xFF071E25)
            ),
            start = Offset(0f, 0f),
            end = Offset(980f, 520f)
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color(0xFFFFFFFF),
                Color(0xFFF3F8F9),
                Color(0xFFE9F2EF)
            ),
            start = Offset(0f, 0f),
            end = Offset(980f, 520f)
        )
    }
    val borderBrush = if (isDark) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.16f),
                AcademicAmberBright.copy(alpha = 0.24f),
                Color.White.copy(alpha = 0.05f)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color(0xFFD2E2E6),
                AcademicAmberBright.copy(alpha = 0.42f),
                Color(0xFFDCE7EA)
            )
        )
    }
    val eyebrowBg = if (isDark) Color.White.copy(alpha = 0.12f) else AcademicAmberSoft
    val eyebrowBorder = if (isDark) AcademicAmberBright.copy(alpha = 0.48f) else AcademicAmberBright.copy(alpha = 0.55f)
    val eyebrowTextColor = if (isDark) Color(0xFFDFEF96) else AcademicAmberDark
    val titleColor = if (isDark) Color.White else AcademyNavy
    val subtitleColor = if (isDark) Color(0xFFD0E1E6) else Color(0xFF425C64)
    val spotAlpha = if (isDark) 0.30f else 0.16f
    val spotMidAlpha = if (isDark) 0.08f else 0.04f
    val rimAlpha = if (isDark) 0.28f else 0.11f
    val warmAlpha = if (isDark) 0.14f else 0.06f
    val outerArcColor = if (isDark) Color.White.copy(alpha = 0.06f) else AcademyNavy.copy(alpha = 0.06f)
    val midArcColor = if (isDark) AcademicAmberBright.copy(alpha = 0.18f) else AcademicAmberBright.copy(alpha = 0.28f)
    val innerArcColor = if (isDark) AcademicAmberBright.copy(alpha = 0.09f) else AcademyNavy.copy(alpha = 0.08f)
    val shadowTint = if (isDark) Color.Black.copy(alpha = 0.35f) else AcademyNavy.copy(alpha = 0.10f)

    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }
    val enterScale by animateFloatAsState(
        targetValue = if (entered) 1f else 0.97f,
        animationSpec = spring(dampingRatio = 0.80f, stiffness = 360f),
        label = "hero_enter_scale"
    )
    val enterAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
        label = "hero_enter_alpha"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = enterScale
                scaleY = enterScale
                alpha = enterAlpha
            }
            .shadow(
                elevation = if (isDark) 4.dp else 5.dp,
                shape = heroShape,
                ambientColor = shadowTint,
                spotColor = shadowTint
            )
            .clip(heroShape)
            .background(bgBrush)
            .border(
                width = 1.dp,
                brush = borderBrush,
                shape = heroShape
            )
    ) {
        Spacer(
            modifier = Modifier
                .matchParentSize()
                .drawWithCache {
                    val spotCenter = Offset(size.width * 0.90f, size.height * 0.10f)
                    val spotRadius = size.width * 0.56f
                    val spotBrush = Brush.radialGradient(
                        colors = listOf(
                            AcademicAmberBright.copy(alpha = spotAlpha),
                            AcademicAmberBright.copy(alpha = spotMidAlpha),
                            Color.Transparent
                        ),
                        center = spotCenter,
                        radius = spotRadius
                    )
                    val rimCenter = Offset(size.width * 0.08f, size.height * 0.95f)
                    val rimRadius = size.width * 0.48f
                    val rimBrush = Brush.radialGradient(
                        colors = listOf(Color(0xFF187A96).copy(alpha = rimAlpha), Color.Transparent),
                        center = rimCenter,
                        radius = rimRadius
                    )
                    val warmCenter = Offset(size.width * 0.52f, size.height * 1.15f)
                    val warmRadius = size.width * 0.42f
                    val warmBrush = Brush.radialGradient(
                        colors = listOf(Color(0xFFC96518).copy(alpha = warmAlpha), Color.Transparent),
                        center = warmCenter,
                        radius = warmRadius
                    )
                    val arcCenter = Offset(size.width * 0.96f, size.height * 1.12f)
                    val outerStroke = Stroke(width = 2.dp.toPx())
                    val midStroke = Stroke(width = 1.6.dp.toPx())
                    val innerStroke = Stroke(width = 1.dp.toPx())
                    onDrawBehind {
                        drawCircle(brush = spotBrush, center = spotCenter, radius = spotRadius)
                        drawCircle(brush = rimBrush, center = rimCenter, radius = rimRadius)
                        drawCircle(brush = warmBrush, center = warmCenter, radius = warmRadius)
                        drawCircle(
                            color = outerArcColor,
                            radius = size.height * 0.98f,
                            center = arcCenter,
                            style = outerStroke
                        )
                        drawCircle(
                            color = midArcColor,
                            radius = size.height * 0.67f,
                            center = arcCenter,
                            style = midStroke
                        )
                        drawCircle(
                            color = innerArcColor,
                            radius = size.height * 0.43f,
                            center = arcCenter,
                            style = innerStroke
                        )
                    }
                }
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = 22.dp,
                    end = 22.dp,
                    top = 20.dp,
                    bottom = 22.dp + extraBottomPadding
                ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = eyebrowBg,
                    border = BorderStroke(1.dp, eyebrowBorder),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(AcademicAmberBright.copy(alpha = 0.28f))
                            )
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(AcademicAmberBright)
                            )
                        }
                        Text(
                            text = eyebrow,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = eyebrowTextColor,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.5.sp,
                                letterSpacing = 0.2.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (trailing != null) {
                    Spacer(Modifier.width(8.dp))
                    CompositionLocalProvider(LocalContentColor provides titleColor) {
                        trailing()
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineLarge.copy(
                        color = titleColor,
                        fontSize = 27.sp,
                        lineHeight = 33.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.5).sp
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = subtitleColor,
                        fontSize = 13.5.sp,
                        lineHeight = 19.sp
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
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(accentContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = value,
                style = MonoMetricStyle.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 25.sp,
                    lineHeight = 30.sp
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = caption,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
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
        border = BorderStroke(1.dp, color.copy(alpha = 0.22f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = color,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.5.sp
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

/**
 * Full-screen Liquid Glass opening splash shown while Firebase auth/session resolves.
 * Strictly uses the 3-color brand palette: Deep Teal (#0C3540), Olive/Lime (#98B22D), White (#FFFFFF).
 */
@Composable
fun LiquidGlassSplashScreen(
    modifier: Modifier = Modifier,
    label: String = "Loading your portal"
) {
    val isDark = LocalThemeController.current.isDark
    val deepTealTop = if (isDark) Color(0xFF072027) else Color(0xFF0B303A)
    val deepTealMid = Color(0xFF0C3540)
    val deepTealBottom = if (isDark) Color(0xFF05181E) else Color(0xFF08262E)
    val oliveAccent = Color(0xFF98B22D)

    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }

    val crestScale by animateFloatAsState(
        targetValue = if (entered) 1f else 0.86f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 260f),
        label = "splash_crest_scale"
    )
    val crestAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing),
        label = "splash_crest_alpha"
    )
    val titleOffsetY by animateFloatAsState(
        targetValue = if (entered) 0f else 12f,
        animationSpec = tween(durationMillis = 450, delayMillis = 70, easing = FastOutSlowInEasing),
        label = "splash_title_offset"
    )
    val titleAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(durationMillis = 450, delayMillis = 70, easing = FastOutSlowInEasing),
        label = "splash_title_alpha"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "splash_loop")
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.12f,
        targetValue = 0.18f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "splash_glow_alpha"
    )
    val arcAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1350, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "splash_arc_angle"
    )
    val shimmerProgress by infiniteTransition.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "splash_shimmer"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(deepTealTop, deepTealMid, deepTealBottom)
                )
            )
            .testTag("liquid_glass_splash"),
        contentAlignment = Alignment.Center
    ) {
        // Breathing ambient Olive/Lime radial glow behind the center crest
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = size.minDimension * 0.56f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        oliveAccent.copy(alpha = glowAlpha),
                        oliveAccent.copy(alpha = glowAlpha * 0.35f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = radius
                ),
                radius = radius,
                center = center
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 28.dp)
        ) {
            // Frosted Glass Crest + Sweeping Olive/Lime Arc
            Box(
                modifier = Modifier
                    .size(134.dp)
                    .graphicsLayer {
                        scaleX = crestScale
                        scaleY = crestScale
                        alpha = crestAlpha
                    },
                contentAlignment = Alignment.Center
            ) {
                // Indeterminate glowing Olive/Lime rotating arc
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokePx = 2.6.dp.toPx()
                    val glowPx = 7.dp.toPx()
                    val inset = glowPx / 2f
                    val arcSize = Size(size.width - glowPx, size.height - glowPx)
                    // Subtle base track ring
                    drawArc(
                        color = Color.White.copy(alpha = 0.10f),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = 1.dp.toPx())
                    )
                    // Soft outer glow arc
                    drawArc(
                        color = oliveAccent.copy(alpha = 0.28f),
                        startAngle = arcAngle,
                        sweepAngle = 108f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = glowPx, cap = StrokeCap.Round)
                    )
                    // Crisp bright sweeping arc
                    drawArc(
                        color = oliveAccent,
                        startAngle = arcAngle,
                        sweepAngle = 108f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                }

                // Circular frosted liquid glass container with 1.dp translucent border
                Box(
                    modifier = Modifier
                        .size(112.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.18f),
                                    Color.White.copy(alpha = 0.06f)
                                ),
                                start = Offset(0f, 0f),
                                end = Offset(220f, 220f)
                            )
                        )
                        .border(
                            width = 1.dp,
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.42f),
                                    Color.White.copy(alpha = 0.12f),
                                    oliveAccent.copy(alpha = 0.28f)
                                )
                            ),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(82.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.96f))
                            .padding(8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_academy_mark),
                            contentDescription = "MIT Sir's Anadkat Academy crest",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }

            Spacer(Modifier.height(26.dp))

            // Brand wordmark with subtle upward slide & fade-in
            Text(
                text = "MIT SIR'S ANADKAT ACADEMY",
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.8.sp,
                    fontSize = 13.5.sp
                ),
                color = Color.White,
                textAlign = TextAlign.Center,
                modifier = Modifier.graphicsLayer {
                    translationY = titleOffsetY * density
                    alpha = titleAlpha
                }
            )

            Spacer(Modifier.height(16.dp))

            // Compact frosted glass status pill with animated shimmer bar
            Row(
                modifier = Modifier
                    .graphicsLayer {
                        translationY = titleOffsetY * density
                        alpha = titleAlpha
                    }
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.White.copy(alpha = 0.10f))
                    .border(
                        width = 1.dp,
                        color = Color.White.copy(alpha = 0.22f),
                        shape = RoundedCornerShape(999.dp)
                    )
                    .padding(horizontal = 16.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Canvas(
                    modifier = Modifier
                        .width(44.dp)
                        .height(3.dp)
                        .clip(RoundedCornerShape(999.dp))
                ) {
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.18f),
                        cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                    )
                    val barW = size.width * 0.45f
                    val startX = shimmerProgress * size.width - barW / 2f
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                oliveAccent,
                                Color.White.copy(alpha = 0.9f),
                                oliveAccent,
                                Color.Transparent
                            ),
                            startX = startX,
                            endX = startX + barW
                        ),
                        topLeft = Offset(startX, 0f),
                        size = Size(barW, size.height),
                        cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.4.sp
                    ),
                    color = Color.White.copy(alpha = 0.88f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun LoadingCenter(modifier: Modifier = Modifier, label: String = "Loading your portal") {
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
    val inactiveContent = if (isDark) Color(0xFFAEC3C9) else MaterialTheme.colorScheme.onSurfaceVariant
    val dotBorder = if (isDark) AcademyNavyDeep else ScholarSurfaceWhite

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        AcademyGlassCard(
            isElevated = true,
            cornerRadius = 26.dp,
            enableBlurBacking = false,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("glass_bottom_dock")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                items.forEach { item ->
                    val selected = item.id == selectedId
                    val pillColor by animateColorAsState(
                        targetValue = if (selected) {
                            if (isDark) AcademicAmberBright else AcademicAmberSoft
                        } else {
                            Color.Transparent
                        },
                        animationSpec = spring(stiffness = Spring.StiffnessMedium),
                        label = "dock_pill"
                    )
                    val contentColor by animateColorAsState(
                        targetValue = if (selected) {
                            if (isDark) AcademyNavyDeep else AcademyNavy
                        } else {
                            inactiveContent
                        },
                        animationSpec = spring(stiffness = Spring.StiffnessMedium),
                        label = "dock_content"
                    )
                    val iconScale by animateFloatAsState(
                        targetValue = if (selected) 1.14f else 1f,
                        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
                        label = "dock_icon_scale"
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(pillColor)
                            .clickable { onSelect(item.id) }
                            .padding(horizontal = 4.dp, vertical = 7.dp)
                            .let { if (item.testTag.isNotBlank()) it.testTag(item.testTag) else it },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier.graphicsLayer {
                                scaleX = iconScale
                                scaleY = iconScale
                            }
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.label,
                                tint = contentColor,
                                modifier = Modifier.size(21.dp)
                            )
                            if (item.badgeCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .align(Alignment.TopEnd)
                                        .clip(CircleShape)
                                        .background(if (selected && isDark) AcademyNavyDeep else AcademicAmberBright)
                                        .border(1.dp, dotBorder, CircleShape)
                                )
                            }
                        }
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = item.label.substringBefore(" "),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = contentColor,
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                letterSpacing = 0.sp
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
                                fontSize = 11.sp,
                                color = if (selected) AcademyNavyDeep else inactiveTint,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                letterSpacing = 0.sp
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
