package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.audio.SoundEngine
import com.example.data.engine.HonestyEngine
import com.example.data.engine.KidSafeContentItem
import com.example.data.engine.MascotPersonality
import com.example.data.local.LocalSecurityPrefs
import com.example.data.model.AppLogoStyle
import com.example.data.model.BlazeMood
import com.example.data.model.UrgeTile
import com.example.data.model.UserProfile
import com.example.protection.ProtectionState
import com.example.ui.components.BlazeMascot
import com.example.ui.components.BlazeSpeechRow
import com.example.ui.components.ConfettiBurst
import com.example.ui.components.LasticLogoBadge
import com.example.ui.components.ProgressPillBar
import com.example.ui.components.RewardedAdDialog
import com.example.ui.components.StickerButton
import com.example.ui.components.StickerButtonStyle
import com.example.ui.components.StickerCard
import com.example.ui.components.StreakGoalRing
import com.example.ui.components.TopPillBadge
import com.example.ui.state.ActiveUrgeUiState
import com.example.ui.theme.LocalLasticPalette
import com.example.ui.theme.LocalLasticStyle
import kotlinx.coroutines.delay
import java.time.LocalDate
import kotlin.random.Random

internal fun openBatteryOptimizationSettings(context: android.content.Context) {
    val launchedList = runCatching {
        context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
        true
    }.getOrDefault(false)
    if (!launchedList) {
        runCatching {
            val appInfo = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
            }
            context.startActivity(appInfo)
        }
    }
}

@Composable
fun ProtectionPermissionsDialog(
    protection: ProtectionState,
    onDismiss: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val context = LocalContext.current
    val pal = LocalLasticPalette.current
    var notifRequested by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                androidx.core.content.ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        )
    }
    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        notifRequested = granted
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = pal.softSurface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BlazeMascot(
                    mood = if (protection.serviceMalfunctioning) BlazeMood.WORRIED else BlazeMood.CURIOUS,
                    size = 46.dp
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = if (protection.serviceMalfunctioning) {
                        "Fix Stopped Blocker"
                    } else {
                        "Arm Your Incognito Blocker"
                    },
                    style = MaterialTheme.typography.headlineMedium,
                    color = pal.heading
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    if (protection.serviceMalfunctioning) {
                        "Permission is already granted, but Android stopped Lastic when it was closed from Recents. Toggle Lastic OFF then back ON in Accessibility Settings, and set Battery to Unrestricted so it keeps running."
                    } else {
                        "Prominent Disclosure: Lastic uses Android's AccessibilityService API strictly on-device to detect adult site URLs and active incognito/private tabs in supported browsers (normal tabs are allowed) and show your 6m–10m delay timer. Passwords, messages, and browsing history are NEVER read, stored, or transmitted."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = pal.secondary
                )

                PermissionActionRow(
                    icon = Icons.Filled.Security,
                    title = "1. Adult & Incognito Blocker",
                    subtitle = when {
                        protection.accessibilityEnabled -> "Active — allows normal tabs, blocks adult & incognito"
                        protection.serviceMalfunctioning -> "Stopped by Android — toggle OFF then ON to restart"
                        else -> "Allows normal tabs; blocks adult sites & private tabs"
                    },
                    granted = protection.accessibilityEnabled,
                    buttonLabel = when {
                        protection.accessibilityEnabled -> "ACTIVE"
                        protection.serviceMalfunctioning -> "FIX"
                        else -> "GRANT"
                    },
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                        }
                    }
                )

                PermissionActionRow(
                    icon = Icons.Filled.BatteryChargingFull,
                    title = "2. Keep Running in Background",
                    subtitle = if (protection.batteryUnrestricted) {
                        "Unrestricted — protected when closing from Recents"
                    } else {
                        "Set Lastic Battery to Unrestricted so closing won't stop it"
                    },
                    granted = protection.batteryUnrestricted,
                    buttonLabel = if (protection.batteryUnrestricted) "OK" else "FIX",
                    onClick = {
                        openBatteryOptimizationSettings(context)
                    }
                )

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    PermissionActionRow(
                        icon = Icons.Filled.NotificationsActive,
                        title = "3. Instant STOP Alerts",
                        subtitle = "Sends STOP alerts if an adult site or incognito tab opens",
                        granted = notifRequested,
                        buttonLabel = if (notifRequested) "GRANTED" else "ALLOW",
                        onClick = {
                            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    )
                }

                Text(
                    "Tip: On Xiaomi, Samsung, Oppo, Realme, Vivo, or OnePlus phones, set Battery to Unrestricted, enable Autostart, and lock Lastic in Recents so swiping won't stop the blocker.",
                    style = MaterialTheme.typography.bodySmall,
                    color = pal.muted
                )

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    Text(
                        "If Android shows 'Restricted setting' for Accessibility, open App info → ⋮ → Allow restricted settings.",
                        style = MaterialTheme.typography.bodySmall,
                        color = pal.muted
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    if (protection.accessibilityEnabled) "ALL ARMED" else "DONE FOR NOW",
                    color = pal.accent
                )
            }
        },
        dismissButton = {
            TextButton(onClick = {
                onDismiss()
                onOpenSettings()
            }) {
                Text("SETTINGS", color = pal.heading)
            }
        }
    )
}

@Composable
private fun PermissionActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    granted: Boolean,
    buttonLabel: String,
    onClick: () -> Unit
) {
    val pal = LocalLasticPalette.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (granted) pal.accentSoft else pal.softFill,
        border = BorderStroke(1.5.dp, if (granted) pal.accent else pal.border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (granted) Icons.Filled.CheckCircle else icon,
                    contentDescription = title,
                    tint = if (granted) pal.accent else pal.heading,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(title, style = MaterialTheme.typography.titleMedium, color = pal.heading)
                    Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = pal.muted)
                }
            }
            Spacer(Modifier.width(6.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (granted) pal.softSurface else pal.primary,
                border = BorderStroke(1.5.dp, if (granted) pal.accent else pal.heading),
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onClick)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                    Text(
                        text = buttonLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (granted) pal.accent else pal.onPrimary
                    )
                }
            }
        }
    }
}

