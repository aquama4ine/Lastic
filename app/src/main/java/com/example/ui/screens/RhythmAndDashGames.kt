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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.SoundEngine
import com.example.ui.components.ProgressPillBar
import com.example.ui.components.StickerButton
import com.example.ui.components.StickerButtonStyle
import com.example.ui.components.StickerCard
import com.example.ui.components.TopPillBadge
import com.example.ui.theme.LocalLasticPalette
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random

internal data class RhythmNote(
    val id: Int,
    val lane: Int,
    val targetSec: Float,
    val isCrit: Boolean,
    val isChord: Boolean = false
)

internal fun generatePianoChart(
    track: PianoTrack,
    diff: RhythmDifficulty,
    seed: Int = track.ordinal * 97 + diff.ordinal * 31
): List<RhythmNote> {
    val rng = Random(seed)
    val baseEvents = track.beatEvents
    val selected = mutableListOf<PianoBeatEvent>()
    var lastTime = -10f

    // 1. Filter real audio onsets by strength tier & difficulty minimum gap
    for (ev in baseEvents) {
        if (ev.strength < diff.minStrength) continue
        if (ev.timeSec - lastTime < diff.minGapSec) continue
        selected.add(ev)
        lastTime = ev.timeSec
    }

    // 2. For Master & Insane, weave in tight beat-synced fills inside wide gaps
    val finalEvents = if (diff.addSubdivisions) {
        val expanded = mutableListOf<PianoBeatEvent>()
        val fillStep = if (diff == RhythmDifficulty.INSANE) 0.145f else 0.19f
        val gapTrigger = if (diff == RhythmDifficulty.INSANE) 0.30f else 0.40f
        for (i in selected.indices) {
            val cur = selected[i]
            expanded.add(cur)
            if (i < selected.lastIndex) {
                val next = selected[i + 1]
                val gap = next.timeSec - cur.timeSec
                if (gap >= gapTrigger) {
                    val fillCount = if (diff == RhythmDifficulty.INSANE) {
                        ((gap / fillStep).toInt() - 1).coerceIn(1, 3)
                    } else {
                        1
                    }
                    val step = gap / (fillCount + 1)
                    for (k in 1..fillCount) {
                        expanded.add(PianoBeatEvent(cur.timeSec + step * k, strength = 1))
                    }
                }
            }
        }
        expanded
    } else {
        selected
    }

    // 3. Assign musical lane patterns (flowing stairs, trills, and safe 2-thumb chords)
    val list = mutableListOf<RhythmNote>()
    var nextId = 1
    var prevLane = rng.nextInt(0, 4)
    var dir = if (rng.nextBoolean()) 1 else -1

    finalEvents.forEachIndexed { idx, ev ->
        val patternRoll = idx % 8
        val lane = when {
            patternRoll in 0..3 -> {
                // Smooth stair run
                var candidate = prevLane + dir
                if (candidate !in 0..3) {
                    dir = -dir
                    candidate = (prevLane + dir).coerceIn(0, 3)
                }
                candidate
            }
            patternRoll == 4 || patternRoll == 5 -> {
                // Alternating trill / zig-zag jump
                val offset = if (rng.nextBoolean()) 2 else 1
                (prevLane + offset) % 4
            }
            else -> {
                // Fresh non-repeating lane
                (prevLane + rng.nextInt(1, 4)) % 4
            }
        }

        val isCrit = ev.strength >= 3 && (idx % 3 == 0)
        val wantsChord = diff.chordEvery > 0 &&
            (ev.strength >= 2 || diff == RhythmDifficulty.INSANE) &&
            idx % diff.chordEvery == (diff.chordEvery - 1)

        if (wantsChord) {
            val chordLane = when (lane) {
                0 -> if (rng.nextBoolean()) 2 else 3
                1 -> 3
                2 -> 0
                else -> if (rng.nextBoolean()) 0 else 1
            }
            list.add(RhythmNote(nextId++, lane, ev.timeSec, isCrit = isCrit, isChord = true))
            list.add(RhythmNote(nextId++, chordLane, ev.timeSec, isCrit = false, isChord = true))
        } else {
            list.add(RhythmNote(nextId++, lane, ev.timeSec, isCrit = isCrit, isChord = false))
        }
        prevLane = lane
    }

    return list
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
    var difficulty by remember { mutableStateOf(RhythmDifficulty.NORMAL) }
    var running by remember { mutableStateOf(false) }
    var finished by remember { mutableStateOf(false) }
    var roundFinishedHandled by remember { mutableStateOf(false) }
    var lastCoinsEarned by remember { mutableIntStateOf(0) }
    var elapsedSec by remember { mutableFloatStateOf(0f) }
    var score by remember { mutableIntStateOf(0) }
    var combo by remember { mutableIntStateOf(0) }
    var maxCombo by remember { mutableIntStateOf(0) }
    var hp by remember { mutableIntStateOf(100) }
    var judgementText by remember { mutableStateOf("PICK A SONG & DIFFICULTY") }
    var notes by remember { mutableStateOf<List<RhythmNote>>(emptyList()) }
    var hitIds by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var missedIds by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var pressedLanes by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var flashLane by remember { mutableIntStateOf(-1) }
    var flashUntilSec by remember { mutableFloatStateOf(0f) }
    var flashColor by remember { mutableStateOf(Color.White) }
    var barPulseUntilSec by remember { mutableFloatStateOf(0f) }

    val previewNoteCount = remember(selectedTrack, difficulty) {
        generatePianoChart(selectedTrack, difficulty).size
    }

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

    LaunchedEffect(running, difficulty, selectedTrack) {
        if (!running) return@LaunchedEffect
        var lastNs = 0L
        val missCutoff = difficulty.hitWindowSec + 0.04f
        while (running) {
            withFrameNanos { ns ->
                if (lastNs != 0L) {
                    val dt = ((ns - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    // Drift-corrected audio-clock follower: 60-120 FPS smooth + tight music lock
                    val predicted = elapsedSec + dt
                    val syncedPos = soundEngine.currentPianoPositionSec()
                    val newElapsed = if (syncedPos != null) {
                        val drift = syncedPos - predicted
                        if (abs(drift) > 0.12f) {
                            syncedPos
                        } else {
                            (predicted + drift * 0.25f).coerceAtLeast(0f)
                        }
                    } else {
                        predicted
                    }
                    elapsedSec = newElapsed

                    val newlyMissed = mutableListOf<Int>()
                    for (n in notes) {
                        if (n.id !in hitIds && n.id !in missedIds && newElapsed - n.targetSec > missCutoff) {
                            newlyMissed.add(n.id)
                        }
                    }
                    if (newlyMissed.isNotEmpty()) {
                        missedIds = missedIds + newlyMissed
                        combo = 0
                        hp = (hp - difficulty.missHpPenalty * newlyMissed.size).coerceAtLeast(0)
                        judgementText = "MISS!"
                        val missedLane = notes.firstOrNull { it.id == newlyMissed.last() }?.lane ?: -1
                        flashLane = missedLane
                        flashColor = Color(0xFFFF5A5F)
                        flashUntilSec = newElapsed + 0.15f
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
        val window = difficulty.hitWindowSec
        val candidate = notes
            .filter {
                it.id !in hitIds &&
                    it.id !in missedIds &&
                    it.lane == lane &&
                    abs(elapsedSec - it.targetSec) <= window
            }
            .minByOrNull { abs(elapsedSec - it.targetSec) }

        if (candidate != null) {
            val delta = abs(elapsedSec - candidate.targetSec)
            hitIds = hitIds + candidate.id
            combo += 1
            if (combo > maxCombo) maxCombo = combo
            val mult = (if (candidate.isCrit) 2f else 1f) * difficulty.scoreMult
            val perfectWin = (window * 0.42f).coerceAtLeast(0.065f)
            val greatWin = (window * 0.72f).coerceAtLeast(0.115f)
            val (label, basePts, heal, burstColor) = when {
                delta <= perfectWin -> RhythmJudgement(
                    if (candidate.isCrit) "CRITICAL!" else "PERFECT",
                    150,
                    3,
                    Color(0xFFFFD354)
                )
                delta <= greatWin -> RhythmJudgement("GREAT", 110, 2, Color(0xFF39D98A))
                else -> RhythmJudgement("GOOD", 75, 1, Color(0xFF36D7E8))
            }
            score += (basePts * mult).roundToInt() + (combo.coerceAtMost(40) * 3)
            hp = (hp + heal).coerceAtMost(100)
            judgementText = "$label  x$combo"
            flashLane = lane
            flashColor = burstColor
            flashUntilSec = elapsedSec + 0.16f
            if (candidate.isCrit || candidate.isChord) {
                barPulseUntilSec = elapsedSec + 0.12f
            }
            soundEngine.playRhythmNote(lane, candidate.isCrit || candidate.isChord)
        } else {
            judgementText = "EARLY / EMPTY"
            flashLane = lane
            flashColor = Color.White.copy(alpha = 0.45f)
            flashUntilSec = elapsedSec + 0.10f
            soundEngine.playTap()
        }
    }

    val laneColors = listOf(Color(0xFF36D7E8), Color(0xFF39D98A), Color(0xFFFF6D8A), Color(0xFF9E7BFF))
    val diffStars = "★".repeat(difficulty.stars)

    StickerCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Stage Beat Piano Tiles", style = MaterialTheme.typography.titleLarge, color = pal.heading)
                Text(
                    "${selectedTrack.title} • ${selectedTrack.composer} • Best: $bestScore",
                    style = MaterialTheme.typography.bodyMedium,
                    color = pal.muted
                )
            }
            TopPillBadge(
                text = "HP $hp%",
                backgroundColor = if (hp > 35) pal.accentSoft else Color(0xFFFFD6DC),
                borderColor = pal.accent
            )
        }

        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TopPillBadge(text = "${selectedTrack.bpm} BPM")
            TopPillBadge(text = "$previewNoteCount NOTES")
            TopPillBadge(
                text = diffStars,
                backgroundColor = if (difficulty.stars >= 5) Color(0xFFFFD6DC) else pal.accentSoft,
                borderColor = if (difficulty.stars >= 5) Color(0xFFD93B4E) else pal.accent
            )
        }

        Spacer(Modifier.height(8.dp))
        Text(
            "Songs (${PianoTrack.entries.size})",
            style = MaterialTheme.typography.labelMedium,
            color = pal.muted
        )
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PianoTrack.entries.forEach { track ->
                val active = selectedTrack == track
                TopPillBadge(
                    text = "${track.title} • LV.${track.baseLevel}",
                    icon = Icons.Filled.MusicNote,
                    backgroundColor = if (active) pal.accent else pal.softFill,
                    textColor = if (active) pal.onAccent else pal.heading,
                    borderColor = if (active) pal.heading else pal.border,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(999.dp))
                        .testTag("piano_song_${track.name.lowercase()}")
                        .clickable(enabled = !running) {
                            soundEngine.playTap()
                            selectedTrack = track
                        }
                )
            }
        }

        Spacer(Modifier.height(6.dp))
        Text(
            "Difficulty (${RhythmDifficulty.entries.size} Tiers)",
            style = MaterialTheme.typography.labelMedium,
            color = pal.muted
        )
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            RhythmDifficulty.entries.forEach { diff ->
                val active = difficulty == diff
                val bossTier = diff.stars >= 5
                TopPillBadge(
                    text = "${diff.label} ${"★".repeat(diff.stars)}",
                    backgroundColor = when {
                        active && bossTier -> Color(0xFFD93B4E)
                        active -> pal.primary
                        else -> pal.softFill
                    },
                    textColor = when {
                        active && bossTier -> Color.White
                        active -> pal.onPrimary
                        else -> pal.heading
                    },
                    borderColor = if (active) pal.heading else pal.border,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(999.dp))
                        .testTag("piano_diff_${diff.name.lowercase()}")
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
            TopPillBadge(
                text = if (combo >= 5 && judgementText != "MISS!") "COMBO x$combo!" else judgementText,
                icon = Icons.Filled.MusicNote
            )
        }
        Spacer(Modifier.height(8.dp))

        // 4-Lane Stage Highway + Touch Keys
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(312.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF121426))
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val laneW = w / 4f
                val hitY = h * 0.76f
                val noteH = 22.dp.toPx()
                val noteCorner = 8.dp.toPx()
                val highlightH = 4.dp.toPx()
                val dividerW = 1.dp.toPx()
                val pulsing = elapsedSec <= barPulseUntilSec
                val lineW = (if (pulsing) 6.dp else 4.dp).toPx()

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
                        color = laneColors[i].copy(alpha = if (i in pressedLanes) 0.68f else 0.35f),
                        radius = laneW * 0.22f,
                        center = ringCenter
                    )
                    if (flashLane == i && elapsedSec <= flashUntilSec) {
                        drawCircle(
                            color = flashColor.copy(alpha = 0.88f),
                            radius = laneW * 0.34f,
                            center = ringCenter,
                            style = Stroke(width = 3.dp.toPx())
                        )
                    }
                }

                // Judgment bar (pulses on crit/chord hits)
                drawLine(
                    color = if (pulsing) Color(0xFFFFD354) else Color(0xFF67D6E6),
                    start = Offset(0f, hitY),
                    end = Offset(w, hitY),
                    strokeWidth = lineW
                )

                val scrollWin = difficulty.scrollSec
                for (note in notes) {
                    if (note.id in hitIds || note.id in missedIds) continue
                    val dt = note.targetSec - elapsedSec
                    if (dt in -0.26f..scrollWin) {
                        val y = hitY * (1f - dt / scrollWin)
                        val noteColor = when {
                            note.isCrit -> Color(0xFFFFD354)
                            note.isChord -> Color(0xFFFF9248)
                            else -> laneColors[note.lane]
                        }
                        val pad = laneW * 0.08f
                        drawRoundRect(
                            color = noteColor,
                            topLeft = Offset(note.lane * laneW + pad, y - noteH / 2f),
                            size = Size(laneW - pad * 2f, noteH),
                            cornerRadius = CornerRadius(noteCorner, noteCorner)
                        )
                        if (note.isChord) {
                            drawRoundRect(
                                color = Color.White.copy(alpha = 0.9f),
                                topLeft = Offset(note.lane * laneW + pad, y - noteH / 2f),
                                size = Size(laneW - pad * 2f, noteH),
                                cornerRadius = CornerRadius(noteCorner, noteCorner),
                                style = Stroke(width = 2.dp.toPx())
                            )
                        }
                        drawRoundRect(
                            color = Color.White.copy(alpha = 0.82f),
                            topLeft = Offset(note.lane * laneW + pad + 4.dp.toPx(), y - highlightH / 2f),
                            size = Size(laneW - pad * 2f - 8.dp.toPx(), highlightH),
                            cornerRadius = CornerRadius(highlightH / 2f, highlightH / 2f)
                        )
                    }
                }
            }

            // Bottom 4 Zero-Latency Multi-Touch Keys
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
                text = if (hp > 0) "CLEAR! $score PTS • +$lastCoinsEarned COINS • MAX x$maxCombo" else "FAILED • +$lastCoinsEarned COINS",
                backgroundColor = pal.accentSoft,
                borderColor = pal.accent
            )
            Spacer(Modifier.height(8.dp))
        }
        StickerButton(
            text = if (running) {
                "Playing ${selectedTrack.title} (${difficulty.label})"
            } else if (finished) {
                "Replay ${selectedTrack.title} • ${difficulty.label} (1 Play)"
            } else {
                "Play ${selectedTrack.title} • ${difficulty.label} (1 Play)"
            },
            enabled = !running,
            style = StickerButtonStyle.EMBER_ORANGE,
            onClick = {
                onRequestStartPlay {
                    notes = generatePianoChart(selectedTrack, difficulty)
                    hitIds = emptySet()
                    missedIds = emptySet()
                    pressedLanes = emptySet()
                    flashLane = -1
                    barPulseUntilSec = 0f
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
