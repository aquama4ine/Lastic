package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.MilitaryTech
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BlazeMood
import com.example.ui.theme.LocalEmberA11y
import com.example.ui.theme.LocalLasticPalette
import com.example.ui.theme.LocalLasticStyle
import com.example.ui.theme.LocalSoundEngine
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class ClickVfxBurst(
    val id: Long,
    val origin: Offset,
    val startNanos: Long,
    val seed: Int
)

@Composable
fun ClickVfxHost(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val a11y = LocalEmberA11y.current
    val palette = LocalLasticPalette.current
    val sound = LocalSoundEngine.current
    val bursts = remember { mutableStateListOf<ClickVfxBurst>() }
    var frameNanos by remember { mutableLongStateOf(0L) }
    var nextId by remember { mutableLongStateOf(1L) }

    LaunchedEffect(bursts.size) {
        while (bursts.isNotEmpty()) {
            withFrameNanos { now ->
                frameNanos = now
                bursts.removeAll { (now - it.startNanos) > 480_000_000L }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(a11y.reduceMotion, sound) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    val downPos = down.position
                    var releasedNear = false
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val tracked = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (tracked.changedToUpIgnoreConsumed()) {
                            releasedNear = (tracked.position - downPos).getDistance() < 36f
                            break
                        }
                        if (!tracked.pressed) break
                    }
                    if (releasedNear) {
                        sound?.playTap()
                        if (!a11y.reduceMotion) {
                            val id = nextId++
                            bursts.add(
                                ClickVfxBurst(
                                    id = id,
                                    origin = downPos,
                                    startNanos = System.nanoTime(),
                                    seed = (id * 31L).toInt()
                                )
                            )
                        }
                    }
                }
            }
    ) {
        content()

        if (bursts.isNotEmpty() && !a11y.reduceMotion) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val now = if (frameNanos == 0L) System.nanoTime() else frameNanos
                val colors = listOf(
                    palette.accent,
                    palette.highlightDot,
                    palette.primary,
                    Color(0xFFFF88AE),
                    Color(0xFF4BF0F5)
                )
                for (burst in bursts) {
                    val elapsedMs = ((now - burst.startNanos).coerceAtLeast(0L) / 1_000_000f)
                    val p = (elapsedMs / 480f).coerceIn(0f, 1f)
                    val alpha = (1f - p) * 0.88f

                    // Expanding shockwave ring
                    val ringRadius = (10f + p * 44f).dp.toPx() * 0.45f
                    drawCircle(
                        color = palette.accent.copy(alpha = alpha * 0.55f),
                        radius = ringRadius,
                        center = burst.origin,
                        style = Stroke(width = (3.dp.toPx() * (1f - p * 0.7f)).coerceAtLeast(1f))
                    )

                    // 8 radiating spark particles + mini diamonds
                    for (i in 0 until 8) {
                        val angle = ((i * 45f) + (burst.seed % 35)) * PI / 180.0
                        val dist = (6f + p * 36f).dp.toPx() * 0.55f
                        val px = burst.origin.x + (cos(angle) * dist).toFloat()
                        val py = burst.origin.y + (sin(angle) * dist).toFloat()
                        val r = ((4.5f - p * 3f).coerceAtLeast(1.2f)).dp.toPx() * 0.55f
                        val c = colors[(i + burst.seed) % colors.size].copy(alpha = alpha)
                        drawCircle(color = c, radius = r, center = Offset(px, py))
                    }
                }
            }
        }
    }
}

enum class StickerButtonStyle {
    PRIMARY_BLACK,
    SECONDARY_WHITE,
    EMBER_ORANGE
}

