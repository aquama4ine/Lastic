package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.graphics.Rect
import android.graphics.RectF
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.GalleryImageStorage
import com.example.data.model.AppLogoStyle
import com.example.data.model.BlazeMood
import com.example.data.model.CustomAccessory
import com.example.data.model.CustomBaseShape
import com.example.data.model.CustomEyeStyle
import com.example.data.model.CustomLogoEmblem
import com.example.data.model.CustomLogoSpec
import com.example.data.model.CustomMascotSpec
import com.example.data.model.MascotStyle
import com.example.ui.theme.LocalEmberA11y
import com.example.ui.theme.LocalLasticPalette
import com.example.ui.theme.LocalLasticStyle
import kotlin.math.roundToInt

@Composable
fun LasticMascot(
    style: MascotStyle,
    mood: BlazeMood,
    modifier: Modifier = Modifier,
    customSpec: CustomMascotSpec = CustomMascotSpec(),
    galleryPathOverride: String? = null,
    galleryRevOverride: Int? = null,
    size: Dp = 84.dp,
    tilted: Boolean = false,
    talking: Boolean = false
) {
    val a11y = LocalEmberA11y.current
    val palette = LocalLasticPalette.current
    val localStyle = LocalLasticStyle.current
    val density = LocalDensity.current
    val infinite = rememberInfiniteTransition(label = "lasticMascotAnim")
    val bob by infinite.animateFloat(
        initialValue = 0f,
        targetValue = if (a11y.reduceMotion) 0f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bob"
    )
    val breath by infinite.animateFloat(
        initialValue = 1f,
        targetValue = if (a11y.reduceMotion) 1f else 1.032f,
        animationSpec = infiniteRepeatable(
            animation = tween(2100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breath"
    )
    val sway by infinite.animateFloat(
        initialValue = if (a11y.reduceMotion) 0f else -1.6f,
        targetValue = if (a11y.reduceMotion) 0f else 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sway"
    )
    val talkWave by infinite.animateFloat(
        initialValue = 0f,
        targetValue = if (!a11y.reduceMotion) 1f else 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(155, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "talkWave"
    )
    val talkWeight by animateFloatAsState(
        targetValue = if (talking && !a11y.reduceMotion) 1f else 0f,
        animationSpec = tween(durationMillis = if (talking) 110 else 200, easing = FastOutSlowInEasing),
        label = "talkWeight"
    )
    val idleOffsetPx = with(density) { ((bob - 0.5f) * 4.5f).dp.toPx() }
    // Bounce up (-9.dp) and settle slightly down (+2.dp) for a crisp talking hop
    val talkOffsetPx = with(density) { (2f - talkWave * 11f).dp.toPx() }
    val combinedYOffsetPx = idleOffsetPx * (1f - talkWeight) + talkOffsetPx * talkWeight
    val talkScaleX = 1f + talkWeight * (0.042f - talkWave * 0.072f)
    val talkScaleY = 1f + talkWeight * (-0.042f + talkWave * 0.095f)
    val tilt = if (tilted && !a11y.reduceMotion) -4f else 0f
    val desc = when (style) {
        MascotStyle.CUSTOM_MASCOT -> "${customSpec.name} custom companion"
        else -> "${style.title} companion"
    }

    // User-provided character portraits & uploaded gallery buddies use crisp sticker frames
    val portraitDrawableRes = when (style) {
        MascotStyle.MIKU_IDOL -> R.drawable.photo_idol_miku
        MascotStyle.TETO_DRILL -> R.drawable.photo_idol_teto
        MascotStyle.WAGURI_SWEET -> R.drawable.photo_idol_waguri
        MascotStyle.REM_MAID -> R.drawable.photo_idol_rem
        MascotStyle.BEAKO_LIBRARY -> R.drawable.photo_idol_beako
        else -> null
    }
    if (portraitDrawableRes != null || style == MascotStyle.GALLERY_MASCOT) {
        val gPath = galleryPathOverride ?: localStyle.galleryMascotPath
        val gRev = galleryRevOverride ?: localStyle.galleryMascotRevision
        val galleryBitmap = remember(style, gPath, gRev) {
            if (style == MascotStyle.GALLERY_MASCOT) {
                GalleryImageStorage.loadBitmap(gPath, gRev, isLogo = false)
            } else null
        }
        val characterAccent = when (style) {
            MascotStyle.MIKU_IDOL -> Color(0xFF28B5B5)
            MascotStyle.TETO_DRILL -> Color(0xFFD93B4E)
            MascotStyle.REM_MAID -> Color(0xFF4CA8E0)
            MascotStyle.WAGURI_SWEET -> Color(0xFF7B4E6D)
            MascotStyle.BEAKO_LIBRARY -> Color(0xFFE0A800)
            else -> Color(0xFF141722)
        }
        val frameColor = when (mood) {
            BlazeMood.PROUD -> palette.accent
            BlazeMood.ANGRY -> Color(0xFFD93B4E)
            BlazeMood.WORRIED -> Color(0xFF7B8CA8)
            else -> characterAccent
        }
        Box(
            modifier = modifier
                .size(size)
                .rotate(tilt)
                .graphicsLayer {
                    translationY = combinedYOffsetPx
                    scaleX = breath * talkScaleX
                    scaleY = (1f - (breath - 1f) * 0.55f) * talkScaleY
                    rotationZ = sway * 0.7f
                }
                .semantics { contentDescription = desc },
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier.fillMaxSize().padding(3.dp),
                shape = CircleShape,
                color = palette.softFill,
                border = BorderStroke(2.5.dp, frameColor),
                shadowElevation = 2.dp
            ) {
                when {
                    portraitDrawableRes != null -> Image(
                        painter = painterResource(id = portraitDrawableRes),
                        contentDescription = desc,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().clip(CircleShape)
                    )
                    galleryBitmap != null -> Image(
                        bitmap = galleryBitmap.asImageBitmap(),
                        contentDescription = desc,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().clip(CircleShape)
                    )
                    else -> Box(
                        modifier = Modifier.fillMaxSize().background(palette.accentSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PhotoLibrary,
                            contentDescription = "Pick Gallery Photo",
                            tint = palette.accent,
                            modifier = Modifier.size(size * 0.42f)
                        )
                    }
                }
            }
            // Tiny mood glow star badge on corner
            Canvas(modifier = Modifier.fillMaxSize()) {
                val badgeColor = when (mood) {
                    BlazeMood.PROUD -> Color(0xFFFFD354)
                    BlazeMood.ANGRY -> Color(0xFFFF5A5F)
                    BlazeMood.CURIOUS -> Color(0xFF67D6E6)
                    BlazeMood.WORRIED -> Color(0xFF9FB2CC)
                    BlazeMood.HAPPY -> palette.accent
                }
                drawCircle(
                    color = badgeColor,
                    radius = this.size.width * 0.085f,
                    center = Offset(this.size.width * 0.84f, this.size.height * 0.16f)
                )
                drawCircle(
                    color = Color(0xFF141722),
                    radius = this.size.width * 0.085f,
                    center = Offset(this.size.width * 0.84f, this.size.height * 0.16f),
                    style = Stroke(width = (this.size.width * 0.025f).coerceAtLeast(1.5f))
                )
            }
        }
        return
    }

    Canvas(
        modifier = modifier
            .size(size)
            .rotate(tilt)
            .graphicsLayer {
                scaleX = breath * talkScaleX
                scaleY = (1f - (breath - 1f) * 0.5f) * talkScaleY
                rotationZ = sway
            }
            .semantics { contentDescription = desc }
    ) {
        val w = this.size.width
        val h = this.size.height
        val floatY = combinedYOffsetPx
        val ink = Color(0xFF141722)
        val strokeW = (w * 0.036f).coerceAtLeast(2.0f)
        val airFactor = ((-floatY / h).coerceIn(0f, 0.2f)) * 2.5f

        // Soft drop shadow anchored on ground, shrinking slightly on talking hops
        drawOval(
            color = (if (palette.isDark) Color.Black.copy(alpha = 0.45f) else Color(0xFF8C96AA).copy(alpha = 0.28f))
                .let { it.copy(alpha = (it.alpha * (1f - airFactor * 0.55f)).coerceIn(0.08f, 0.6f)) },
            topLeft = Offset(w * (0.24f + airFactor * 0.07f), h * 0.89f),
            size = Size(w * (0.52f - airFactor * 0.14f), h * 0.075f)
        )

        when (style) {
            MascotStyle.HOLLOW_BUG -> drawHollowBug(w, h, floatY, mood, ink, strokeW, palette.accent)
            MascotStyle.BABY_HORNET -> drawBabyHornet(w, h, floatY, mood, ink, strokeW)
            MascotStyle.CUSTOM_MASCOT -> drawCustomMascot(w, h, floatY, mood, customSpec, ink, strokeW)
            MascotStyle.MIKU_IDOL,
            MascotStyle.TETO_DRILL,
            MascotStyle.WAGURI_SWEET,
            MascotStyle.REM_MAID,
            MascotStyle.BEAKO_LIBRARY,
            MascotStyle.GALLERY_MASCOT -> Unit
        }
    }
}

private fun DrawScope.drawHollowBug(
    w: Float,
    h: Float,
    dy: Float,
    mood: BlazeMood,
    ink: Color,
    strokeW: Float,
    glowColor: Color
) {
    // Original Lastic companion: Lumen Beetle — smooth matte alabaster beetle carapace helmet,
    // curl-tipped luminous antennae, asymmetrical buttoned indigo capelet & diamond clasp pin.
    val shellTop = Color(0xFFFAF9F4)
    val shellShade = Color(0xFFE3E7F0)
    val wingShell = Color(0xFF3A4566)
    val capeIndigo = Color(0xFF283047)
    val capeTrim = Color(0xFF53638F)
    val claspGold = Color(0xFFFFC95C)

    // Soft floating bioluminescent motes
    drawCircle(
        color = glowColor.copy(alpha = 0.55f),
        radius = w * 0.030f,
        center = Offset(w * 0.14f, h * 0.34f - dy * 1.4f)
    )
    drawCircle(
        color = claspGold.copy(alpha = 0.65f),
        radius = w * 0.022f,
        center = Offset(w * 0.86f, h * 0.28f + dy * 1.2f)
    )

    // Tiny folded iridescent beetle wing-tips peeking behind cape
    rotate(-18f, Offset(w * 0.33f, h * 0.69f + dy)) {
        drawOval(wingShell, Offset(w * 0.20f, h * 0.60f + dy), Size(w * 0.14f, h * 0.20f))
        drawOval(ink, Offset(w * 0.20f, h * 0.60f + dy), Size(w * 0.14f, h * 0.20f), style = Stroke(strokeW * 0.85f))
    }
    rotate(18f, Offset(w * 0.67f, h * 0.69f + dy)) {
        drawOval(wingShell, Offset(w * 0.66f, h * 0.60f + dy), Size(w * 0.14f, h * 0.20f))
        drawOval(ink, Offset(w * 0.66f, h * 0.60f + dy), Size(w * 0.14f, h * 0.20f), style = Stroke(strokeW * 0.85f))
    }

    // Little rounded beetle boots
    drawRoundRect(
        color = ink,
        topLeft = Offset(w * 0.36f, h * 0.80f + dy * 0.5f),
        size = Size(w * 0.095f, h * 0.10f),
        cornerRadius = CornerRadius(w * 0.05f, w * 0.05f)
    )
    drawRoundRect(
        color = ink,
        topLeft = Offset(w * 0.545f, h * 0.80f + dy * 0.5f),
        size = Size(w * 0.095f, h * 0.10f),
        cornerRadius = CornerRadius(w * 0.05f, w * 0.05f)
    )

    // Asymmetrical woven traveler capelet (distinct diagonal overlap)
    val capePath = Path().apply {
        moveTo(w * 0.30f, h * 0.58f + dy)
        cubicTo(w * 0.23f, h * 0.66f + dy, w * 0.23f, h * 0.78f + dy, w * 0.29f, h * 0.83f + dy)
        quadraticTo(w * 0.48f, h * 0.87f + dy, w * 0.71f, h * 0.81f + dy)
        cubicTo(w * 0.77f, h * 0.76f + dy, w * 0.77f, h * 0.65f + dy, w * 0.70f, h * 0.58f + dy)
        close()
    }
    drawPath(capePath, color = capeIndigo)
    // Diagonal scarf wrap seam
    val scarfLapel = Path().apply {
        moveTo(w * 0.30f, h * 0.60f + dy)
        quadraticTo(w * 0.50f, h * 0.70f + dy, w * 0.70f, h * 0.60f + dy)
        lineTo(w * 0.66f, h * 0.69f + dy)
        quadraticTo(w * 0.49f, h * 0.76f + dy, w * 0.33f, h * 0.68f + dy)
        close()
    }
    drawPath(scarfLapel, color = capeTrim)
    drawPath(capePath, color = ink, style = Stroke(strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round))

    // Diamond lantern clasp pin on shoulder
    val pinCenterX = w * 0.58f
    val pinCenterY = h * 0.68f + dy
    val pin = Path().apply {
        moveTo(pinCenterX, pinCenterY - w * 0.045f)
        lineTo(pinCenterX + w * 0.038f, pinCenterY)
        lineTo(pinCenterX, pinCenterY + w * 0.045f)
        lineTo(pinCenterX - w * 0.038f, pinCenterY)
        close()
    }
    drawPath(pin, color = claspGold)
    drawPath(pin, color = ink, style = Stroke(strokeW * 0.65f, join = StrokeJoin.Round))

    // Curl-tipped bioluminescent antennae rising behind rounded beetle dome
    val leftAntenna = Path().apply {
        moveTo(w * 0.38f, h * 0.30f + dy)
        cubicTo(w * 0.31f, h * 0.15f + dy, w * 0.21f, h * 0.13f + dy, w * 0.19f, h * 0.20f + dy)
    }
    val rightAntenna = Path().apply {
        moveTo(w * 0.62f, h * 0.30f + dy)
        cubicTo(w * 0.69f, h * 0.15f + dy, w * 0.79f, h * 0.13f + dy, w * 0.81f, h * 0.20f + dy)
    }
    drawPath(leftAntenna, color = ink, style = Stroke(strokeW * 1.45f, cap = StrokeCap.Round))
    drawPath(rightAntenna, color = ink, style = Stroke(strokeW * 1.45f, cap = StrokeCap.Round))
    drawCircle(glowColor, radius = w * 0.044f, center = Offset(w * 0.19f, h * 0.20f + dy))
    drawCircle(ink, radius = w * 0.044f, center = Offset(w * 0.19f, h * 0.20f + dy), style = Stroke(strokeW * 0.75f))
    drawCircle(glowColor, radius = w * 0.044f, center = Offset(w * 0.81f, h * 0.20f + dy))
    drawCircle(ink, radius = w * 0.044f, center = Offset(w * 0.81f, h * 0.20f + dy), style = Stroke(strokeW * 0.75f))

    // Smooth dome-shaped beetle shell head with subtle brow crest (wholly original silhouette)
    val carapacePath = Path().apply {
        moveTo(w * 0.50f, h * 0.24f + dy)
        cubicTo(w * 0.73f, h * 0.24f + dy, w * 0.79f, h * 0.37f + dy, w * 0.76f, h * 0.51f + dy)
        cubicTo(w * 0.74f, h * 0.61f + dy, w * 0.62f, h * 0.64f + dy, w * 0.50f, h * 0.64f + dy)
        cubicTo(w * 0.38f, h * 0.64f + dy, w * 0.26f, h * 0.61f + dy, w * 0.24f, h * 0.51f + dy)
        cubicTo(w * 0.21f, h * 0.37f + dy, w * 0.27f, h * 0.24f + dy, w * 0.50f, h * 0.24f + dy)
        close()
    }
    drawPath(carapacePath, color = shellTop)
    // Lower shell rim shading
    drawOval(
        color = shellShade.copy(alpha = 0.7f),
        topLeft = Offset(w * 0.29f, h * 0.52f + dy),
        size = Size(w * 0.42f, h * 0.10f)
    )
    // Tiny center carapace seam notch at forehead
    drawLine(
        color = shellShade,
        start = Offset(w * 0.50f, h * 0.25f + dy),
        end = Offset(w * 0.50f, h * 0.35f + dy),
        strokeWidth = strokeW * 0.9f,
        cap = StrokeCap.Round
    )
    // Small glowing brow gem when proud
    if (mood == BlazeMood.PROUD) {
        drawCircle(glowColor, radius = w * 0.032f, center = Offset(w * 0.50f, h * 0.32f + dy))
    }
    drawPath(carapacePath, color = ink, style = Stroke(strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round))

    // Expressive beetle eyes + soft rosy sheen
    val lx = w * 0.385f
    val rx = w * 0.615f
    val ey = h * 0.46f + dy
    val rxEye = w * 0.068f
    val ryEye = h * 0.084f

    when (mood) {
        BlazeMood.PROUD -> {
            drawOval(ink, Offset(lx - rxEye, ey - ryEye), Size(rxEye * 2, ryEye * 2))
            drawOval(ink, Offset(rx - rxEye, ey - ryEye), Size(rxEye * 2, ryEye * 2))
            drawCircle(glowColor, radius = w * 0.025f, center = Offset(lx - rxEye * 0.25f, ey - ryEye * 0.32f))
            drawCircle(glowColor, radius = w * 0.025f, center = Offset(rx - rxEye * 0.25f, ey - ryEye * 0.32f))
        }
        BlazeMood.ANGRY -> {
            rotate(degrees = 15f, pivot = Offset(lx, ey)) {
                drawOval(ink, Offset(lx - rxEye, ey - ryEye * 0.8f), Size(rxEye * 2, ryEye * 1.6f))
            }
            rotate(degrees = -15f, pivot = Offset(rx, ey)) {
                drawOval(ink, Offset(rx - rxEye, ey - ryEye * 0.8f), Size(rxEye * 2, ryEye * 1.6f))
            }
            drawCircle(Color(0xFFFF7A2F), radius = w * 0.018f, center = Offset(lx, ey))
            drawCircle(Color(0xFFFF7A2F), radius = w * 0.018f, center = Offset(rx, ey))
        }
        BlazeMood.WORRIED -> {
            rotate(degrees = -12f, pivot = Offset(lx, ey)) {
                drawOval(ink, Offset(lx - rxEye * 0.9f, ey - ryEye * 0.9f), Size(rxEye * 1.8f, ryEye * 1.8f))
            }
            rotate(degrees = 12f, pivot = Offset(rx, ey)) {
                drawOval(ink, Offset(rx - rxEye * 0.9f, ey - ryEye * 0.9f), Size(rxEye * 1.8f, ryEye * 1.8f))
            }
            drawCircle(glowColor.copy(alpha = 0.8f), radius = w * 0.020f, center = Offset(lx - rxEye * 0.35f, ey + ryEye * 0.45f))
        }
        BlazeMood.CURIOUS -> {
            drawOval(ink, Offset(lx - rxEye * 0.92f, ey - ryEye * 0.92f), Size(rxEye * 1.84f, ryEye * 1.84f))
            drawOval(ink, Offset(rx - rxEye * 1.08f, ey - ryEye * 1.08f), Size(rxEye * 2.16f, ryEye * 2.16f))
            drawCircle(Color.White, radius = w * 0.020f, center = Offset(rx - rxEye * 0.25f, ey - ryEye * 0.35f))
            drawCircle(Color.White, radius = w * 0.015f, center = Offset(lx - rxEye * 0.20f, ey - ryEye * 0.30f))
        }
        BlazeMood.HAPPY -> {
            drawOval(ink, Offset(lx - rxEye, ey - ryEye), Size(rxEye * 2, ryEye * 2))
            drawOval(ink, Offset(rx - rxEye, ey - ryEye), Size(rxEye * 2, ryEye * 2))
            drawCircle(Color.White, radius = w * 0.022f, center = Offset(lx - rxEye * 0.26f, ey - ryEye * 0.35f))
            drawCircle(Color.White, radius = w * 0.022f, center = Offset(rx - rxEye * 0.26f, ey - ryEye * 0.35f))
            drawOval(Color(0xFFF3A7B8).copy(alpha = 0.58f), Offset(w * 0.27f, h * 0.535f + dy), Size(w * 0.075f, h * 0.036f))
            drawOval(Color(0xFFF3A7B8).copy(alpha = 0.58f), Offset(w * 0.655f, h * 0.535f + dy), Size(w * 0.075f, h * 0.036f))
        }
    }
}

private fun DrawScope.drawBabyHornet(
    w: Float,
    h: Float,
    dy: Float,
    mood: BlazeMood,
    ink: Color,
    strokeW: Float
) {
    // Original chibi Crimson Needle: pointed silk mask, scalloped crimson cloak & silver pin.
    val ivory = Color(0xFFFFFCF7)
    val ivoryShade = Color(0xFFEBDFDA)
    val crimson = Color(0xFFD93B4E)
    val crimsonDark = Color(0xFFA82436)
    val needleSilver = Color(0xFFDCE3EE)

    // Mini silk-thread needle strapped behind back
    drawLine(
        color = ink,
        start = Offset(w * 0.16f, h * 0.80f + dy),
        end = Offset(w * 0.85f, h * 0.53f + dy),
        strokeWidth = strokeW * 2.1f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = needleSilver,
        start = Offset(w * 0.17f, h * 0.795f + dy),
        end = Offset(w * 0.84f, h * 0.535f + dy),
        strokeWidth = strokeW * 1.1f,
        cap = StrokeCap.Round
    )
    // Tiny needle ring eye at top-right
    drawCircle(
        color = needleSilver,
        radius = w * 0.042f,
        center = Offset(w * 0.85f, h * 0.53f + dy)
    )
    drawCircle(
        color = ink,
        radius = w * 0.042f,
        center = Offset(w * 0.85f, h * 0.53f + dy),
        style = Stroke(strokeW * 0.8f)
    )

    // Tiny nimble legs poking below crimson dress
    drawRoundRect(
        color = ink,
        topLeft = Offset(w * 0.39f, h * 0.81f + dy * 0.5f),
        size = Size(w * 0.065f, h * 0.095f),
        cornerRadius = CornerRadius(w * 0.03f, w * 0.03f)
    )
    drawRoundRect(
        color = ink,
        topLeft = Offset(w * 0.545f, h * 0.81f + dy * 0.5f),
        size = Size(w * 0.065f, h * 0.095f),
        cornerRadius = CornerRadius(w * 0.03f, w * 0.03f)
    )

    // Flared bright crimson scalloped cloak
    val cloak = Path().apply {
        moveTo(w * 0.35f, h * 0.58f + dy)
        cubicTo(w * 0.25f, h * 0.67f + dy, w * 0.21f, h * 0.78f + dy, w * 0.25f, h * 0.84f + dy)
        lineTo(w * 0.36f, h * 0.80f + dy)
        lineTo(w * 0.50f, h * 0.85f + dy)
        lineTo(w * 0.64f, h * 0.80f + dy)
        lineTo(w * 0.75f, h * 0.84f + dy)
        cubicTo(w * 0.79f, h * 0.78f + dy, w * 0.75f, h * 0.67f + dy, w * 0.65f, h * 0.58f + dy)
        close()
    }
    drawPath(cloak, color = crimson)
    // Cloak inner fold line
    drawLine(
        color = crimsonDark,
        start = Offset(w * 0.44f, h * 0.63f + dy),
        end = Offset(w * 0.39f, h * 0.81f + dy),
        strokeWidth = strokeW * 0.75f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = crimsonDark,
        start = Offset(w * 0.56f, h * 0.63f + dy),
        end = Offset(w * 0.61f, h * 0.81f + dy),
        strokeWidth = strokeW * 0.75f,
        cap = StrokeCap.Round
    )
    drawPath(cloak, color = ink, style = Stroke(strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round))

    // Cute chibi crescent-horned pointed ivory mask
    val mask = Path().apply {
        moveTo(w * 0.31f, h * 0.11f + dy)
        // Left sweeping horn curve to rounded baby cheek
        cubicTo(w * 0.24f, h * 0.23f + dy, w * 0.24f, h * 0.37f + dy, w * 0.26f, h * 0.44f + dy)
        cubicTo(w * 0.23f, h * 0.56f + dy, w * 0.34f, h * 0.64f + dy, w * 0.50f, h * 0.64f + dy)
        cubicTo(w * 0.66f, h * 0.64f + dy, w * 0.77f, h * 0.56f + dy, w * 0.74f, h * 0.44f + dy)
        // Right cheek up to sweeping tapered tip
        cubicTo(w * 0.76f, h * 0.37f + dy, w * 0.76f, h * 0.23f + dy, w * 0.69f, h * 0.11f + dy)
        // Narrow inward U-crown between baby hornet's two pointed horns
        cubicTo(w * 0.63f, h * 0.22f + dy, w * 0.57f, h * 0.30f + dy, w * 0.50f, h * 0.30f + dy)
        cubicTo(w * 0.43f, h * 0.30f + dy, w * 0.37f, h * 0.22f + dy, w * 0.31f, h * 0.11f + dy)
        close()
    }
    drawPath(mask, color = ivory)
    drawOval(
        color = ivoryShade.copy(alpha = 0.6f),
        topLeft = Offset(w * 0.33f, h * 0.54f + dy),
        size = Size(w * 0.34f, h * 0.085f)
    )
    drawPath(mask, color = ink, style = Stroke(strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round))

    // Expressive angled almond eyes
    val lx = w * 0.39f
    val rx = w * 0.61f
    val ey = h * 0.48f + dy
    val rxEye = w * 0.068f
    val ryEye = h * 0.088f

    when (mood) {
        BlazeMood.PROUD -> {
            rotate(degrees = 8f, pivot = Offset(lx, ey)) {
                drawOval(ink, Offset(lx - rxEye, ey - ryEye), Size(rxEye * 2, ryEye * 2))
            }
            rotate(degrees = -8f, pivot = Offset(rx, ey)) {
                drawOval(ink, Offset(rx - rxEye, ey - ryEye), Size(rxEye * 2, ryEye * 2))
            }
            drawCircle(crimson, radius = w * 0.022f, center = Offset(lx - rxEye * 0.25f, ey - ryEye * 0.32f))
            drawCircle(crimson, radius = w * 0.022f, center = Offset(rx - rxEye * 0.25f, ey - ryEye * 0.32f))
        }
        BlazeMood.ANGRY -> {
            rotate(degrees = 20f, pivot = Offset(lx, ey)) {
                drawOval(ink, Offset(lx - rxEye, ey - ryEye * 0.78f), Size(rxEye * 2, ryEye * 1.56f))
            }
            rotate(degrees = -20f, pivot = Offset(rx, ey)) {
                drawOval(ink, Offset(rx - rxEye, ey - ryEye * 0.78f), Size(rxEye * 2, ryEye * 1.56f))
            }
        }
        BlazeMood.WORRIED -> {
            rotate(degrees = -12f, pivot = Offset(lx, ey)) {
                drawOval(ink, Offset(lx - rxEye * 0.88f, ey - ryEye * 0.88f), Size(rxEye * 1.76f, ryEye * 1.76f))
            }
            rotate(degrees = 12f, pivot = Offset(rx, ey)) {
                drawOval(ink, Offset(rx - rxEye * 0.88f, ey - ryEye * 0.88f), Size(rxEye * 1.76f, ryEye * 1.76f))
            }
            drawCircle(Color.White, radius = w * 0.018f, center = Offset(lx - rxEye * 0.3f, ey + ryEye * 0.35f))
        }
        BlazeMood.CURIOUS -> {
            rotate(degrees = 8f, pivot = Offset(lx, ey)) {
                drawOval(ink, Offset(lx - rxEye * 0.9f, ey - ryEye * 0.9f), Size(rxEye * 1.8f, ryEye * 1.8f))
            }
            rotate(degrees = -8f, pivot = Offset(rx, ey)) {
                drawOval(ink, Offset(rx - rxEye * 1.06f, ey - ryEye * 1.06f), Size(rxEye * 2.12f, ryEye * 2.12f))
            }
            drawCircle(Color.White, radius = w * 0.018f, center = Offset(rx - rxEye * 0.2f, ey - ryEye * 0.35f))
        }
        BlazeMood.HAPPY -> {
            rotate(degrees = 9f, pivot = Offset(lx, ey)) {
                drawOval(ink, Offset(lx - rxEye, ey - ryEye), Size(rxEye * 2, ryEye * 2))
            }
            rotate(degrees = -9f, pivot = Offset(rx, ey)) {
                drawOval(ink, Offset(rx - rxEye, ey - ryEye), Size(rxEye * 2, ryEye * 2))
            }
            drawCircle(Color.White, radius = w * 0.020f, center = Offset(lx - rxEye * 0.22f, ey - ryEye * 0.35f))
            drawCircle(Color.White, radius = w * 0.020f, center = Offset(rx - rxEye * 0.22f, ey - ryEye * 0.35f))
            drawOval(Color(0xFFFFA5B8).copy(alpha = 0.65f), Offset(w * 0.28f, h * 0.55f + dy), Size(w * 0.07f, h * 0.034f))
            drawOval(Color(0xFFFFA5B8).copy(alpha = 0.65f), Offset(w * 0.65f, h * 0.55f + dy), Size(w * 0.07f, h * 0.034f))
        }
    }
}

private fun DrawScope.drawCustomMascot(
    w: Float,
    h: Float,
    dy: Float,
    mood: BlazeMood,
    spec: CustomMascotSpec,
    ink: Color,
    strokeW: Float
) {
    val shell = Color(spec.shellColorHex)
    val cloak = Color(spec.cloakColorHex)
    val accent = Color(spec.accentColorHex)

    // Optional back twin pigtails
    if (spec.accessory == CustomAccessory.TWIN_PIGTAILS) {
        drawOval(accent, Offset(w * 0.10f, h * 0.34f + dy), Size(w * 0.14f, h * 0.38f))
        drawOval(ink, Offset(w * 0.10f, h * 0.34f + dy), Size(w * 0.14f, h * 0.38f), style = Stroke(strokeW))
        drawOval(accent, Offset(w * 0.76f, h * 0.34f + dy), Size(w * 0.14f, h * 0.38f))
        drawOval(ink, Offset(w * 0.76f, h * 0.34f + dy), Size(w * 0.14f, h * 0.38f), style = Stroke(strokeW))
    }

    // Body / Cloak
    val bodyRect = Offset(w * 0.32f, h * 0.60f + dy)
    drawRoundRect(cloak, bodyRect, Size(w * 0.36f, h * 0.27f), CornerRadius(w * 0.14f, w * 0.14f))
    drawRoundRect(ink, bodyRect, Size(w * 0.36f, h * 0.27f), CornerRadius(w * 0.14f, w * 0.14f), style = Stroke(strokeW))

    // Head base
    if (spec.accessory == CustomAccessory.HORNET_HORNS) {
        val hornMask = Path().apply {
            moveTo(w * 0.30f, h * 0.13f + dy)
            cubicTo(w * 0.24f, h * 0.24f + dy, w * 0.24f, h * 0.37f + dy, w * 0.26f, h * 0.44f + dy)
            cubicTo(w * 0.23f, h * 0.56f + dy, w * 0.34f, h * 0.64f + dy, w * 0.50f, h * 0.64f + dy)
            cubicTo(w * 0.66f, h * 0.64f + dy, w * 0.77f, h * 0.56f + dy, w * 0.74f, h * 0.44f + dy)
            cubicTo(w * 0.76f, h * 0.37f + dy, w * 0.76f, h * 0.24f + dy, w * 0.70f, h * 0.13f + dy)
            cubicTo(w * 0.64f, h * 0.23f + dy, w * 0.57f, h * 0.30f + dy, w * 0.50f, h * 0.30f + dy)
            cubicTo(w * 0.43f, h * 0.30f + dy, w * 0.36f, h * 0.23f + dy, w * 0.30f, h * 0.13f + dy)
            close()
        }
        drawPath(hornMask, color = shell)
        drawPath(hornMask, color = ink, style = Stroke(strokeW, join = StrokeJoin.Round))
    } else if (spec.baseShape == CustomBaseShape.HOLLOW_BUG || spec.accessory == CustomAccessory.VESSEL_HORNS) {
        val lAnt = Path().apply {
            moveTo(w * 0.38f, h * 0.30f + dy)
            cubicTo(w * 0.31f, h * 0.15f + dy, w * 0.21f, h * 0.14f + dy, w * 0.20f, h * 0.21f + dy)
        }
        val rAnt = Path().apply {
            moveTo(w * 0.62f, h * 0.30f + dy)
            cubicTo(w * 0.69f, h * 0.15f + dy, w * 0.79f, h * 0.14f + dy, w * 0.80f, h * 0.21f + dy)
        }
        drawPath(lAnt, color = ink, style = Stroke(strokeW * 1.3f, cap = StrokeCap.Round))
        drawPath(rAnt, color = ink, style = Stroke(strokeW * 1.3f, cap = StrokeCap.Round))
        drawCircle(accent, radius = w * 0.042f, center = Offset(w * 0.20f, h * 0.21f + dy))
        drawCircle(ink, radius = w * 0.042f, center = Offset(w * 0.20f, h * 0.21f + dy), style = Stroke(strokeW * 0.7f))
        drawCircle(accent, radius = w * 0.042f, center = Offset(w * 0.80f, h * 0.21f + dy))
        drawCircle(ink, radius = w * 0.042f, center = Offset(w * 0.80f, h * 0.21f + dy), style = Stroke(strokeW * 0.7f))
        drawOval(shell, Offset(w * 0.23f, h * 0.26f + dy), Size(w * 0.54f, h * 0.39f))
        drawOval(ink, Offset(w * 0.23f, h * 0.26f + dy), Size(w * 0.54f, h * 0.39f), style = Stroke(strokeW))
    } else {
        if (spec.baseShape == CustomBaseShape.FLOPPY_BUNNY) {
            drawOval(shell, Offset(w * 0.29f, h * 0.08f + dy), Size(w * 0.14f, h * 0.28f))
            drawOval(ink, Offset(w * 0.29f, h * 0.08f + dy), Size(w * 0.14f, h * 0.28f), style = Stroke(strokeW))
            drawOval(shell, Offset(w * 0.57f, h * 0.08f + dy), Size(w * 0.14f, h * 0.28f))
            drawOval(ink, Offset(w * 0.57f, h * 0.08f + dy), Size(w * 0.14f, h * 0.28f), style = Stroke(strokeW))
        } else if (spec.baseShape == CustomBaseShape.CHUBBY_KITTY || spec.accessory == CustomAccessory.CAT_EARS) {
            val lEar = Path().apply {
                moveTo(w * 0.25f, h * 0.37f + dy)
                lineTo(w * 0.23f, h * 0.16f + dy)
                lineTo(w * 0.41f, h * 0.28f + dy)
                close()
            }
            val rEar = Path().apply {
                moveTo(w * 0.75f, h * 0.37f + dy)
                lineTo(w * 0.77f, h * 0.16f + dy)
                lineTo(w * 0.59f, h * 0.28f + dy)
                close()
            }
            drawPath(lEar, color = shell)
            drawPath(lEar, color = ink, style = Stroke(strokeW, join = StrokeJoin.Round))
            drawPath(rEar, color = shell)
            drawPath(rEar, color = ink, style = Stroke(strokeW, join = StrokeJoin.Round))
        }
        drawOval(shell, Offset(w * 0.23f, h * 0.27f + dy), Size(w * 0.54f, h * 0.38f))
        drawOval(ink, Offset(w * 0.23f, h * 0.27f + dy), Size(w * 0.54f, h * 0.38f), style = Stroke(strokeW))
    }

    // Extra head accessory overlays
    when (spec.accessory) {
        CustomAccessory.BLACK_HEADBAND -> {
            drawArc(
                color = accent,
                startAngle = 205f,
                sweepAngle = 130f,
                useCenter = false,
                topLeft = Offset(w * 0.24f, h * 0.18f + dy),
                size = Size(w * 0.52f, h * 0.24f),
                style = Stroke(width = w * 0.045f, cap = StrokeCap.Round)
            )
        }
        CustomAccessory.TINY_CROWN -> {
            val crown = Path().apply {
                moveTo(w * 0.38f, h * 0.27f + dy)
                lineTo(w * 0.36f, h * 0.15f + dy)
                lineTo(w * 0.44f, h * 0.21f + dy)
                lineTo(w * 0.50f, h * 0.13f + dy)
                lineTo(w * 0.56f, h * 0.21f + dy)
                lineTo(w * 0.64f, h * 0.15f + dy)
                lineTo(w * 0.62f, h * 0.27f + dy)
                close()
            }
            drawPath(crown, color = Color(0xFFFFD354))
            drawPath(crown, color = ink, style = Stroke(strokeW * 0.8f, join = StrokeJoin.Round))
        }
        CustomAccessory.FLOWER_SPROUT -> {
            drawCircle(Color(0xFF47B385), radius = w * 0.045f, center = Offset(w * 0.50f, h * 0.19f + dy))
            drawCircle(accent, radius = w * 0.032f, center = Offset(w * 0.54f, h * 0.21f + dy))
        }
        else -> Unit
    }

    // Eyes
    when (spec.eyeStyle) {
        CustomEyeStyle.HOLLOW_VOID -> {
            drawOval(ink, Offset(w * 0.315f, h * 0.36f + dy), Size(w * 0.135f, h * 0.175f))
            drawOval(ink, Offset(w * 0.55f, h * 0.36f + dy), Size(w * 0.135f, h * 0.175f))
        }
        CustomEyeStyle.SPARKLE_ANIME -> {
            drawChibiFace(w, h, dy, mood, ink, strokeW, blush = accent.copy(alpha = 0.45f), eyeColor = accent, sparkles = true)
        }
        CustomEyeStyle.SLEEPY_COZY -> {
            drawArc(ink, 190f, 160f, false, Offset(w * 0.33f, h * 0.43f + dy), Size(w * 0.11f, h * 0.07f), style = Stroke(strokeW, cap = StrokeCap.Round))
            drawArc(ink, 190f, 160f, false, Offset(w * 0.56f, h * 0.43f + dy), Size(w * 0.11f, h * 0.07f), style = Stroke(strokeW, cap = StrokeCap.Round))
        }
        CustomEyeStyle.STAR_EYES -> {
            drawCircle(accent, radius = w * 0.068f, center = Offset(w * 0.385f, h * 0.45f + dy))
            drawCircle(accent, radius = w * 0.068f, center = Offset(w * 0.615f, h * 0.45f + dy))
            drawCircle(Color.White, radius = w * 0.026f, center = Offset(w * 0.385f, h * 0.45f + dy))
            drawCircle(Color.White, radius = w * 0.026f, center = Offset(w * 0.615f, h * 0.45f + dy))
        }
    }
}

private fun DrawScope.drawChibiFace(
    w: Float,
    h: Float,
    dy: Float,
    mood: BlazeMood,
    ink: Color,
    strokeW: Float,
    blush: Color,
    eyeColor: Color,
    catMouth: Boolean = false,
    sparkles: Boolean = false
) {
    // Rosy cheeks
    drawOval(blush.copy(alpha = 0.65f), Offset(w * 0.28f, h * 0.50f + dy), Size(w * 0.09f, h * 0.045f))
    drawOval(blush.copy(alpha = 0.65f), Offset(w * 0.63f, h * 0.50f + dy), Size(w * 0.09f, h * 0.045f))

    val lx = w * 0.39f
    val rx = w * 0.61f
    val ey = h * 0.45f + dy
    val r = w * 0.056f

    if (mood == BlazeMood.PROUD) {
        drawArc(ink, 195f, 150f, false, Offset(lx - r, ey - r * 0.5f), Size(r * 2, r * 1.4f), style = Stroke(strokeW, cap = StrokeCap.Round))
        drawArc(ink, 195f, 150f, false, Offset(rx - r, ey - r * 0.5f), Size(r * 2, r * 1.4f), style = Stroke(strokeW, cap = StrokeCap.Round))
    } else {
        drawCircle(eyeColor, radius = r, center = Offset(lx, ey))
        drawCircle(eyeColor, radius = r, center = Offset(rx, ey))
        drawCircle(Color.White, radius = r * 0.36f, center = Offset(lx - r * 0.28f, ey - r * 0.30f))
        drawCircle(Color.White, radius = r * 0.36f, center = Offset(rx - r * 0.28f, ey - r * 0.30f))
        if (sparkles) {
            drawCircle(Color.White, radius = r * 0.16f, center = Offset(lx + r * 0.32f, ey + r * 0.30f))
            drawCircle(Color.White, radius = r * 0.16f, center = Offset(rx + r * 0.32f, ey + r * 0.30f))
        }
    }

    if (mood == BlazeMood.ANGRY) {
        drawLine(ink, Offset(w * 0.31f, h * 0.36f + dy), Offset(w * 0.45f, h * 0.40f + dy), strokeW, StrokeCap.Round)
        drawLine(ink, Offset(w * 0.69f, h * 0.36f + dy), Offset(w * 0.55f, h * 0.40f + dy), strokeW, StrokeCap.Round)
    }

    // Sweet small mouth
    val mStroke = (strokeW * 0.85f).coerceAtLeast(1.8f)
    when {
        mood == BlazeMood.WORRIED || mood == BlazeMood.ANGRY -> {
            val p = Path().apply {
                moveTo(w * 0.45f, h * 0.56f + dy)
                quadraticTo(w * 0.50f, h * 0.525f + dy, w * 0.55f, h * 0.56f + dy)
            }
            drawPath(p, color = ink, style = Stroke(mStroke, cap = StrokeCap.Round))
        }
        catMouth -> {
            val p = Path().apply {
                moveTo(w * 0.44f, h * 0.535f + dy)
                quadraticTo(w * 0.47f, h * 0.57f + dy, w * 0.50f, h * 0.535f + dy)
                quadraticTo(w * 0.53f, h * 0.57f + dy, w * 0.56f, h * 0.535f + dy)
            }
            drawPath(p, color = ink, style = Stroke(mStroke, cap = StrokeCap.Round))
        }
        else -> {
            val p = Path().apply {
                moveTo(w * 0.45f, h * 0.535f + dy)
                quadraticTo(w * 0.50f, h * 0.585f + dy, w * 0.55f, h * 0.535f + dy)
            }
            drawPath(p, color = ink, style = Stroke(mStroke, cap = StrokeCap.Round))
        }
    }
}

@Composable
fun LasticLogoBadge(
    logoStyle: AppLogoStyle,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    customLogoOverride: CustomLogoSpec? = null,
    galleryLogoPathOverride: String? = null,
    galleryLogoRevOverride: Int? = null
) {
    val localStyle = LocalLasticStyle.current
    val palette = LocalLasticPalette.current
    val effectiveCustomLogo = customLogoOverride ?: localStyle.customLogoSpec

    if (logoStyle == AppLogoStyle.CUSTOM_GALLERY_LOGO) {
        val gPath = galleryLogoPathOverride ?: localStyle.galleryLogoPath
        val gRev = galleryLogoRevOverride ?: localStyle.galleryLogoRevision
        val bmp = remember(gPath, gRev) {
            GalleryImageStorage.loadBitmap(gPath, gRev, isLogo = true)
        }
        val corner = size * 0.28f
        Surface(
            modifier = modifier
                .size(size)
                .semantics { contentDescription = "Lastic custom gallery logo" },
            shape = RoundedCornerShape(corner),
            color = palette.accentSoft,
            border = BorderStroke(1.5.dp, palette.heading)
        ) {
            if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "Custom gallery app logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(corner))
                )
            } else {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Icon(
                        imageVector = Icons.Filled.PhotoLibrary,
                        contentDescription = "Pick Gallery Logo",
                        tint = palette.accent,
                        modifier = Modifier.size(size * 0.56f)
                    )
                }
            }
        }
        return
    }

    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "Lastic logo: ${logoStyle.title}" }
    ) {
        val w = this.size.width
        val h = this.size.height
        val radius = w * 0.28f

        when (logoStyle) {
            AppLogoStyle.HOLLOW_CREST -> {
                drawRoundRect(Color(0xFF171B29), cornerRadius = CornerRadius(radius, radius))
                drawCircle(Color(0xFF67D6E6).copy(alpha = 0.24f), radius = w * 0.36f, center = Offset(w * 0.5f, h * 0.52f))
                val antL = Path().apply {
                    moveTo(w * 0.39f, h * 0.36f)
                    cubicTo(w * 0.32f, h * 0.20f, w * 0.22f, h * 0.18f, w * 0.21f, h * 0.25f)
                }
                val antR = Path().apply {
                    moveTo(w * 0.61f, h * 0.36f)
                    cubicTo(w * 0.68f, h * 0.20f, w * 0.78f, h * 0.18f, w * 0.79f, h * 0.25f)
                }
                drawPath(antL, color = Color(0xFFF7F8FC), style = Stroke(w * 0.06f, cap = StrokeCap.Round))
                drawPath(antR, color = Color(0xFFF7F8FC), style = Stroke(w * 0.06f, cap = StrokeCap.Round))
                drawCircle(Color(0xFF67D6E6), w * 0.065f, Offset(w * 0.21f, h * 0.25f))
                drawCircle(Color(0xFF67D6E6), w * 0.065f, Offset(w * 0.79f, h * 0.25f))
                drawOval(Color(0xFFF7F8FC), Offset(w * 0.23f, h * 0.33f), Size(w * 0.54f, h * 0.44f))
                drawOval(Color(0xFF141722), Offset(w * 0.34f, h * 0.48f), Size(w * 0.12f, h * 0.16f))
                drawOval(Color(0xFF141722), Offset(w * 0.54f, h * 0.48f), Size(w * 0.12f, h * 0.16f))
            }

            AppLogoStyle.CUTE_PAW -> {
                drawRoundRect(Color(0xFFFFF1EC), cornerRadius = CornerRadius(radius, radius))
                drawRoundRect(Color(0xFF282026), cornerRadius = CornerRadius(radius, radius), style = Stroke(w * 0.05f))
                val pad = Color(0xFFFF869E)
                drawOval(pad, Offset(w * 0.28f, h * 0.48f), Size(w * 0.44f, h * 0.32f))
                drawCircle(pad, w * 0.09f, Offset(w * 0.27f, h * 0.36f))
                drawCircle(pad, w * 0.09f, Offset(w * 0.50f, h * 0.28f))
                drawCircle(pad, w * 0.09f, Offset(w * 0.73f, h * 0.36f))
            }

            AppLogoStyle.CYAN_NOTE -> {
                drawRoundRect(Color(0xFF132F38), cornerRadius = CornerRadius(radius, radius))
                val cyan = Color(0xFF4BF0F5)
                drawCircle(cyan, w * 0.12f, Offset(w * 0.36f, h * 0.68f))
                drawCircle(cyan, w * 0.12f, Offset(w * 0.66f, h * 0.62f))
                drawLine(cyan, Offset(w * 0.44f, h * 0.66f), Offset(w * 0.44f, h * 0.28f), w * 0.09f, StrokeCap.Round)
                drawLine(cyan, Offset(w * 0.74f, h * 0.60f), Offset(w * 0.74f, h * 0.22f), w * 0.09f, StrokeCap.Round)
                drawLine(cyan, Offset(w * 0.44f, h * 0.28f), Offset(w * 0.74f, h * 0.22f), w * 0.11f, StrokeCap.Round)
            }

            AppLogoStyle.SAKURA_RIBBON -> {
                drawRoundRect(Color(0xFFFFEDF2), cornerRadius = CornerRadius(radius, radius))
                drawRoundRect(Color(0xFFE05780), cornerRadius = CornerRadius(radius, radius), style = Stroke(w * 0.05f))
                val petal = Color(0xFFFF88AE)
                for (deg in listOf(0f, 72f, 144f, 216f, 288f)) {
                    rotate(deg, Offset(w * 0.5f, h * 0.5f)) {
                        drawOval(petal, Offset(w * 0.41f, h * 0.16f), Size(w * 0.18f, h * 0.26f))
                    }
                }
                drawCircle(Color(0xFFFFDF73), w * 0.11f, Offset(w * 0.5f, h * 0.5f))
            }

            AppLogoStyle.KNIGHT_SEAL -> {
                drawRoundRect(Color(0xFF0D1420), cornerRadius = CornerRadius(radius, radius))
                drawCircle(Color(0xFF56CCE0), w * 0.34f, Offset(w * 0.5f, h * 0.5f), style = Stroke(w * 0.07f))
                drawCircle(Color(0xFFB7F4FC), w * 0.16f, Offset(w * 0.5f, h * 0.5f))
            }

            AppLogoStyle.STEALTH_NOTES -> {
                drawRoundRect(Color(0xFFF2F3F7), cornerRadius = CornerRadius(radius, radius))
                drawRoundRect(Color(0xFF2B3142), cornerRadius = CornerRadius(radius, radius), style = Stroke(w * 0.05f))
                drawLine(Color(0xFF2B3142), Offset(w * 0.28f, h * 0.34f), Offset(w * 0.72f, h * 0.34f), w * 0.07f, StrokeCap.Round)
                drawLine(Color(0xFF2B3142), Offset(w * 0.28f, h * 0.52f), Offset(w * 0.72f, h * 0.52f), w * 0.07f, StrokeCap.Round)
                drawLine(Color(0xFF2B3142), Offset(w * 0.28f, h * 0.70f), Offset(w * 0.56f, h * 0.70f), w * 0.07f, StrokeCap.Round)
            }

            AppLogoStyle.CALCULATOR_STEALTH -> {
                drawRoundRect(Color(0xFF1E222D), cornerRadius = CornerRadius(radius, radius))
                drawRoundRect(Color(0xFF9DE6C7), Offset(w * 0.20f, h * 0.18f), Size(w * 0.60f, h * 0.20f), CornerRadius(w * 0.06f, w * 0.06f))
                val keyColor = Color(0xFF475066)
                for (r in 0..2) {
                    for (c in 0..2) {
                        val isEq = (r == 2 && c == 2)
                        drawRoundRect(
                            color = if (isEq) Color(0xFFFF7A2F) else keyColor,
                            topLeft = Offset(w * (0.20f + c * 0.22f), h * (0.44f + r * 0.145f)),
                            size = Size(w * 0.16f, h * 0.11f),
                            cornerRadius = CornerRadius(w * 0.03f, w * 0.03f)
                        )
                    }
                }
            }

            AppLogoStyle.HORNET_MASK -> {
                drawRoundRect(Color(0xFF28121B), cornerRadius = CornerRadius(radius, radius))
                val maskPath = Path().apply {
                    moveTo(w * 0.25f, h * 0.22f)
                    quadraticTo(w * 0.34f, h * 0.45f, w * 0.28f, h * 0.72f)
                    quadraticTo(w * 0.50f, h * 0.86f, w * 0.72f, h * 0.72f)
                    quadraticTo(w * 0.66f, h * 0.45f, w * 0.75f, h * 0.22f)
                    quadraticTo(w * 0.58f, h * 0.40f, w * 0.50f, h * 0.42f)
                    quadraticTo(w * 0.42f, h * 0.40f, w * 0.25f, h * 0.22f)
                    close()
                }
                drawPath(maskPath, color = Color(0xFFFAF6F8))
                drawOval(Color(0xFF141722), Offset(w * 0.35f, h * 0.54f), Size(w * 0.11f, h * 0.13f))
                drawOval(Color(0xFF141722), Offset(w * 0.54f, h * 0.54f), Size(w * 0.11f, h * 0.13f))
                drawCircle(Color(0xFFE84F82), w * 0.08f, Offset(w * 0.50f, h * 0.80f))
            }

            AppLogoStyle.CUSTOM_LOGO -> {
                val bg = Color(effectiveCustomLogo.bgHex)
                val fg = Color(effectiveCustomLogo.iconHex)
                drawRoundRect(bg, cornerRadius = CornerRadius(radius, radius))
                drawRoundRect(fg.copy(alpha = 0.35f), cornerRadius = CornerRadius(radius, radius), style = Stroke(w * 0.05f))
                when (effectiveCustomLogo.emblem) {
                    CustomLogoEmblem.GEM -> {
                        val diamond = Path().apply {
                            moveTo(w * 0.50f, h * 0.20f)
                            lineTo(w * 0.76f, h * 0.50f)
                            lineTo(w * 0.50f, h * 0.80f)
                            lineTo(w * 0.24f, h * 0.50f)
                            close()
                        }
                        drawPath(diamond, color = fg)
                    }
                    CustomLogoEmblem.STAR -> {
                        drawOval(fg, Offset(w * 0.26f, h * 0.41f), Size(w * 0.48f, h * 0.18f))
                        drawOval(fg, Offset(w * 0.41f, h * 0.24f), Size(w * 0.18f, h * 0.52f))
                        drawCircle(Color.White.copy(alpha = 0.75f), w * 0.08f, Offset(w * 0.50f, h * 0.50f))
                    }
                    CustomLogoEmblem.HEART -> {
                        drawCircle(fg, w * 0.16f, Offset(w * 0.38f, h * 0.40f))
                        drawCircle(fg, w * 0.16f, Offset(w * 0.62f, h * 0.40f))
                        val tip = Path().apply {
                            moveTo(w * 0.23f, h * 0.46f)
                            lineTo(w * 0.50f, h * 0.78f)
                            lineTo(w * 0.77f, h * 0.46f)
                            close()
                        }
                        drawPath(tip, color = fg)
                    }
                    CustomLogoEmblem.BOLT -> {
                        val bolt = Path().apply {
                            moveTo(w * 0.56f, h * 0.18f)
                            lineTo(w * 0.32f, h * 0.54f)
                            lineTo(w * 0.49f, h * 0.54f)
                            lineTo(w * 0.43f, h * 0.82f)
                            lineTo(w * 0.68f, h * 0.45f)
                            lineTo(w * 0.51f, h * 0.45f)
                            close()
                        }
                        drawPath(bolt, color = fg)
                    }
                    CustomLogoEmblem.CROWN -> {
                        val crown = Path().apply {
                            moveTo(w * 0.24f, h * 0.68f)
                            lineTo(w * 0.22f, h * 0.34f)
                            lineTo(w * 0.38f, h * 0.50f)
                            lineTo(w * 0.50f, h * 0.28f)
                            lineTo(w * 0.62f, h * 0.50f)
                            lineTo(w * 0.78f, h * 0.34f)
                            lineTo(w * 0.76f, h * 0.68f)
                            close()
                        }
                        drawPath(crown, color = fg)
                    }
                }
            }

            AppLogoStyle.CUSTOM_GALLERY_LOGO -> Unit
        }
    }
}

