package com.example.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.data.model.BlazeMood
import com.example.data.model.CustomAccessory
import com.example.data.model.CustomAuraStyle
import com.example.data.model.CustomBaseShape
import com.example.data.model.CustomBlushStyle
import com.example.data.model.CustomEyeStyle
import com.example.data.model.CustomFaceGear
import com.example.data.model.CustomMascotSpec
import com.example.data.model.CustomMouthStyle
import com.example.data.model.CustomOutfitStyle
import com.example.data.model.MascotDoodleStroke
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal fun DrawScope.drawCustomMascotLayered(
    w: Float,
    h: Float,
    dy: Float,
    mood: BlazeMood,
    spec: CustomMascotSpec,
    strokeW: Float
) {
    val shell = Color(spec.shellColorHex)
    val cloak = Color(spec.cloakColorHex)
    val accent = Color(spec.accentColorHex)
    val eyeColor = Color(spec.eyeColorHex)
    val ink = Color(spec.outlineColorHex)

    // Layer 0: Aura / Backdrop
    drawCustomAura(w, h, dy, spec.auraStyle, accent, ink, strokeW)

    // Full Doodle-Only Mode: render the user's hand-drawn mascot directly
    if (spec.doodleOnly) {
        if (spec.doodleStrokes.isEmpty()) {
            val dash = PathEffect.dashPathEffect(floatArrayOf(w * 0.045f, w * 0.035f))
            drawRoundRect(
                color = ink.copy(alpha = 0.28f),
                topLeft = Offset(w * 0.16f, h * 0.16f + dy),
                size = Size(w * 0.68f, h * 0.68f),
                cornerRadius = CornerRadius(w * 0.18f, w * 0.18f),
                style = Stroke(width = (strokeW * 0.75f).coerceAtLeast(1.5f), pathEffect = dash)
            )
            drawHeart(Offset(w * 0.50f, h * 0.50f + dy), w * 0.12f, accent.copy(alpha = 0.45f))
        } else {
            drawMascotDoodleStrokes(spec.doodleStrokes, w, h, dy)
        }
        return
    }

    // Layer 1: Rear hair / wings behind body & head
    if (spec.accessory == CustomAccessory.TWIN_PIGTAILS) {
        drawOval(accent, Offset(w * 0.09f, h * 0.34f + dy), Size(w * 0.16f, h * 0.40f))
        drawOval(ink, Offset(w * 0.09f, h * 0.34f + dy), Size(w * 0.16f, h * 0.40f), style = Stroke(strokeW))
        drawOval(accent, Offset(w * 0.75f, h * 0.34f + dy), Size(w * 0.16f, h * 0.40f))
        drawOval(ink, Offset(w * 0.75f, h * 0.34f + dy), Size(w * 0.16f, h * 0.40f), style = Stroke(strokeW))
        // Hair ties
        drawCircle(cloak, w * 0.042f, Offset(w * 0.21f, h * 0.37f + dy))
        drawCircle(ink, w * 0.042f, Offset(w * 0.21f, h * 0.37f + dy), style = Stroke(strokeW * 0.7f))
        drawCircle(cloak, w * 0.042f, Offset(w * 0.79f, h * 0.37f + dy))
        drawCircle(ink, w * 0.042f, Offset(w * 0.79f, h * 0.37f + dy), style = Stroke(strokeW * 0.7f))
    }

    // Layer 2: Outfit / Body
    drawCustomOutfit(w, h, dy, spec.outfitStyle, cloak, accent, shell, ink, strokeW)

    // Layer 3: Base shape head (each shape keeps its own distinct silhouette & ears!)
    drawCustomBaseHead(w, h, dy, spec.baseShape, shell, accent, ink, strokeW)

    // Layer 4: Head accessory (layered cleanly on top — never wipes out base shape ears!)
    drawCustomHeadAccessory(w, h, dy, spec.accessory, spec.baseShape, shell, cloak, accent, ink, strokeW)

    // Layer 5: Blush / Cheek markings
    drawCustomBlush(w, h, dy, spec.blushStyle, accent, ink, strokeW)

    // Layer 6: Eyes (respects eyeColor and mood without drawing extra mouths)
    drawCustomEyes(w, h, dy, mood, spec.eyeStyle, eyeColor, ink, strokeW)

    // Layer 7: Mouth (single clean mouth matching style or mood)
    drawCustomMouth(w, h, dy, mood, spec.mouthStyle, ink, strokeW)

    // Layer 8: Face gear / secondary accessory
    drawCustomFaceGear(w, h, dy, spec.faceGear, accent, cloak, ink, strokeW)

    // Layer 9: User's hand-drawn doodle overlay
    if (spec.doodleStrokes.isNotEmpty()) {
        drawMascotDoodleStrokes(spec.doodleStrokes, w, h, dy)
    }
}