@Composable
fun StickerButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: StickerButtonStyle = StickerButtonStyle.PRIMARY_BLACK,
    enabled: Boolean = true,
    height: Dp = 56.dp,
    leadingIcon: ImageVector? = null,
    testTag: String? = null
) {
    val a11y = LocalEmberA11y.current
    val palette = LocalLasticPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val shelfHeight = 4.dp
    val pressOffset by animateDpAsState(
        targetValue = if (pressed && enabled && !a11y.reduceMotion) shelfHeight else 0.dp,
        animationSpec = spring(stiffness = 700f),
        label = "btnPress"
    )
    val pressScale by animateFloatAsState(
        targetValue = if (pressed && enabled && !a11y.reduceMotion) 0.975f else 1f,
        animationSpec = spring(stiffness = 750f),
        label = "btnScale"
    )

    val (bgColor, contentColor, borderColor, shelfColor) = when {
        !enabled -> listOf(palette.softFill, palette.muted, palette.border, palette.border)
        style == StickerButtonStyle.PRIMARY_BLACK -> listOf(palette.primary, palette.onPrimary, palette.heading, palette.shelfDark)
        style == StickerButtonStyle.EMBER_ORANGE -> listOf(palette.accent, palette.onAccent, palette.accentShelf, palette.accentShelf)
        else -> listOf(
            palette.softSurface,
            palette.heading,
            palette.border,
            palette.shelfLight
        )
    }

    val shape = RoundedCornerShape(18.dp)
    val mod = if (testTag != null) modifier.testTag(testTag) else modifier

    Box(
        modifier = mod
            .fillMaxWidth()
            .height(height + shelfHeight)
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
    ) {
        // Bottom shelf shadow
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .align(Alignment.BottomCenter)
                .background(shelfColor, shape)
        )
        // Tactile face
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .offset { IntOffset(0, pressOffset.roundToPx()) }
                .clip(shape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = androidx.compose.material3.ripple(),
                    enabled = enabled,
                    onClick = onClick
                ),
            shape = shape,
            color = bgColor,
            border = BorderStroke(2.dp, borderColor)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (leadingIcon != null) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = text.uppercase(),
                    color = contentColor,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun StickerCard(
    modifier: Modifier = Modifier,
    backgroundColor: Color = Color.Unspecified,
    borderColor: Color = Color.Unspecified,
    shelfColor: Color = Color.Unspecified,
    tiltDegrees: Float = 0f,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val a11y = LocalEmberA11y.current
    val palette = LocalLasticPalette.current
    val baseBg = if (backgroundColor == Color.Unspecified) palette.softSurface else backgroundColor
    val baseBorder = if (borderColor == Color.Unspecified) palette.border else borderColor
    val baseShelf = if (shelfColor == Color.Unspecified) palette.shelfLight else shelfColor

    val effectiveTilt = if (a11y.reduceMotion) 0f else tiltDegrees
    val targetBg = if (selected) palette.softFill else baseBg
    val targetBorder = if (selected) palette.heading else baseBorder
    val targetShelf = if (selected) palette.heading else baseShelf
    val effectiveBg by animateColorAsState(
        targetValue = targetBg,
        animationSpec = tween(if (a11y.reduceMotion) 0 else 220),
        label = "cardBg"
    )
    val effectiveBorder by animateColorAsState(
        targetValue = targetBorder,
        animationSpec = tween(if (a11y.reduceMotion) 0 else 220),
        label = "cardBorder"
    )
    val effectiveShelf by animateColorAsState(
        targetValue = targetShelf,
        animationSpec = tween(if (a11y.reduceMotion) 0 else 220),
        label = "cardShelf"
    )

    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressOffset by animateDpAsState(
        targetValue = if (onClick != null && pressed && !a11y.reduceMotion) 3.dp else 0.dp,
        animationSpec = spring(stiffness = 700f),
        label = "cardPressOffset"
    )
    val pressScale by animateFloatAsState(
        targetValue = if (onClick != null && pressed && !a11y.reduceMotion) 0.982f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 700f),
        label = "cardPressScale"
    )
    val shape = RoundedCornerShape(20.dp)

    Box(
        modifier = modifier
            .rotate(effectiveTilt)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .padding(bottom = 3.dp)
    ) {
        // Bottom 3dp shelf
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(y = 3.dp)
                .background(effectiveShelf, shape)
        )
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(0, pressOffset.roundToPx()) }
                .then(
                    if (onClick != null) {
                        Modifier
                            .clip(shape)
                            .clickable(
                                interactionSource = interactionSource,
                                indication = androidx.compose.material3.ripple(),
                                onClick = onClick
                            )
                    } else Modifier
                ),
            shape = shape,
            color = effectiveBg,
            border = BorderStroke(2.dp, effectiveBorder)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                content = content
            )
        }
    }
}

