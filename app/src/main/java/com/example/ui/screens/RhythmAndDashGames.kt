package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.SoundEngine
import com.example.ui.components.ProgressPillBar
import com.example.ui.components.StickerButton
import com.example.ui.components.StickerButtonStyle
import com.example.ui.components.StickerCard
import com.example.ui.components.TopPillBadge
import com.example.ui.theme.LocalLasticPalette
import kotlin.math.abs
import kotlin.random.Random

private data class RhythmNote(
    val id: Int,
    val lane: Int,
    val targetSec: Float,
    val isCrit: Boolean
)

enum class RhythmDifficulty(val label: String, val scrollSec: Float, val minGapSec: Float) {
    EASY("Easy", 2.05f, 0.72f),
    NORMAL("Normal", 1.55f, 0.0f),
    HARD("Hard", 1.25f, 0.0f)
}

enum class PianoTrack(
    val title: String,
    val composer: String,
    val resId: Int,
    val chartSec: Float,
    val beatTimes: List<Float>
) {
    FUR_ELISE(
        title = "Für Elise",
        composer = "Beethoven",
        resId = R.raw.music_fur_elise,
        chartSec = 31.5f,
        beatTimes = listOf(
            2.14f, 2.70f, 3.16f, 3.80f, 4.42f, 5.00f, 5.62f, 6.18f, 6.82f, 7.42f,
            8.02f, 8.64f, 9.28f, 9.84f, 10.32f, 10.98f, 11.90f, 12.44f, 12.90f, 13.74f,
            14.58f, 15.18f, 15.84f, 16.46f, 17.12f, 17.76f, 18.36f, 18.98f, 19.66f, 20.28f,
            21.00f, 21.64f, 22.40f, 22.86f, 23.52f, 24.14f, 24.76f, 25.34f, 25.78f, 26.44f,
            27.14f, 27.64f, 28.26f, 28.88f, 29.36f, 29.98f
        )
    ),
    TURKISH_MARCH(
        title = "Turkish March",
        composer = "Mozart",
        resId = R.raw.music_turkish_march,
        chartSec = 31.5f,
        beatTimes = listOf(
            0.80f, 1.24f, 1.74f, 2.12f, 2.74f, 3.24f, 3.74f, 4.24f, 4.72f, 5.24f,
            5.72f, 6.24f, 6.72f, 7.22f, 8.08f, 8.74f, 9.24f, 9.74f, 10.22f, 10.74f,
            11.24f, 11.74f, 12.24f, 12.72f, 13.24f, 13.72f, 14.24f, 14.72f, 15.22f, 15.98f,
            16.46f, 16.96f, 17.36f, 17.98f, 18.46f, 18.96f, 19.36f, 19.96f, 20.48f, 20.98f,
            21.46f, 21.96f, 22.48f, 22.98f, 23.46f, 24.08f, 24.74f, 25.24f, 25.70f, 26.24f,
            26.74f, 27.24f
        )
    ),
    ENTERTAINER(
        title = "The Entertainer",
        composer = "Scott Joplin",
        resId = R.raw.music_entertainer,
        chartSec = 31.5f,
        beatTimes = listOf(
            1.14f, 1.78f, 2.24f, 2.86f, 3.38f, 4.50f, 7.08f, 7.78f, 8.34f, 8.86f,
            9.34f, 9.80f, 10.66f, 11.12f, 11.66f, 12.26f, 13.06f, 13.90f, 14.54f, 15.18f,
            15.98f, 16.80f, 17.62f, 18.22f, 18.82f, 19.40f, 20.04f, 20.86f, 21.68f, 22.48f,
            23.28f, 23.74f, 24.24f, 24.80f, 25.38f, 25.94f, 26.74f, 27.36f, 27.92f, 28.40f,
            28.88f, 29.48f, 30.06f
        )
    )
}

internal fun computeRhythmCoins(hp: Int, score: Int): Int {
    return if (hp > 0) {
        (14 + score / 550 + if (hp > 75) 3 else 0).coerceIn(15, 25)
    } else {
        (10 + score / 750).coerceIn(10, 16)
    }
}