private fun DrawScope.drawCustomAura(
    w: Float,
    h: Float,
    dy: Float,
    aura: CustomAuraStyle,
    accent: Color,
    ink: Color,
    strokeW: Float
) {
    when (aura) {
        CustomAuraStyle.NONE -> Unit
        CustomAuraStyle.SOFT_GLOW -> {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accent.copy(alpha = 0.42f), accent.copy(alpha = 0.08f), Color.Transparent),
                    center = Offset(w * 0.50f, h * 0.48f + dy * 0.5f),
                    radius = w * 0.48f
                ),
                radius = w * 0.48f,
                center = Offset(w * 0.50f, h * 0.48f + dy * 0.5f)
            )
        }
        CustomAuraStyle.SPARKLES -> {
            drawFourPointStar(Offset(w * 0.14f, h * 0.25f - dy * 0.8f), w * 0.06f, accent)
            drawFourPointStar(Offset(w * 0.86f, h * 0.28f + dy * 0.6f), w * 0.055f, Color(0xFFFFD354))
            drawFourPointStar(Offset(w * 0.16f, h * 0.72f + dy * 0.5f), w * 0.04f, Color(0xFFFFD354))
            drawFourPointStar(Offset(w * 0.85f, h * 0.68f - dy * 0.6f), w * 0.045f, accent)
        }
        CustomAuraStyle.FLOATING_HEARTS -> {
            drawHeart(Offset(w * 0.15f, h * 0.27f - dy * 0.7f), w * 0.065f, Color(0xFFFF7AA2))
            drawHeart(Offset(w * 0.86f, h * 0.30f + dy * 0.6f), w * 0.058f, accent)
            drawHeart(Offset(w * 0.17f, h * 0.67f + dy * 0.4f), w * 0.042f, Color(0xFFFFA5B8))
            drawHeart(Offset(w * 0.83f, h * 0.64f - dy * 0.4f), w * 0.046f, Color(0xFFFF7AA2))
        }
        CustomAuraStyle.SAKURA_PETALS -> {
            val petal = Color(0xFFFFA5C0)
            listOf(
                Triple(0.14f, 0.22f, -25f),
                Triple(0.86f, 0.24f, 30f),
                Triple(0.12f, 0.62f, 20f),
                Triple(0.88f, 0.60f, -20f),
                Triple(0.50f, 0.10f, 12f)
            ).forEach { (px, py, deg) ->
                val center = Offset(w * px, h * py + if (deg > 0) dy * 0.5f else -dy * 0.5f)
                rotate(deg, pivot = center) {
                    drawOval(petal, Offset(center.x - w * 0.036f, center.y - w * 0.022f), Size(w * 0.072f, w * 0.044f))
                    drawOval(ink.copy(alpha = 0.28f), Offset(center.x - w * 0.036f, center.y - w * 0.022f), Size(w * 0.072f, w * 0.044f), style = Stroke(strokeW * 0.4f))
                }
            }
        }
        CustomAuraStyle.ORBIT_RINGS -> {
            val ringCenter = Offset(w * 0.50f, h * 0.52f + dy * 0.5f)
            rotate(-18f, pivot = ringCenter) {
                drawOval(
                    color = accent.copy(alpha = 0.65f),
                    topLeft = Offset(w * 0.05f, h * 0.34f + dy * 0.5f),
                    size = Size(w * 0.90f, h * 0.32f),
                    style = Stroke(width = (strokeW * 0.9f).coerceAtLeast(2f))
                )
            }
            drawCircle(Color(0xFFFFD354), w * 0.032f, Offset(w * 0.89f, h * 0.38f + dy * 0.5f))
            drawCircle(accent, w * 0.026f, Offset(w * 0.11f, h * 0.62f + dy * 0.5f))
        }
    }
}

private fun DrawScope.drawCustomOutfit(
    w: Float,
    h: Float,
    dy: Float,
    outfit: CustomOutfitStyle,
    cloak: Color,
    accent: Color,
    shell: Color,
    ink: Color,
    strokeW: Float
) {
    when (outfit) {
        CustomOutfitStyle.COZY_CLOAK -> {
            val body = Path().apply {
                moveTo(w * 0.34f, h * 0.59f + dy)
                lineTo(w * 0.66f, h * 0.59f + dy)
                quadraticTo(w * 0.72f, h * 0.74f + dy, w * 0.68f, h * 0.87f + dy)
                lineTo(w * 0.32f, h * 0.87f + dy)
                quadraticTo(w * 0.28f, h * 0.74f + dy, w * 0.34f, h * 0.59f + dy)
                close()
            }
            drawPath(body, color = cloak)
            drawPath(body, color = ink, style = Stroke(strokeW, join = StrokeJoin.Round))
            // Center clasp
            drawCircle(accent, w * 0.032f, Offset(w * 0.50f, h * 0.67f + dy))
            drawCircle(ink, w * 0.032f, Offset(w * 0.50f, h * 0.67f + dy), style = Stroke(strokeW * 0.55f))
        }
        CustomOutfitStyle.HOODIE -> {
            drawRoundRect(cloak, Offset(w * 0.30f, h * 0.60f + dy), Size(w * 0.40f, h * 0.27f), CornerRadius(w * 0.12f, w * 0.12f))
            drawRoundRect(ink, Offset(w * 0.30f, h * 0.60f + dy), Size(w * 0.40f, h * 0.27f), CornerRadius(w * 0.12f, w * 0.12f), style = Stroke(strokeW))
            // Pocket
            drawRoundRect(accent.copy(alpha = 0.35f), Offset(w * 0.38f, h * 0.74f + dy), Size(w * 0.24f, h * 0.09f), CornerRadius(w * 0.04f, w * 0.04f))
            drawRoundRect(ink, Offset(w * 0.38f, h * 0.74f + dy), Size(w * 0.24f, h * 0.09f), CornerRadius(w * 0.04f, w * 0.04f), style = Stroke(strokeW * 0.6f))
            // Hood strings
            drawLine(shell, Offset(w * 0.44f, h * 0.63f + dy), Offset(w * 0.44f, h * 0.72f + dy), strokeW * 0.75f, StrokeCap.Round)
            drawLine(shell, Offset(w * 0.56f, h * 0.63f + dy), Offset(w * 0.56f, h * 0.72f + dy), strokeW * 0.75f, StrokeCap.Round)
        }
        CustomOutfitStyle.SCARF_WRAP -> {
            drawRoundRect(cloak, Offset(w * 0.33f, h * 0.62f + dy), Size(w * 0.34f, h * 0.25f), CornerRadius(w * 0.14f, w * 0.14f))
            drawRoundRect(ink, Offset(w * 0.33f, h * 0.62f + dy), Size(w * 0.34f, h * 0.25f), CornerRadius(w * 0.14f, w * 0.14f), style = Stroke(strokeW))
            // Scarf tail
            drawRoundRect(accent, Offset(w * 0.52f, h * 0.64f + dy), Size(w * 0.10f, h * 0.20f), CornerRadius(w * 0.04f, w * 0.04f))
            drawRoundRect(ink, Offset(w * 0.52f, h * 0.64f + dy), Size(w * 0.10f, h * 0.20f), CornerRadius(w * 0.04f, w * 0.04f), style = Stroke(strokeW * 0.75f))
            // Scarf wrap collar
            drawRoundRect(accent, Offset(w * 0.29f, h * 0.59f + dy), Size(w * 0.42f, h * 0.095f), CornerRadius(w * 0.05f, w * 0.05f))
            drawRoundRect(ink, Offset(w * 0.29f, h * 0.59f + dy), Size(w * 0.42f, h * 0.095f), CornerRadius(w * 0.05f, w * 0.05f), style = Stroke(strokeW * 0.85f))
        }
        CustomOutfitStyle.SAILOR_BOW -> {
            val dress = Path().apply {
                moveTo(w * 0.35f, h * 0.60f + dy)
                lineTo(w * 0.65f, h * 0.60f + dy)
                lineTo(w * 0.72f, h * 0.87f + dy)
                lineTo(w * 0.28f, h * 0.87f + dy)
                close()
            }
            drawPath(dress, cloak)
            drawPath(dress, ink, style = Stroke(strokeW, join = StrokeJoin.Round))
            // Ribbon bow
            val lBow = Path().apply {
                moveTo(w * 0.50f, h * 0.66f + dy)
                lineTo(w * 0.38f, h * 0.61f + dy)
                lineTo(w * 0.38f, h * 0.72f + dy)
                close()
            }
            val rBow = Path().apply {
                moveTo(w * 0.50f, h * 0.66f + dy)
                lineTo(w * 0.62f, h * 0.61f + dy)
                lineTo(w * 0.62f, h * 0.72f + dy)
                close()
            }
            drawPath(lBow, accent)
            drawPath(lBow, ink, style = Stroke(strokeW * 0.65f, join = StrokeJoin.Round))
            drawPath(rBow, accent)
            drawPath(rBow, ink, style = Stroke(strokeW * 0.65f, join = StrokeJoin.Round))
            drawCircle(shell, w * 0.032f, Offset(w * 0.50f, h * 0.665f + dy))
            drawCircle(ink, w * 0.032f, Offset(w * 0.50f, h * 0.665f + dy), style = Stroke(strokeW * 0.6f))
        }
        CustomOutfitStyle.CAPE_MANTLE -> {
            val cape = Path().apply {
                moveTo(w * 0.32f, h * 0.60f + dy)
                lineTo(w * 0.68f, h * 0.60f + dy)
                quadraticTo(w * 0.80f, h * 0.76f + dy, w * 0.74f, h * 0.87f + dy)
                quadraticTo(w * 0.62f, h * 0.82f + dy, w * 0.50f, h * 0.88f + dy)
                quadraticTo(w * 0.38f, h * 0.82f + dy, w * 0.26f, h * 0.87f + dy)
                quadraticTo(w * 0.20f, h * 0.76f + dy, w * 0.32f, h * 0.60f + dy)
                close()
            }
            drawPath(cape, cloak)
            drawPath(cape, ink, style = Stroke(strokeW, join = StrokeJoin.Round))
            drawFourPointStar(Offset(w * 0.50f, h * 0.73f + dy), w * 0.06f, Color(0xFFFFD354))
            drawCircle(accent, w * 0.035f, Offset(w * 0.50f, h * 0.63f + dy))
        }
        CustomOutfitStyle.FLOATING_BLOB -> {
            // Subtle tail / feet nubs for floating mascot style
            drawOval(cloak, Offset(w * 0.36f, h * 0.72f + dy), Size(w * 0.11f, h * 0.13f))
            drawOval(ink, Offset(w * 0.36f, h * 0.72f + dy), Size(w * 0.11f, h * 0.13f), style = Stroke(strokeW * 0.85f))
            drawOval(cloak, Offset(w * 0.53f, h * 0.72f + dy), Size(w * 0.11f, h * 0.13f))
            drawOval(ink, Offset(w * 0.53f, h * 0.72f + dy), Size(w * 0.11f, h * 0.13f), style = Stroke(strokeW * 0.85f))
        }
    }
}

