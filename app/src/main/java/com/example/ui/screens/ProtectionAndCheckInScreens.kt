package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.audio.SoundEngine
import com.example.data.engine.CheckInClaim
import com.example.data.engine.CheckInOutcome
import com.example.data.engine.HonestyEngine
import com.example.data.engine.MascotPersonality
import com.example.data.model.BlazeMood
import com.example.data.model.UserProfile
import com.example.protection.ProtectionMonitor
import com.example.protection.StopAlertNotifier
import com.example.ui.components.BlazeMascot
import com.example.ui.components.BlazeSpeechRow
import com.example.ui.components.ConfettiBurst
import com.example.ui.components.ProgressPillBar
import com.example.ui.components.StickerButton
import com.example.ui.components.StickerButtonStyle
import com.example.ui.components.StickerCard
import com.example.ui.components.StreakGoalRing
import com.example.ui.components.TopPillBadge
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.LocalEmberA11y
import com.example.ui.theme.LocalLasticPalette
import com.example.ui.theme.LocalLasticStyle
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun DelayGateScreen(
    delaySeconds: Int,
    soundEngine: SoundEngine,
    strictMathGuardEnabled: Boolean = false,
    onGoBackSafe: () -> Unit,
    onContinueToLagMode: () -> Unit
) {
    val safeTotal = delaySeconds.coerceIn(HonestyEngine.MIN_DELAY_SECONDS, HonestyEngine.MAX_DELAY_SECONDS)
    var remaining by remember(safeTotal) { mutableIntStateOf(safeTotal) }
    val quoteIndex = ((safeTotal - remaining) / 6).coerceAtLeast(0) % HonestyEngine.gateQuotes.size
    val (quote, author) = HonestyEngine.gateQuotes[quoteIndex]

    val mathA = remember { kotlin.random.Random.nextInt(12, 29) }
    val mathB = remember { kotlin.random.Random.nextInt(7, 19) }
    val expectedSum = mathA + mathB
    var mathInput by remember { mutableStateOf("") }
    val mathSolved = !strictMathGuardEnabled || mathInput.trim().toIntOrNull() == expectedSum

    val context = LocalContext.current
    LaunchedEffect(Unit) {
        ProtectionMonitor.setPracticeMonitor(true)
        ProtectionMonitor.onBlockedContextDetected()
        StopAlertNotifier.postStopNotification(
            context = context,
            isVideoDetected = false,
            isAdultSiteDetected = true,
            isIncognitoDetected = true,
            neutralMode = false
        )
        soundEngine.playGateBlocked()
        while (remaining > 0) {
            delay(1000L)
            remaining -= 1
            if (remaining in 1..5) {
                soundEngine.playCountdownTick()
            }
        }
    }

    val pal = LocalLasticPalette.current
    val progress = 1f - (remaining.toFloat() / safeTotal.coerceAtLeast(1).toFloat())
    val countdownText = remember(remaining) {
        if (remaining >= 60) {
            String.format(java.util.Locale.US, "%d:%02d", remaining / 60, remaining % 60)
        } else {
            remaining.toString()
        }
    }
    val countdownUnit = if (remaining >= 60) "MINUTES" else "SECONDS"
    val scroll = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(horizontal = 22.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TopPillBadge(text = "INCOGNITO GATE")
            TopPillBadge(text = "FREE")
        }

        Spacer(Modifier.height(14.dp))
        BlazeMascot(mood = BlazeMood.WORRIED, size = 84.dp)
        Spacer(Modifier.height(10.dp))
        Text(
            text = "Hold on.\nBreathe.",
            style = MaterialTheme.typography.displayLarge,
            color = pal.heading,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(18.dp))
        StreakGoalRing(
            progress = progress,
            centerValue = countdownText,
            centerLabel = countdownUnit,
            ringSize = 176.dp,
            strokeWidth = 14.dp,
            activeColor = pal.primary
        )

        Spacer(Modifier.height(18.dp))
        StickerCard(
            modifier = Modifier.fillMaxWidth(),
            backgroundColor = pal.softFill
        ) {
            Text(quote, style = MaterialTheme.typography.titleMedium, color = pal.heading)
            Spacer(Modifier.height(4.dp))
            Text(author, style = MaterialTheme.typography.bodyMedium, color = pal.muted)
        }

        if (strictMathGuardEnabled && remaining == 0) {
            Spacer(Modifier.height(14.dp))
            StickerCard(
                modifier = Modifier.fillMaxWidth(),
                backgroundColor = pal.accentSoft,
                borderColor = pal.accent
            ) {
                Text("STRICT MATH GUARD (PRO)", style = MaterialTheme.typography.labelMedium, color = pal.heading)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Solve $mathA + $mathB to prove your prefrontal cortex is awake:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = pal.primary
                )
                Spacer(Modifier.height(8.dp))
                androidx.compose.material3.OutlinedTextField(
                    value = mathInput,
                    onValueChange = { mathInput = it.filter { c -> c.isDigit() }.take(3) },
                    placeholder = { Text("Answer") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Spacer(Modifier.height(20.dp))
        StickerButton(
            text = "Go back",
            onClick = {
                soundEngine.playTap()
                ProtectionMonitor.onBlockedContextClosed()
                onGoBackSafe()
            },
            style = StickerButtonStyle.PRIMARY_BLACK,
            testTag = "delay_gate_go_back"
        )
        Spacer(Modifier.height(10.dp))
        StickerButton(
            text = if (remaining > 0) "Wait $countdownText to continue"
            else if (!mathSolved) "Solve math guard above"
            else "Continue (15m pass)",
            onClick = {
                soundEngine.playTap()
                ProtectionMonitor.activateLagMode()
                onContinueToLagMode()
            },
            enabled = remaining == 0 && mathSolved,
            style = StickerButtonStyle.SECONDARY_WHITE,
            testTag = "delay_gate_continue"
        )
    }
}

@Composable
fun TsundereStreakReminderBanner(
    streakDays: Long,
    modifier: Modifier = Modifier,
    onTapClose: (() -> Unit)? = null
) {
    val pal = LocalLasticPalette.current
    val a11y = LocalEmberA11y.current
    val activeMascot = LocalLasticStyle.current.mascot
    val persona = remember(activeMascot) { MascotPersonality.forStyle(activeMascot) }
    val message = remember(persona, streakDays) { persona.topStreakReminder(streakDays) }
    var replayCount by remember(message) { mutableIntStateOf(0) }
    var talking by remember(message) { mutableStateOf(!a11y.reduceMotion) }

    LaunchedEffect(message, replayCount, a11y.reduceMotion) {
        if (a11y.reduceMotion) {
            talking = false
            return@LaunchedEffect
        }
        talking = true
        delay(2400L)
        talking = false
    }

    val badgeText = if (streakDays > 0L) {
        val unit = if (streakDays == 1L) "DAY" else "DAYS"
        "DON'T LOSE $streakDays $unit!"
    } else {
        "DON'T RUIN DAY 1!"
    }
    val crimson = Color(0xFFD93B4E)
    val bannerBg = if (pal.isDark) Color(0xFF2B1216) else Color(0xFFFFF4F5)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .testTag("tsundere_streak_reminder_banner"),
        shape = RoundedCornerShape(18.dp),
        color = bannerBg,
        border = BorderStroke(2.dp, crimson),
        shadowElevation = 4.dp,
        onClick = {
            if (!a11y.reduceMotion) replayCount++
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BlazeMascot(
                mood = BlazeMood.ANGRY,
                size = 48.dp,
                talking = talking
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = crimson
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (pal.isDark) Color(0xFFFFEBEE) else Color(0xFF141722),
                    maxLines = 3
                )
            }
            if (onTapClose != null) {
                Spacer(Modifier.width(6.dp))
                Surface(
                    onClick = onTapClose,
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF141722),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("tsundere_banner_close_btn")
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "CLOSE",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LagModeScreen(
    soundEngine: SoundEngine,
    streakDays: Long = 0L,
    onClosedSafe: () -> Unit,
    onSimulateVideoWarning: () -> Unit
) {
    val pal = LocalLasticPalette.current
    val a11y = LocalEmberA11y.current
    var taps by remember { mutableIntStateOf(0) }
    var jitterX by remember { mutableIntStateOf(0) }
    var jitterY by remember { mutableIntStateOf(0) }
    var framePhase by remember { mutableIntStateOf(0) }

    // 12 FPS throttled frame cadence (83ms) visual pacing indicator
    LaunchedEffect(Unit) {
        ProtectionMonitor.activateLagMode()
        while (true) {
            delay(83L) // ~12 FPS
            framePhase = (framePhase + 1) % 12
        }
    }

    val quote = HonestyEngine.lagTapQuotes[taps.coerceAtMost(HonestyEngine.lagTapQuotes.lastIndex)]
    val scroll = rememberScrollState()

    Column(modifier = Modifier.fillMaxSize()) {
        TsundereStreakReminderBanner(
            streakDays = streakDays,
            onTapClose = {
                ProtectionMonitor.onBlockedContextClosed()
                onClosedSafe()
            }
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(scroll)
                .padding(horizontal = 20.dp, vertical = 10.dp)
        ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TopPillBadge(text = "INCOGNITO")
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TopPillBadge(text = "FREE")
                TopPillBadge(
                    text = "12 FPS",
                    backgroundColor = pal.primary,
                    textColor = pal.onPrimary,
                    borderColor = pal.heading,
                    modifier = Modifier.testTag("lag_fps_badge")
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        StickerCard(
            modifier = Modifier.fillMaxWidth(),
            backgroundColor = pal.background,
            borderColor = pal.heading
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BlazeMascot(mood = BlazeMood.WORRIED, size = 54.dp)
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Lag mode is on", style = MaterialTheme.typography.titleMedium, color = pal.heading)
                    Text(
                        "Just stop it already. You know it's never worth it.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = pal.secondary
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            // 5 progress segments
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                for (i in 0 until 5) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(10.dp)
                            .background(
                                color = if (i < taps) pal.accent else pal.softFill,
                                shape = RoundedCornerShape(999.dp)
                            )
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            val tapButtonLabel = if (taps < 5) "Turn off (${taps + 1} of 5)" else "Confirm turn off (unlocked)"
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset {
                        if (a11y.reduceMotion) IntOffset.Zero
                        else IntOffset(jitterX, jitterY)
                    }
            ) {
                StickerButton(
                    text = tapButtonLabel,
                    onClick = {
                        val finished = ProtectionMonitor.tapTurnOffLagMode()
                        taps = (taps + 1).coerceAtMost(5)
                        soundEngine.playLagStepTap(taps)
                        if (!finished) {
                            jitterX = listOf(-14, 14, -8, 12, 0)[taps % 5]
                            jitterY = listOf(4, -4, 6, -3, 0)[taps % 5]
                        } else {
                            onSimulateVideoWarning()
                        }
                    },
                    style = StickerButtonStyle.SECONDARY_WHITE,
                    testTag = "lag_turn_off_button"
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        // Throttled 12 FPS page simulation blocks
        repeat(2) { idx ->
            val alpha = if ((framePhase + idx) % 4 == 0) 0.55f else 0.9f
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .padding(vertical = 4.dp),
                shape = RoundedCornerShape(16.dp),
                color = pal.softFill.copy(alpha = alpha),
                border = BorderStroke(1.5.dp, pal.border)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (idx == 1) {
                        Text("Page is lagging at 12 FPS...", style = MaterialTheme.typography.bodyMedium, color = pal.muted)
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        StickerCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("lag_quote_card"),
            backgroundColor = pal.softFill
        ) {
            Text(quote, style = MaterialTheme.typography.titleMedium, color = pal.heading)
            Spacer(Modifier.height(4.dp))
            Text(
                "\"Wait till the enchantment fades and you can see things as they are.\" — Epictetus",
                style = MaterialTheme.typography.bodyMedium,
                color = pal.muted
            )
        }

        Spacer(Modifier.height(16.dp))
        StickerButton(
            text = "Close blocked tab now",
            onClick = {
                ProtectionMonitor.onBlockedContextClosed()
                onClosedSafe()
            },
            style = StickerButtonStyle.PRIMARY_BLACK,
            testTag = "lag_close_tab"
        )
        Spacer(Modifier.height(6.dp))
        TextButton(
            onClick = onSimulateVideoWarning,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) {
            Text("Preview 20s video warning", style = MaterialTheme.typography.labelLarge, color = pal.secondary)
        }
        }
    }
}

@Composable
fun VideoWarningScreen(
    streakDays: Long = 0L,
    onCloseTab: () -> Unit,
    onKeepWatching: () -> Unit
) {
    val pal = LocalLasticPalette.current
    val context = LocalContext.current
    val scroll = rememberScrollState()
    LaunchedEffect(streakDays) {
        StopAlertNotifier.postStopNotification(
            context = context,
            isVideoDetected = true,
            isAdultSiteDetected = true,
            isIncognitoDetected = true,
            neutralMode = false,
            streakDays = streakDays
        )
    }
    Column(modifier = Modifier.fillMaxSize()) {
        TsundereStreakReminderBanner(
            streakDays = streakDays,
            onTapClose = {
                ProtectionMonitor.onBlockedContextClosed()
                onCloseTab()
            }
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(scroll)
                .padding(horizontal = 22.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
        // Simulated paused video blackout box
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp),
            shape = RoundedCornerShape(20.dp),
            color = Color(0xFF111111)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Filled.Warning, contentDescription = "Paused", tint = pal.accent, modifier = Modifier.size(34.dp))
                Spacer(Modifier.height(6.dp))
                Text("VIDEO PAUSED AT 20 SECONDS", style = MaterialTheme.typography.labelLarge, color = Color.White)
            }
        }

        Spacer(Modifier.height(18.dp))
        StickerCard(
            modifier = Modifier.fillMaxWidth(),
            borderColor = pal.heading
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val warnPersona = MascotPersonality.forStyle(LocalLasticStyle.current.mascot)
                val warnA11y = LocalEmberA11y.current
                var warnTalking by remember(warnPersona.videoWarningHeadline) { mutableStateOf(!warnA11y.reduceMotion) }
                LaunchedEffect(warnPersona.videoWarningHeadline, warnA11y.reduceMotion) {
                    if (!warnA11y.reduceMotion) {
                        warnTalking = true
                        delay(2200L)
                        warnTalking = false
                    } else {
                        warnTalking = false
                    }
                }
                BlazeMascot(mood = BlazeMood.ANGRY, size = 80.dp, talking = warnTalking)
                Spacer(Modifier.height(10.dp))
                Text(
                    text = warnPersona.videoWarningHeadline,
                    style = MaterialTheme.typography.headlineMedium,
                    color = pal.heading,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = warnPersona.videoWarningBody,
                    style = MaterialTheme.typography.bodyLarge,
                    color = pal.secondary,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(18.dp))
                StickerButton(
                    text = "Close this tab",
                    onClick = {
                        ProtectionMonitor.onBlockedContextClosed()
                        onCloseTab()
                    },
                    style = StickerButtonStyle.PRIMARY_BLACK,
                    testTag = "video_warning_close"
                )
                Spacer(Modifier.height(10.dp))
                StickerButton(
                    text = "Keep watching",
                    onClick = onKeepWatching,
                    style = StickerButtonStyle.SECONDARY_WHITE,
                    testTag = "video_warning_keep"
                )
            }
        }
        }
    }
}

@Composable
fun StillWatchingScreen(
    streakDays: Long = 0L,
    onCloseBetterThanThis: () -> Unit,
    onContinueAnywayToCheckIn: (simulatedStaySeconds: Long) -> Unit
) {
    val pal = LocalLasticPalette.current
    val scroll = rememberScrollState()
    Column(modifier = Modifier.fillMaxSize()) {
        TsundereStreakReminderBanner(
            streakDays = streakDays,
            onTapClose = {
                ProtectionMonitor.onBlockedContextClosed()
                onCloseBetterThanThis()
            }
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(scroll)
                .padding(horizontal = 22.dp, vertical = 10.dp)
        ) {
        TopPillBadge(text = "YOU CHOSE THIS", backgroundColor = pal.accentSoft, borderColor = pal.accent)
        Spacer(Modifier.height(12.dp))
        val stillPersona = MascotPersonality.forStyle(LocalLasticStyle.current.mascot)
        val stillA11y = LocalEmberA11y.current
        var stillTalking by remember(stillPersona.stillWatchingHeadline) { mutableStateOf(!stillA11y.reduceMotion) }
        LaunchedEffect(stillPersona.stillWatchingHeadline, stillA11y.reduceMotion) {
            if (!stillA11y.reduceMotion) {
                stillTalking = true
                delay(2200L)
                stillTalking = false
            } else {
                stillTalking = false
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            BlazeMascot(mood = BlazeMood.ANGRY, size = 78.dp, talking = stillTalking)
            Spacer(Modifier.width(12.dp))
            Text(
                stillPersona.stillWatchingHeadline,
                style = MaterialTheme.typography.headlineLarge,
                color = pal.heading
            )
        }
        Spacer(Modifier.height(12.dp))
        Text(
            stillPersona.stillWatchingBody,
            style = MaterialTheme.typography.bodyLarge,
            color = pal.secondary
        )
        Spacer(Modifier.height(16.dp))

        StickerCard(
            modifier = Modifier.fillMaxWidth(),
            borderColor = pal.heading,
            tiltDegrees = -2f
        ) {
            Text(
                "Imagine searching for the love of your life while you can't even control your own hand.",
                style = MaterialTheme.typography.titleLarge,
                color = pal.heading
            )
        }

        Spacer(Modifier.height(14.dp))
        Text(
            "Five minutes of a screen, and you're trading away your self-respect for pixels.",
            style = MaterialTheme.typography.titleMedium,
            color = pal.primary
        )

        Spacer(Modifier.height(22.dp))
        StickerButton(
            text = "I'm better than this. Close it",
            onClick = {
                ProtectionMonitor.onBlockedContextClosed()
                onCloseBetterThanThis()
            },
            style = StickerButtonStyle.PRIMARY_BLACK,
            testTag = "still_watching_close"
        )
        Spacer(Modifier.height(10.dp))
        StickerButton(
            text = "Continue anyway",
            onClick = {
                // Declined all distractions — starts >60s timer unless closed promptly
                ProtectionMonitor.onDeclinedAllDistractions(simulatedElapsedSeconds = 90L)
                onContinueAnywayToCheckIn(90L)
            },
            style = StickerButtonStyle.SECONDARY_WHITE,
            testTag = "still_watching_continue"
        )
        }
    }
}

@Composable
fun CheckInScreen(
    onSubmitClaim: (CheckInClaim) -> Unit
) {
    val pal = LocalLasticPalette.current
    val scroll = rememberScrollState()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(horizontal = 22.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            TopPillBadge(text = "CHECK IN")
        }
        Spacer(Modifier.height(14.dp))
        val checkInPersona = MascotPersonality.forStyle(LocalLasticStyle.current.mascot)
        BlazeSpeechRow(
            mood = BlazeMood.CURIOUS,
            message = checkInPersona.checkInPrompt
        )
        Spacer(Modifier.weight(1f))
        Spacer(Modifier.height(28.dp))

        // Three buttons in exact order: beat, failed, watched but stopped
        StickerButton(
            text = "I beat the urge",
            onClick = { onSubmitClaim(CheckInClaim.BEAT_URGE) },
            style = StickerButtonStyle.PRIMARY_BLACK,
            testTag = "checkin_beat_urge"
        )
        Spacer(Modifier.height(12.dp))
        StickerButton(
            text = "I failed",
            onClick = { onSubmitClaim(CheckInClaim.FAILED) },
            style = StickerButtonStyle.SECONDARY_WHITE,
            testTag = "checkin_failed"
        )
        Spacer(Modifier.height(12.dp))
        StickerButton(
            text = "I watched, but stopped",
            onClick = { onSubmitClaim(CheckInClaim.WATCHED_STOPPED) },
            style = StickerButtonStyle.SECONDARY_WHITE,
            testTag = "checkin_watched_stopped"
        )

        Spacer(Modifier.height(16.dp))
        Text(
            text = "Failing honestly keeps your streak history; lying doesn't.",
            style = MaterialTheme.typography.bodyMedium,
            color = pal.muted,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
fun VerdictOutcomeScreen(
    outcome: CheckInOutcome,
    profile: UserProfile,
    soundEngine: SoundEngine,
    onDoneToHome: () -> Unit,
    onAppealCaughtLie: () -> Unit,
    onOpenSupport: () -> Unit
) {
    val pal = LocalLasticPalette.current
    val activeMascot = LocalLasticStyle.current.mascot
    val persona = remember(activeMascot) { MascotPersonality.forStyle(activeMascot) }
    val scroll = rememberScrollState()
    when (outcome) {
        is CheckInOutcome.HonestWin -> {
            val a11y = LocalEmberA11y.current
            val heroScale = remember { Animatable(if (a11y.reduceMotion) 1f else 0.78f) }
            LaunchedEffect(outcome) {
                if (!a11y.reduceMotion) {
                    heroScale.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    )
                }
            }
            Box(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scroll)
                        .padding(horizontal = 22.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(Modifier.height(12.dp))
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.graphicsLayer {
                            scaleX = heroScale.value
                            scaleY = heroScale.value
                        }
                    ) {
                        var winTalking by remember(outcome) { mutableStateOf(!a11y.reduceMotion) }
                        LaunchedEffect(outcome, a11y.reduceMotion) {
                            if (!a11y.reduceMotion) {
                                winTalking = true
                                delay(2200L)
                                winTalking = false
                            } else {
                                winTalking = false
                            }
                        }
                        BlazeMascot(mood = BlazeMood.PROUD, size = 104.dp, talking = winTalking)
                        Spacer(Modifier.height(10.dp))
                        Text(persona.honestWinHeadline, style = MaterialTheme.typography.displayLarge, color = pal.heading, textAlign = TextAlign.Center)
                    }
                    Spacer(Modifier.height(14.dp))

                    StreakGoalRing(
                        progress = 1f,
                        centerValue = outcome.newUrgesBeaten.toString(),
                        centerLabel = "URGES BEATEN",
                        ringSize = 148.dp,
                        strokeWidth = 10.dp,
                        activeColor = pal.heading
                    )

                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = persona.honestWinNote,
                        style = MaterialTheme.typography.titleMedium,
                        color = pal.heading,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = outcome.whatAppSaw,
                        style = MaterialTheme.typography.bodyMedium,
                        color = pal.secondary,
                        textAlign = TextAlign.Center
                    )

                    Spacer(Modifier.height(16.dp))
                    val needed = HonestyEngine.xpNeededForLevel(profile.level)
                    StickerCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("+${outcome.xpAwarded} XP", style = MaterialTheme.typography.titleMedium, color = pal.heading)
                            Text("LVL ${profile.level} • ${profile.xp}/$needed", style = MaterialTheme.typography.labelLarge, color = pal.accent)
                        }
                        Spacer(Modifier.height(8.dp))
                        ProgressPillBar(progress = (profile.xp.toFloat() / needed.toFloat()).coerceIn(0f, 1f))
                    }

                    Spacer(Modifier.height(12.dp))
                    StickerCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { soundEngine.playHonestWin() }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Sound effect", tint = pal.accent)
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text("SOUND EFFECT", style = MaterialTheme.typography.labelSmall, color = pal.muted)
                                    Text("Crisp victory fanfare & chime", style = MaterialTheme.typography.titleMedium, color = pal.heading)
                                }
                            }
                            Icon(Icons.Filled.GraphicEq, contentDescription = "Replay", tint = pal.heading)
                        }
                    }

                    Spacer(Modifier.height(20.dp))
                    StickerButton(
                        text = "Keep going",
                        onClick = onDoneToHome,
                        style = StickerButtonStyle.PRIMARY_BLACK,
                        testTag = "honest_win_keep_going"
                    )
                }
                ConfettiBurst(
                    visible = true,
                    intense = true,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        is CheckInOutcome.CaughtLying -> {
            val personaInsult = remember(activeMascot, outcome.insultLine) {
                MascotPersonality.pickCaughtLyingLine(
                    style = activeMascot,
                    level = profile.resolvedInsultLevel(),
                    fallbackLine = outcome.insultLine
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scroll)
                    .padding(horizontal = 22.dp, vertical = 18.dp)
            ) {
                TopPillBadge(text = "BUSTED", backgroundColor = pal.accentSoft, borderColor = pal.accent)
                Spacer(Modifier.height(12.dp))
                val bustedA11y = LocalEmberA11y.current
                var bustedTalking by remember(outcome) { mutableStateOf(!bustedA11y.reduceMotion) }
                LaunchedEffect(outcome, bustedA11y.reduceMotion) {
                    if (!bustedA11y.reduceMotion) {
                        bustedTalking = true
                        delay(2400L)
                        bustedTalking = false
                    } else {
                        bustedTalking = false
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BlazeMascot(mood = BlazeMood.ANGRY, size = 76.dp, talking = bustedTalking)
                    Spacer(Modifier.width(12.dp))
                    Text(persona.caughtLyingHeadline, style = MaterialTheme.typography.headlineLarge, color = pal.heading)
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = outcome.whatAppSaw,
                    style = MaterialTheme.typography.bodyLarge,
                    color = pal.secondary
                )
                Spacer(Modifier.height(16.dp))

                // Proven lie: solid black card with white text
                StickerCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("caught_lying_insult_card"),
                    backgroundColor = Color(0xFF111111),
                    borderColor = if (pal.isDark) pal.border else Color(0xFF111111),
                    shelfColor = pal.muted
                ) {
                    Text(
                        text = personaInsult,
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                }

                Spacer(Modifier.height(14.dp))
                StickerCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        soundEngine.playCaughtLyingBuzzerAndVoice(
                            personaInsult,
                            profile.resolvedInsultLevel() != com.example.data.model.InsultLevel.OFF
                        )
                    }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Sound: buzzer, then a voice reading it out loud",
                            style = MaterialTheme.typography.bodyMedium,
                            color = pal.secondary,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(Icons.Filled.GraphicEq, contentDescription = "Replay buzzer", tint = pal.heading)
                    }
                }

                Spacer(Modifier.height(20.dp))
                StickerButton(
                    text = "Fine. I failed. Restart",
                    onClick = onDoneToHome,
                    style = StickerButtonStyle.PRIMARY_BLACK,
                    testTag = "caught_lying_restart"
                )
                Spacer(Modifier.height(10.dp))
                StickerButton(
                    text = "I'll be honest next time",
                    onClick = onDoneToHome,
                    style = StickerButtonStyle.SECONDARY_WHITE
                )

                if (outcome.canAppealThisWeek) {
                    Spacer(Modifier.height(8.dp))
                    TextButton(
                        onClick = {
                            onAppealCaughtLie()
                            onDoneToHome()
                        },
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Text("Detection looked wrong? Appeal (-25 XP refunded, 1/week)", style = MaterialTheme.typography.labelLarge, color = pal.muted)
                    }
                }
            }
        }

        is CheckInOutcome.HonestFail -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scroll)
                    .padding(horizontal = 22.dp, vertical = 18.dp)
            ) {
                TopPillBadge(text = "HONEST CHECK-IN")
                Spacer(Modifier.height(14.dp))
                BlazeSpeechRow(
                    mood = persona.honestFailMood,
                    message = persona.honestFailSpeech(outcome.xpAwarded)
                )
                Spacer(Modifier.height(16.dp))
                StickerCard(modifier = Modifier.fillMaxWidth(), backgroundColor = pal.softFill) {
                    Text(persona.honestFailBody, style = MaterialTheme.typography.bodyLarge, color = pal.heading)
                }
                if (outcome.showSupportResources) {
                    Spacer(Modifier.height(12.dp))
                    StickerCard(
                        modifier = Modifier.fillMaxWidth(),
                        backgroundColor = pal.accentSoft,
                        borderColor = pal.accent,
                        onClick = onOpenSupport
                    ) {
                        Text("Need a hand?", style = MaterialTheme.typography.titleMedium, color = pal.heading)
                        Text(
                            "Lastic is a self-help tool, not therapy. Tap to view free confidential support resources.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = pal.primary
                        )
                    }
                }
                Spacer(Modifier.height(22.dp))
                StickerButton(
                    text = "Start Day 0 clean",
                    onClick = onDoneToHome,
                    style = StickerButtonStyle.PRIMARY_BLACK,
                    testTag = "honest_fail_done"
                )
            }
        }

        is CheckInOutcome.StoppedEarly -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scroll)
                    .padding(horizontal = 22.dp, vertical = 18.dp)
            ) {
                TopPillBadge(text = "STOPPED EARLY")
                Spacer(Modifier.height(14.dp))
                BlazeSpeechRow(
                    mood = BlazeMood.HAPPY,
                    message = persona.stoppedEarlySpeech(outcome.xpAwarded)
                )
                Spacer(Modifier.height(16.dp))
                StickerCard(modifier = Modifier.fillMaxWidth(), backgroundColor = pal.softFill) {
                    Text(persona.stoppedEarlyBody, style = MaterialTheme.typography.bodyLarge, color = pal.heading)
                }
                Spacer(Modifier.height(22.dp))
                StickerButton(
                    text = "Back to Home",
                    onClick = onDoneToHome,
                    style = StickerButtonStyle.PRIMARY_BLACK,
                    testTag = "stopped_early_done"
                )
            }
        }
    }
}