@Composable
fun TopPillBadge(
    text: String,
    modifier: Modifier = Modifier,
    backgroundColor: Color = Color.Unspecified,
    textColor: Color = Color.Unspecified,
    borderColor: Color = Color.Unspecified,
    icon: ImageVector? = null
) {
    val a11y = LocalEmberA11y.current
    val palette = LocalLasticPalette.current
    val targetBg = if (backgroundColor == Color.Unspecified) palette.softFill else backgroundColor
    val targetFg = if (textColor == Color.Unspecified) palette.heading else textColor
    val targetBr = if (borderColor == Color.Unspecified) palette.border else borderColor
    val bg by animateColorAsState(targetBg, tween(if (a11y.reduceMotion) 0 else 180), label = "pillBg")
    val fg by animateColorAsState(targetFg, tween(if (a11y.reduceMotion) 0 else 180), label = "pillFg")
    val br by animateColorAsState(targetBr, tween(if (a11y.reduceMotion) 0 else 180), label = "pillBr")

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = bg,
        border = BorderStroke(1.5.dp, br)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = text.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = fg,
                maxLines = 1
            )
        }
    }
}

@Composable
fun ProgressPillBar(
    progress: Float,
    modifier: Modifier = Modifier,
    fillColor: Color = Color.Unspecified,
    trackColor: Color = Color.Unspecified,
    height: Dp = 16.dp
) {
    val a11y = LocalEmberA11y.current
    val palette = LocalLasticPalette.current
    val actualFill = if (fillColor == Color.Unspecified) palette.accent else fillColor
    val actualTrack = if (trackColor == Color.Unspecified) palette.softFill else trackColor

    val clamped = progress.coerceIn(0f, 1f)
    val animated by animateFloatAsState(
        targetValue = clamped,
        animationSpec = if (a11y.reduceMotion) tween(0) else spring(stiffness = 300f),
        label = "pillProgress"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(999.dp))
            .background(actualTrack)
            .border(1.5.dp, palette.border, RoundedCornerShape(999.dp))
    ) {
        if (animated > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animated.coerceAtLeast(0.06f))
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(999.dp))
                    .background(actualFill)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .padding(horizontal = 8.dp)
                        .offset(y = 3.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color.White.copy(alpha = 0.35f))
                )
            }
        }
    }
}