private fun DrawScope.drawCustomBaseHead(
    w: Float,
    h: Float,
    dy: Float,
    baseShape: CustomBaseShape,
    shell: Color,
    accent: Color,
    ink: Color,
    strokeW: Float
) {
    when (baseShape) {
        CustomBaseShape.HOLLOW_BUG -> {
            // Smooth rounded beetle carapace head with subtle forehead sheen
            drawOval(shell, Offset(w * 0.22f, h * 0.26f + dy), Size(w * 0.56f, h * 0.40f))
            drawOval(ink, Offset(w * 0.22f, h * 0.26f + dy), Size(w * 0.56f, h * 0.40f), style = Stroke(strokeW))
            drawArc(
                color = Color.White.copy(alpha = 0.45f),
                startAngle = 210f,
                sweepAngle = 75f,
                useCenter = false,
                topLeft = Offset(w * 0.27f, h * 0.30f + dy),
                size = Size(w * 0.46f, h * 0.24f),
                style = Stroke(width = (strokeW * 0.8f).coerceAtLeast(2f), cap = StrokeCap.Round)
            )
        }
        CustomBaseShape.ANIME_CHIBI -> {
            // Soft tapered chibi head
            val head = Path().apply {
                moveTo(w * 0.50f, h * 0.24f + dy)
                cubicTo(w * 0.74f, h * 0.24f + dy, w * 0.78f, h * 0.42f + dy, w * 0.74f, h * 0.55f + dy)
                cubicTo(w * 0.70f, h * 0.65f + dy, w * 0.58f, h * 0.67f + dy, w * 0.50f, h * 0.67f + dy)
                cubicTo(w * 0.42f, h * 0.67f + dy, w * 0.30f, h * 0.65f + dy, w * 0.26f, h * 0.55f + dy)
                cubicTo(w * 0.22f, h * 0.42f + dy, w * 0.26f, h * 0.24f + dy, w * 0.50f, h * 0.24f + dy)
                close()
            }
            drawPath(head, shell)
            drawPath(head, ink, style = Stroke(strokeW, join = StrokeJoin.Round))
        }
        CustomBaseShape.FLOPPY_BUNNY -> {
            // Upright plush bunny ears with soft inner accent (always preserved!)
            drawOval(shell, Offset(w * 0.27f, h * 0.06f + dy), Size(w * 0.145f, h * 0.30f))
            drawOval(accent.copy(alpha = 0.45f), Offset(w * 0.305f, h * 0.11f + dy), Size(w * 0.075f, h * 0.18f))
            drawOval(ink, Offset(w * 0.27f, h * 0.06f + dy), Size(w * 0.145f, h * 0.30f), style = Stroke(strokeW))

            drawOval(shell, Offset(w * 0.585f, h * 0.06f + dy), Size(w * 0.145f, h * 0.30f))
            drawOval(accent.copy(alpha = 0.45f), Offset(w * 0.62f, h * 0.11f + dy), Size(w * 0.075f, h * 0.18f))
            drawOval(ink, Offset(w * 0.585f, h * 0.06f + dy), Size(w * 0.145f, h * 0.30f), style = Stroke(strokeW))

            drawOval(shell, Offset(w * 0.22f, h * 0.27f + dy), Size(w * 0.56f, h * 0.39f))
            drawOval(ink, Offset(w * 0.22f, h * 0.27f + dy), Size(w * 0.56f, h * 0.39f), style = Stroke(strokeW))
        }
        CustomBaseShape.CHUBBY_KITTY -> {
            val lEar = Path().apply {
                moveTo(w * 0.25f, h * 0.38f + dy)
                lineTo(w * 0.22f, h * 0.15f + dy)
                lineTo(w * 0.42f, h * 0.28f + dy)
                close()
            }
            val rEar = Path().apply {
                moveTo(w * 0.75f, h * 0.38f + dy)
                lineTo(w * 0.78f, h * 0.15f + dy)
                lineTo(w * 0.58f, h * 0.28f + dy)
                close()
            }
            drawPath(lEar, shell)
            drawPath(lEar, ink, style = Stroke(strokeW, join = StrokeJoin.Round))
            drawPath(rEar, shell)
            drawPath(rEar, ink, style = Stroke(strokeW, join = StrokeJoin.Round))
            // Inner triangle tint
            drawPath(Path().apply {
                moveTo(w * 0.275f, h * 0.32f + dy)
                lineTo(w * 0.255f, h * 0.21f + dy)
                lineTo(w * 0.36f, h * 0.28f + dy)
                close()
            }, accent.copy(alpha = 0.45f))
            drawPath(Path().apply {
                moveTo(w * 0.725f, h * 0.32f + dy)
                lineTo(w * 0.745f, h * 0.21f + dy)
                lineTo(w * 0.64f, h * 0.28f + dy)
                close()
            }, accent.copy(alpha = 0.45f))
            drawOval(shell, Offset(w * 0.20f, h * 0.27f + dy), Size(w * 0.60f, h * 0.39f))
            drawOval(ink, Offset(w * 0.20f, h * 0.27f + dy), Size(w * 0.60f, h * 0.39f), style = Stroke(strokeW))
        }
        CustomBaseShape.BEAR_CUB -> {
            drawCircle(shell, w * 0.095f, Offset(w * 0.27f, h * 0.26f + dy))
            drawCircle(accent.copy(alpha = 0.42f), w * 0.052f, Offset(w * 0.27f, h * 0.26f + dy))
            drawCircle(ink, w * 0.095f, Offset(w * 0.27f, h * 0.26f + dy), style = Stroke(strokeW))

            drawCircle(shell, w * 0.095f, Offset(w * 0.73f, h * 0.26f + dy))
            drawCircle(accent.copy(alpha = 0.42f), w * 0.052f, Offset(w * 0.73f, h * 0.26f + dy))
            drawCircle(ink, w * 0.095f, Offset(w * 0.73f, h * 0.26f + dy), style = Stroke(strokeW))

            drawOval(shell, Offset(w * 0.21f, h * 0.26f + dy), Size(w * 0.58f, h * 0.40f))
            drawOval(ink, Offset(w * 0.21f, h * 0.26f + dy), Size(w * 0.58f, h * 0.40f), style = Stroke(strokeW))
        }
        CustomBaseShape.FROGGY_PAL -> {
            // Iconic wide frog silhouette with rounded eye bumps
            drawCircle(shell, w * 0.115f, Offset(w * 0.31f, h * 0.28f + dy))
            drawCircle(ink, w * 0.115f, Offset(w * 0.31f, h * 0.28f + dy), style = Stroke(strokeW))
            drawCircle(shell, w * 0.115f, Offset(w * 0.69f, h * 0.28f + dy))
            drawCircle(ink, w * 0.115f, Offset(w * 0.69f, h * 0.28f + dy), style = Stroke(strokeW))
            drawOval(shell, Offset(w * 0.18f, h * 0.29f + dy), Size(w * 0.64f, h * 0.36f))
            drawOval(ink, Offset(w * 0.18f, h * 0.29f + dy), Size(w * 0.64f, h * 0.36f), style = Stroke(strokeW))
            // Smooth out internal bump seam
            drawOval(shell, Offset(w * 0.21f, h * 0.295f + dy), Size(w * 0.58f, h * 0.14f))
        }
        CustomBaseShape.GHOST_BLOB -> {
            val ghost = Path().apply {
                moveTo(w * 0.22f, h * 0.64f + dy)
                cubicTo(w * 0.20f, h * 0.34f + dy, w * 0.32f, h * 0.20f + dy, w * 0.50f, h * 0.20f + dy)
                cubicTo(w * 0.68f, h * 0.20f + dy, w * 0.80f, h * 0.34f + dy, w * 0.78f, h * 0.64f + dy)
                quadraticTo(w * 0.72f, h * 0.72f + dy, w * 0.65f, h * 0.65f + dy)
                quadraticTo(w * 0.58f, h * 0.72f + dy, w * 0.50f, h * 0.65f + dy)
                quadraticTo(w * 0.42f, h * 0.72f + dy, w * 0.35f, h * 0.65f + dy)
                quadraticTo(w * 0.28f, h * 0.72f + dy, w * 0.22f, h * 0.64f + dy)
                close()
            }
            drawPath(ghost, shell)
            drawPath(ghost, ink, style = Stroke(strokeW, join = StrokeJoin.Round))
        }
        CustomBaseShape.STAR_SPRITE -> {
            val cx = w * 0.50f
            val cy = h * 0.46f + dy
            val outer = w * 0.36f
            val inner = w * 0.22f
            val star = Path().apply {
                for (i in 0 until 10) {
                    val angle = (-90.0 + i * 36.0) * PI / 180.0
                    val r = if (i % 2 == 0) outer else inner
                    val px = cx + (cos(angle) * r).toFloat()
                    val py = cy + (sin(angle) * r * 0.94f).toFloat()
                    if (i == 0) moveTo(px, py) else lineTo(px, py)
                }
                close()
            }
            drawPath(star, shell)
            drawPath(star, ink, style = Stroke(strokeW, join = StrokeJoin.Round))
        }
    }
}

