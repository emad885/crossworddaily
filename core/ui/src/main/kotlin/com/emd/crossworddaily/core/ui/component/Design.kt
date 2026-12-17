package com.emd.crossworddaily.core.ui.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.emd.crossworddaily.core.ui.theme.CrosswordTheme
import kotlinx.coroutines.delay

/*
 * The app's building blocks. Screens use these instead of raw Material components so the
 * look (cards, buttons, motion) stays consistent and can be tuned in one place.
 */

/** Standard easing for things arriving on screen: fast start, gentle landing. */
val EaseOutSoft = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)

/** Widest a single column of content gets on tablets; wider screens centre it. */
val ContentMaxWidth = 720.dp

/** Horizontal padding for screen content. */
val ScreenPadding = 20.dp

/**
 * Shrinks slightly while pressed and springs back on release: the tactile feel of a
 * game button. Pair with the same [interaction] passed to clickable.
 */
fun Modifier.pressScale(interaction: MutableInteractionSource, pressedScale: Float = 0.96f): Modifier = composed {
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "press",
    )
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Fades and lifts content in when it first appears, delayed by [index] so lists cascade.
 * Plays once: scrolling an item away and back (or rotating) doesn't replay it.
 */
fun Modifier.entrance(index: Int = 0): Modifier = composed {
    var played by rememberSaveable { mutableStateOf(false) }
    val progress = remember { Animatable(if (played) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (!played) {
            delay(index.coerceAtMost(8) * 55L)
            progress.animateTo(1f, tween(520, easing = EaseOutSoft))
            played = true
        }
    }
    graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * 28.dp.toPx()
    }
}

/** Soft, warm shadow used under cards; flat in dark mode where shadows don't read. */
fun Modifier.softShadow(shape: Shape, elevation: Dp = 12.dp): Modifier = composed {
    val color = CrosswordTheme.colors.shadow
    shadow(elevation, shape, clip = false, ambientColor = color.copy(alpha = 0.10f), spotColor = color.copy(alpha = 0.22f))
}

/**
 * A raised ivory card with a hairline border and soft shadow. Clickable cards press down
 * slightly when touched.
 */
@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    color: Color = CrosswordTheme.colors.card,
    shape: Shape = MaterialTheme.shapes.large,
    border: Boolean = true,
    elevation: Dp = 10.dp,
    contentPadding: PaddingValues = PaddingValues(20.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    var m = modifier
    if (onClick != null) m = m.pressScale(interaction, 0.975f)
    m = m.softShadow(shape, elevation).clip(shape).background(color)
    if (border) m = m.border(BorderStroke(1.dp, CrosswordTheme.colors.hairline), shape)
    if (onClick != null) m = m.clickable(interaction, ripple(), role = Role.Button, onClick = onClick)
    // Text inside picks a readable colour for the card's background by default.
    val contentColor = if (color == CrosswordTheme.colors.hero) CrosswordTheme.colors.onHero else MaterialTheme.colorScheme.onSurface
    CompositionLocalProvider(LocalContentColor provides contentColor) {
        Column(m.padding(contentPadding), content = content)
    }
}

/** The main call to action: an ink pill with cream text. */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: Int? = null,
    color: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = MaterialTheme.colorScheme.onPrimary,
) {
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier
            .pressScale(interaction)
            .alpha(if (enabled) 1f else 0.4f)
            .height(56.dp)
            .clip(CircleShape)
            .background(color)
            .clickable(interaction, ripple(color = contentColor), enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) Icon(painterResource(icon), contentDescription = null, tint = contentColor, modifier = Modifier.size(20.dp))
        Text(text, style = MaterialTheme.typography.labelLarge.copy(fontSize = MaterialTheme.typography.titleMedium.fontSize), color = contentColor)
    }
}

/** A secondary action: transparent pill with a hairline outline. */
@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: Int? = null,
    enabled: Boolean = true,
) {
    val interaction = remember { MutableInteractionSource() }
    val ink = MaterialTheme.colorScheme.onSurface
    Row(
        modifier
            .pressScale(interaction)
            .alpha(if (enabled) 1f else 0.4f)
            .height(52.dp)
            .clip(CircleShape)
            .border(1.5.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
            .clickable(interaction, ripple(), enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) Icon(painterResource(icon), contentDescription = null, tint = ink, modifier = Modifier.size(18.dp))
        Text(text, style = MaterialTheme.typography.labelLarge, color = ink)
    }
}

/** A round icon button on a soft background, e.g. Back on the puzzle screen. */
@Composable
fun CircleIconButton(
    icon: Int,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = CrosswordTheme.colors.card,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    size: Dp = 44.dp,
    badge: String? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    Box(modifier.pressScale(interaction, 0.9f)) {
        Box(
            Modifier
                .size(size)
                .clip(CircleShape)
                .background(color)
                .border(1.dp, CrosswordTheme.colors.hairline, CircleShape)
                .clickable(interaction, ripple(), role = Role.Button, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(icon), contentDescription = contentDescription, tint = tint, modifier = Modifier.size(size * 0.5f))
        }
        if (badge != null) {
            Text(
                badge,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 0.dp)
                    .widthIn(min = 18.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
                    .padding(horizontal = 5.dp, vertical = 1.dp),
            )
        }
    }
}

/** A small rounded label: statuses, counts, streaks. */
@Composable
fun Pill(
    text: String,
    modifier: Modifier = Modifier,
    icon: Int? = null,
    color: Color = MaterialTheme.colorScheme.surfaceContainer,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    iconTint: Color = contentColor,
) {
    Row(
        modifier.clip(CircleShape).background(color).padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) Icon(painterResource(icon), contentDescription = null, tint = iconTint, modifier = Modifier.size(16.dp))
        Text(text, style = MaterialTheme.typography.labelMedium, color = contentColor)
    }
}

