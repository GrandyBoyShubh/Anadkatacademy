package com.example.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AcademicAmberBright
import com.example.ui.theme.AcademicAmberDark
import com.example.ui.theme.AcademicAmberSoft
import com.example.ui.theme.AcademyNavy
import com.example.ui.theme.AcademyNavyDeep
import com.example.ui.theme.AcademyTheme
import com.example.ui.theme.EyebrowStyle
import com.example.ui.theme.LocalThemeController
import com.example.ui.theme.MonoMetricStyle

/**
 * Tactile spring press-bounce modifier preserving standard Material ripple and accessibility.
 */
fun Modifier.bounceClickable(
    pressedScale: Float = 0.965f,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = 0.58f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "bounce_press_scale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interactionSource,
            indication = androidx.compose.material3.ripple(),
            onClick = onClick
        )
}

/**
 * Scroll-linked parallax & subtle depth fade for dashboard hero banners.
 * Reads scroll state exclusively inside graphicsLayer (zero recomposition, 0% idle GPU cost).
 */
fun Modifier.scrollLinkedHero(
    listState: LazyListState,
    parallaxFactor: Float = 0.20f,
    maxOffsetPx: Float = 420f
): Modifier = this.graphicsLayer {
    val rawOffset = if (listState.firstVisibleItemIndex == 0) {
        listState.firstVisibleItemScrollOffset.toFloat().coerceIn(0f, maxOffsetPx)
    } else {
        maxOffsetPx
    }
    val progress = (rawOffset / maxOffsetPx).coerceIn(0f, 1f)
    translationY = rawOffset * parallaxFactor
    val s = 1f - (progress * 0.035f)
    scaleX = s
    scaleY = s
    alpha = 1f - (progress * 0.22f)
}

/**
 * Sleek 3-accent scroll-linked progress hairline pinned at the top of scrollable hubs.
 * Uses GPU-only scaleX transform so scrolling remains silky on older phones.
 */
@Composable
fun ScrollProgressBar(
    listState: LazyListState,
    modifier: Modifier = Modifier
) {
    val semantic = AcademyTheme.semantic
    val progress by remember(listState) {
        derivedStateOf {
            val info = listState.layoutInfo
            val total = info.totalItemsCount
            if (total <= 1) return@derivedStateOf 0f
            val firstIdx = listState.firstVisibleItemIndex
            val visibleCount = info.visibleItemsInfo.size.coerceAtLeast(1)
            val maxIdx = (total - visibleCount).coerceAtLeast(1)
            val itemH = info.visibleItemsInfo.firstOrNull()?.size?.coerceAtLeast(1) ?: 1
            val fraction = (firstIdx + (listState.firstVisibleItemScrollOffset.toFloat() / itemH)) / maxIdx
            fraction.coerceIn(0f, 1f)
        }
    }
    val brush = remember(semantic.accentPrimary, semantic.accentSecondary, semantic.accentTertiary) {
        Brush.horizontalGradient(
            colors = listOf(
                AcademicAmberBright,
                semantic.accentSecondary,
                semantic.accentTertiary
            )
        )
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(2.5.dp)
            .graphicsLayer {
                scaleX = progress.coerceAtLeast(0.02f)
                transformOrigin = TransformOrigin(0f, 0.5f)
                alpha = if (progress > 0.01f) 1f else 0f
            }
            .background(brush)
    )
}

/**
 * Lightweight 12-column responsive layout helper:
 * - On medium/expanded screens (>= 600.dp), arranges items proportionally across 12 columns.
 * - On compact phones (< 600.dp), uses compactSpan (defaulting to full 12-column stack).
 */
class Grid12ItemScope(
    val span: Int = 12,
    val compactSpan: Int = 12,
    val content: @Composable () -> Unit
)