private fun DrawScope.drawCustomHeadAccessory(
    w: Float,
    h: Float,
    dy: Float,
    accessory: CustomAccessory,
    baseShape: CustomBaseShape,
    shell: Color,
    cloak: Color,
    accent: Color,
    ink: Color,
    strokeW: Float
) {
    when (accessory) {
        CustomAccessory.NONE, CustomAccessory.TWIN_PIGTAILS -> Unit
        CustomAccessory.VESSEL_HORNS -> {
            val lAnt = Path().apply {
                moveTo(w * 0.39f, h * 0.27f + dy)
                cubicTo(w * 0.31f, h * 0.13f + dy, w * 0.20f, h * 0.12f + dy, w * 0.19f, h * 0.20f + dy)
            }
            val rAnt = Path().apply {
                moveTo(w * 0.61f, h * 0.27f + dy)
                cubicTo(w * 0.69f, h * 0.13f + dy, w * 0.80f, h * 0.12f + dy, w * 0.81f, h * 0.20f + dy)
            }
            drawPath(lAnt, color = ink, style = Stroke(strokeW * 1.15f, cap = StrokeCap.Round))
            drawPath(rAnt, color = ink, style = Stroke(strokeW * 1.15f, cap = StrokeCap.Round))
            drawCircle(accent, radius = w * 0.044f, center = Offset(w * 0.19f, h * 0.20f + dy))
            drawCircle(ink, radius = w * 0.044f, center = Offset(w * 0.19f, h * 0.20f + dy), style = Stroke(strokeW * 0.7f))
            drawCircle(accent, radius = w * 0.044f, center = Offset(w * 0.81f, h * 0.20f + dy))
            drawCircle(ink, radius = w * 0.044f, center = Offset(w * 0.81f, h * 0.20f + dy), style = Stroke(strokeW * 0.7f))
        }
        CustomAccessory.CAT_EARS -> {
            if (baseShape != CustomBaseShape.CHUBBY_KITTY) {
                val lEar = Path().apply {
                    moveTo(w * 0.27f, h * 0.32f + dy)
                    lineTo(w * 0.24f, h * 0.14f + dy)
                    lineTo(w * 0.41f, h * 0.26f + dy)
                    close()
                }
                val rEar = Path().apply {
                    moveTo(w * 0.73f, h * 0.32f + dy)
                    lineTo(w * 0.76f, h * 0.14f + dy)
                    lineTo(w * 0.59f, h * 0.26f + dy)
                    close()
                }
                drawPath(lEar, accent)
                drawPath(lEar, ink, style = Stroke(strokeW * 0.9f, join = StrokeJoin.Round))
                drawPath(rEar, accent)
                drawPath(rEar, ink, style = Stroke(strokeW * 0.9f, join = StrokeJoin.Round))
            }
        }
        CustomAccessory.BEAR_EARS -> {
            if (baseShape != CustomBaseShape.BEAR_CUB) {
                drawCircle(cloak, w * 0.082f, Offset(w * 0.29f, h * 0.23f + dy))
                drawCircle(accent.copy(alpha = 0.75f), w * 0.044f, Offset(w * 0.29f, h * 0.23f + dy))
                drawCircle(ink, w * 0.082f, Offset(w * 0.29f, h * 0.23f + dy), style = Stroke(strokeW * 0.85f))

                drawCircle(cloak, w * 0.082f, Offset(w * 0.71f, h * 0.23f + dy))
                drawCircle(accent.copy(alpha = 0.75f), w * 0.044f, Offset(w * 0.71f, h * 0.23f + dy))
                drawCircle(ink, w * 0.082f, Offset(w * 0.71f, h * 0.23f + dy), style = Stroke(strokeW * 0.85f))
            }
        }
        CustomAccessory.HORNET_HORNS -> {
            // Sleek curved silk horns layered cleanly on top of any head shape!
            val lHorn = Path().apply {
                moveTo(w * 0.30f, h * 0.30f + dy)
                quadraticTo(w * 0.21f, h * 0.16f + dy, w * 0.30f, h * 0.08f + dy)
                quadraticTo(w * 0.35f, h * 0.18f + dy, w * 0.41f, h * 0.27f + dy)
                close()
            }
            val rHorn = Path().apply {
                moveTo(w * 0.70f, h * 0.30f + dy)
                quadraticTo(w * 0.79f, h * 0.16f + dy, w * 0.70f, h * 0.08f + dy)
                quadraticTo(w * 0.65f, h * 0.18f + dy, w * 0.59f, h * 0.27f + dy)
                close()
            }
            drawPath(lHorn, shell)
            drawPath(lHorn, ink, style = Stroke(strokeW * 0.9f, join = StrokeJoin.Round))
            drawPath(rHorn, shell)
            drawPath(rHorn, ink, style = Stroke(strokeW * 0.9f, join = StrokeJoin.Round))
        }
        CustomAccessory.FLOWER_SPROUT -> {
            drawLine(Color(0xFF2D8B62), Offset(w * 0.50f, h * 0.26f + dy), Offset(w * 0.50f, h * 0.16f + dy), strokeW * 0.85f, StrokeCap.Round)
            drawOval(Color(0xFF47B385), Offset(w * 0.39f, h * 0.13f + dy), Size(w * 0.11f, h * 0.06f))
            drawOval(ink, Offset(w * 0.39f, h * 0.13f + dy), Size(w * 0.11f, h * 0.06f), style = Stroke(strokeW * 0.55f))
            drawOval(Color(0xFF6CD4A5), Offset(w * 0.50f, h * 0.12f + dy), Size(w * 0.11f, h * 0.06f))
            drawOval(ink, Offset(w * 0.50f, h * 0.12f + dy), Size(w * 0.11f, h * 0.06f), style = Stroke(strokeW * 0.55f))
            drawCircle(accent, w * 0.028f, Offset(w * 0.50f, h * 0.155f + dy))
        }
        CustomAccessory.BLACK_HEADBAND -> {
            drawArc(
                color = accent,
                startAngle = 205f,
                sweepAngle = 130f,
                useCenter = false,
                topLeft = Offset(w * 0.23f, h * 0.20f + dy),
                size = Size(w * 0.54f, h * 0.25f),
                style = Stroke(width = w * 0.052f, cap = StrokeCap.Round)
            )
            // Small side ribbon bow
            drawCircle(cloak, w * 0.036f, Offset(w * 0.33f, h * 0.25f + dy))
            drawCircle(ink, w * 0.036f, Offset(w * 0.33f, h * 0.25f + dy), style = Stroke(strokeW * 0.55f))
        }
        CustomAccessory.WIZARD_HAT -> {
            val brim = Offset(w * 0.27f, h * 0.22f + dy)
            drawOval(cloak, brim, Size(w * 0.46f, h * 0.10f))
            drawOval(ink, brim, Size(w * 0.46f, h * 0.10f), style = Stroke(strokeW * 0.8f))
            val cone = Path().apply {
                moveTo(w * 0.35f, h * 0.25f + dy)
                lineTo(w * 0.54f, h * 0.05f + dy)
                lineTo(w * 0.65f, h * 0.25f + dy)
                close()
            }
            drawPath(cone, cloak)
            drawPath(cone, ink, style = Stroke(strokeW * 0.85f, join = StrokeJoin.Round))
            drawLine(accent, Offset(w * 0.37f, h * 0.23f + dy), Offset(w * 0.63f, h * 0.23f + dy), strokeW * 1.1f, StrokeCap.Round)
            drawFourPointStar(Offset(w * 0.52f, h * 0.16f + dy), w * 0.035f, Color(0xFFFFD354))
        }
        CustomAccessory.TINY_CROWN -> {
            val crown = Path().apply {
                moveTo(w * 0.37f, h * 0.26f + dy)
                lineTo(w * 0.35f, h * 0.13f + dy)
                lineTo(w * 0.44f, h * 0.20f + dy)
                lineTo(w * 0.50f, h * 0.11f + dy)
                lineTo(w * 0.56f, h * 0.20f + dy)
                lineTo(w * 0.65f, h * 0.13f + dy)
                lineTo(w * 0.63f, h * 0.26f + dy)
                close()
            }
            drawPath(crown, color = Color(0xFFFFD354))
            drawPath(crown, color = ink, style = Stroke(strokeW * 0.85f, join = StrokeJoin.Round))
            drawCircle(accent, w * 0.022f, Offset(w * 0.50f, h * 0.225f + dy))
        }
    }
}