@Composable
fun StreakGoalRing(
    progress: Float,
    centerValue: String,
    centerLabel: String,
    modifier: Modifier = Modifier,
    ringSize: Dp = 200.dp,
    strokeWidth: Dp = 18.dp,
    activeColor: Color = Color.Unspecified
) {
    val a11y = LocalEmberA11y.current
    val palette = LocalLasticPalette.current
    val actualActive = if (activeColor == Color.Unspecified) palette.accent else activeColor
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = if (a11y.reduceMotion) tween(0) else spring(dampingRatio = 0.8f, stiffness = 200f),
        label = "streakRing"
    )
    val pulseInfinite = rememberInfiniteTransition(label = "streakRingPulse")
    val dotPulse by pulseInfinite.animateFloat(
        initialValue = 0.9f,
        targetValue = if (a11y.reduceMotion) 0.9f else 1.28f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dotPulse"
    )

    Box(
        modifier = modifier.size(ringSize),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f + 4.dp.toPx()
            val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
            val topLeft = Offset(inset, inset)

            drawArc(
                color = palette.softFill,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            drawCircle(
                color = palette.border,
                radius = arcSize.width / 2f + strokePx / 2f,
                style = Stroke(width = 1.5.dp.toPx())
            )
            if (animated > 0.005f) {
                val sweep = (animated * 360f).coerceAtLeast(6f)
                drawArc(
                    color = actualActive,
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
                val angleRad = ((-90f + sweep) * PI / 180.0)
                val r = arcSize.width / 2f
                val cx = size.width / 2f + (r * cos(angleRad)).toFloat()
                val cy = size.height / 2f + (r * sin(angleRad)).toFloat()
                drawCircle(
                    color = actualActive.copy(alpha = 0.25f),
                    radius = strokePx * 0.48f * dotPulse,
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = palette.highlightDot,
                    radius = strokePx * 0.28f,
                    center = Offset(cx, cy)
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = centerValue,
                style = MaterialTheme.typography.displayLarge.copy(fontSize = 46.sp),
                color = palette.heading
            )
            Text(
                text = centerLabel.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = palette.secondary
            )
        }
    }
}

@Composable
fun BlazeMascot(
    mood: BlazeMood,
    modifier: Modifier = Modifier,
    size: Dp = 84.dp,
    tilted: Boolean = false,
    talking: Boolean = false
) {
    val style = LocalLasticStyle.current
    LasticMascot(
        style = style.mascot,
        mood = mood,
        customSpec = style.customSpec,
        modifier = modifier,
        size = size,
        tilted = tilted,
        talking = talking
    )
}

@Composable
fun BlazeSpeechRow(
    mood: BlazeMood,
    message: String,
    modifier: Modifier = Modifier,
    mascotSize: Dp = 68.dp
) {
    val palette = LocalLasticPalette.current
    val a11y = LocalEmberA11y.current
    var replayCount by remember(message) { mutableIntStateOf(0) }
    var skipRequested by remember(message) { mutableStateOf(false) }
    var visibleChars by remember(message) {
        mutableIntStateOf(if (a11y.reduceMotion) message.length else 0)
    }
    var isTalking by remember(message) {
        mutableStateOf(!a11y.reduceMotion && message.isNotEmpty())
    }

    LaunchedEffect(message, replayCount, skipRequested, a11y.reduceMotion) {
        if (a11y.reduceMotion || message.isEmpty() || skipRequested) {
            visibleChars = message.length
            isTalking = false
            return@LaunchedEffect
        }
        visibleChars = 0
        isTalking = true
        // Scale reveal pace so short lines feel lively and long speeches finish cleanly within ~2.6s
        val stepDelayMs = (2300L / message.length.coerceAtLeast(1)).coerceIn(10L, 32L)
        for (index in 1..message.length) {
            visibleChars = index
            delay(stepDelayMs)
        }
        delay(140L)
        isTalking = false
    }

    val renderedMessage = remember(message, visibleChars, palette.heading) {
        if (visibleChars >= message.length) {
            buildAnnotatedString { append(message) }
        } else {
            buildAnnotatedString {
                append(message.substring(0, visibleChars.coerceIn(0, message.length)))
                withStyle(SpanStyle(color = Color.Transparent)) {
                    append(message.substring(visibleChars.coerceIn(0, message.length)))
                }
            }
        }
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        BlazeMascot(mood = mood, size = mascotSize, talking = isTalking)
        StickerCard(
            modifier = Modifier.weight(1f),
            backgroundColor = palette.softSurface,
            borderColor = palette.border,
            shelfColor = palette.shelfLight,
            onClick = if (!a11y.reduceMotion && message.isNotEmpty()) {
                {
                    if (isTalking) {
                        skipRequested = true
                    } else {
                        skipRequested = false
                        replayCount++
                    }
                }
            } else null
        ) {
            Text(
                text = renderedMessage,
                style = MaterialTheme.typography.bodyLarge,
                color = palette.heading
            )
        }
    }
}

private enum class ConfettiShape {
    RIBBON,
    DIAMOND_STAR,
    PILL_DOT
}

private data class ConfettiParticle(
    val spawnDelaySec: Float,
    val startXRatio: Float,
    val startYRatio: Float,
    val vxRatio: Float,
    val vyRatio: Float,
    val gravityRatio: Float,
    val flutterAmpPx: Float,
    val flutterFreq: Float,
    val spinSpeedDeg: Float,
    val tumbleSpeed: Float,
    val widthDp: Float,
    val heightDp: Float,
    val colorIndex: Int,
    val shape: ConfettiShape,
    val phaseOffset: Float
)

@Composable
fun ConfettiBurst(
    visible: Boolean,
    modifier: Modifier = Modifier,
    intense: Boolean = false
) {
    val a11y = LocalEmberA11y.current
    val palette = LocalLasticPalette.current
    if (a11y.reduceMotion) return

    val particleCount = if (intense) 88 else 46
    val particles = remember(particleCount) {
        List(particleCount) { i ->
            val h1 = ((i * 73 + 19) % 100) / 100f
            val h2 = ((i * 41 + 7) % 100) / 100f
            val h3 = ((i * 97 + 13) % 100) / 100f
            val cannonMode = i % 3
            val (sx, sy, vx, vy) = when {
                // Left-side cannon shooting up and right
                cannonMode == 0 && i < particleCount * 2 / 3 -> listOf(
                    0.06f + h1 * 0.14f,
                    0.34f + h2 * 0.14f,
                    0.18f + h3 * 0.42f,
                    -(0.52f + h2 * 0.36f)
                )
                // Right-side cannon shooting up and left
                cannonMode == 1 && i < particleCount * 2 / 3 -> listOf(
                    0.80f + h1 * 0.14f,
                    0.34f + h2 * 0.14f,
                    -(0.18f + h3 * 0.42f),
                    -(0.52f + h2 * 0.36f)
                )
                // Top festive shower rain
                else -> listOf(
                    0.04f + h1 * 0.92f,
                    -0.06f - h2 * 0.18f,
                    (h3 - 0.5f) * 0.22f,
                    0.14f + h2 * 0.22f
                )
            }
            val shape = when {
                i % 5 == 0 -> ConfettiShape.DIAMOND_STAR
                i % 4 == 0 -> ConfettiShape.PILL_DOT
                else -> ConfettiShape.RIBBON
            }
            ConfettiParticle(
                spawnDelaySec = if (i < particleCount / 2) 0f else ((i % 7) * 0.11f),
                startXRatio = sx,
                startYRatio = sy,
                vxRatio = vx,
                vyRatio = vy,
                gravityRatio = 0.54f + h2 * 0.28f,
                flutterAmpPx = 8f + h1 * 18f,
                flutterFreq = 2.6f + h3 * 3.4f,
                spinSpeedDeg = (if (i % 2 == 0) 1f else -1f) * (140f + h2 * 260f),
                tumbleSpeed = 3.2f + h1 * 4.5f,
                widthDp = if (shape == ConfettiShape.DIAMOND_STAR) (9f + h3 * 6f) else (9f + h1 * 7f),
                heightDp = if (shape == ConfettiShape.RIBBON) (4.5f + h2 * 4f) else (9f + h3 * 6f),
                colorIndex = i,
                shape = shape,
                phaseOffset = h1 * 6.28f
            )
        }
    }

    var elapsedFloatSec by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(visible) {
        if (!visible) {
            elapsedFloatSec = 0f
            return@LaunchedEffect
        }
        val startNs = System.nanoTime()
        while (visible) {
            withFrameNanos { now ->
                elapsedFloatSec = ((now - startNs).coerceAtLeast(0L)) / 1_000_000_000f
            }
        }
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(120)),
        exit = fadeOut(tween(260)),
        modifier = modifier
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val colors = listOf(
                palette.accent,
                Color(0xFFFFD354),
                Color(0xFF36D7E8),
                Color(0xFF39D98A),
                Color(0xFFFF6E9C),
                Color(0xFF9E7BFF),
                palette.highlightDot,
                Color.White
            )
            val w = size.width
            val h = size.height
            val cycleDur = 3.4f
            val baseT = elapsedFloatSec

            for (p in particles) {
                val rawT = baseT - p.spawnDelaySec
                if (rawT < 0f) continue

                // First wave bursts from cannons; after 3.4s gently loops top rain so prolonged celebration stays alive
                val cycleIdx = (rawT / cycleDur).toInt()
                val t = rawT % cycleDur
                val isShowerLoop = cycleIdx > 0

                val sx = if (isShowerLoop) ((p.startXRatio + cycleIdx * 0.29f) % 0.94f) + 0.03f else p.startXRatio
                val sy = if (isShowerLoop) -0.05f else p.startYRatio
                val vx = if (isShowerLoop) p.vxRatio * 0.35f else p.vxRatio * (1f - t * 0.14f)
                val vy = if (isShowerLoop) 0.12f else p.vyRatio

                val x = (w * sx) + (w * vx * t) + sin(t * p.flutterFreq + p.phaseOffset) * p.flutterAmpPx
                val y = (h * sy) + (h * vy * t) + (0.5f * h * p.gravityRatio * t * t)

                if (y < -40f || y > h + 40f || x < -40f || x > w + 40f) continue

                val lifeAlpha = when {
                    t > cycleDur - 0.55f -> ((cycleDur - t) / 0.55f).coerceIn(0f, 1f)
                    y > h * 0.86f -> ((h - y) / (h * 0.14f)).coerceIn(0f, 1f)
                    else -> 1f
                } * 0.94f
                if (lifeAlpha <= 0.02f) continue

                val col = colors[p.colorIndex % colors.size].copy(alpha = lifeAlpha)
                val pw = p.widthDp.dp.toPx()
                val ph = p.heightDp.dp.toPx()
                val rotDeg = t * p.spinSpeedDeg
                val tumble = kotlin.math.abs(cos(t * p.tumbleSpeed + p.phaseOffset)).coerceAtLeast(0.24f)

                rotate(degrees = rotDeg, pivot = Offset(x, y)) {
                    when (p.shape) {
                        ConfettiShape.RIBBON -> {
                            val tw = pw * tumble
                            drawRoundRect(
                                color = col,
                                topLeft = Offset(x - tw / 2f, y - ph / 2f),
                                size = Size(tw, ph),
                                cornerRadius = CornerRadius(2.dp.toPx())
                            )
                        }
                        ConfettiShape.DIAMOND_STAR -> {
                            val rOuter = pw * 0.62f
                            val rInner = rOuter * 0.34f
                            val starPath = Path().apply {
                                moveTo(x, y - rOuter)
                                lineTo(x + rInner, y - rInner)
                                lineTo(x + rOuter, y)
                                lineTo(x + rInner, y + rInner)
                                lineTo(x, y + rOuter)
                                lineTo(x - rInner, y + rInner)
                                lineTo(x - rOuter, y)
                                lineTo(x - rInner, y - rInner)
                                close()
                            }
                            drawPath(path = starPath, color = col)
                        }
                        ConfettiShape.PILL_DOT -> {
                            drawCircle(
                                color = col,
                                radius = (pw * 0.38f) * (0.65f + 0.35f * tumble),
                                center = Offset(x, y)
                            )
                        }
                    }
                }
            }
        }
    }
}