@Composable
fun AcademyGrid12(
    items: List<Grid12ItemScope>,
    modifier: Modifier = Modifier,
    gap: Dp = 14.dp,
    breakpoint: Dp = 600.dp
) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val isWide = maxWidth >= breakpoint
        val rows = remember(items, isWide) {
            val grouped = mutableListOf<List<Pair<Int, Grid12ItemScope>>>()
            var currentRow = mutableListOf<Pair<Int, Grid12ItemScope>>()
            var used = 0
            items.forEach { item ->
                val s = (if (isWide) item.span else item.compactSpan).coerceIn(1, 12)
                if (used + s > 12 && currentRow.isNotEmpty()) {
                    grouped.add(currentRow)
                    currentRow = mutableListOf()
                    used = 0
                }
                currentRow.add(s to item)
                used += s
            }
            if (currentRow.isNotEmpty()) grouped.add(currentRow)
            grouped
        }
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(gap)
        ) {
            rows.forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(gap),
                    verticalAlignment = Alignment.Top
                ) {
                    var sum = 0
                    rowItems.forEach { (s, item) ->
                        sum += s
                        Box(modifier = Modifier.weight(s.toFloat())) {
                            item.content()
                        }
                    }
                    if (sum < 12) {
                        Spacer(modifier = Modifier.weight((12 - sum).toFloat()))
                    }
                }
            }
        }
    }
}

/**
 * Lightweight staggered one-shot entrance wrapper so dashboard sections glide in smoothly.
 */
@Composable
fun DynamicReveal(
    index: Int = 0,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    var visible by remember { mutableStateOf(false) }
    val density = LocalDensity.current
    LaunchedEffect(Unit) { visible = true }
    val delayMs = (index.coerceAtMost(8)) * 42
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(
            durationMillis = 260,
            delayMillis = delayMs,
            easing = FastOutSlowInEasing
        ),
        label = "reveal_alpha"
    )
    val offsetYPx by animateFloatAsState(
        targetValue = if (visible) 0f else with(density) { 14.dp.toPx() },
        animationSpec = tween(
            durationMillis = 320,
            delayMillis = delayMs,
            easing = FastOutSlowInEasing
        ),
        label = "reveal_y"
    )
    Box(
        modifier = modifier.graphicsLayer {
            this.alpha = alpha
            translationY = offsetYPx
        }
    ) {
        content()
    }
}

/**
 * Clean, airy section header sitting directly on the open canvas with optional eyebrow & accent rule.
 */
@Composable
fun HubSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    eyebrow: String? = null,
    accentColor: Color? = null
) {
    val resolvedAccent = accentColor ?: AcademyTheme.semantic.accentPrimary
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 14.dp, bottom = 6.dp, start = 4.dp, end = 4.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        if (!eyebrow.isNullOrBlank()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(12.dp)
                        .height(2.5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(resolvedAccent)
                )
                Text(
                    text = eyebrow.uppercase(),
                    style = EyebrowStyle,
                    color = resolvedAccent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.3).sp
            ),
            color = MaterialTheme.colorScheme.onSurface
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Single sleek rounded surface holding multiple flush rows separated by indented hairlines,
 * elevated subtly above the softly breathing canvas.
 */
@Composable
fun HubGroupCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val isDark = LocalThemeController.current.isDark
    val shape = RoundedCornerShape(24.dp)
    val bg = if (isDark) Color(0xFF0E2D36) else Color.White
    val border = if (isDark) Color(0xFF1D4A56) else Color(0xFFE2E8EC)
    val shadowTint = if (isDark) Color.Black.copy(alpha = 0.36f) else AcademyNavy.copy(alpha = 0.08f)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (isDark) 4.dp else 3.dp,
                shape = shape,
                ambientColor = shadowTint,
                spotColor = shadowTint
            )
            .clip(shape)
            .background(bg)
            .border(1.dp, border, shape)
            .animateContentSize(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)),
        content = content
    )
}

/**
 * Subtle indented hairline divider aligned past the circular icon well inside HubGroupCard.
 */
@Composable
fun HubRowDivider(modifier: Modifier = Modifier) {
    val isDark = LocalThemeController.current.isDark
    HorizontalDivider(
        modifier = modifier.padding(start = 68.dp, end = 16.dp),
        thickness = 0.75.dp,
        color = if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFFEAEFF2)
    )
}

/**
 * Crisp interactive list row with circular tonal icon well and tactile spring bounce.
 */