private fun DrawScope.drawCustomBlush(
    w: Float,
    h: Float,
    dy: Float,
    blush: CustomBlushStyle,
    accent: Color,
    ink: Color,
    strokeW: Float
) {
    val blushPink = Color(0xFFFF92B2)
    when (blush) {
        CustomBlushStyle.NONE -> Unit
        CustomBlushStyle.SOFT_OVAL -> {
            drawOval(blushPink.copy(alpha = 0.55f), Offset(w * 0.26f, h * 0.50f + dy), Size(w * 0.095f, h * 0.045f))
            drawOval(blushPink.copy(alpha = 0.55f), Offset(w * 0.645f, h * 0.50f + dy), Size(w * 0.095f, h * 0.045f))
        }
        CustomBlushStyle.FRECKLES -> {
            val dotR = (w * 0.014f).coerceAtLeast(1.8f)
            val color = Color(0xFFB36A5E).copy(alpha = 0.72f)
            listOf(
                0.29f to 0.51f, 0.32f to 0.535f, 0.35f to 0.515f,
                0.65f to 0.515f, 0.68f to 0.535f, 0.71f to 0.51f
            ).forEach { (fx, fy) ->
                drawCircle(color, dotR, Offset(w * fx, h * fy + dy))
            }
        }
        CustomBlushStyle.ANIME_LINES -> {
            val lineW = (strokeW * 0.58f).coerceAtLeast(1.5f)
            listOf(0.28f, 0.31f, 0.34f, 0.66f, 0.69f, 0.72f).forEach { lx ->
                drawLine(blushPink, Offset(w * lx, h * 0.535f + dy), Offset(w * (lx + 0.016f), h * 0.495f + dy), lineW, StrokeCap.Round)
            }
        }
        CustomBlushStyle.HEARTS -> {
            drawHeart(Offset(w * 0.305f, h * 0.52f + dy), w * 0.036f, blushPink.copy(alpha = 0.85f))
            drawHeart(Offset(w * 0.695f, h * 0.52f + dy), w * 0.036f, blushPink.copy(alpha = 0.85f))
        }
        CustomBlushStyle.BANDAGE -> {
            val center = Offset(w * 0.50f, h * 0.495f + dy)
            rotate(-10f, pivot = center) {
                drawRoundRect(Color(0xFFFFF3E0), Offset(center.x - w * 0.065f, center.y - h * 0.022f), Size(w * 0.13f, h * 0.044f), CornerRadius(w * 0.016f, w * 0.016f))
                drawRoundRect(ink, Offset(center.x - w * 0.065f, center.y - h * 0.022f), Size(w * 0.13f, h * 0.044f), CornerRadius(w * 0.016f, w * 0.016f), style = Stroke(strokeW * 0.55f))
                drawCircle(accent.copy(alpha = 0.55f), w * 0.012f, center)
            }
        }
    }
}