@Composable
fun HomeScreen(
    profile: UserProfile,
    localPrefs: LocalSecurityPrefs,
    protection: ProtectionState,
    activeUrge: ActiveUrgeUiState,
    soundEngine: SoundEngine,
    onUrgeButtonClick: () -> Unit,
    onOpenDelayGateTest: () -> Unit,
    onOpenProtectionSettings: () -> Unit,
    onOpenPermissionWizard: () -> Unit,
    onOpenShop: () -> Unit,
    onOpenArcade: () -> Unit,
    onOpenPro: () -> Unit,
    onClaimDailyBonus: () -> Unit,
    onWatchBonusCoinsAd: () -> Unit,
    onExtendGoal: (Long) -> Unit,
    onResumeCheckIn: () -> Unit
) {
    val pal = LocalLasticPalette.current
    val visualStyle = LocalLasticStyle.current
    val scroll = rememberScrollState()
    var showHomeAdDialog by remember { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current
    var today by remember { mutableStateOf(LocalDate.now().toString()) }
    var nowMs by remember { mutableStateOf(System.currentTimeMillis()) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                today = LocalDate.now().toString()
                nowMs = System.currentTimeMillis()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val dailyBonusAvailable = localPrefs.lastDailyBonusDate != today
    val nextDailyDay = (localPrefs.dailyBonusStreak % 7) + 1
    val nextDailyCoins = LocalSecurityPrefs.dailyFreeCoinsForDay(nextDailyDay)

    val goalDays = profile.goalDays.coerceAtLeast(1L)
    val streakProgress = (profile.streakDays.toFloat() / goalDays.toFloat()).coerceIn(0f, 1f)
    val goalReached = profile.streakDays >= goalDays
    val xpNeeded = HonestyEngine.xpNeededForLevel(profile.level)
    val xpProgress = (profile.xp.toFloat() / xpNeeded.toFloat()).coerceIn(0f, 1f)

    val goalLabel = when (goalDays) {
        30L -> "1 MO"
        60L -> "2 MO"
        90L -> "3 MO"
        180L -> "6 MO"
        365L -> "1 YR"
        else -> "${goalDays}D"
    }

    val persona = remember(visualStyle.mascot) { MascotPersonality.forStyle(visualStyle.mascot) }
    val speechLine = when {
        goalReached -> persona.homeGoalReached(profile.streakDays)
        profile.streakDays == 0L -> persona.homeZero
        profile.streakDays == 1L -> persona.homeDayOne
        else -> persona.homeStreak(profile.streakDays)
    }

    val appTitle = when {
        visualStyle.logo == AppLogoStyle.CALCULATOR_STEALTH -> "Calculator"
        profile.neutralAppIcon || visualStyle.logo == AppLogoStyle.STEALTH_NOTES -> "Focus Notes"
        else -> "Lastic"
    }

    val allShieldReady = protection.accessibilityEnabled

    if (showHomeAdDialog && !profile.proActive) {
        RewardedAdDialog(
            rewardTitle = "+15 Lastic Coins",
            rewardSubtitle = "Unlock Classic & Anime Companions, Themes & Logos in the Shop!",
            progressCurrent = null,
            progressTotal = null,
            soundEngine = soundEngine,
            onClaimReward = {
                onWatchBonusCoinsAd()
                showHomeAdDialog = false
            },
            onDismiss = { showHomeAdDialog = false }
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        ConfettiBurst(visible = goalReached, modifier = Modifier.fillMaxSize())

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scroll)
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Header Row with Lastic Logo + Studio Shop + Pro + Settings
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.testTag("home_streak_count")
                ) {
                    LasticLogoBadge(logoStyle = visualStyle.logo, size = 34.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = appTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = pal.heading
                    )
                    Spacer(Modifier.width(6.dp))
                    AnimatedContent(
                        targetState = localPrefs.lasticCoins,
                        transitionSpec = {
                            (slideInVertically { -it / 2 } + fadeIn(tween(180)))
                                .togetherWith(slideOutVertically { it / 2 } + fadeOut(tween(150)))
                        },
                        label = "homeCoinFlip"
                    ) { coinCount ->
                        TopPillBadge(
                            text = "${coinCount}c",
                            icon = Icons.Filled.MonetizationOn,
                            backgroundColor = Color(0xFFFFF3C9),
                            textColor = Color(0xFF141722),
                            borderColor = Color(0xFFE0A800),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(onClick = onOpenShop)
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TopPillBadge(
                        text = if (profile.proActive) "PRO" else goalLabel,
                        backgroundColor = pal.accentSoft,
                        borderColor = pal.accent,
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(onClick = onOpenPro)
                    )
                    Surface(
                        shape = CircleShape,
                        color = pal.softFill,
                        border = BorderStroke(1.5.dp, pal.border),
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("home_shop_button")
                            .clip(CircleShape)
                            .clickable {
                                soundEngine.playTap()
                                onOpenShop()
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Storefront,
                                contentDescription = "Open Lastic Studio Shop",
                                tint = pal.accent,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = pal.softFill,
                        border = BorderStroke(1.5.dp, pal.border),
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("home_settings_button")
                            .clip(CircleShape)
                            .clickable {
                                soundEngine.playTap()
                                onOpenProtectionSettings()
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Settings,
                                contentDescription = "Open Settings",
                                tint = pal.heading,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Incognito Blocker Shield Card with one-tap Permission Setup
            StickerCard(
                modifier = Modifier.fillMaxWidth(),
                backgroundColor = if (allShieldReady) pal.accentSoft else pal.softFill,
                borderColor = if (allShieldReady) pal.accent else pal.heading,
                onClick = onOpenPermissionWizard
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Security,
                            contentDescription = "Protection Shield",
                            tint = if (allShieldReady) pal.accent else pal.heading,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = when {
                                    allShieldReady -> "Incognito Blocker: Armed"
                                    protection.serviceMalfunctioning -> "Blocker Stopped — Tap to Fix"
                                    else -> "Enable Incognito Blocker"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = pal.heading
                            )
                            Text(
                                text = when {
                                    allShieldReady -> "STOP alerts + private tab gate + top reminder armed"
                                    protection.serviceMalfunctioning -> "Android stopped it when closed — restart & set Battery Unrestricted"
                                    else -> "One toggle — detects incognito tabs with instant STOP alerts"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = pal.secondary
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StickerButton(
                        text = when {
                            allShieldReady -> "Shield Active"
                            protection.serviceMalfunctioning -> "Fix Blocker"
                            else -> "Grant Permissions"
                        },
                        onClick = {
                            soundEngine.playTap()
                            onOpenPermissionWizard()
                        },
                        style = if (allShieldReady) StickerButtonStyle.SECONDARY_WHITE else StickerButtonStyle.PRIMARY_BLACK,
                        height = 48.dp,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_grant_permissions")
                    )
                    StickerButton(
                        text = "Test Gate",
                        onClick = {
                            soundEngine.playTap()
                            onOpenDelayGateTest()
                        },
                        style = StickerButtonStyle.SECONDARY_WHITE,
                        height = 44.dp,
                        modifier = Modifier
                            .weight(0.7f)
                            .testTag("home_test_gate")
                    )
                }
            }

            if (activeUrge.resumePromptPending || activeUrge.active) {
                Spacer(Modifier.height(10.dp))
                StickerCard(
                    modifier = Modifier.fillMaxWidth(),
                    backgroundColor = pal.accentSoft,
                    borderColor = pal.accent,
                    onClick = onResumeCheckIn
                ) {
                    Text(
                        text = if (activeUrge.resumePromptPending) {
                            "Your 10-minute Urge Mode timer finished. Tap here to check in."
                        } else {
                            "Urge Mode session in progress (${activeUrge.remainingSeconds / 60}m ${activeUrge.remainingSeconds % 60}s left)."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = pal.heading
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            BlazeSpeechRow(
                mood = if (goalReached) BlazeMood.PROUD else BlazeMood.HAPPY,
                message = speechLine
            )

            Spacer(Modifier.height(18.dp))

            StreakGoalRing(
                progress = streakProgress,
                centerValue = profile.streakDays.toString(),
                centerLabel = "DAY STREAK",
                ringSize = 196.dp,
                strokeWidth = 18.dp
            )

            Spacer(Modifier.height(6.dp))
            val streakAnchorMs = localPrefs.streakStartMsFor(profile.userId)
            val nextDayRemainingMs = remember(streakAnchorMs, nowMs) {
                HonestyEngine.remainingMsUntilNextDay(streakAnchorMs, nowMs)
            }
            val nextDayLabel = HonestyEngine.formatNextDayCountdown(nextDayRemainingMs)
            val urgeWord = if (profile.urgesBeaten == 1L) "urge" else "urges"
            Text(
                text = "Next day in $nextDayLabel • ${profile.urgesBeaten} $urgeWord beaten",
                style = MaterialTheme.typography.bodySmall,
                color = pal.muted,
                modifier = Modifier.testTag("home_streak_countdown")
            )

            AnimatedVisibility(visible = goalReached) {
                StickerCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    backgroundColor = pal.accentSoft,
                    borderColor = pal.accent
                ) {
                    Text("100% Goal Reached!", style = MaterialTheme.typography.titleLarge, color = pal.heading)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Extend your target to keep your streak alive.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = pal.heading
                    )
                    Spacer(Modifier.height(8.dp))
                    val nextGoal = when {
                        goalDays < 60L -> 60L
                        goalDays < 90L -> 90L
                        goalDays < 180L -> 180L
                        else -> 365L
                    }
                    StickerButton(
                        text = "Extend goal to $nextGoal days",
                        onClick = { onExtendGoal(nextGoal) },
                        style = StickerButtonStyle.PRIMARY_BLACK,
                        height = 48.dp
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            // XP Level Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_xp_bar"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "LVL ${profile.level}",
                    style = MaterialTheme.typography.labelLarge,
                    color = pal.heading
                )
                Text(
                    text = "${profile.xp} / $xpNeeded XP",
                    style = MaterialTheme.typography.labelLarge,
                    color = pal.secondary
                )
            }
            Spacer(Modifier.height(6.dp))
            ProgressPillBar(progress = xpProgress)

            Spacer(Modifier.height(18.dp))

            val a11y = com.example.ui.theme.LocalEmberA11y.current
            val ctaInfinite = rememberInfiniteTransition(label = "urgeCtaPulse")
            val ctaPulse by ctaInfinite.animateFloat(
                initialValue = 1f,
                targetValue = if (a11y.reduceMotion) 1f else 1.022f,
                animationSpec = infiniteRepeatable(
                    animation = tween(1250, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "ctaScale"
            )
            StickerButton(
                text = "I'm having an urge",
                onClick = onUrgeButtonClick,
                style = StickerButtonStyle.EMBER_ORANGE,
                height = 68.dp,
                leadingIcon = Icons.Filled.LocalFireDepartment,
                modifier = Modifier.graphicsLayer {
                    scaleX = ctaPulse
                    scaleY = ctaPulse
                },
                testTag = "home_urge_button"
            )

            Spacer(Modifier.height(14.dp))

            // Daily Gift Chest & Quick Arcade / Ad Rewards Hook
            StickerCard(
                modifier = Modifier.fillMaxWidth(),
                backgroundColor = if (dailyBonusAvailable) Color(0xFFFFF6D6) else pal.softFill,
                borderColor = if (dailyBonusAvailable) Color(0xFFE0A800) else pal.border
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (dailyBonusAvailable) "Day $nextDailyDay Daily Chest Ready!" else "Daily Streak Bonus Claimed",
                            style = MaterialTheme.typography.titleMedium,
                            color = pal.heading
                        )
                        Text(
                            text = if (dailyBonusAvailable) {
                                "Tap to grab +$nextDailyCoins free coins (50–100 every day!)"
                            } else if (profile.proActive) {
                                "Day ${localPrefs.dailyBonusStreak}/7 claimed • Ad-free Pro active! Come back tomorrow for 50–100 coins."
                            } else {
                                "Day ${localPrefs.dailyBonusStreak}/7 claimed • Come back tomorrow for 50–100 free coins!"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = pal.secondary
                        )
                    }
                    if (dailyBonusAvailable) {
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = pal.accent,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onClaimDailyBonus() }
                                .testTag("home_claim_daily_bonus")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Filled.CardGiftcard, contentDescription = "Claim Daily Gift", tint = pal.onAccent, modifier = Modifier.size(16.dp))
                                Text("+$nextDailyCoins", style = MaterialTheme.typography.labelLarge, color = pal.onAccent)
                            }
                        }
                    } else if (profile.proActive) {
                        Spacer(Modifier.width(8.dp))
                        TopPillBadge(
                            text = "NO ADS",
                            icon = Icons.Filled.Star,
                            backgroundColor = pal.accentSoft,
                            borderColor = pal.accent
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StickerButton(
                        text = "Play Arcade (+Coins)",
                        leadingIcon = Icons.Filled.SportsEsports,
                        style = StickerButtonStyle.PRIMARY_BLACK,
                        height = 48.dp,
                        onClick = onOpenArcade,
                        modifier = Modifier.weight(1f),
                        testTag = "home_open_arcade"
                    )
                    if (!profile.proActive) {
                        StickerButton(
                            text = "Ad +15c",
                            leadingIcon = Icons.Filled.PlayCircle,
                            style = StickerButtonStyle.SECONDARY_WHITE,
                            height = 48.dp,
                            onClick = { showHomeAdDialog = true },
                            modifier = Modifier.weight(0.65f),
                            testTag = "home_watch_ad_coins"
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            StickerCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_real_talk_warning"),
                backgroundColor = pal.noteBg,
                borderColor = pal.accent,
                shelfColor = pal.border,
                tiltDegrees = -0.8f
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Warning,
                        contentDescription = "Real talk reminder",
                        tint = pal.accent,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Reminder: Lastic cannot quit for you",
                        style = MaterialTheme.typography.titleMedium,
                        color = pal.heading
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "This app will NOT work if you yourself don't want to quit. Delays, lag, and STOP alerts only buy you a pause — the choice to close the tab is always yours.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = pal.heading
                )
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
fun UrgeModeScreen(
    activeUrge: ActiveUrgeUiState,
    proActive: Boolean,
    soundEngine: SoundEngine,
    onSelectTile: (UrgeTile) -> Unit,
    onCompleteTileActivity: () -> Unit,
    onOpenWorkout: () -> Unit,
    onOpenPro: () -> Unit,
    onGoToCheckIn: () -> Unit,
    onBack: () -> Unit
) {
    var openedSubTile by remember { mutableStateOf<UrgeTile?>(null) }

    val activeTile = openedSubTile
    if (activeTile != null && activeTile != UrgeTile.WORKOUT) {
        BackHandler { openedSubTile = null }
        UrgeActivitySubScreen(
            tile = activeTile,
            proActive = proActive,
            soundEngine = soundEngine,
            finishedActivity = activeUrge.finishedActivity,
            onFinishActivity = {
                onCompleteTileActivity()
                openedSubTile = null
            },
            onOpenPro = onOpenPro,
            onBack = { openedSubTile = null }
        )
        return
    }

    val pal = LocalLasticPalette.current
    val mins = activeUrge.remainingSeconds / 60
    val secs = activeUrge.remainingSeconds % 60
    val timerText = String.format("%d:%02d LEFT", mins, secs)

    val scroll = rememberScrollState()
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = pal.heading)
                }
                TopPillBadge(
                    text = "URGE MODE",
                    backgroundColor = pal.accentSoft,
                    borderColor = pal.accent
                )
            }
            TopPillBadge(
                text = timerText,
                modifier = Modifier.testTag("urge_timer_badge")
            )
        }

        Spacer(Modifier.height(12.dp))
        val urgePersona = MascotPersonality.forStyle(LocalLasticStyle.current.mascot)
        BlazeSpeechRow(
            mood = BlazeMood.CURIOUS,
            message = urgePersona.urgePrompt
        )
        Spacer(Modifier.height(16.dp))

        // Exactly 5 tiles: Show Ideas, Workout, Cook, Games, Clean Clip Ideas
        val tiles = listOf(
            Triple(UrgeTile.CARTOONS, Icons.Filled.Tv, UrgeTile.CARTOONS.subtitle),
            Triple(UrgeTile.WORKOUT, Icons.Filled.FitnessCenter, UrgeTile.WORKOUT.subtitle),
            Triple(UrgeTile.COOK, Icons.Filled.Restaurant, UrgeTile.COOK.subtitle),
            Triple(UrgeTile.GAMES, Icons.Filled.SportsEsports, UrgeTile.GAMES.subtitle),
            Triple(UrgeTile.REELS, Icons.Filled.VideoLibrary, UrgeTile.REELS.subtitle)
        )

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                UrgeTileCard(
                    tile = tiles[0].first,
                    icon = tiles[0].second,
                    selected = activeUrge.selectedTile == tiles[0].first,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        soundEngine.playTap()
                        onSelectTile(tiles[0].first)
                        openedSubTile = tiles[0].first
                    }
                )
                UrgeTileCard(
                    tile = tiles[1].first,
                    icon = tiles[1].second,
                    selected = activeUrge.selectedTile == tiles[1].first,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        soundEngine.playTap()
                        onSelectTile(tiles[1].first)
                        onOpenWorkout()
                    }
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                UrgeTileCard(
                    tile = tiles[2].first,
                    icon = tiles[2].second,
                    selected = activeUrge.selectedTile == tiles[2].first,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        soundEngine.playTap()
                        onSelectTile(tiles[2].first)
                        openedSubTile = tiles[2].first
                    }
                )
                UrgeTileCard(
                    tile = tiles[3].first,
                    icon = tiles[3].second,
                    selected = activeUrge.selectedTile == tiles[3].first,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        soundEngine.playTap()
                        onSelectTile(tiles[3].first)
                        openedSubTile = tiles[3].first
                    }
                )
            }
            UrgeTileCard(
                tile = tiles[4].first,
                icon = tiles[4].second,
                selected = activeUrge.selectedTile == tiles[4].first,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    soundEngine.playTap()
                    onSelectTile(tiles[4].first)
                    openedSubTile = tiles[4].first
                }
            )
        }

        Spacer(Modifier.height(16.dp))

        if (activeUrge.finishedActivity) {
            StickerCard(
                modifier = Modifier.fillMaxWidth(),
                backgroundColor = pal.accentSoft,
                borderColor = pal.accent
            ) {
                Text("Activity completed! +20 XP logged.", style = MaterialTheme.typography.titleMedium, color = pal.heading)
                Spacer(Modifier.height(8.dp))
                StickerButton(
                    text = "Go to Check-in",
                    onClick = onGoToCheckIn,
                    style = StickerButtonStyle.EMBER_ORANGE,
                    testTag = "urge_go_checkin"
                )
            }
            Spacer(Modifier.height(10.dp))
        }

        StickerButton(
            text = "Surprise me",
            onClick = {
                soundEngine.playTap()
                val pick = UrgeTile.entries.random(Random(System.currentTimeMillis()))
                onSelectTile(pick)
                if (pick == UrgeTile.WORKOUT) onOpenWorkout()
                else openedSubTile = pick
            },
            style = StickerButtonStyle.PRIMARY_BLACK,
            leadingIcon = Icons.Filled.Shuffle,
            testTag = "urge_surprise_me"
        )

        Spacer(Modifier.height(10.dp))

        StickerButton(
            text = "I'm ready to check in",
            onClick = onGoToCheckIn,
            style = StickerButtonStyle.SECONDARY_WHITE,
            testTag = "urge_checkin_button"
        )
    }
}

@Composable
private fun UrgeTileCard(
    tile: UrgeTile,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val pal = LocalLasticPalette.current
    StickerCard(
        modifier = modifier.testTag("urge_tile_${tile.key}"),
        selected = selected,
        onClick = onClick
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = pal.primary,
            modifier = Modifier.size(34.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = tile.title, tint = pal.onPrimary, modifier = Modifier.size(18.dp))
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(tile.title, style = MaterialTheme.typography.titleMedium, color = pal.heading)
        Text(tile.subtitle, style = MaterialTheme.typography.bodyMedium, color = pal.muted)
    }
}

@Composable
private fun UrgeActivitySubScreen(
    tile: UrgeTile,
    proActive: Boolean,
    soundEngine: SoundEngine,
    finishedActivity: Boolean,
    onFinishActivity: () -> Unit,
    onOpenPro: () -> Unit,
    onBack: () -> Unit
) {
    val pal = LocalLasticPalette.current
    val context = LocalContext.current
    val scroll = rememberScrollState()
    var activeItem by remember { mutableStateOf<KidSafeContentItem?>(null) }

    // Mini-game mode switcher inside UrgeTile.GAMES: 0=Reflex, 1=Memory (Pro), 2=Math Sprint (Pro)
    var gameMode by remember { mutableIntStateOf(0) }
    var gameScore by remember { mutableIntStateOf(0) }
    var gameTimeLeft by remember { mutableIntStateOf(20) }
    var targetSpot by remember { mutableIntStateOf(0) }

    LaunchedEffect(gameMode) {
        if (gameMode == 0) {
            gameScore = 0
            gameTimeLeft = 20
            targetSpot = Random.nextInt(4)
        }
    }

    // Memory Match state (8 cards -> 4 pairs)
    val cardSymbols = remember(gameMode) {
        listOf("🦋", "⚡", "🛡️", "🏆", "🦋", "⚡", "🛡️", "🏆").shuffled(Random(System.currentTimeMillis()))
    }
    var flippedIndices by remember(gameMode) { mutableStateOf(setOf<Int>()) }
    var matchedIndices by remember(gameMode) { mutableStateOf(setOf<Int>()) }

    // Math Sprint state
    var mathQIdx by remember(gameMode) { mutableIntStateOf(0) }
    val mathQuestions = remember(gameMode) {
        List(5) {
            val a = Random.nextInt(11, 29)
            val b = Random.nextInt(4, 17)
            val ans = a + b
            val wrong1 = ans + listOf(2, -2, 3).random()
            val wrong2 = ans + listOf(-4, 5, 1).random()
            Triple("$a + $b = ?", ans, listOf(ans, wrong1, wrong2).shuffled())
        }
    }

    LaunchedEffect(tile, gameMode, gameTimeLeft) {
        if (tile == UrgeTile.GAMES && gameMode == 0 && gameTimeLeft > 0) {
            delay(1000L)
            gameTimeLeft -= 1
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = pal.heading)
            }
            Text(tile.title, style = MaterialTheme.typography.headlineMedium, color = pal.heading)
        }
        Spacer(Modifier.height(8.dp))

        if (tile == UrgeTile.GAMES) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StickerButton(
                    text = "Reflex",
                    onClick = { soundEngine.playTap(); gameMode = 0 },
                    style = if (gameMode == 0) StickerButtonStyle.PRIMARY_BLACK else StickerButtonStyle.SECONDARY_WHITE,
                    height = 44.dp,
                    modifier = Modifier.weight(1f)
                )
                StickerButton(
                    text = if (proActive) "Memory" else "Memory • Pro",
                    onClick = { soundEngine.playTap(); gameMode = 1 },
                    style = if (gameMode == 1) StickerButtonStyle.PRIMARY_BLACK else StickerButtonStyle.SECONDARY_WHITE,
                    height = 44.dp,
                    modifier = Modifier.weight(1f)
                )
                StickerButton(
                    text = if (proActive) "Math" else "Math • Pro",
                    onClick = { soundEngine.playTap(); gameMode = 2 },
                    style = if (gameMode == 2) StickerButtonStyle.PRIMARY_BLACK else StickerButtonStyle.SECONDARY_WHITE,
                    height = 44.dp,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(12.dp))

            when (gameMode) {
                0 -> {
                    StickerCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Lastic Reflex Tap (Free)", style = MaterialTheme.typography.titleLarge, color = pal.heading)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Tap the lit soul target 10 times before the timer ends to break the urge loop.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = pal.secondary
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            TopPillBadge(text = "SCORE: $gameScore / 10")
                            TopPillBadge(text = "${gameTimeLeft}S LEFT")
                        }
                        Spacer(Modifier.height(16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            for (idx in 0 until 4) {
                                val lit = idx == targetSpot && gameTimeLeft > 0
                                Surface(
                                    modifier = Modifier
                                        .size(68.dp)
                                        .clip(CircleShape)
                                        .clickable(enabled = lit) {
                                            soundEngine.playWorkoutRep()
                                            gameScore += 1
                                            targetSpot = (targetSpot + Random.nextInt(1, 4)) % 4
                                        },
                                    shape = CircleShape,
                                    color = if (lit) pal.accent else pal.softFill,
                                    border = BorderStroke(2.dp, pal.heading)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if (lit) {
                                            Icon(Icons.Filled.Star, contentDescription = "Tap target", tint = pal.onAccent)
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                        StickerButton(
                            text = if (gameScore >= 10) "Claim +20 XP" else "Finish round (+20 XP)",
                            onClick = onFinishActivity,
                            enabled = gameScore >= 5 || gameTimeLeft == 0 || finishedActivity,
                            style = StickerButtonStyle.EMBER_ORANGE
                        )
                    }
                }

                1 -> {
                    if (!proActive) {
                        ProMiniGameGateCard(
                            title = "Memory Lastic Match (Pro)",
                            desc = "4x2 rapid pattern recall game designed to break visual cravings by occupying working memory.",
                            onOpenPro = onOpenPro
                        )
                    } else {
                        StickerCard(modifier = Modifier.fillMaxWidth()) {
                            Text("Memory Lastic Match", style = MaterialTheme.typography.titleLarge, color = pal.heading)
                            Spacer(Modifier.height(4.dp))
                            Text("Match all 4 pairs (${matchedIndices.size / 2}/4 pairs).", style = MaterialTheme.typography.bodyMedium, color = pal.secondary)
                            Spacer(Modifier.height(12.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                for (row in 0 until 2) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        for (col in 0 until 4) {
                                            val idx = row * 4 + col
                                            val isOpen = idx in flippedIndices || idx in matchedIndices
                                            Surface(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(68.dp)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .clickable(enabled = !isOpen) {
                                                        soundEngine.playTap()
                                                        val currentOpen = flippedIndices
                                                        if (currentOpen.size == 1) {
                                                            val first = currentOpen.first()
                                                            if (cardSymbols[first] == cardSymbols[idx]) {
                                                                soundEngine.playWorkoutRep()
                                                                matchedIndices = matchedIndices + first + idx
                                                                flippedIndices = emptySet()
                                                            } else {
                                                                flippedIndices = setOf(first, idx)
                                                            }
                                                        } else {
                                                            flippedIndices = setOf(idx)
                                                        }
                                                    },
                                                shape = RoundedCornerShape(14.dp),
                                                color = if (idx in matchedIndices) pal.accentSoft else if (isOpen) pal.softSurface else pal.primary,
                                                border = BorderStroke(2.dp, if (idx in matchedIndices) pal.accent else pal.heading)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = if (isOpen) cardSymbols[idx] else "?",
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
                            StickerButton(
                                text = if (matchedIndices.size == 8) "Pairs cleared! +20 XP" else "Match all pairs first",
                                onClick = onFinishActivity,
                                enabled = matchedIndices.size == 8 || finishedActivity,
                                style = StickerButtonStyle.EMBER_ORANGE
                            )
                        }
                    }
                }

                else -> {
                    if (!proActive) {
                        ProMiniGameGateCard(
                            title = "Speed Math Sprint (Pro)",
                            desc = "Rapid mental arithmetic sprint that forces your prefrontal cortex back into the driver's seat.",
                            onOpenPro = onOpenPro
                        )
                    } else {
                        StickerCard(modifier = Modifier.fillMaxWidth()) {
                            Text("Speed Math Sprint", style = MaterialTheme.typography.titleLarge, color = pal.heading)
                            Spacer(Modifier.height(4.dp))
                            Text("Question ${(mathQIdx + 1).coerceAtMost(5)} of 5", style = MaterialTheme.typography.bodyMedium, color = pal.muted)
                            Spacer(Modifier.height(12.dp))
                            if (mathQIdx < mathQuestions.size) {
                                val (qText, ans, choices) = mathQuestions[mathQIdx]
                                Text(qText, style = MaterialTheme.typography.displayMedium, color = pal.heading)
                                Spacer(Modifier.height(14.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    choices.forEach { ch ->
                                        StickerButton(
                                            text = ch.toString(),
                                            onClick = {
                                                if (ch == ans) {
                                                    soundEngine.playWorkoutRep()
                                                    mathQIdx += 1
                                                } else {
                                                    soundEngine.playTap()
                                                }
                                            },
                                            style = StickerButtonStyle.SECONDARY_WHITE,
                                            height = 52.dp,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            } else {
                                Text("5/5 Solved! Brain reset complete.", style = MaterialTheme.typography.titleLarge, color = pal.accent)
                                Spacer(Modifier.height(12.dp))
                                StickerButton(
                                    text = "Claim +20 XP",
                                    onClick = onFinishActivity,
                                    style = StickerButtonStyle.EMBER_ORANGE
                                )
                            }
                        }
                    }
                }
            }
        } else {
            val items = when (tile) {
                UrgeTile.CARTOONS -> HonestyEngine.kidSafeShows
                UrgeTile.COOK -> HonestyEngine.cookRecipes
                UrgeTile.REELS -> HonestyEngine.cleanReels
                else -> emptyList()
            }
            val isWatchRecommendation = tile == UrgeTile.CARTOONS || tile == UrgeTile.REELS
            Text(
                text = if (isWatchRecommendation) {
                    "Watch ideas only — Lastic doesn't host shows. Pick a safe recommendation to watch in your own TV or video app, then check back in."
                } else {
                    "Quick real-life snack & drink ideas to make in your kitchen."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = pal.muted
            )
            Spacer(Modifier.height(12.dp))
            items.forEach { item ->
                val locked = item.proOnly && !proActive
                StickerCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp),
                    backgroundColor = if (locked) pal.softFill else pal.background,
                    selected = activeItem?.id == item.id,
                    onClick = {
                        soundEngine.playTap()
                        if (locked) {
                            onOpenPro()
                        } else {
                            activeItem = item
                        }
                    }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, style = MaterialTheme.typography.titleMedium, color = pal.heading)
                            Text("${item.category} • ~${item.durationMinutes} min", style = MaterialTheme.typography.bodyMedium, color = pal.muted)
                            if (item.whereToWatch.isNotBlank()) {
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = if (isWatchRecommendation) "Where to watch: ${item.whereToWatch}" else item.whereToWatch,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = pal.accent
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(item.summary, style = MaterialTheme.typography.bodyMedium, color = pal.secondary)
                        }
                        Spacer(Modifier.width(10.dp))
                        if (locked) {
                            TopPillBadge(
                                text = "PRO",
                                icon = Icons.Filled.Lock,
                                backgroundColor = pal.accentSoft,
                                borderColor = pal.accent
                            )
                        } else {
                            Icon(
                                imageVector = if (activeItem?.id == item.id) Icons.Filled.CheckCircle else Icons.Filled.Lightbulb,
                                contentDescription = if (isWatchRecommendation) "Recommended watch pick" else "Recipe idea",
                                tint = if (activeItem?.id == item.id) pal.accent else pal.muted
                            )
                        }
                    }
                }
            }

            val chosen = activeItem
            if (chosen != null) {
                Spacer(Modifier.height(12.dp))
                StickerCard(
                    modifier = Modifier.fillMaxWidth(),
                    backgroundColor = pal.accentSoft,
                    borderColor = pal.accent
                ) {
                    Text(
                        text = if (isWatchRecommendation) "Recommended Pick: ${chosen.title}" else "Kitchen Pick: ${chosen.title}",
                        style = MaterialTheme.typography.titleMedium,
                        color = pal.heading
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (isWatchRecommendation) {
                            "Watch it outside Lastic (${chosen.whereToWatch.ifBlank { "your TV or video app" }}) instead of scrolling, then lock in your urge victory."
                        } else {
                            chosen.summary
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = pal.primary
                    )
                    if (isWatchRecommendation) {
                        Spacer(Modifier.height(10.dp))
                        StickerButton(
                            text = "Find on YouTube",
                            leadingIcon = Icons.AutoMirrored.Filled.OpenInNew,
                            onClick = {
                                soundEngine.playTap()
                                val q = Uri.encode(chosen.searchQuery.ifBlank { chosen.title })
                                runCatching {
                                    context.startActivity(
                                        Intent(
                                            Intent.ACTION_VIEW,
                                            Uri.parse("https://www.youtube.com/results?search_query=$q")
                                        )
                                    )
                                }
                            },
                            style = StickerButtonStyle.SECONDARY_WHITE,
                            testTag = "urge_open_youtube_search"
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    StickerButton(
                        text = if (isWatchRecommendation) "I picked this — Lock In (+20 XP)" else "Going to make this (+20 XP)",
                        onClick = {
                            soundEngine.playTimerDone()
                            onFinishActivity()
                        },
                        style = StickerButtonStyle.PRIMARY_BLACK,
                        testTag = "urge_claim_recommendation_xp"
                    )
                }
            }
        }
    }
}

@Composable
private fun ProMiniGameGateCard(
    title: String,
    desc: String,
    onOpenPro: () -> Unit
) {
    val pal = LocalLasticPalette.current
    StickerCard(
        modifier = Modifier.fillMaxWidth(),
        backgroundColor = pal.softFill,
        borderColor = pal.accent
    ) {
        TopPillBadge(text = "LASTIC PRO", icon = Icons.Filled.Star, backgroundColor = pal.accentSoft, borderColor = pal.accent)
        Spacer(Modifier.height(8.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, color = pal.heading)
        Spacer(Modifier.height(4.dp))
        Text(desc, style = MaterialTheme.typography.bodyMedium, color = pal.secondary)
        Spacer(Modifier.height(14.dp))
        StickerButton(
            text = "Try Pro free (7 days)",
            onClick = onOpenPro,
            style = StickerButtonStyle.EMBER_ORANGE
        )
    }
}

@Composable
fun WorkoutScreen(
    activeUrge: ActiveUrgeUiState,
    soundEngine: SoundEngine,
    onCompleteTask: (String) -> Unit,
    onGoToCheckIn: () -> Unit,
    onBack: () -> Unit
) {
    val pal = LocalLasticPalette.current
    val doneCount = listOf(activeUrge.pushupsDone, activeUrge.squatsDone, activeUrge.walkDone).count { it }
    var pushupReps by remember { mutableIntStateOf(0) }

    val scroll = rememberScrollState()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = pal.heading)
            }
            Text("BACK", style = MaterialTheme.typography.labelLarge, color = pal.heading)
            Spacer(Modifier.width(12.dp))
            ProgressPillBar(progress = doneCount / 3f, modifier = Modifier.weight(1f))
        }

        Spacer(Modifier.height(12.dp))
        Text("Workout", style = MaterialTheme.typography.headlineLarge, color = pal.heading)
        Text(
            "Burn the urge off with your body. $doneCount of 3 done.",
            style = MaterialTheme.typography.bodyLarge,
            color = pal.secondary
        )
        Spacer(Modifier.height(16.dp))

        // Task 1: 20 pushups
        WorkoutTaskCard(
            title = "20 pushups",
            subtitle = "2 minutes • tap rep counter ($pushupReps/20) or mark done",
            xpLabel = "+10 XP",
            done = activeUrge.pushupsDone,
            testTag = "workout_task_pushups",
            onClick = {
                if (!activeUrge.pushupsDone) {
                    soundEngine.playWorkoutRep()
                    pushupReps += 5
                    if (pushupReps >= 20) onCompleteTask("pushups")
                }
            },
            onInstantComplete = {
                soundEngine.playWorkoutRep()
                onCompleteTask("pushups")
            }
        )

        Spacer(Modifier.height(10.dp))

        // Task 2: 40 squats
        WorkoutTaskCard(
            title = "40 squats",
            subtitle = "3 minutes",
            xpLabel = "+10 XP",
            done = activeUrge.squatsDone,
            testTag = "workout_task_squats",
            onClick = {
                soundEngine.playWorkoutRep()
                onCompleteTask("squats")
            },
            onInstantComplete = {
                soundEngine.playWorkoutRep()
                onCompleteTask("squats")
            }
        )

        Spacer(Modifier.height(10.dp))

        // Task 3: 10 minute walk
        WorkoutTaskCard(
            title = "10 minute walk",
            subtitle = "outside, no phone",
            xpLabel = "+10 XP",
            done = activeUrge.walkDone,
            testTag = "workout_task_walk",
            onClick = {
                soundEngine.playWorkoutRep()
                onCompleteTask("walk")
            },
            onInstantComplete = {
                soundEngine.playWorkoutRep()
                onCompleteTask("walk")
            }
        )

        Spacer(Modifier.height(22.dp))

        val nextKey = when {
            !activeUrge.pushupsDone -> "pushups"
            !activeUrge.squatsDone -> "squats"
            !activeUrge.walkDone -> "walk"
            else -> null
        }

        if (nextKey != null) {
            StickerButton(
                text = "Start next one",
                onClick = {
                    soundEngine.playWorkoutRep()
                    onCompleteTask(nextKey)
                },
                style = StickerButtonStyle.PRIMARY_BLACK,
                testTag = "workout_start_next"
            )
            Spacer(Modifier.height(10.dp))
        }

        StickerButton(
            text = if (doneCount > 0) "Finish & check in" else "Skip to check-in",
            onClick = onGoToCheckIn,
            style = if (doneCount == 3) StickerButtonStyle.EMBER_ORANGE else StickerButtonStyle.SECONDARY_WHITE,
            testTag = "workout_to_checkin"
        )
    }
}

@Composable
private fun WorkoutTaskCard(
    title: String,
    subtitle: String,
    xpLabel: String,
    done: Boolean,
    testTag: String,
    onClick: () -> Unit,
    onInstantComplete: () -> Unit
) {
    val pal = LocalLasticPalette.current
    StickerCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
        selected = done,
        onClick = onInstantComplete
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (done) pal.primary else pal.background,
                    border = BorderStroke(2.dp, if (done) pal.heading else pal.border),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(32.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onClick)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (done) {
                            Icon(Icons.Filled.Check, contentDescription = "Done", tint = pal.onPrimary, modifier = Modifier.size(18.dp))
                        }
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(title, style = MaterialTheme.typography.titleMedium, color = pal.heading)
                    Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = pal.muted)
                }
            }
            TopPillBadge(
                text = xpLabel,
                backgroundColor = if (done) pal.accentSoft else pal.softFill,
                borderColor = if (done) pal.accent else pal.border
            )
        }
    }
}