@Composable
fun HubRowItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badgeCount: Int = 0,
    badgeText: String? = null,
    highlightAccent: Boolean = false,
    grouped: Boolean = false,
    iconTintOverride: Color? = null,
    iconBgOverride: Color? = null,
    testTag: String = "",
    trailing: @Composable (() -> Unit)? = null
) {
    val isDark = LocalThemeController.current.isDark
    val iconBg = iconBgOverride ?: when {
        highlightAccent && isDark -> AcademicAmberBright.copy(alpha = 0.22f)
        highlightAccent -> AcademicAmberSoft
        isDark -> Color.White.copy(alpha = 0.09f)
        else -> Color(0xFFF0F4F6)
    }
    val iconTint = iconTintOverride ?: when {
        highlightAccent && isDark -> AcademicAmberBright
        highlightAccent -> AcademicAmberDark
        isDark -> Color(0xFFDCE9ED)
        else -> AcademyNavy
    }

    val rowContent: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (badgeCount > 0 || !badgeText.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = AcademicAmberBright
                ) {
                    Text(
                        text = badgeText ?: if (badgeCount > 99) "99+" else "$badgeCount",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = AcademyNavyDeep,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        ),
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
            }
            if (trailing != null) {
                trailing()
            } else {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }

    val semanticsMod = modifier
        .fillMaxWidth()
        .then(if (testTag.isNotBlank()) Modifier.testTag(testTag) else Modifier)
        .semantics { contentDescription = "$title. $subtitle" }

    if (grouped) {
        val interactionSource = remember { MutableInteractionSource() }
        val isPressed by interactionSource.collectIsPressedAsState()
        val pressScale by animateFloatAsState(
            targetValue = if (isPressed) 0.982f else 1f,
            animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow),
            label = "row_scale"
        )
        val chevronShift by animateFloatAsState(
            targetValue = if (isPressed) 10f else 0f,
            animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
            label = "row_chevron"
        )
        Box(
            modifier = semanticsMod
                .graphicsLayer {
                    scaleX = pressScale
                    scaleY = pressScale
                }
                .clickable(
                    interactionSource = interactionSource,
                    indication = androidx.compose.material3.ripple(),
                    onClick = onClick
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(iconBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (badgeCount > 0 || !badgeText.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = AcademicAmberBright
                    ) {
                        Text(
                            text = badgeText ?: if (badgeCount > 99) "99+" else "$badgeCount",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = AcademyNavyDeep,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            ),
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                }
                if (trailing != null) {
                    trailing()
                } else {
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier
                            .size(20.dp)
                            .graphicsLayer { translationX = chevronShift }
                    )
                }
            }
        }
    } else {
        AcademyCard(onClick = onClick, modifier = semanticsMod) {
            rowContent()
        }
    }
}

/**
 * Bold, living Deep Teal spotlight card for flagship actions (Ask AI, AI Test Checker, Attendance).
 * Features drifting radial lime glow, sweeping shimmer beam, pulsing icon aura, and spring bounce.
 */