private fun DrawScope.drawCustomEyes(
    w: Float,
    h: Float,
    dy: Float,
    mood: BlazeMood,
    eyeStyle: CustomEyeStyle,
    eyeColor: Color,
    ink: Color,
    strokeW: Float
) {
    val lx = w * 0.385f
    val rx = w * 0.615f
    val ey = h * 0.44f + dy

    when (eyeStyle) {
        CustomEyeStyle.HOLLOW_VOID -> {
            val rxEye = w * 0.066f
            val ryEye = h * 0.088f
            val eyeFill = if (eyeColor == Color(0xFF67D6E6)) ink else ink
            drawOval(eyeFill, Offset(lx - rxEye, ey - ryEye), Size(rxEye * 2, ryEye * 2))
            drawOval(eyeFill, Offset(rx - rxEye, ey - ryEye), Size(rxEye * 2, ryEye * 2))
            if (mood == BlazeMood.HAPPY || mood == BlazeMood.PROUD) {
                drawCircle(Color.White, w * 0.018f, Offset(lx - rxEye * 0.25f, ey - ryEye * 0.35f))
                drawCircle(Color.White, w * 0.018f, Offset(rx - rxEye * 0.25f, ey - ryEye * 0.35f))
            }
        }
        CustomEyeStyle.SPARKLE_ANIME -> {
            val r = w * 0.064f
            drawCircle(eyeColor, r, Offset(lx, ey))
            drawCircle(eyeColor, r, Offset(rx, ey))
            drawCircle(ink.copy(alpha = 0.4f), r, Offset(lx, ey), style = Stroke(strokeW * 0.5f))
            drawCircle(ink.copy(alpha = 0.4f), r, Offset(rx, ey), style = Stroke(strokeW * 0.5f))
            drawCircle(Color.White, r * 0.38f, Offset(lx - r * 0.28f, ey - r * 0.30f))
            drawCircle(Color.White, r * 0.38f, Offset(rx - r * 0.28f, ey - r * 0.30f))
            drawCircle(Color.White, r * 0.18f, Offset(lx + r * 0.32f, ey + r * 0.28f))
            drawCircle(Color.White, r * 0.18f, Offset(rx + r * 0.32f, ey + r * 0.28f))
        }
        CustomEyeStyle.SLEEPY_COZY -> {
            drawArc(ink, 190f, 160f, false, Offset(lx - w * 0.058f, ey - h * 0.025f), Size(w * 0.116f, h * 0.07f), style = Stroke(strokeW, cap = StrokeCap.Round))
            drawArc(ink, 190f, 160f, false, Offset(rx - w * 0.058f, ey - h * 0.025f), Size(w * 0.116f, h * 0.07f), style = Stroke(strokeW, cap = StrokeCap.Round))
        }
        CustomEyeStyle.STAR_EYES -> {
            drawFourPointStar(Offset(lx, ey), w * 0.072f, eyeColor)
            drawFourPointStar(Offset(rx, ey), w * 0.072f, eyeColor)
            drawCircle(Color.White, w * 0.018f, Offset(lx, ey))
            drawCircle(Color.White, w * 0.018f, Offset(rx, ey))
        }
        CustomEyeStyle.WINK_CHEER -> {
            val r = w * 0.058f
            drawCircle(eyeColor, r, Offset(lx, ey))
            drawCircle(Color.White, r * 0.36f, Offset(lx - r * 0.28f, ey - r * 0.28f))
            // Cheerful wink curve on right eye
            drawArc(ink, 190f, 160f, false, Offset(rx - w * 0.058f, ey - h * 0.022f), Size(w * 0.116f, h * 0.07f), style = Stroke(strokeW, cap = StrokeCap.Round))
        }
        CustomEyeStyle.HEART_EYES -> {
            drawHeart(Offset(lx, ey), w * 0.070f, eyeColor)
            drawHeart(Offset(rx, ey), w * 0.070f, eyeColor)
            drawCircle(Color.White, w * 0.014f, Offset(lx - w * 0.022f, ey - w * 0.022f))
            drawCircle(Color.White, w * 0.014f, Offset(rx - w * 0.022f, ey - w * 0.022f))
        }
        CustomEyeStyle.PIXEL_DOTS -> {
            drawCircle(ink, w * 0.036f, Offset(lx, ey))
            drawCircle(ink, w * 0.036f, Offset(rx, ey))
            drawCircle(eyeColor, w * 0.014f, Offset(lx - w * 0.008f, ey - w * 0.01f))
            drawCircle(eyeColor, w * 0.014f, Offset(rx - w * 0.008f, ey - w * 0.01f))
        }
        CustomEyeStyle.HAPPY_ARCS -> {
            drawArc(ink, 190f, 160f, false, Offset(lx - w * 0.058f, ey - h * 0.01f), Size(w * 0.116f, h * 0.08f), style = Stroke(strokeW, cap = StrokeCap.Round))
            drawArc(ink, 190f, 160f, false, Offset(rx - w * 0.058f, ey - h * 0.01f), Size(w * 0.116f, h * 0.08f), style = Stroke(strokeW, cap = StrokeCap.Round))
        }
    }

    if (mood == BlazeMood.ANGRY) {
        drawLine(ink, Offset(w * 0.30f, h * 0.34f + dy), Offset(w * 0.44f, h * 0.38f + dy), strokeW * 0.9f, StrokeCap.Round)
        drawLine(ink, Offset(w * 0.70f, h * 0.34f + dy), Offset(w * 0.56f, h * 0.38f + dy), strokeW * 0.9f, StrokeCap.Round)
    } else if (mood == BlazeMood.WORRIED) {
        drawLine(ink, Offset(w * 0.31f, h * 0.37f + dy), Offset(w * 0.43f, h * 0.34f + dy), strokeW * 0.8f, StrokeCap.Round)
        drawLine(ink, Offset(w * 0.69f, h * 0.37f + dy), Offset(w * 0.57f, h * 0.34f + dy), strokeW * 0.8f, StrokeCap.Round)
    }
}