fun renderLogoBitmap(
    logoStyle: AppLogoStyle,
    sizePx: Int = 192,
    customLogoSpec: CustomLogoSpec = CustomLogoSpec(),
    galleryLogoPath: String? = null,
    galleryLogoRevision: Int = 0
): Bitmap {
    val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bmp)
    val w = sizePx.toFloat()
    val r = w * 0.26f
    val p = Paint(Paint.ANTI_ALIAS_FLAG)

    if (logoStyle == AppLogoStyle.CUSTOM_GALLERY_LOGO) {
        val loaded = GalleryImageStorage.loadBitmap(galleryLogoPath, galleryLogoRevision, isLogo = true)
        if (loaded != null) {
            val clip = AndroidPath().apply {
                addRoundRect(RectF(0f, 0f, w, w), r, r, AndroidPath.Direction.CW)
            }
            canvas.save()
            canvas.clipPath(clip)
            canvas.drawBitmap(loaded, Rect(0, 0, loaded.width, loaded.height), RectF(0f, 0f, w, w), p)
            canvas.restore()
            return bmp
        }
    }

    val (bg, fg, accent) = when (logoStyle) {
        AppLogoStyle.HOLLOW_CREST -> Triple(0xFF171B29.toInt(), 0xFFF7F8FC.toInt(), 0xFF67D6E6.toInt())
        AppLogoStyle.CUTE_PAW -> Triple(0xFFFFF1EC.toInt(), 0xFFFF869E.toInt(), 0xFF282026.toInt())
        AppLogoStyle.CYAN_NOTE -> Triple(0xFF132F38.toInt(), 0xFF4BF0F5.toInt(), 0xFFFFFFFF.toInt())
        AppLogoStyle.SAKURA_RIBBON -> Triple(0xFFFFEDF2.toInt(), 0xFFFF88AE.toInt(), 0xFFFFDF73.toInt())
        AppLogoStyle.KNIGHT_SEAL -> Triple(0xFF0D1420.toInt(), 0xFF56CCE0.toInt(), 0xFFB7F4FC.toInt())
        AppLogoStyle.STEALTH_NOTES -> Triple(0xFFF2F3F7.toInt(), 0xFF2B3142.toInt(), 0xFF2B3142.toInt())
        AppLogoStyle.CALCULATOR_STEALTH -> Triple(0xFF1E222D.toInt(), 0xFF9DE6C7.toInt(), 0xFFFF7A2F.toInt())
        AppLogoStyle.HORNET_MASK -> Triple(0xFF28121B.toInt(), 0xFFFAF6F8.toInt(), 0xFFE84F82.toInt())
        AppLogoStyle.CUSTOM_LOGO -> Triple(customLogoSpec.bgHex.toInt(), customLogoSpec.iconHex.toInt(), 0xFFFFFFFF.toInt())
        AppLogoStyle.CUSTOM_GALLERY_LOGO -> Triple(0xFFFFEDF2.toInt(), 0xFF67D6E6.toInt(), 0xFF171B29.toInt())
    }

    p.color = bg
    p.style = Paint.Style.FILL
    canvas.drawRoundRect(RectF(0f, 0f, w, w), r, r, p)

    when (logoStyle) {
        AppLogoStyle.HOLLOW_CREST -> {
            p.color = accent
            p.alpha = 60
            canvas.drawCircle(w * 0.5f, w * 0.52f, w * 0.36f, p)
            p.alpha = 255
            p.color = fg
            p.style = Paint.Style.STROKE
            p.strokeWidth = w * 0.06f
            p.strokeCap = Paint.Cap.ROUND
            val antL = AndroidPath().apply {
                moveTo(w * 0.39f, w * 0.36f)
                cubicTo(w * 0.32f, w * 0.20f, w * 0.22f, w * 0.18f, w * 0.21f, w * 0.25f)
            }
            val antR = AndroidPath().apply {
                moveTo(w * 0.61f, w * 0.36f)
                cubicTo(w * 0.68f, w * 0.20f, w * 0.78f, w * 0.18f, w * 0.79f, w * 0.25f)
            }
            canvas.drawPath(antL, p)
            canvas.drawPath(antR, p)
            p.style = Paint.Style.FILL
            p.color = accent
            canvas.drawCircle(w * 0.21f, w * 0.25f, w * 0.065f, p)
            canvas.drawCircle(w * 0.79f, w * 0.25f, w * 0.065f, p)
            p.color = fg
            canvas.drawOval(RectF(w * 0.23f, w * 0.33f, w * 0.77f, w * 0.77f), p)
            p.color = 0xFF141722.toInt()
            canvas.drawOval(RectF(w * 0.34f, w * 0.48f, w * 0.46f, w * 0.64f), p)
            canvas.drawOval(RectF(w * 0.54f, w * 0.48f, w * 0.66f, w * 0.64f), p)
        }
        AppLogoStyle.CUTE_PAW -> {
            p.color = fg
            canvas.drawOval(RectF(w * 0.28f, w * 0.48f, w * 0.72f, w * 0.80f), p)
            canvas.drawCircle(w * 0.27f, w * 0.36f, w * 0.09f, p)
            canvas.drawCircle(w * 0.50f, w * 0.28f, w * 0.09f, p)
            canvas.drawCircle(w * 0.73f, w * 0.36f, w * 0.09f, p)
        }
        AppLogoStyle.CYAN_NOTE -> {
            p.color = fg
            canvas.drawCircle(w * 0.36f, w * 0.68f, w * 0.12f, p)
            canvas.drawCircle(w * 0.66f, w * 0.62f, w * 0.12f, p)
            p.strokeWidth = w * 0.09f
            p.strokeCap = Paint.Cap.ROUND
            canvas.drawLine(w * 0.44f, w * 0.66f, w * 0.44f, w * 0.28f, p)
            canvas.drawLine(w * 0.74f, w * 0.60f, w * 0.74f, w * 0.22f, p)
            canvas.drawLine(w * 0.44f, w * 0.28f, w * 0.74f, w * 0.22f, p)
        }
        AppLogoStyle.SAKURA_RIBBON -> {
            p.color = fg
            for (deg in listOf(0f, 72f, 144f, 216f, 288f)) {
                canvas.save()
                canvas.rotate(deg, w * 0.5f, w * 0.5f)
                canvas.drawOval(RectF(w * 0.41f, w * 0.16f, w * 0.59f, w * 0.42f), p)
                canvas.restore()
            }
            p.color = accent
            canvas.drawCircle(w * 0.5f, w * 0.5f, w * 0.11f, p)
        }
        AppLogoStyle.KNIGHT_SEAL -> {
            p.color = fg
            p.style = Paint.Style.STROKE
            p.strokeWidth = w * 0.08f
            canvas.drawCircle(w * 0.5f, w * 0.5f, w * 0.32f, p)
            p.style = Paint.Style.FILL
            p.color = accent
            canvas.drawCircle(w * 0.5f, w * 0.5f, w * 0.16f, p)
        }
        AppLogoStyle.STEALTH_NOTES -> {
            p.color = fg
            p.strokeWidth = w * 0.08f
            p.strokeCap = Paint.Cap.ROUND
            canvas.drawLine(w * 0.28f, w * 0.34f, w * 0.72f, w * 0.34f, p)
            canvas.drawLine(w * 0.28f, w * 0.52f, w * 0.72f, w * 0.52f, p)
            canvas.drawLine(w * 0.28f, w * 0.70f, w * 0.56f, w * 0.70f, p)
        }
        AppLogoStyle.CALCULATOR_STEALTH -> {
            p.color = fg
            canvas.drawRoundRect(RectF(w * 0.20f, w * 0.18f, w * 0.80f, w * 0.38f), w * 0.06f, w * 0.06f, p)
            for (row in 0..2) {
                for (col in 0..2) {
                    val isEq = (row == 2 && col == 2)
                    p.color = if (isEq) accent else 0xFF475066.toInt()
                    val left = w * (0.20f + col * 0.22f)
                    val top = hFrom(w) * (0.44f + row * 0.145f)
                    canvas.drawRoundRect(RectF(left, top, left + w * 0.16f, top + w * 0.11f), w * 0.03f, w * 0.03f, p)
                }
            }
        }
        AppLogoStyle.HORNET_MASK -> {
            p.color = fg
            val mask = AndroidPath().apply {
                moveTo(w * 0.25f, w * 0.22f)
                quadTo(w * 0.34f, w * 0.45f, w * 0.28f, w * 0.72f)
                quadTo(w * 0.50f, w * 0.86f, w * 0.72f, w * 0.72f)
                quadTo(w * 0.66f, w * 0.45f, w * 0.75f, w * 0.22f)
                quadTo(w * 0.58f, w * 0.40f, w * 0.50f, w * 0.42f)
                quadTo(w * 0.42f, w * 0.40f, w * 0.25f, w * 0.22f)
                close()
            }
            canvas.drawPath(mask, p)
            p.color = 0xFF141722.toInt()
            canvas.drawOval(RectF(w * 0.35f, w * 0.54f, w * 0.46f, w * 0.67f), p)
            canvas.drawOval(RectF(w * 0.54f, w * 0.54f, w * 0.65f, w * 0.67f), p)
        }
        AppLogoStyle.CUSTOM_LOGO -> {
            p.color = fg
            canvas.drawCircle(w * 0.5f, w * 0.5f, w * 0.26f, p)
        }
        AppLogoStyle.CUSTOM_GALLERY_LOGO -> {
            p.color = fg
            canvas.drawCircle(w * 0.5f, w * 0.5f, w * 0.24f, p)
        }
    }
    return bmp
}

private fun hFrom(w: Float): Float = w