@Composable
fun FeaturedHeroTile(
    icon: ImageVector,
    eyebrow: String,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badgeText: String? = null,
    testTag: String = ""
) {
    val isDark = LocalThemeController.current.isDark
    val shape = RoundedCornerShape(26.dp)
    val shadowTint = if (isDark) Color.Black.copy(alpha = 0.45f) else AcademyNavy.copy(alpha = 0.10f)
    val bgBrush = if (isDark) {
        Brush.linearGradient(
            colors = listOf(Color(0xFF0C3540), Color(0xFF135060), Color(0xFF092831)),
            start = Offset(0f, 0f),
            end = Offset(860f, 360f)
        )
    } else {
        Brush.linearGradient(
            colors = listOf(Color(0xFFFFFFFF), Color(0xFFF2F8F6), Color(0xFFEAF3F5)),
            start = Offset(0f, 0f),
            end = Offset(860f, 360f)
        )
    }
    val borderBrush = if (isDark) {
        Brush.linearGradient(
            colors = listOf(
                AcademicAmberBright.copy(alpha = 0.45f),
                Color.White.copy(alpha = 0.14f),
                AcademicAmberBright.copy(alpha = 0.18f)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                AcademicAmberBright.copy(alpha = 0.55f),
                Color(0xFFD2E2E6),
                Color(0xFF187A96).copy(alpha = 0.28f)
            )
        )
    }
    val glowAlpha = if (isDark) 0.30f else 0.18f
    val sheenAlpha = if (isDark) 0.08f else 0.45f
    val ringColor = if (isDark) AcademicAmberBright.copy(alpha = 0.16f) else AcademicAmberBright.copy(alpha = 0.26f)
    val eyebrowColor = if (isDark) Color(0xFFDFEF96) else AcademicAmberDark
    val badgeBg = if (isDark) Color.White.copy(alpha = 0.16f) else AcademyNavy.copy(alpha = 0.08f)
    val badgeInk = if (isDark) Color.White else AcademyNavy
    val titleInk = if (isDark) Color.White else AcademyNavy
    val subtitleInk = if (isDark) Color(0xFFCDE0E5) else Color(0xFF425C64)
    val chevronInk = if (isDark) Color.White.copy(alpha = 0.80f) else AcademyNavy.copy(alpha = 0.70f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (isDark) 8.dp else 4.dp,
                shape = shape,
                ambientColor = shadowTint,
                spotColor = shadowTint
            )
            .clip(shape)
            .background(bgBrush)
            .border(
                width = 1.dp,
                brush = borderBrush,
                shape = shape
            )
            .bounceClickable(pressedScale = 0.97f, onClick = onClick)
            .then(if (testTag.isNotBlank()) Modifier.testTag(testTag) else Modifier)
            .semantics { contentDescription = "$title. $subtitle" }
    ) {
        Spacer(
            modifier = Modifier
                .matchParentSize()
                .drawWithCache {
                    val glowCenter = Offset(size.width * 0.88f, size.height * 0.18f)
                    val glowRadius = size.width * 0.50f
                    val glowBrush = Brush.radialGradient(
                        colors = listOf(AcademicAmberBright.copy(alpha = glowAlpha), Color.Transparent),
                        center = glowCenter,
                        radius = glowRadius
                    )
                    // Crisp static diagonal glass highlight (0% idle GPU cost)
                    val sheenBrush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = sheenAlpha),
                            Color.Transparent
                        ),
                        start = Offset(size.width * 0.25f, 0f),
                        end = Offset(size.width * 0.62f, size.height)
                    )
                    val ringStroke = Stroke(width = 1.6.dp.toPx())
                    val ringCenter = Offset(size.width * 0.98f, size.height * 1.1f)
                    onDrawBehind {
                        drawCircle(brush = glowBrush, center = glowCenter, radius = glowRadius)
                        drawRect(brush = sheenBrush)
                        drawCircle(
                            color = ringColor,
                            radius = size.height * 0.88f,
                            center = ringCenter,
                            style = ringStroke
                        )
                    }
                }
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier.size(56.dp),
                contentAlignment = Alignment.Center
            ) {
                // Static outer olive glow halo (zero idle redraw)
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(AcademicAmberBright.copy(alpha = if (isDark) 0.22f else 0.24f))
                )
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(AcademicAmberBright),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = AcademyNavyDeep,
                        modifier = Modifier.size(23.dp)
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = eyebrow,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = eyebrowColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        ),
                        maxLines = 1
                    )
                    if (!badgeText.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = badgeBg
                        ) {
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = badgeInk,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 10.5.sp
                                ),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = titleInk,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = subtitleInk,
                        fontSize = 13.sp
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = chevronInk,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

/**
 * Data item for unified hairline-divided DynamicStatStrip / DynamicStatGrid.
 * Pass optional progress (0f..1f) to animate a sleek color-coded bottom indicator bar.
 */
data class StatMetricItem(
    val label: String,
    val value: String,
    val caption: String,
    val accent: Color,
    val progress: Float? = null,
    val onClick: (() -> Unit)? = null
)

/**
 * Single floating rounded horizontal strip displaying KPIs separated by thin vertical hairlines,
 * elevated with animated bottom progress micro-bars. Great for overlapping the hero bottom edge!
 */
@Composable
fun DynamicStatStrip(
    items: List<StatMetricItem>,
    modifier: Modifier = Modifier
) {
    val isDark = LocalThemeController.current.isDark
    val shape = RoundedCornerShape(24.dp)
    val bg = if (isDark) Color(0xFF0F323C) else Color.White
    val border = if (isDark) Color(0xFF21525F) else Color(0xFFE0E7EB)
    val dividerColor = if (isDark) Color.White.copy(alpha = 0.09f) else Color(0xFFE7EDF0)
    val shadowTint = if (isDark) Color.Black.copy(alpha = 0.44f) else AcademyNavy.copy(alpha = 0.14f)

    var filled by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { filled = true }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (isDark) 12.dp else 10.dp,
                shape = shape,
                ambientColor = shadowTint,
                spotColor = shadowTint
            )
            .clip(shape)
            .background(bg)
            .border(1.dp, border, shape)
            .padding(vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEachIndexed { idx, item ->
            val animProgress by animateFloatAsState(
                targetValue = if (filled) (item.progress ?: 0.25f).coerceIn(0f, 1f) else 0f,
                animationSpec = tween(
                    durationMillis = 720,
                    delayMillis = 120 + idx * 80,
                    easing = FastOutSlowInEasing
                ),
                label = "stat_prog_$idx"
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .then(
                        if (item.onClick != null) Modifier.bounceClickable(pressedScale = 0.96f, onClick = item.onClick)
                        else Modifier
                    )
                    .padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(item.accent)
                    )
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = item.value,
                    style = MonoMetricStyle.copy(
                        fontSize = 21.sp,
                        lineHeight = 25.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.caption,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(3.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(item.accent.copy(alpha = 0.14f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(animProgress)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(50))
                            .background(item.accent)
                    )
                }
            }
            if (idx < items.lastIndex) {
                VerticalDivider(
                    modifier = Modifier.height(54.dp),
                    thickness = 0.75.dp,
                    color = dividerColor
                )
            }
        }
    }
}