private fun DrawScope.drawCustomMouth(
    w: Float,
    h: Float,
    dy: Float,
    mood: BlazeMood,
    mouthStyle: CustomMouthStyle,
    ink: Color,
    strokeW: Float
) {
    val mStroke = (strokeW * 0.82f).coerceAtLeast(1.8f)
    val effective = when (mouthStyle) {
        CustomMouthStyle.AUTO_MOOD -> when (mood) {
            BlazeMood.HAPPY, BlazeMood.PROUD -> CustomMouthStyle.SWEET_SMILE
            BlazeMood.CURIOUS -> CustomMouthStyle.TINY_O
            BlazeMood.WORRIED, BlazeMood.ANGRY -> CustomMouthStyle.NONE // handled below as frown
        }
        else -> mouthStyle
    }

    if (mouthStyle == CustomMouthStyle.AUTO_MOOD && (mood == BlazeMood.WORRIED || mood == BlazeMood.ANGRY)) {
        val frown = Path().apply {
            moveTo(w * 0.45f, h * 0.575f + dy)
            quadraticTo(w * 0.50f, h * 0.53f + dy, w * 0.55f, h * 0.575f + dy)
        }
        drawPath(frown, ink, style = Stroke(mStroke, cap = StrokeCap.Round))
        return
    }

    when (effective) {
        CustomMouthStyle.SWEET_SMILE, CustomMouthStyle.AUTO_MOOD -> {
            val p = Path().apply {
                moveTo(w * 0.445f, h * 0.54f + dy)
                quadraticTo(w * 0.50f, h * 0.59f + dy, w * 0.555f, h * 0.54f + dy)
            }
            drawPath(p, ink, style = Stroke(mStroke, cap = StrokeCap.Round))
        }
        CustomMouthStyle.CAT_W -> {
            val p = Path().apply {
                moveTo(w * 0.435f, h * 0.54f + dy)
                quadraticTo(w * 0.468f, h * 0.58f + dy, w * 0.50f, h * 0.54f + dy)
                quadraticTo(w * 0.532f, h * 0.58f + dy, w * 0.565f, h * 0.54f + dy)
            }
            drawPath(p, ink, style = Stroke(mStroke, cap = StrokeCap.Round))
        }
        CustomMouthStyle.OPEN_YAY -> {
            val p = Path().apply {
                moveTo(w * 0.44f, h * 0.535f + dy)
                lineTo(w * 0.56f, h * 0.535f + dy)
                quadraticTo(w * 0.555f, h * 0.605f + dy, w * 0.50f, h * 0.605f + dy)
                quadraticTo(w * 0.445f, h * 0.605f + dy, w * 0.44f, h * 0.535f + dy)
                close()
            }
            drawPath(p, Color(0xFFFF7A98))
            drawPath(p, ink, style = Stroke(mStroke * 0.9f, join = StrokeJoin.Round))
        }
        CustomMouthStyle.TINY_O -> {
            drawOval(ink, Offset(w * 0.478f, h * 0.535f + dy), Size(w * 0.044f, h * 0.052f), style = Stroke(mStroke))
        }
        CustomMouthStyle.SMIRK_CHEEK -> {
            val p = Path().apply {
                moveTo(w * 0.455f, h * 0.565f + dy)
                quadraticTo(w * 0.515f, h * 0.565f + dy, w * 0.555f, h * 0.532f + dy)
            }
            drawPath(p, ink, style = Stroke(mStroke, cap = StrokeCap.Round))
        }
        CustomMouthStyle.NONE -> Unit
    }
}

