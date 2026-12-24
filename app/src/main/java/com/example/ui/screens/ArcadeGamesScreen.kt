package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.audio.BgmMode
import com.example.audio.SoundEngine
import com.example.data.local.LocalSecurityPrefs
import com.example.data.model.BlazeMood
import com.example.ui.components.BlazeSpeechRow
import com.example.ui.components.ConfettiBurst
import com.example.ui.components.ProgressPillBar
import com.example.ui.components.RewardedAdDialog
import com.example.ui.components.StickerButton
import com.example.ui.components.StickerButtonStyle
import com.example.ui.components.StickerCard
import com.example.ui.components.TopPillBadge
import com.example.ui.theme.LocalLasticPalette
import kotlinx.coroutines.delay
import java.time.LocalDate
import kotlin.random.Random

private data class StroopPrompt(
    val word: String,
    val inkName: String,
    val inkColor: Color
)

private sealed interface ArcadeAdReward {
    data object BonusCoins : ArcadeAdReward
    data object ExtraPlays : ArcadeAdReward
    data class DoubleCoins(val extraCoins: Int) : ArcadeAdReward
}

@Composable
fun ArcadeGamesScreen(
    localPrefs: LocalSecurityPrefs,
    isProActive: Boolean,
    soundEngine: SoundEngine,
    onConsumePlay: (onAllowed: () -> Unit, onLimitReached: () -> Unit) -> Unit,
    onSubmitWin: (gameKey: String, scoreOrMs: Int, coinsEarned: Int, xpBonus: Long) -> Unit,
    onWatchBonusCoinsAd: () -> Unit,
    onGrantExtraGamesAd: () -> Unit,
    onDoubleArcadeCoins: (Int) -> Unit,
    onOpenShop: () -> Unit,
    onOpenPro: () -> Unit
) {
    val pal = LocalLasticPalette.current
    val scroll = rememberScrollState()
    val lifecycleOwner = LocalLifecycleOwner.current
    var today by remember { mutableStateOf(LocalDate.now().toString()) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                today = LocalDate.now().toString()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val remainingPlays = localPrefs.remainingArcadePlays(today, isProActive)
    val dailyCap = LocalSecurityPrefs.FREE_DAILY_GAMES + localPrefs.effectiveBonusPlaysToday(today)

    var selectedGame by remember { mutableIntStateOf(0) }
    var activeAdReward by remember { mutableStateOf<ArcadeAdReward?>(null) }
    var showLimitDialog by remember { mutableStateOf(false) }
    var isRoundInProgress by remember { mutableStateOf(false) }
    var pendingSwitchTab by remember { mutableStateOf<Int?>(null) }
    var celebrateWin by remember { mutableStateOf(false) }
    var lastEarnedCoins by remember { mutableIntStateOf(0) }
    var doubleClaimedForLast by remember { mutableStateOf(false) }

    // Switch between no-BGM (Piano Tiles owns audio) and upbeat arcade BGM (*Maple Leaf Rag*)
    LaunchedEffect(selectedGame) {
        soundEngine.setBgmMode(if (selectedGame == 0) BgmMode.OFF else BgmMode.ARCADE)
    }
    DisposableEffect(Unit) {
        onDispose {
            soundEngine.setBgmMode(BgmMode.CHILL)
        }
    }

    val requestStartPlay: ((() -> Unit) -> Unit) = { grant ->
        if (!isRoundInProgress) {
            onConsumePlay(
                {
                    doubleClaimedForLast = false
                    lastEarnedCoins = 0
                    grant()
                },
                { showLimitDialog = true }
            )
        }
    }

    pendingSwitchTab?.let { targetTab ->
        AlertDialog(
            onDismissRequest = { pendingSwitchTab = null },
            containerColor = pal.softSurface,
            title = {
                Text("Leave current round?", style = MaterialTheme.typography.headlineMedium, color = pal.heading)
            },
            text = {
                Text(
                    "You have a game round in progress. Switching games now will discard this round's progress.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = pal.secondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        isRoundInProgress = false
                        selectedGame = targetTab
                        pendingSwitchTab = null
                    }
                ) {
                    Text("SWITCH GAME", color = pal.accent)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingSwitchTab = null }) {
                    Text("KEEP PLAYING", color = pal.secondary)
                }
            }
        )
    }

    if (showLimitDialog) {
        AlertDialog(
            onDismissRequest = { showLimitDialog = false },
            containerColor = pal.softSurface,
            title = {
                Text("Daily Arcade Limit Reached", style = MaterialTheme.typography.headlineMedium, color = pal.heading)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Free accounts get ${LocalSecurityPrefs.FREE_DAILY_GAMES} focus games per day. Watch 1 short ad to unlock +3 more plays right now, or go Pro for unlimited plays!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = pal.secondary
                    )
                    StickerButton(
                        text = "Watch 1 Ad → +3 Games Today",
                        leadingIcon = Icons.Filled.PlayCircle,
                        style = StickerButtonStyle.EMBER_ORANGE,
                        height = 48.dp,
                        onClick = {
                            showLimitDialog = false
                            activeAdReward = ArcadeAdReward.ExtraPlays
                        },
                        testTag = "arcade_limit_watch_ad"
                    )
                    StickerButton(
                        text = "Unlock Unlimited with Pro",
                        leadingIcon = Icons.Filled.Star,
                        style = StickerButtonStyle.PRIMARY_BLACK,
                        height = 48.dp,
                        onClick = {
                            showLimitDialog = false
                            onOpenPro()
                        },
                        testTag = "arcade_limit_go_pro"
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showLimitDialog = false }) {
                    Text("CLOSE", color = pal.secondary)
                }
            }
        )
    }

    activeAdReward?.let { reward ->
        if (isProActive) {
            LaunchedEffect(reward) {
                when (reward) {
                    ArcadeAdReward.BonusCoins -> onWatchBonusCoinsAd()
                    ArcadeAdReward.ExtraPlays -> onGrantExtraGamesAd()
                    is ArcadeAdReward.DoubleCoins -> {
                        onDoubleArcadeCoins(reward.extraCoins)
                        doubleClaimedForLast = true
                    }
                }
                activeAdReward = null
                celebrateWin = true
            }
        } else {
            val (title, subtitle) = when (reward) {
                ArcadeAdReward.BonusCoins -> "+15 Lastic Coins" to "Save up Coins to unlock exclusive Anime Companions, Themes & Logos!"
                ArcadeAdReward.ExtraPlays -> "+3 Extra Games Today" to "Watch 1 rewarded ad to refill your daily arcade energy (+3 plays)!"
                is ArcadeAdReward.DoubleCoins -> "2x Round Coins (+${reward.extraCoins}c)" to "Double your coins from the round you just finished!"
            }
            RewardedAdDialog(
                rewardTitle = title,
                rewardSubtitle = subtitle,
                progressCurrent = null,
                progressTotal = null,
                soundEngine = soundEngine,
                onClaimReward = {
                    when (reward) {
                        ArcadeAdReward.BonusCoins -> onWatchBonusCoinsAd()
                        ArcadeAdReward.ExtraPlays -> onGrantExtraGamesAd()
                        is ArcadeAdReward.DoubleCoins -> {
                            onDoubleArcadeCoins(reward.extraCoins)
                            doubleClaimedForLast = true
                        }
                    }
                    activeAdReward = null
                    celebrateWin = true
                },
                onDismiss = { activeAdReward = null }
            )
        }
    }

    LaunchedEffect(celebrateWin) {
        if (celebrateWin) {
            delay(2200L)
            celebrateWin = false
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        ConfettiBurst(visible = celebrateWin, modifier = Modifier.fillMaxSize())

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scroll)
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Lastic Arcade", style = MaterialTheme.typography.headlineLarge, color = pal.heading)
                    Text("10–25 Coins per win • Train focus & beat urges", style = MaterialTheme.typography.bodyMedium, color = pal.muted)
                }
                AnimatedContent(
                    targetState = localPrefs.lasticCoins,
                    transitionSpec = {
                        (slideInVertically { -it / 2 } + fadeIn(tween(180)))
                            .togetherWith(slideOutVertically { it / 2 } + fadeOut(tween(150)))
                    },
                    label = "arcadeCoinsCounter"
                ) { coins ->
                    TopPillBadge(
                        text = "$coins COINS",
                        icon = Icons.Filled.MonetizationOn,
                        backgroundColor = Color(0xFFFFF3C9),
                        textColor = Color(0xFF141722),
                        borderColor = Color(0xFFE0A800),
                        modifier = Modifier.testTag("arcade_coins_badge")
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // Daily Plays Energy Strip (5/day Free, Unlimited Pro, +3 per Ad)
            StickerCard(
                modifier = Modifier.fillMaxWidth(),
                backgroundColor = if (isProActive || remainingPlays > 0) pal.accentSoft else Color(0xFFFFE5E8),
                borderColor = pal.accent
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isProActive) "UNLIMITED PLAYS (PRO)" else "PLAYS LEFT TODAY: $remainingPlays / $dailyCap",
                            style = MaterialTheme.typography.titleMedium,
                            color = pal.heading
                        )
                        Text(
                            text = if (isProActive) "Ad-free unlimited focus sessions unlocked" else "Free players get 5 plays/day • Watch 1 ad for +3 more!",
                            style = MaterialTheme.typography.bodySmall,
                            color = pal.secondary
                        )
                    }
                    if (!isProActive) {
                        Spacer(Modifier.width(8.dp))
                        TopPillBadge(
                            text = "+3 AD",
                            icon = Icons.Filled.PlayCircle,
                            backgroundColor = pal.accent,
                            textColor = pal.onAccent,
                            borderColor = pal.accent,
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { activeAdReward = ArcadeAdReward.ExtraPlays }
                                .testTag("arcade_plus_3_games_ad")
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!isProActive) {
                    StickerButton(
                        text = "Bonus Ad (+15c)",
                        leadingIcon = Icons.Filled.PlayCircle,
                        style = StickerButtonStyle.EMBER_ORANGE,
                        height = 48.dp,
                        onClick = { activeAdReward = ArcadeAdReward.BonusCoins },
                        modifier = Modifier.weight(1.05f),
                        testTag = "arcade_watch_ad_coins"
                    )
                }
                StickerButton(
                    text = if (isProActive) "Spend Coins in Shop (Ad-Free Pro)" else "Spend in Shop",
                    leadingIcon = Icons.Filled.Storefront,
                    style = StickerButtonStyle.SECONDARY_WHITE,
                    height = 48.dp,
                    onClick = onOpenShop,
                    modifier = Modifier.weight(if (isProActive) 1f else 0.95f),
                    testTag = "arcade_open_shop"
                )
            }

            Spacer(Modifier.height(12.dp))

            val tabs = listOf(
                "Stage Beat",
                "Word Spark",
                "Block Stack",
                "Neon Blitz",
                "Color Stroop",
                "1→12 Grid",
                "Memory Dash"
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                tabs.forEachIndexed { idx, label ->
                    val active = selectedGame == idx
                    TopPillBadge(
                        text = label,
                        backgroundColor = if (active) pal.primary else pal.softFill,
                        textColor = if (active) pal.onPrimary else pal.heading,
                        borderColor = if (active) pal.heading else pal.border,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(999.dp))
                            .clickable {
                                if (selectedGame != idx) {
                                    soundEngine.playTap()
                                    if (isRoundInProgress) {
                                        pendingSwitchTab = idx
                                    } else {
                                        selectedGame = idx
                                    }
                                }
                            }
                            .testTag("arcade_tab_$idx")
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            if (lastEarnedCoins > 0 && !doubleClaimedForLast) {
                StickerButton(
                    text = if (isProActive) {
                        "Claim Pro 2x Bonus (+${lastEarnedCoins}c • No Ads!)"
                    } else {
                        "Watch Ad for 2x Coins (+${lastEarnedCoins}c Bonus!)"
                    },
                    leadingIcon = if (isProActive) Icons.Filled.Star else Icons.Filled.PlayCircle,
                    style = StickerButtonStyle.EMBER_ORANGE,
                    height = 48.dp,
                    onClick = {
                        if (isProActive) {
                            onDoubleArcadeCoins(lastEarnedCoins)
                            doubleClaimedForLast = true
                            celebrateWin = true
                        } else {
                            activeAdReward = ArcadeAdReward.DoubleCoins(lastEarnedCoins)
                        }
                    },
                    testTag = "arcade_double_coins_ad"
                )
                Spacer(Modifier.height(10.dp))
            }

            val finishRound: (String, Int, Int, Long) -> Unit = { key, score, coins, xp ->
                celebrateWin = true
                lastEarnedCoins = coins
                doubleClaimedForLast = false
                onSubmitWin(key, score, coins, xp)
            }

            AnimatedContent(
                targetState = selectedGame,
                transitionSpec = {
                    val dir = if (targetState >= initialState) 1 else -1
                    (slideInHorizontally(tween(220)) { dir * it / 5 } + fadeIn(tween(220)))
                        .togetherWith(slideOutHorizontally(tween(150)) { -dir * it / 6 } + fadeOut(tween(150)))
                },
                label = "arcadeGameSwitcher"
            ) { gameIdx ->
                when (gameIdx) {
                    0 -> StageBeatRhythmGame(
                        bestScore = localPrefs.arcadeBestRhythm,
                        soundEngine = soundEngine,
                        onRequestStartPlay = requestStartPlay,
                        onRoundFinished = { score, coins -> finishRound("rhythm", score, coins, 15L) },
                        onRunningChanged = { isRoundInProgress = it }
                    )
                    1 -> WordleGame(
                        totalWins = localPrefs.arcadeBestWordleWins,
                        soundEngine = soundEngine,
                        onRequestStartPlay = requestStartPlay,
                        onRoundFinished = { won, coins -> finishRound("wordle", if (won) 1 else 0, coins, if (won) 16L else 8L) },
                        onRunningChanged = { isRoundInProgress = it }
                    )
                    2 -> BlockBlastGame(
                        bestScore = localPrefs.arcadeBestBlockBlast,
                        soundEngine = soundEngine,
                        onRequestStartPlay = requestStartPlay,
                        onRoundFinished = { score, coins -> finishRound("blockblast", score, coins, 14L) },
                        onRunningChanged = { isRoundInProgress = it }
                    )
                    3 -> NeonBlitzGame(
                        bestScore = localPrefs.arcadeBestBlitz,
                        soundEngine = soundEngine,
                        onRequestStartPlay = requestStartPlay,
                        onRoundFinished = { score, coins -> finishRound("blitz", score, coins, 10L) },
                        onRunningChanged = { isRoundInProgress = it }
                    )
                    4 -> ColorStroopGame(
                        bestScore = localPrefs.arcadeBestStroop,
                        soundEngine = soundEngine,
                        onRequestStartPlay = requestStartPlay,
                        onRoundFinished = { score, coins -> finishRound("stroop", score, coins, 10L) },
                        onRunningChanged = { isRoundInProgress = it }
                    )
                    5 -> SchulteSpeedGridGame(
                        bestMs = localPrefs.arcadeBestSchulteMs,
                        soundEngine = soundEngine,
                        onRequestStartPlay = requestStartPlay,
                        onRoundFinished = { elapsedMs, coins -> finishRound("schulte", elapsedMs, coins, 12L) },
                        onRunningChanged = { isRoundInProgress = it }
                    )
                    else -> MemoryPairDashGame(
                        bestMoves = localPrefs.arcadeBestMemoryMoves,
                        soundEngine = soundEngine,
                        onRequestStartPlay = requestStartPlay,
                        onRoundFinished = { moves, coins -> finishRound("memory", moves, coins, 10L) },
                        onRunningChanged = { isRoundInProgress = it }
                    )
                }
            }

            if (!isProActive) {
                Spacer(Modifier.height(12.dp))
                StickerCard(
                    modifier = Modifier.fillMaxWidth(),
                    backgroundColor = pal.softFill,
                    borderColor = pal.border,
                    onClick = onOpenPro
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("SPONSORED FOCUS AD • ADS WATCHED: ${localPrefs.adsWatchedTotal}", style = MaterialTheme.typography.labelSmall, color = pal.muted)
                            Text("Go Pro for Unlimited Games & Ad-Free Mode", style = MaterialTheme.typography.titleMedium, color = pal.heading)
                        }
                        TopPillBadge(text = "UPGRADE", backgroundColor = pal.accent, textColor = pal.onAccent)
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            BlazeSpeechRow(
                mood = BlazeMood.PROUD,
                mascotSize = 58.dp,
                message = "Earn 10–25 Coins per round to unlock exclusive Anime Companions, Themes & Logos!"
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun NeonBlitzGame(
    bestScore: Int,
    soundEngine: SoundEngine,
    onRequestStartPlay: (onGranted: () -> Unit) -> Unit,
    onRoundFinished: (score: Int, coinsEarned: Int) -> Unit,
    onRunningChanged: (Boolean) -> Unit = {}
) {
    val pal = LocalLasticPalette.current
    var running by remember { mutableStateOf(false) }
    LaunchedEffect(running) { onRunningChanged(running) }
    var finished by remember { mutableStateOf(false) }
    var timeLeft by remember { mutableIntStateOf(20) }
    var score by remember { mutableIntStateOf(0) }
    var combo by remember { mutableIntStateOf(0) }
    var bestCombo by remember { mutableIntStateOf(0) }
    var activeTile by remember { mutableIntStateOf(4) }
    var goldenTile by remember { mutableStateOf(false) }
    var wrongTile by remember { mutableIntStateOf(-1) }

    LaunchedEffect(wrongTile) {
        if (wrongTile >= 0) {
            delay(180L)
            wrongTile = -1
        }
    }

    // Single stable countdown loop prevents timer drift/skipping on rapid taps
    LaunchedEffect(running) {
        if (!running) return@LaunchedEffect
        while (running && timeLeft > 0) {
            delay(1000L)
            timeLeft = (timeLeft - 1).coerceAtLeast(0)
        }
        if (running && timeLeft == 0) {
            running = false
            finished = true
            val coins = (10 + (score / 14)).coerceIn(10, 24)
            onRoundFinished(score, coins)
        }
    }

    StickerCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Neon Blitz Combo", style = MaterialTheme.typography.titleLarge, color = pal.heading)
                Text("Best Score: $bestScore pts", style = MaterialTheme.typography.bodyMedium, color = pal.muted)
            }
            TopPillBadge(
                text = if (combo >= 5) "FEVER x$combo!" else "COMBO x$combo",
                icon = Icons.Filled.Bolt,
                backgroundColor = if (combo >= 5) pal.accent else pal.softFill,
                textColor = if (combo >= 5) pal.onAccent else pal.heading,
                borderColor = pal.accent
            )
        }

        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TopPillBadge(text = "SCORE: $score")
            TopPillBadge(text = "${timeLeft}S LEFT")
        }
        Spacer(Modifier.height(8.dp))
        ProgressPillBar(progress = timeLeft / 20f, height = 10.dp)
        Spacer(Modifier.height(14.dp))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (r in 0..2) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (c in 0..2) {
                        val idx = r * 3 + c
                        val isTarget = running && idx == activeTile
                        val isWrong = idx == wrongTile
                        val bg = when {
                            isWrong -> Color(0xFFFFD6DC)
                            isTarget && goldenTile -> Color(0xFFFFD354)
                            isTarget -> pal.accent
                            else -> pal.softFill
                        }
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(68.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(enabled = running) {
                                    if (idx == activeTile) {
                                        combo += 1
                                        if (combo > bestCombo) bestCombo = combo
                                        val mult = (1 + combo / 4).coerceAtMost(5)
                                        val pts = (if (goldenTile) 6 else 2) * mult
                                        score += pts
                                        soundEngine.playComboHit(combo)
                                        activeTile = (activeTile + Random.nextInt(1, 9)) % 9
                                        goldenTile = Random.nextInt(5) == 0
                                    } else {
                                        combo = 0
                                        wrongTile = idx
                                        soundEngine.playMemeBonk()
                                    }
                                },
                            shape = RoundedCornerShape(16.dp),
                            color = bg,
                            border = BorderStroke(2.dp, if (isWrong) Color(0xFFD93B4E) else if (isTarget) pal.heading else pal.border)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (isTarget) {
                                    Text(
                                        text = if (goldenTile) "★ x2" else "TAP!",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (goldenTile) Color(0xFF141722) else pal.onAccent
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        if (finished) {
            val coins = (10 + (score / 14)).coerceIn(10, 24)
            TopPillBadge(
                text = "ROUND COMPLETE! +$coins COINS • MAX COMBO x$bestCombo",
                backgroundColor = pal.accentSoft,
                borderColor = pal.accent
            )
            Spacer(Modifier.height(10.dp))
        }
        StickerButton(
            text = if (running) "Tapping in progress..." else if (finished) "Play Again (1 Play)" else "Start 20s Blitz (1 Play)",
            enabled = !running,
            style = StickerButtonStyle.EMBER_ORANGE,
            onClick = {
                onRequestStartPlay {
                    score = 0
                    combo = 0
                    bestCombo = 0
                    timeLeft = 20
                    finished = false
                    activeTile = Random.nextInt(9)
                    goldenTile = false
                    running = true
                }
            },
            testTag = "arcade_blitz_start"
        )
    }
}

@Composable
private fun ColorStroopGame(
    bestScore: Int,
    soundEngine: SoundEngine,
    onRequestStartPlay: (onGranted: () -> Unit) -> Unit,
    onRoundFinished: (score: Int, coinsEarned: Int) -> Unit,
    onRunningChanged: (Boolean) -> Unit = {}
) {
    val pal = LocalLasticPalette.current
    val paletteColors = remember {
        listOf(
            "RED" to Color(0xFFD93025),
            "BLUE" to Color(0xFF1967D2),
            "GREEN" to Color(0xFF1E8E3E),
            "ORANGE" to Color(0xFFD95B16)
        )
    }
    fun randomPrompt(previous: StroopPrompt? = null): StroopPrompt {
        repeat(8) {
            val word = paletteColors.random().first
            val preferConflict = Random.nextInt(10) < 8
            val inkChoices = if (preferConflict) paletteColors.filter { it.first != word } else paletteColors
            val (inkName, inkColor) = inkChoices.random()
            val candidate = StroopPrompt(word, inkName, inkColor)
            if (previous == null || candidate != previous) return candidate
        }
        val (inkName, inkColor) = paletteColors.last()
        return StroopPrompt(paletteColors.first().first, inkName, inkColor)
    }

    var running by remember { mutableStateOf(false) }
    LaunchedEffect(running) { onRunningChanged(running) }
    var finished by remember { mutableStateOf(false) }
    var timeLeft by remember { mutableIntStateOf(20) }
    var score by remember { mutableIntStateOf(0) }
    var combo by remember { mutableIntStateOf(0) }
    var prompt by remember { mutableStateOf(randomPrompt()) }

    LaunchedEffect(running) {
        if (!running) return@LaunchedEffect
        while (running && timeLeft > 0) {
            delay(1000L)
            timeLeft = (timeLeft - 1).coerceAtLeast(0)
        }
        if (running && timeLeft == 0) {
            running = false
            finished = true
            val coins = (10 + score / 2).coerceIn(10, 24)
            onRoundFinished(score, coins)
        }
    }

    StickerCard(modifier = Modifier.fillMaxWidth()) {
        Text("Color Stroop Rush", style = MaterialTheme.typography.titleLarge, color = pal.heading)
        Text("Best Score: $bestScore • Tap the INK color, not the word!", style = MaterialTheme.typography.bodyMedium, color = pal.muted)
        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TopPillBadge(text = "CORRECT: $score")
            TopPillBadge(text = "${timeLeft}S LEFT")
        }
        Spacer(Modifier.height(8.dp))
        ProgressPillBar(progress = timeLeft / 20f, height = 10.dp)
        Spacer(Modifier.height(12.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = pal.softFill,
            border = BorderStroke(2.dp, pal.border)
        ) {
            Box(modifier = Modifier.padding(vertical = 22.dp), contentAlignment = Alignment.Center) {
                Text(
                    text = if (running) prompt.word else "READY?",
                    fontSize = 36.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (running) prompt.inkColor else pal.heading,
                    textAlign = TextAlign.Center
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            paletteColors.forEach { (name, colorVal) ->
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(enabled = running) {
                            if (name == prompt.inkName) {
                                combo += 1
                                score += 1
                                soundEngine.playComboHit(combo)
                            } else {
                                combo = 0
                                score = (score - 1).coerceAtLeast(0)
                                soundEngine.playMemeBonk()
                            }
                            prompt = randomPrompt(prompt)
                        },
                    shape = RoundedCornerShape(14.dp),
                    color = colorVal,
                    border = BorderStroke(2.dp, pal.heading)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = name,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        if (finished) {
            val coins = (10 + score / 2).coerceIn(10, 24)
            TopPillBadge(
                text = "BRAIN SPRINT DONE! +$coins COINS",
                backgroundColor = pal.accentSoft,
                borderColor = pal.accent
            )
            Spacer(Modifier.height(10.dp))
        }
        StickerButton(
            text = if (running) "Pick the INK Color!" else if (finished) "Play Again (1 Play)" else "Start 20s Stroop (1 Play)",
            enabled = !running,
            style = StickerButtonStyle.PRIMARY_BLACK,
            onClick = {
                onRequestStartPlay {
                    score = 0
                    combo = 0
                    timeLeft = 20
                    finished = false
                    prompt = randomPrompt()
                    running = true
                }
            },
            testTag = "arcade_stroop_start"
        )
    }
}

@Composable
private fun SchulteSpeedGridGame(
    bestMs: Int,
    soundEngine: SoundEngine,
    onRequestStartPlay: (onGranted: () -> Unit) -> Unit,
    onRoundFinished: (elapsedMs: Int, coinsEarned: Int) -> Unit,
    onRunningChanged: (Boolean) -> Unit = {}
) {
    val pal = LocalLasticPalette.current
    var running by remember { mutableStateOf(false) }
    LaunchedEffect(running) { onRunningChanged(running) }
    var numbers by remember { mutableStateOf((1..12).shuffled()) }
    var nextTarget by remember { mutableIntStateOf(1) }
    var startedAtMs by remember { mutableLongStateOf(0L) }
    var elapsedMs by remember { mutableIntStateOf(0) }
    var finished by remember { mutableStateOf(false) }
    var wrongNum by remember { mutableIntStateOf(-1) }

    LaunchedEffect(wrongNum) {
        if (wrongNum >= 0) {
            delay(200L)
            wrongNum = -1
        }
    }

    LaunchedEffect(running, startedAtMs, finished) {
        if (running && startedAtMs > 0L && !finished) {
            while (running && !finished) {
                elapsedMs = (System.currentTimeMillis() - startedAtMs).toInt()
                delay(80L)
            }
        }
    }

    StickerCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("1 → 12 Speed Focus", style = MaterialTheme.typography.titleLarge, color = pal.heading)
                val bestText = if (bestMs > 0) "${"%.1f".format(bestMs / 1000f)}s" else "--"
                Text("Best Time: $bestText • Tap 1 to 12 in order", style = MaterialTheme.typography.bodyMedium, color = pal.muted)
            }
            TopPillBadge(
                text = if (finished) "DONE!" else "NEXT: $nextTarget",
                backgroundColor = pal.accentSoft,
                borderColor = pal.accent
            )
        }
        Spacer(Modifier.height(10.dp))
        TopPillBadge(text = "TIME: ${"%.1f".format(elapsedMs / 1000f)}s")
        Spacer(Modifier.height(12.dp))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (r in 0..2) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (c in 0..3) {
                        val num = numbers[r * 4 + c]
                        val cleared = num < nextTarget || finished
                        val isWrong = num == wrongNum
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(58.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(enabled = running && !cleared && !finished) {
                                    if (num == nextTarget) {
                                        soundEngine.playComboHit(num)
                                        if (nextTarget == 12) {
                                            val totalMs = (System.currentTimeMillis() - startedAtMs).toInt().coerceAtLeast(100)
                                            elapsedMs = totalMs
                                            finished = true
                                            running = false
                                            val coins = when {
                                                totalMs <= 8000 -> 25
                                                totalMs <= 12000 -> 21
                                                totalMs <= 18000 -> 17
                                                else -> 14
                                            }
                                            onRoundFinished(totalMs, coins)
                                        } else {
                                            nextTarget += 1
                                        }
                                    } else {
                                        wrongNum = num
                                        soundEngine.playMemeBonk()
                                    }
                                },
                            shape = RoundedCornerShape(14.dp),
                            color = when {
                                isWrong -> Color(0xFFFFD6DC)
                                cleared -> pal.accentSoft.copy(alpha = 0.65f)
                                else -> pal.softSurface
                            },
                            border = BorderStroke(
                                2.dp,
                                when {
                                    isWrong -> Color(0xFFD93B4E)
                                    cleared -> pal.accent.copy(alpha = 0.55f)
                                    else -> pal.heading
                                }
                            )
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = if (cleared) "✓" else num.toString(),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = if (isWrong) Color(0xFFD93B4E) else if (cleared) pal.accent else pal.heading
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        StickerButton(
            text = if (running) "Tap 1 → 12 in order!" else if (finished) "Play Again (1 Play)" else "Start Speed Grid (1 Play)",
            enabled = !running,
            leadingIcon = Icons.Filled.Refresh,
            style = StickerButtonStyle.SECONDARY_WHITE,
            height = 46.dp,
            onClick = {
                onRequestStartPlay {
                    numbers = (1..12).shuffled()
                    nextTarget = 1
                    startedAtMs = System.currentTimeMillis()
                    elapsedMs = 0
                    finished = false
                    running = true
                }
            }
        )
    }
}

@Composable
private fun MemoryPairDashGame(
    bestMoves: Int,
    soundEngine: SoundEngine,
    onRequestStartPlay: (onGranted: () -> Unit) -> Unit,
    onRoundFinished: (moves: Int, coinsEarned: Int) -> Unit,
    onRunningChanged: (Boolean) -> Unit = {}
) {
    val pal = LocalLasticPalette.current
    val baseIcons = remember { listOf("🦋", "⚡", "🐱", "🌸", "🏆", "💎") }
    var running by remember { mutableStateOf(false) }
    LaunchedEffect(running) { onRunningChanged(running) }
    var deck by remember { mutableStateOf((baseIcons + baseIcons).shuffled()) }
    var flipped by remember { mutableStateOf(emptySet<Int>()) }
    var matched by remember { mutableStateOf(emptySet<Int>()) }
    var moves by remember { mutableIntStateOf(0) }
    var finished by remember { mutableStateOf(false) }
    var peeking by remember { mutableStateOf(false) }

    LaunchedEffect(peeking) {
        if (peeking) {
            delay(700L)
            peeking = false
        }
    }

    LaunchedEffect(flipped) {
        if (flipped.size == 2) {
            delay(520L)
            flipped = emptySet()
        }
    }

    StickerCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Memory Pair Dash", style = MaterialTheme.typography.titleLarge, color = pal.heading)
                val bestTxt = if (bestMoves > 0) "$bestMoves moves" else "--"
                Text("Best: $bestTxt • Clear 6 pairs for Coins", style = MaterialTheme.typography.bodyMedium, color = pal.muted)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TopPillBadge(text = "PAIRS ${matched.size / 2}/6", backgroundColor = pal.accentSoft, borderColor = pal.accent)
                TopPillBadge(text = "MOVES $moves")
            }
        }
        Spacer(Modifier.height(12.dp))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (r in 0..2) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (c in 0..3) {
                        val idx = r * 4 + c
                        val isOpen = peeking || idx in flipped || idx in matched
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(58.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(enabled = running && !peeking && !isOpen && flipped.size < 2 && !finished) {
                                    if (flipped.size == 1) {
                                        val first = flipped.first()
                                        moves += 1
                                        if (deck[first] == deck[idx]) {
                                            val newMatched = matched + first + idx
                                            matched = newMatched
                                            flipped = emptySet()
                                            soundEngine.playComboHit(newMatched.size / 2)
                                            if (newMatched.size == deck.size) {
                                                finished = true
                                                running = false
                                                val coins = when {
                                                    moves <= 8 -> 24
                                                    moves <= 12 -> 19
                                                    else -> 15
                                                }
                                                onRoundFinished(moves, coins)
                                            }
                                        } else {
                                            flipped = setOf(first, idx)
                                            soundEngine.playMemeBonk()
                                        }
                                    } else {
                                        flipped = setOf(idx)
                                        soundEngine.playTap()
                                    }
                                },
                            shape = RoundedCornerShape(14.dp),
                            color = if (idx in matched) pal.accentSoft else if (isOpen) pal.softSurface else pal.primary,
                            border = BorderStroke(2.dp, if (idx in matched) pal.accent else pal.heading)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = if (isOpen) deck[idx] else "?",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = if (isOpen) pal.heading else pal.onPrimary
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        if (finished) {
            TopPillBadge(
                text = "ALL 6 PAIRS CLEARED IN $moves MOVES!",
                icon = Icons.Filled.CheckCircle,
                backgroundColor = pal.accentSoft,
                borderColor = pal.accent
            )
            Spacer(Modifier.height(10.dp))
        }
        StickerButton(
            text = if (peeking) "Memorize the cards!" else if (running) "Find all 6 pairs!" else if (finished) "Play Again (1 Play)" else "Start Memory Dash (1 Play)",
            enabled = !running,
            leadingIcon = Icons.Filled.Refresh,
            style = StickerButtonStyle.SECONDARY_WHITE,
            height = 46.dp,
            onClick = {
                onRequestStartPlay {
                    deck = (baseIcons + baseIcons).shuffled()
                    flipped = emptySet()
                    matched = emptySet()
                    moves = 0
                    finished = false
                    running = true
                    peeking = true
                }
            }
        )
    }
}