/**
 * Single floating 2×2 crosshair-divided metric surface with animated bottom micro-progress bars.
 */
@Composable
fun DynamicStatGrid(
    items: List<StatMetricItem>,
    modifier: Modifier = Modifier
) {
    val isDark = LocalThemeController.current.isDark
    val shape = RoundedCornerShape(24.dp)
    val bg = if (isDark) Color(0xFF0F323C) else Color.White
    val border = if (isDark) Color(0xFF21525F) else Color(0xFFE0E7EB)
    val dividerColor = if (isDark) Color.White.copy(alpha = 0.09f) else Color(0xFFE7EDF0)
    val shadowTint = if (isDark) Color.Black.copy(alpha = 0.44f) else AcademyNavy.copy(alpha = 0.14f)

    var filled by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { filled = true }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (isDark) 12.dp else 10.dp,
                shape = shape,
                ambientColor = shadowTint,
                spotColor = shadowTint
            )
            .clip(shape)
            .background(bg)
            .border(1.dp, border, shape)
    ) {
        val rows = items.chunked(2)
        rows.forEachIndexed { rowIdx, pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                pair.forEachIndexed { colIdx, item ->
                    val globalIdx = rowIdx * 2 + colIdx
                    val animProgress by animateFloatAsState(
                        targetValue = if (filled) (item.progress ?: 0.35f).coerceIn(0f, 1f) else 0f,
                        animationSpec = tween(
                            durationMillis = 720,
                            delayMillis = 120 + globalIdx * 75,
                            easing = FastOutSlowInEasing
                        ),
                        label = "grid_prog_$globalIdx"
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .then(
                                if (item.onClick != null) Modifier.bounceClickable(pressedScale = 0.97f, onClick = item.onClick)
                                else Modifier
                            )
                            .padding(horizontal = 18.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(item.accent)
                            )
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = item.value,
                            style = MonoMetricStyle.copy(
                                fontSize = 24.sp,
                                lineHeight = 29.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = item.caption,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.5.dp)
                                .clip(RoundedCornerShape(50))
                                .background(item.accent.copy(alpha = 0.14f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(animProgress)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(50))
                                    .background(item.accent)
                            )
                        }
                    }
                    if (colIdx == 0 && pair.size > 1) {
                        VerticalDivider(
                            modifier = Modifier.height(74.dp),
                            thickness = 0.75.dp,
                            color = dividerColor
                        )
                    }
                }
            }
            if (rowIdx < rows.lastIndex) {
                HorizontalDivider(thickness = 0.75.dp, color = dividerColor)
            }
        }
    }
}

/**
 * Dynamic horizontal timetable card with color-coded left accent rail, tinted glow,
 * optional pulsing "Up Next" badge, and tactile spring bounce.
 */