private fun DrawScope.drawCustomFaceGear(
    w: Float,
    h: Float,
    dy: Float,
    gear: CustomFaceGear,
    accent: Color,
    cloak: Color,
    ink: Color,
    strokeW: Float
) {
    when (gear) {
        CustomFaceGear.NONE -> Unit
        CustomFaceGear.ROUND_GLASSES -> {
            val gs = (strokeW * 0.85f).coerceAtLeast(2f)
            drawCircle(ink, w * 0.095f, Offset(w * 0.385f, h * 0.44f + dy), style = Stroke(gs))
            drawCircle(ink, w * 0.095f, Offset(w * 0.615f, h * 0.44f + dy), style = Stroke(gs))
            drawLine(ink, Offset(w * 0.48f, h * 0.44f + dy), Offset(w * 0.52f, h * 0.44f + dy), gs, StrokeCap.Round)
        }
        CustomFaceGear.COOL_SHADES -> {
            val lLens = Path().apply {
                moveTo(w * 0.27f, h * 0.39f + dy)
                lineTo(w * 0.49f, h * 0.39f + dy)
                lineTo(w * 0.46f, h * 0.49f + dy)
                lineTo(w * 0.29f, h * 0.49f + dy)
                close()
            }
            val rLens = Path().apply {
                moveTo(w * 0.51f, h * 0.39f + dy)
                lineTo(w * 0.73f, h * 0.39f + dy)
                lineTo(w * 0.71f, h * 0.49f + dy)
                lineTo(w * 0.54f, h * 0.49f + dy)
                close()
            }
            drawPath(lLens, ink)
            drawPath(rLens, ink)
            drawLine(ink, Offset(w * 0.48f, h * 0.405f + dy), Offset(w * 0.52f, h * 0.405f + dy), strokeW, StrokeCap.Round)
            drawLine(Color.White.copy(alpha = 0.55f), Offset(w * 0.31f, h * 0.415f + dy), Offset(w * 0.35f, h * 0.46f + dy), strokeW * 0.6f, StrokeCap.Round)
            drawLine(Color.White.copy(alpha = 0.55f), Offset(w * 0.55f, h * 0.415f + dy), Offset(w * 0.59f, h * 0.46f + dy), strokeW * 0.6f, StrokeCap.Round)
        }
        CustomFaceGear.STAR_CLIP -> {
            drawFourPointStar(Offset(w * 0.66f, h * 0.32f + dy), w * 0.062f, Color(0xFFFFD354))
            drawFourPointStar(Offset(w * 0.66f, h * 0.32f + dy), w * 0.025f, Color.White)
        }
        CustomFaceGear.MINI_HALO -> {
            drawOval(
                color = Color(0xFFFFD354),
                topLeft = Offset(w * 0.32f, h * 0.09f + dy * 1.15f),
                size = Size(w * 0.36f, h * 0.085f),
                style = Stroke(width = (strokeW * 1.25f).coerceAtLeast(2.5f))
            )
            drawOval(
                color = ink.copy(alpha = 0.35f),
                topLeft = Offset(w * 0.32f, h * 0.09f + dy * 1.15f),
                size = Size(w * 0.36f, h * 0.085f),
                style = Stroke(width = (strokeW * 0.45f).coerceAtLeast(1f))
            )
        }
        CustomFaceGear.MUSIC_PHONES -> {
            drawArc(
                color = cloak,
                startAngle = 185f,
                sweepAngle = 170f,
                useCenter = false,
                topLeft = Offset(w * 0.21f, h * 0.19f + dy),
                size = Size(w * 0.58f, h * 0.42f),
                style = Stroke(width = (strokeW * 1.7f).coerceAtLeast(3.5f), cap = StrokeCap.Round)
            )
            drawRoundRect(accent, Offset(w * 0.17f, h * 0.39f + dy), Size(w * 0.085f, h * 0.16f), CornerRadius(w * 0.035f, w * 0.035f))
            drawRoundRect(ink, Offset(w * 0.17f, h * 0.39f + dy), Size(w * 0.085f, h * 0.16f), CornerRadius(w * 0.035f, w * 0.035f), style = Stroke(strokeW * 0.7f))
            drawRoundRect(accent, Offset(w * 0.745f, h * 0.39f + dy), Size(w * 0.085f, h * 0.16f), CornerRadius(w * 0.035f, w * 0.035f))
            drawRoundRect(ink, Offset(w * 0.745f, h * 0.39f + dy), Size(w * 0.085f, h * 0.16f), CornerRadius(w * 0.035f, w * 0.035f), style = Stroke(strokeW * 0.7f))
        }
    }
}

internal fun DrawScope.drawMascotDoodleStrokes(
    strokes: List<MascotDoodleStroke>,
    w: Float,
    h: Float,
    dy: Float = 0f
) {
    strokes.forEach { stroke ->
        if (stroke.points.isEmpty()) return@forEach
        val color = Color(stroke.colorHex)
        val pxWidth = (stroke.widthNorm * w).coerceAtLeast(1.6f)
        if (stroke.points.size == 1) {
            val (nx, ny) = stroke.points[0]
            drawCircle(color = color, radius = pxWidth * 0.52f, center = Offset(nx * w, ny * h + dy))
        } else {
            val path = Path().apply {
                val (sx, sy) = stroke.points[0]
                moveTo(sx * w, sy * h + dy)
                for (i in 1 until stroke.points.size) {
                    val (px, py) = stroke.points[i - 1]
                    val (cx, cy) = stroke.points[i]
                    val midX = (px + cx) * 0.5f * w
                    val midY = (py + cy) * 0.5f * h + dy
                    quadraticTo(px * w, py * h + dy, midX, midY)
                }
                val (lx, ly) = stroke.points.last()
                lineTo(lx * w, ly * h + dy)
            }
            drawPath(
                path = path,
                color = color,
                style = Stroke(width = pxWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
    }
}

private fun DrawScope.drawFourPointStar(center: Offset, radius: Float, color: Color) {
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        quadraticTo(center.x, center.y, center.x + radius, center.y)
        quadraticTo(center.x, center.y, center.x, center.y + radius)
        quadraticTo(center.x, center.y, center.x - radius, center.y)
        quadraticTo(center.x, center.y, center.x, center.y - radius)
        close()
    }
    drawPath(path, color)
}

private fun DrawScope.drawHeart(center: Offset, radius: Float, color: Color) {
    val path = Path().apply {
        val topY = center.y - radius * 0.25f
        moveTo(center.x, center.y + radius * 0.85f)
        cubicTo(center.x - radius * 1.2f, center.y + radius * 0.1f, center.x - radius * 1.1f, center.y - radius * 0.9f, center.x, topY)
        cubicTo(center.x + radius * 1.1f, center.y - radius * 0.9f, center.x + radius * 1.2f, center.y + radius * 0.1f, center.x, center.y + radius * 0.85f)
        close()
    }
    drawPath(path, color)
}