/** Screen heading: a small uppercase eyebrow over a large serif title. */
@Composable
fun ScreenHeader(
    title: String,
    modifier: Modifier = Modifier,
    eyebrow: String? = null,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            if (eyebrow != null) Eyebrow(eyebrow)
            Text(title, style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.onBackground)
        }
        trailing()
    }
}

/** Small uppercase, letter-spaced caption above titles and sections. */
@Composable
fun Eyebrow(text: String, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    Text(
        text.uppercase(),
        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = MaterialTheme.typography.labelSmall.letterSpacing * 2),
        color = color,
        modifier = modifier,
    )
}

/** A section title inside a screen, with an optional trailing note. */
@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier, trailing: String? = null) {
    Row(modifier.fillMaxWidth().padding(top = 12.dp, bottom = 2.dp), verticalAlignment = Alignment.Bottom) {
        Text(title, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
        if (trailing != null) {
            Text(trailing, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Centres content and caps its width, so tablets get a comfortable reading column. */
@Composable
fun CenteredContent(
    modifier: Modifier = Modifier,
    maxWidth: Dp = ContentMaxWidth,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        Box(Modifier.widthIn(max = maxWidth).fillMaxWidth(), content = content)
    }
}

/** A ring that fills to [progress] (0..1) with a smooth animation. */
@Composable
fun ProgressRing(
    progress: Float,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    stroke: Dp = 5.dp,
    color: Color = CrosswordTheme.colors.accent,
    track: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    content: @Composable BoxScope.() -> Unit = {},
) {
    val animated by animateFloatAsState(progress.coerceIn(0f, 1f), tween(900, easing = EaseOutSoft), label = "ring")
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val width = stroke.toPx()
            val inset = width / 2
            val arcSize = Size(this.size.width - width, this.size.height - width)
            drawArc(track, 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(width))
            if (animated > 0f) {
                drawArc(color, -90f, 360f * animated, false, Offset(inset, inset), arcSize, style = Stroke(width, cap = StrokeCap.Round))
            }
        }
        content()
    }
}

/** A horizontal progress bar with rounded ends that animates to [progress]. */
@Composable
fun ProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    color: Color = CrosswordTheme.colors.accent,
    track: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    height: Dp = 6.dp,
) {
    val animated by animateFloatAsState(progress.coerceIn(0f, 1f), tween(900, easing = EaseOutSoft), label = "bar")
    Canvas(modifier.fillMaxWidth().height(height)) {
        val radius = CornerRadius(this.size.height / 2)
        drawRoundRect(track, cornerRadius = radius)
        if (animated > 0f) drawRoundRect(color, size = Size(this.size.width * animated, this.size.height), cornerRadius = radius)
    }
}

/** A number that counts up to [value] when shown or changed. */
@Composable
fun AnimatedNumber(
    value: Int,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.headlineMedium,
    color: Color = Color.Unspecified,
    prefix: String = "",
    suffix: String = "",
) {
    var target by remember { mutableStateOf(0) }
    LaunchedEffect(value) { target = value }
    val shown by animateIntAsState(target, tween(800, easing = EaseOutSoft), label = "count")
    Text("$prefix$shown$suffix", modifier, style = style, color = color)
}

/**
 * A small decorative crossword pattern, used as artwork on puzzle cards. Each
 * [seed] gives a different (but stable) arrangement of black squares.
 */
@Composable
fun MiniGridArt(
    size: Int,
    seed: Int,
    modifier: Modifier = Modifier,
    block: Color = MaterialTheme.colorScheme.onSurface,
    cell: Color = CrosswordTheme.colors.card,
    filled: Float = 0f,
    fillColor: Color = CrosswordTheme.colors.accent,
) {
    val blocks = remember(size, seed) { miniPattern(size, seed) }
    // Which open squares count as "filled", scattered rather than in reading order.
    val fillOrder = remember(size, seed) { (0 until size * size).filter { it !in blocks }.shuffled(java.util.Random(seed.toLong())) }
    Canvas(modifier) {
        val gap = this.size.width * 0.035f
        val cellSize = (this.size.width - gap * (size + 1)) / size
        val radius = CornerRadius(cellSize * 0.18f)
        val filledSquares = fillOrder.take((fillOrder.size * filled).toInt()).toSet()
        for (i in 0 until size * size) {
            val row = i / size
            val col = i % size
            val color = when (i) {
                in blocks -> block
                in filledSquares -> fillColor
                else -> cell
            }
            drawRoundRect(
                color,
                topLeft = Offset(gap + col * (cellSize + gap), gap + row * (cellSize + gap)),
                size = Size(cellSize, cellSize),
                cornerRadius = radius,
            )
        }
    }
}

/** Symmetric pattern of black squares for [MiniGridArt]. */
private fun miniPattern(size: Int, seed: Int): Set<Int> {
    val random = java.util.Random(seed.toLong() * 7919)
    val result = mutableSetOf<Int>()
    val target = (size * size * 0.16).toInt().coerceAtLeast(2)
    while (result.size < target) {
        val i = random.nextInt(size * size)
        val mirror = size * size - 1 - i
        result += i
        result += mirror
    }
    return result
}

/** A tinted rounded square holding an emoji or icon. */
@Composable
fun IconTile(
    modifier: Modifier = Modifier,
    color: Color = CrosswordTheme.colors.accentSoft,
    size: Dp = 52.dp,
    shape: Shape = RoundedCornerShape(16.dp),
    content: @Composable BoxScope.() -> Unit,
) {
    Box(modifier.size(size).clip(shape).background(color), contentAlignment = Alignment.Center, content = content)
}