@Composable
fun TimetableCarouselCard(
    subject: String,
    timeLabel: String,
    meta: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color? = null,
    isNext: Boolean = false
) {
    val isDark = LocalThemeController.current.isDark
    val resolvedAccent = accentColor ?: if (isNext) AcademicAmberBright else Color(0xFF28899E)
    val shape = RoundedCornerShape(22.dp)
    val bg = if (isDark) Color(0xFF10343E) else Color.White
    val border = when {
        isNext -> resolvedAccent.copy(alpha = if (isDark) 0.58f else 0.55f)
        isDark -> Color(0xFF1E4C58)
        else -> Color(0xFFE2E8EC)
    }
    val timePillBg = if (isDark) resolvedAccent.copy(alpha = 0.20f) else resolvedAccent.copy(alpha = 0.14f)
    val timePillInk = if (isDark) Color(0xFFDFEF96) else if (isNext) AcademicAmberDark else AcademyNavy
    val shadowTint = if (isDark) Color.Black.copy(alpha = 0.34f) else resolvedAccent.copy(alpha = 0.16f)

    Box(
        modifier = modifier
            .width(214.dp)
            .shadow(
                elevation = if (isNext) 5.dp else 2.dp,
                shape = shape,
                ambientColor = shadowTint,
                spotColor = shadowTint
            )
            .clip(shape)
            .background(bg)
            .border(1.dp, border, shape)
            .bounceClickable(pressedScale = 0.96f, onClick = onClick)
    ) {
        Spacer(
            modifier = Modifier
                .matchParentSize()
                .drawWithCache {
                    val c = Offset(size.width * 0.92f, size.height * 0.10f)
                    val r = size.width * 0.65f
                    val glowBrush = Brush.radialGradient(
                        colors = listOf(
                            resolvedAccent.copy(alpha = if (isNext) 0.18f else 0.10f),
                            Color.Transparent
                        ),
                        center = c,
                        radius = r
                    )
                    onDrawBehind {
                        drawCircle(brush = glowBrush, center = c, radius = r)
                    }
                }
        )
        Row(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .padding(vertical = 14.dp)
                    .width(4.dp)
                    .height(64.dp)
                    .clip(RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
                    .background(resolvedAccent)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 12.dp, end = 14.dp, top = 14.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = timePillBg
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (isNext) {
                                Box(
                                    modifier = Modifier.size(10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(AcademicAmberBright.copy(alpha = 0.28f))
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(5.dp)
                                            .clip(CircleShape)
                                            .background(AcademicAmberBright)
                                    )
                                }
                            }
                            Text(
                                text = timeLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = timePillInk,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp
                                ),
                                maxLines = 1
                            )
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = subject,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.5.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isNext) "Up next • $meta" else meta,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

data class HubQuickAction(
    val label: String,
    val icon: ImageVector,
    val primary: Boolean = false,
    val testTag: String = "",
    val onClick: () -> Unit
)

/**
 * Dynamic horizontal capsule pill strip for primary quick actions with spring bounce and lime glow.
 */
@Composable
fun HubQuickActionRow(
    actions: List<HubQuickAction>,
    modifier: Modifier = Modifier
) {
    val isDark = LocalThemeController.current.isDark
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        actions.forEach { action ->
            val shape = RoundedCornerShape(50)
            val bg = when {
                action.primary -> AcademicAmberBright
                isDark -> Color(0xFF123742)
                else -> Color.White
            }
            val fg = when {
                action.primary -> AcademyNavyDeep
                isDark -> Color(0xFFF4F8F9)
                else -> AcademyNavy
            }
            val border = when {
                action.primary -> Color.Transparent
                isDark -> Color(0xFF225563)
                else -> Color(0xFFDCE3E7)
            }
            val shadowColor = if (action.primary) {
                AcademicAmberBright.copy(alpha = 0.44f)
            } else if (isDark) {
                Color.Black.copy(alpha = 0.36f)
            } else {
                AcademyNavy.copy(alpha = 0.09f)
            }
            Row(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .shadow(
                        elevation = if (action.primary) 8.dp else 4.dp,
                        shape = shape,
                        ambientColor = shadowColor,
                        spotColor = shadowColor
                    )
                    .clip(shape)
                    .background(bg)
                    .then(
                        if (border != Color.Transparent) Modifier.border(1.dp, border, shape)
                        else Modifier
                    )
                    .bounceClickable(pressedScale = 0.94f, onClick = action.onClick)
                    .then(if (action.testTag.isNotBlank()) Modifier.testTag(action.testTag) else Modifier)
                    .padding(horizontal = 18.dp, vertical = 12.dp)
                    .semantics { contentDescription = action.label },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = action.icon,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = action.label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp
                    ),
                    color = fg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun HubSubScreenBackBar(
    title: String,
    parentLabel: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: @Composable (() -> Unit)? = null
) {
    val isDark = LocalThemeController.current.isDark
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .academyGlassSurface(
                isElevated = true,
                cornerRadius = 50.dp,
                customBackground = AcademyGlassTokens.topBarColor(isDark)
            )
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("hub_subscreen_back_btn")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back to $parentLabel",
                tint = MaterialTheme.colorScheme.onSurface
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = parentLabel,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (trailing != null) {
            Spacer(Modifier.width(4.dp))
            trailing()
        }
    }
}