data class NavTabSpec(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

val emberBottomTabs = listOf(
    NavTabSpec("home", "Home", Icons.Filled.Home, Icons.Outlined.Home),
    NavTabSpec("shop", "Shop", Icons.Filled.Storefront, Icons.Outlined.Storefront),
    NavTabSpec("arcade", "Arcade", Icons.Filled.SportsEsports, Icons.Outlined.SportsEsports),
    NavTabSpec("quests", "Quests", Icons.Filled.Explore, Icons.Outlined.Explore),
    NavTabSpec("ranks", "Ranks", Icons.Filled.EmojiEvents, Icons.Outlined.EmojiEvents),
    NavTabSpec("calories", "Calories", Icons.Filled.LocalFireDepartment, Icons.Outlined.LocalFireDepartment),
    NavTabSpec("stats", "Stats", Icons.Filled.BarChart, Icons.Outlined.BarChart),
    NavTabSpec("badges", "Badges", Icons.Filled.MilitaryTech, Icons.Outlined.MilitaryTech),
    NavTabSpec("buddy", "Buddy", Icons.Filled.Favorite, Icons.Outlined.FavoriteBorder),
    NavTabSpec("settings", "Settings", Icons.Filled.Settings, Icons.Outlined.Settings),
    NavTabSpec("pro", "Pro", Icons.Filled.WorkspacePremium, Icons.Outlined.WorkspacePremium)
)

@Composable
fun EmberBottomNavBar(
    currentRoute: String,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalLasticPalette.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = palette.softSurface,
        border = BorderStroke(1.5.dp, palette.border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            emberBottomTabs.forEach { tab ->
                val active = currentRoute == tab.route
                val a11y = LocalEmberA11y.current
                val shape = RoundedCornerShape(14.dp)
                val tabScale by animateFloatAsState(
                    targetValue = if (active && !a11y.reduceMotion) 1.06f else 1f,
                    animationSpec = spring(dampingRatio = 0.55f, stiffness = 420f),
                    label = "navTabScale"
                )
                val iconLift by animateDpAsState(
                    targetValue = if (active && !a11y.reduceMotion) (-1.5).dp else 0.dp,
                    animationSpec = spring(dampingRatio = 0.55f, stiffness = 420f),
                    label = "navIconLift"
                )
                val tabBg by animateColorAsState(
                    targetValue = if (active) palette.softFill else Color.Transparent,
                    animationSpec = tween(if (a11y.reduceMotion) 0 else 180),
                    label = "navTabBg"
                )
                val tabTint by animateColorAsState(
                    targetValue = if (active) palette.heading else palette.muted,
                    animationSpec = tween(if (a11y.reduceMotion) 0 else 180),
                    label = "navTabTint"
                )
                Surface(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .graphicsLayer {
                            scaleX = tabScale
                            scaleY = tabScale
                        }
                        .testTag("nav_${tab.route}")
                        .clip(shape)
                        .clickable { onNavigate(tab.route) },
                    shape = shape,
                    color = tabBg,
                    border = if (active) BorderStroke(2.dp, palette.heading) else null
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = if (active) tab.selectedIcon else tab.unselectedIcon,
                            contentDescription = tab.label,
                            tint = tabTint,
                            modifier = Modifier
                                .size(22.dp)
                                .offset(y = iconLift)
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = tabTint,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ResponsiveScreenColumn(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth > 600.dp
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (isWide) Modifier.width(560.dp) else Modifier
                    ),
                content = content
            )
        }
    }
}