@Composable
fun StageBeatRhythmGame(
    bestScore: Int,
    soundEngine: SoundEngine,
    onRequestStartPlay: (onGranted: () -> Unit) -> Unit,
    onRoundFinished: (score: Int, coinsEarned: Int) -> Unit,
    onRunningChanged: (Boolean) -> Unit = {}
) {
    val pal = LocalLasticPalette.current
    var selectedTrack by remember { mutableStateOf(PianoTrack.FUR_ELISE) }
    var difficulty by remember { mutableStateOf(RhythmDifficulty.EASY) }
    var running by remember { mutableStateOf(false) }
    var finished by remember { mutableStateOf(false) }
    var roundFinishedHandled by remember { mutableStateOf(false) }
    var lastCoinsEarned by remember { mutableIntStateOf(0) }
    var elapsedSec by remember { mutableFloatStateOf(0f) }
    var score by remember { mutableIntStateOf(0) }
    var combo by remember { mutableIntStateOf(0) }
    var maxCombo by remember { mutableIntStateOf(0) }
    var hp by remember { mutableIntStateOf(100) }
    var judgementText by remember { mutableStateOf("PICK A SONG & TAP TO PLAY") }
    var notes by remember { mutableStateOf<List<RhythmNote>>(emptyList()) }
    var hitIds by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var missedIds by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var pressedLanes by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var flashLane by remember { mutableIntStateOf(-1) }
    var flashUntilSec by remember { mutableFloatStateOf(0f) }
    var flashColor by remember { mutableStateOf(Color.White) }

    DisposableEffect(Unit) {
        onDispose {
            soundEngine.stopPianoTrack()
        }
    }

    LaunchedEffect(running) {
        onRunningChanged(running)
        if (!running) {
            pressedLanes = emptySet()
            flashLane = -1
        }
    }

    fun generateChart(track: PianoTrack, diff: RhythmDifficulty): List<RhythmNote> {
        val list = mutableListOf<RhythmNote>()
        var nextId = 1
        var prevLane = 1
        var lastTime = -10f
        track.beatTimes.forEachIndexed { idx, t ->
            if (diff == RhythmDifficulty.EASY && t - lastTime < diff.minGapSec) return@forEachIndexed
            lastTime = t
            val nextLane = (prevLane + Random.nextInt(1, 4)) % 4
            val isCrit = idx % 6 == 5
            list.add(RhythmNote(nextId, nextLane, t, isCrit))
            nextId++
            if (diff == RhythmDifficulty.HARD && idx % 6 == 2) {
                val chordLane = (nextLane + 2) % 4
                list.add(RhythmNote(nextId, chordLane, t, isCrit = false))
                nextId++
            }
            prevLane = nextLane
        }
        return list
    }

    LaunchedEffect(running, difficulty, selectedTrack) {
        if (!running) return@LaunchedEffect
        var lastNs = 0L
        while (running) {
            withFrameNanos { ns ->
                if (lastNs != 0L) {
                    val dt = ((ns - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    val syncedPos = soundEngine.currentPianoPositionSec()
                    val newElapsed = if (syncedPos != null && syncedPos >= elapsedSec - 0.15f) {
                        maxOf(elapsedSec, syncedPos)
                    } else {
                        elapsedSec + dt
                    }
                    elapsedSec = newElapsed

                    val newlyMissed = mutableListOf<Int>()
                    for (n in notes) {
                        if (n.id !in hitIds && n.id !in missedIds && newElapsed - n.targetSec > 0.30f) {
                            newlyMissed.add(n.id)
                        }
                    }
                    if (newlyMissed.isNotEmpty()) {
                        missedIds = missedIds + newlyMissed
                        combo = 0
                        hp = (hp - 5 * newlyMissed.size).coerceAtLeast(0)
                        judgementText = "MISS!"
                        val missedLane = notes.firstOrNull { it.id == newlyMissed.last() }?.lane ?: -1
                        flashLane = missedLane
                        flashColor = Color(0xFFFF5A5F)
                        flashUntilSec = newElapsed + 0.16f
                    }
                    if (!roundFinishedHandled && (hp <= 0 || newElapsed >= selectedTrack.chartSec)) {
                        roundFinishedHandled = true
                        running = false
                        finished = true
                        soundEngine.stopPianoTrack()
                        val coins = computeRhythmCoins(hp, score)
                        lastCoinsEarned = coins
                        onRoundFinished(score, coins)
                    }
                }
                lastNs = ns
            }
        }
    }

    fun handleLaneTap(lane: Int) {
        if (!running) return
        val candidate = notes
            .filter { it.id !in hitIds && it.id !in missedIds && it.lane == lane && abs(elapsedSec - it.targetSec) <= 0.34f }
            .minByOrNull { abs(elapsedSec - it.targetSec) }
        if (candidate != null) {
            val delta = abs(elapsedSec - candidate.targetSec)
            hitIds = hitIds + candidate.id
            combo += 1
            if (combo > maxCombo) maxCombo = combo
            val mult = if (candidate.isCrit) 2 else 1
            val (label, basePts, heal, burstColor) = when {
                delta <= 0.14f -> RhythmJudgement(if (candidate.isCrit) "CRITICAL!" else "PERFECT", 150, 4, Color(0xFFFFD354))
                delta <= 0.24f -> RhythmJudgement("GREAT", 110, 2, Color(0xFF39D98A))
                else -> RhythmJudgement("GOOD", 75, 1, Color(0xFF36D7E8))
            }
            score += basePts * mult + (combo.coerceAtMost(30) * 3)
            hp = (hp + heal).coerceAtMost(100)
            judgementText = "$label  x$combo"
            flashLane = lane
            flashColor = burstColor
            flashUntilSec = elapsedSec + 0.18f
            soundEngine.playRhythmNote(lane, candidate.isCrit)
        } else {
            // Clear visual/audio feedback on empty lane tap instead of faking a hit
            judgementText = "EARLY / EMPTY"
            flashLane = lane
            flashColor = Color.White.copy(alpha = 0.45f)
            flashUntilSec = elapsedSec + 0.12f
            soundEngine.playTap()
        }
    }

    val laneColors = listOf(Color(0xFF36D7E8), Color(0xFF39D98A), Color(0xFFFF6D8A), Color(0xFF9E7BFF))

    StickerCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Stage Beat Piano Tiles", style = MaterialTheme.typography.titleLarge, color = pal.heading)
                Text("${selectedTrack.title} • ${selectedTrack.composer} • Best: $bestScore pts", style = MaterialTheme.typography.bodyMedium, color = pal.muted)
            }
            TopPillBadge(
                text = "HP $hp%",
                backgroundColor = if (hp > 35) pal.accentSoft else Color(0xFFFFD6DC),
                borderColor = pal.accent
            )
        }

        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PianoTrack.entries.forEach { track ->
                val active = selectedTrack == track
                TopPillBadge(
                    text = track.title,
                    icon = Icons.Filled.MusicNote,
                    backgroundColor = if (active) pal.accent else pal.softFill,
                    textColor = if (active) pal.onAccent else pal.heading,
                    borderColor = if (active) pal.heading else pal.border,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(enabled = !running) {
                            soundEngine.playTap()
                            selectedTrack = track
                        }
                )
            }
        }

        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RhythmDifficulty.entries.forEach { diff ->
                val active = difficulty == diff
                TopPillBadge(
                    text = diff.label,
                    backgroundColor = if (active) pal.primary else pal.softFill,
                    textColor = if (active) pal.onPrimary else pal.heading,
                    borderColor = if (active) pal.heading else pal.border,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(enabled = !running) {
                            soundEngine.playTap()
                            difficulty = diff
                        }
                )
            }
        }

        Spacer(Modifier.height(6.dp))
        ProgressPillBar(
            progress = if (running) (elapsedSec / selectedTrack.chartSec).coerceIn(0f, 1f) else if (finished) 1f else 0f,
            height = 8.dp
        )
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TopPillBadge(text = "SCORE: $score")
            TopPillBadge(text = if (combo >= 5 && judgementText != "MISS!") "COMBO x$combo!" else judgementText, icon = Icons.Filled.MusicNote)
        }
        Spacer(Modifier.height(8.dp))

        // 4-Lane Stage Highway + Touch Keys
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF121426))
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val laneW = w / 4f
                val hitY = h * 0.75f
                val noteH = 22.dp.toPx()
                val noteCorner = 8.dp.toPx()
                val highlightH = 4.dp.toPx()
                val dividerW = 1.dp.toPx()
                val lineW = 4.dp.toPx()

                for (i in 0..3) {
                    if (i in pressedLanes) {
                        drawRect(
                            color = laneColors[i].copy(alpha = 0.28f),
                            topLeft = Offset(i * laneW, 0f),
                            size = Size(laneW, h)
                        )
                    }
                    if (i > 0) {
                        drawLine(
                            color = Color.White.copy(alpha = 0.14f),
                            start = Offset(i * laneW, 0f),
                            end = Offset(i * laneW, h),
                            strokeWidth = dividerW
                        )
                    }
                    val ringCenter = Offset(i * laneW + laneW / 2f, hitY)
                    drawCircle(
                        color = laneColors[i].copy(alpha = if (i in pressedLanes) 0.65f else 0.35f),
                        radius = laneW * 0.22f,
                        center = ringCenter
                    )
                    if (flashLane == i && elapsedSec <= flashUntilSec) {
                        drawCircle(
                            color = flashColor.copy(alpha = 0.85f),
                            radius = laneW * 0.32f,
                            center = ringCenter,
                            style = Stroke(width = 3.dp.toPx())
                        )
                    }
                }

                // Judgment bar
                drawLine(
                    color = Color(0xFF67D6E6),
                    start = Offset(0f, hitY),
                    end = Offset(w, hitY),
                    strokeWidth = lineW
                )

                // Falling notes sized in real dp so they stay chunky & readable on high-DPI phones
                val scrollWin = difficulty.scrollSec
                for (note in notes) {
                    if (note.id in hitIds || note.id in missedIds) continue
                    val dt = note.targetSec - elapsedSec
                    if (dt in -0.28f..scrollWin) {
                        val y = hitY * (1f - dt / scrollWin)
                        val noteColor = if (note.isCrit) Color(0xFFFFD354) else laneColors[note.lane]
                        val pad = laneW * 0.08f
                        drawRoundRect(
                            color = noteColor,
                            topLeft = Offset(note.lane * laneW + pad, y - noteH / 2f),
                            size = Size(laneW - pad * 2f, noteH),
                            cornerRadius = CornerRadius(noteCorner, noteCorner)
                        )
                        drawRoundRect(
                            color = Color.White.copy(alpha = 0.8f),
                            topLeft = Offset(note.lane * laneW + pad + 4.dp.toPx(), y - highlightH / 2f),
                            size = Size(laneW - pad * 2f - 8.dp.toPx(), highlightH),
                            cornerRadius = CornerRadius(highlightH / 2f, highlightH / 2f)
                        )
                    }
                }
            }

            // Bottom 4 Zero-Latency Tap Keys
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(75.dp)
                    .align(Alignment.BottomCenter)
            ) {
                for (lane in 0..3) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .background(laneColors[lane].copy(alpha = if (lane in pressedLanes) 0.44f else 0.22f))
                            .pointerInput(running, lane) {
                                awaitPointerEventScope {
                                    while (true) {
                                        val down = awaitFirstDown(requireUnconsumed = false)
                                        pressedLanes = pressedLanes + lane
                                        handleLaneTap(lane)
                                        do {
                                            val event = awaitPointerEvent()
                                        } while (event.changes.any { it.id == down.id && it.pressed })
                                        pressedLanes = pressedLanes - lane
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "♪",
                            color = Color.White,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        if (finished) {
            TopPillBadge(
                text = if (hp > 0) "STAGE CLEAR! $score PTS • +$lastCoinsEarned COINS • MAX x$maxCombo" else "STAGE FAILED • +$lastCoinsEarned COINS",
                backgroundColor = pal.accentSoft,
                borderColor = pal.accent
            )
            Spacer(Modifier.height(8.dp))
        }
        StickerButton(
            text = if (running) "Playing ${selectedTrack.title}!" else if (finished) "Play ${selectedTrack.title} Again (1 Play)" else "Play ${selectedTrack.title} (1 Play)",
            enabled = !running,
            style = StickerButtonStyle.EMBER_ORANGE,
            onClick = {
                onRequestStartPlay {
                    notes = generateChart(selectedTrack, difficulty)
                    hitIds = emptySet()
                    missedIds = emptySet()
                    pressedLanes = emptySet()
                    flashLane = -1
                    elapsedSec = 0f
                    score = 0
                    combo = 0
                    maxCombo = 0
                    hp = 100
                    lastCoinsEarned = 0
                    roundFinishedHandled = false
                    judgementText = "GET READY!"
                    finished = false
                    soundEngine.playPianoTrack(selectedTrack.resId)
                    running = true
                }
            },
            testTag = "arcade_rhythm_start"
        )
    }
}

private data class RhythmJudgement(
    val label: String,
    val basePts: Int,
    val heal: Int,
    val burstColor: Color
)
