package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.engine.HonestyEngine
import com.example.data.model.BlazeMood
import com.example.data.model.LeaderboardEntry
import com.example.data.model.RankTier
import com.example.data.model.UrgeSession
import com.example.data.model.UserProfile
import com.example.ui.components.BlazeMascot
import com.example.ui.components.BlazeSpeechRow
import com.example.ui.components.ProgressPillBar
import com.example.ui.components.StickerButton
import com.example.ui.components.StickerButtonStyle
import com.example.ui.components.StickerCard
import com.example.ui.components.TopPillBadge
import com.example.ui.theme.LocalLasticPalette
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun QuestsScreen(
    profile: UserProfile,
    chestRewardDialog: String?,
    onDismissChestDialog: () -> Unit,
    onClaimDailyQuest: (String) -> Unit,
    onClaimWeeklyChest: () -> Unit
) {
    val pal = LocalLasticPalette.current
    val scroll = rememberScrollState()
    val xpNeeded = HonestyEngine.xpNeededForLevel(profile.level)
    val now = LocalDateTime.now()
    val midnight = now.toLocalDate().plusDays(1).atStartOfDay()
    val hoursLeft = Duration.between(now, midnight).toHours().coerceIn(0, 24)
    val cleanDaysThisWeek = Integer.bitCount(profile.weeklyCleanDaysMask.toInt())

    if (chestRewardDialog != null) {
        AlertDialog(
            onDismissRequest = onDismissChestDialog,
            title = { Text("Weekly Chest!", style = MaterialTheme.typography.headlineMedium) },
            text = { Text(chestRewardDialog, style = MaterialTheme.typography.bodyLarge) },
            confirmButton = {
                TextButton(onClick = onDismissChestDialog) { Text("AWESOME") }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        Text("Quests", style = MaterialTheme.typography.headlineLarge, color = pal.heading)
        Spacer(Modifier.height(10.dp))

        StickerCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Level ${profile.level}", style = MaterialTheme.typography.titleMedium, color = pal.heading)
                Text("${profile.xp} / $xpNeeded XP", style = MaterialTheme.typography.labelLarge, color = pal.muted)
            }
            Spacer(Modifier.height(8.dp))
            ProgressPillBar(progress = (profile.xp.toFloat() / xpNeeded.toFloat()).coerceIn(0f, 1f))
            Spacer(Modifier.height(6.dp))
            Text(
                "Daily XP cap: ${profile.dailyXpEarned} / ${HonestyEngine.DAILY_XP_CAP}",
                style = MaterialTheme.typography.bodyMedium,
                color = pal.muted
            )
        }

        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("DAILY QUESTS", style = MaterialTheme.typography.labelLarge, color = pal.secondary)
            Text("${hoursLeft}H LEFT", style = MaterialTheme.typography.labelLarge, color = pal.muted)
        }
        Spacer(Modifier.height(8.dp))

        DailyQuestRow(
            title = "Beat 1 urge",
            reward = "+20 XP",
            progressCount = profile.dailyQuestUrgesDone.toInt().coerceAtMost(1),
            targetCount = 1,
            claimed = profile.dailyUrgeClaimed,
            onClaim = { onClaimDailyQuest("urge") }
        )
        Spacer(Modifier.height(8.dp))
        DailyQuestRow(
            title = "Do 20 pushups",
            reward = "+10 XP",
            progressCount = profile.dailyQuestPushupsDone.toInt().coerceAtMost(20),
            targetCount = 20,
            claimed = profile.dailyPushupsClaimed,
            onClaim = { onClaimDailyQuest("pushups") }
        )
        Spacer(Modifier.height(8.dp))
        DailyQuestRow(
            title = "Check in honestly",
            reward = "+10 XP",
            progressCount = profile.dailyQuestHonestDone.toInt().coerceAtMost(1),
            targetCount = 1,
            claimed = profile.dailyHonestClaimed,
            onClaim = { onClaimDailyQuest("honest") }
        )

        Spacer(Modifier.height(18.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("WEEKLY QUEST", style = MaterialTheme.typography.labelLarge, color = pal.secondary)
            TopPillBadge(
                text = "+100 XP & CHEST",
                backgroundColor = pal.accent,
                textColor = pal.onAccent,
                borderColor = pal.accent
            )
        }
        Spacer(Modifier.height(8.dp))

        StickerCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("weekly_quest_card"),
            tiltDegrees = -1.5f,
            borderColor = pal.heading,
            onClick = onClaimWeeklyChest
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("7 days, zero slips", style = MaterialTheme.typography.titleLarge, color = pal.heading)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (profile.weeklyChestClaimed) "Chest claimed this week!" else "$cleanDaysThisWeek/7 clean days this week",
                        style = MaterialTheme.typography.bodyMedium,
                        color = pal.secondary
                    )
                }
                Icon(
                    imageVector = Icons.Filled.CardGiftcard,
                    contentDescription = "Weekly chest",
                    tint = if (cleanDaysThisWeek >= 7 || profile.streakDays >= 7L) pal.accent else pal.muted,
                    modifier = Modifier.size(34.dp)
                )
            }
            Spacer(Modifier.height(10.dp))
            ProgressPillBar(progress = (cleanDaysThisWeek / 7f).coerceIn(0f, 1f))
        }
    }
}

@Composable
private fun DailyQuestRow(
    title: String,
    reward: String,
    progressCount: Int,
    targetCount: Int,
    claimed: Boolean,
    onClaim: () -> Unit
) {
    val pal = LocalLasticPalette.current
    val complete = progressCount >= targetCount
    StickerCard(
        modifier = Modifier.fillMaxWidth(),
        selected = claimed,
        onClick = if (complete && !claimed) onClaim else null
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = pal.heading)
                Spacer(Modifier.height(6.dp))
                ProgressPillBar(
                    progress = (progressCount.toFloat() / targetCount.toFloat()).coerceIn(0f, 1f),
                    height = 12.dp
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(horizontalAlignment = Alignment.End) {
                if (claimed) {
                    TopPillBadge(text = "CLAIMED", backgroundColor = pal.primary, textColor = pal.onPrimary)
                } else if (complete) {
                    TopPillBadge(text = "CLAIM $reward", backgroundColor = pal.accent, textColor = pal.onAccent, borderColor = pal.accent)
                } else {
                    Text(reward, style = MaterialTheme.typography.labelLarge, color = pal.secondary)
                    Text("$progressCount/$targetCount", style = MaterialTheme.typography.bodyMedium, color = pal.muted)
                }
            }
        }
    }
}

@Composable
fun RanksScreen(
    profile: UserProfile,
    leaderboard: List<LeaderboardEntry>,
    buddyNicknames: Set<String>,
    onOpenLeaderboardSettings: () -> Unit
) {
    val pal = LocalLasticPalette.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Friends, 1 = Global
    val currentRank = profile.currentRank()
    val scroll = rememberScrollState()

    val displayEntries = remember(leaderboard, selectedTab, profile.userId, buddyNicknames) {
        if (selectedTab == 0) {
            leaderboard.filter {
                it.userId == profile.userId || buddyNicknames.contains(it.nickname)
            }
        } else {
            leaderboard.take(30)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        Text("Ranks", style = MaterialTheme.typography.headlineLarge, color = pal.heading)
        Spacer(Modifier.height(10.dp))

        StickerCard(
            modifier = Modifier.fillMaxWidth(),
            backgroundColor = pal.accentSoft,
            borderColor = pal.accent
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BlazeMascot(mood = BlazeMood.PROUD, size = 60.dp)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("YOUR RANK", style = MaterialTheme.typography.labelSmall, color = pal.secondary)
                    Text(currentRank.displayName, style = MaterialTheme.typography.headlineMedium, color = pal.heading)
                    Text("Top 10 reach next tier • Bottom 5 drop", style = MaterialTheme.typography.bodyMedium, color = pal.primary)
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Rank Ladder
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            RankTier.entries.forEach { tier ->
                val isCurrent = tier == currentRank
                TopPillBadge(
                    text = tier.displayName,
                    backgroundColor = if (isCurrent) pal.primary else pal.softFill,
                    textColor = if (isCurrent) pal.onPrimary else pal.muted,
                    borderColor = if (isCurrent) pal.heading else pal.border
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        // Friends / Global Toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StickerButton(
                text = "Friends",
                onClick = { selectedTab = 0 },
                style = if (selectedTab == 0) StickerButtonStyle.PRIMARY_BLACK else StickerButtonStyle.SECONDARY_WHITE,
                height = 46.dp,
                modifier = Modifier.weight(1f)
            )
            StickerButton(
                text = "Global",
                onClick = { selectedTab = 1 },
                style = if (selectedTab == 1) StickerButtonStyle.PRIMARY_BLACK else StickerButtonStyle.SECONDARY_WHITE,
                height = 46.dp,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(12.dp))

        if (!profile.leaderboardOptIn) {
            StickerCard(
                modifier = Modifier.fillMaxWidth(),
                backgroundColor = pal.softFill,
                onClick = onOpenLeaderboardSettings
            ) {
                Text("You opted out of Leaderboards", style = MaterialTheme.typography.titleMedium, color = pal.heading)
                Text(
                    "Your nickname is hidden from boards. Tap to re-enable in Settings.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = pal.secondary
                )
            }
            Spacer(Modifier.height(10.dp))
        }

        if (displayEntries.isEmpty()) {
            StickerCard(modifier = Modifier.fillMaxWidth(), backgroundColor = pal.softFill) {
                Text("No league entries here yet", style = MaterialTheme.typography.titleMedium, color = pal.heading)
                Text(
                    text = if (selectedTab == 0) {
                        "Link a buddy or check Global to see weekly XP rankings."
                    } else {
                        "Earn honest XP this week to place in your 30-person league."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = pal.secondary
                )
            }
        } else {
            displayEntries.forEachIndexed { index, entry ->
                val isMe = entry.userId == profile.userId
                val zoneLabel = when {
                    index < 10 -> "PROMOTE"
                    displayEntries.size >= 15 && index >= displayEntries.size - 5 -> "DEMOTE"
                    else -> null
                }
                StickerCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    selected = isMe,
                    borderColor = if (isMe) pal.accent else pal.border
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Text(
                                text = "#${index + 1}",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (index < 3) pal.accent else pal.muted,
                                modifier = Modifier.width(34.dp)
                            )
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = if (isMe) "${entry.nickname} (you)" else entry.nickname,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = pal.heading
                                    )
                                    if (zoneLabel != null) {
                                        Spacer(Modifier.width(6.dp))
                                        TopPillBadge(
                                            text = zoneLabel,
                                            backgroundColor = if (zoneLabel == "PROMOTE") pal.accentSoft else pal.softFill,
                                            borderColor = if (zoneLabel == "PROMOTE") pal.accent else pal.border
                                        )
                                    }
                                }
                                Text("${entry.rankTier} • ${entry.streakDays}d streak", style = MaterialTheme.typography.bodyMedium, color = pal.muted)
                            }
                        }
                        Text("${entry.weeklyXp} XP", style = MaterialTheme.typography.titleMedium, color = pal.heading)
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Text(
            "Only nicknames show. You can opt out anytime in Settings.",
            style = MaterialTheme.typography.bodyMedium,
            color = pal.muted,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun StatsScreen(
    profile: UserProfile,
    urges: List<UrgeSession>,
    onOpenPro: () -> Unit
) {
    val pal = LocalLasticPalette.current
    val scroll = rememberScrollState()
    val today = LocalDate.now()
    val last7Days = remember(today, urges) {
        (6 downTo 0).map { offset ->
            val d = today.minusDays(offset.toLong())
            val dateStr = d.toString()
            val count = urges.count { it.localDate == dateStr && it.verdict == "honest_win" }
            val label = d.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.US)
            label to count
        }
    }

    val peakHourText = remember(urges) {
        val grouped = urges.groupingBy { it.hourOfDay }.eachCount()
        val topHour = grouped.maxByOrNull { it.value }?.key
        if (topHour == null) {
            "Log your first urge session to reveal your highest-risk hour."
        } else {
            val h12 = when {
                topHour == 0L -> "12 am"
                topHour < 12L -> "$topHour am"
                topHour == 12L -> "12 pm"
                else -> "${topHour - 12} pm"
            }
            "Most urges hit around $h12. Let's watch that hour."
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        Text("Your progress", style = MaterialTheme.typography.headlineLarge, color = pal.heading)
        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StickerCard(modifier = Modifier.weight(1f)) {
                Text(profile.streakDays.toString(), style = MaterialTheme.typography.headlineLarge, color = pal.accent)
                Text("DAY STREAK", style = MaterialTheme.typography.labelSmall, color = pal.muted)
            }
            StickerCard(modifier = Modifier.weight(1f)) {
                Text(profile.bestStreakDays.toString(), style = MaterialTheme.typography.headlineLarge, color = pal.heading)
                Text("BEST STREAK", style = MaterialTheme.typography.labelSmall, color = pal.muted)
            }
        }

        Spacer(Modifier.height(12.dp))

        // 7-day Urges Beaten Canvas Chart
        StickerCard(modifier = Modifier.fillMaxWidth()) {
            Text("Urges beaten this week", style = MaterialTheme.typography.titleMedium, color = pal.heading)
            Spacer(Modifier.height(12.dp))
            val maxVal = (last7Days.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
            ) {
                val barWidth = size.width / (last7Days.size * 1.7f)
                val gap = (size.width - barWidth * last7Days.size) / (last7Days.size + 1)
                last7Days.forEachIndexed { idx, (_, count) ->
                    val ratio = count.toFloat() / maxVal.toFloat()
                    val h = (size.height * 0.85f * ratio).coerceAtLeast(12.dp.toPx())
                    val x = gap + idx * (barWidth + gap)
                    val y = size.height - h
                    drawRoundRect(
                        color = if (count > 0) pal.primary else pal.softFill,
                        topLeft = Offset(x, y),
                        size = Size(barWidth, h),
                        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                last7Days.forEach { (dayLabel, count) ->
                    Text("$dayLabel ($count)", style = MaterialTheme.typography.labelSmall, color = pal.muted)
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StickerCard(modifier = Modifier.weight(1f)) {
                Text(profile.urgesBeaten.toString(), style = MaterialTheme.typography.titleLarge, color = pal.heading)
                Text("URGES BEATEN", style = MaterialTheme.typography.labelSmall, color = pal.muted)
            }
            StickerCard(modifier = Modifier.weight(1f)) {
                Text(profile.slipsCount.toString(), style = MaterialTheme.typography.titleLarge, color = pal.heading)
                Text("SLIPS", style = MaterialTheme.typography.labelSmall, color = pal.muted)
            }
            StickerCard(modifier = Modifier.weight(1f)) {
                val hrs = (profile.timeWonMinutes / 60L)
                Text("${hrs}h", style = MaterialTheme.typography.titleLarge, color = pal.heading)
                Text("WON BACK", style = MaterialTheme.typography.labelSmall, color = pal.muted)
            }
        }

        Spacer(Modifier.height(12.dp))
        BlazeSpeechRow(mood = BlazeMood.CURIOUS, message = peakHourText)

        if (!profile.proActive) {
            Spacer(Modifier.height(12.dp))
            StickerCard(
                modifier = Modifier.fillMaxWidth(),
                backgroundColor = pal.softFill,
                onClick = onOpenPro
            ) {
                Text("Free shows 7-day history", style = MaterialTheme.typography.titleMedium, color = pal.heading)
                Text("Lastic Pro unlocks unlimited history, 30-day trends & time-of-day trigger analysis.", style = MaterialTheme.typography.bodyMedium, color = pal.muted)
            }
        } else {
            Spacer(Modifier.height(12.dp))
            val morningCount = urges.count { it.hourOfDay in 5L..11L }
            val afternoonCount = urges.count { it.hourOfDay in 12L..17L }
            val eveningCount = urges.count { it.hourOfDay in 18L..22L }
            val lateNightCount = urges.count { it.hourOfDay >= 23L || it.hourOfDay <= 4L }

            StickerCard(
                modifier = Modifier.fillMaxWidth(),
                backgroundColor = pal.accentSoft,
                borderColor = pal.accent
            ) {
                TopPillBadge(text = "PRO UNLIMITED INSIGHTS", backgroundColor = pal.background, borderColor = pal.accent)
                Spacer(Modifier.height(8.dp))
                Text("All-Time Sessions Tracked: ${urges.size}", style = MaterialTheme.typography.titleMedium, color = pal.heading)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Morning (5a-11a): $morningCount • Afternoon (12p-5p): $afternoonCount\nEvening (6p-10p): $eveningCount • Late Night (11p-4a): $lateNightCount",
                    style = MaterialTheme.typography.bodyMedium,
                    color = pal.primary
                )
            }
        }
    }
}

@Composable
fun BadgesScreen(profile: UserProfile) {
    val pal = LocalLasticPalette.current
    val badges = remember(profile) { HonestyEngine.evaluateBadges(profile) }
    val earnedCount = badges.count { it.earned }
    val scroll = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        Text("Badges", style = MaterialTheme.typography.headlineLarge, color = pal.heading)
        Spacer(Modifier.height(10.dp))
        BlazeSpeechRow(
            mood = BlazeMood.PROUD,
            message = "Earn them by being honest, not just by winning."
        )
        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("COLLECTION", style = MaterialTheme.typography.labelLarge, color = pal.secondary)
            Text("$earnedCount of ${badges.size}", style = MaterialTheme.typography.labelLarge, color = pal.heading)
        }
        Spacer(Modifier.height(6.dp))
        ProgressPillBar(progress = earnedCount.toFloat() / badges.size.toFloat())
        Spacer(Modifier.height(16.dp))

        // 3x3 Sticker Grid
        val rows = badges.chunked(3)
        rows.forEach { rowItems ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowItems.forEach { badge ->
                    val icon = when (badge.id) {
                        "first_win" -> Icons.Filled.Star
                        "days_3", "days_7", "days_30" -> Icons.Filled.EmojiEvents
                        "urges_10" -> Icons.Filled.LocalFireDepartment
                        "honest_5" -> Icons.Filled.Verified
                        "workout_10" -> Icons.Filled.FitnessCenter
                        "night_owl" -> Icons.Filled.DarkMode
                        else -> Icons.Filled.MilitaryTech
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("badge_${badge.id}")
                    ) {
                        if (badge.earned) {
                            StickerCard(
                                modifier = Modifier.fillMaxWidth(),
                                backgroundColor = pal.background,
                                borderColor = pal.heading
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = pal.primary,
                                        modifier = Modifier.size(44.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(icon, contentDescription = badge.title, tint = pal.onPrimary, modifier = Modifier.size(22.dp))
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Text(badge.title, style = MaterialTheme.typography.labelLarge, color = pal.heading, textAlign = TextAlign.Center)
                                }
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(112.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(pal.softFill),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    drawRoundRect(
                                        color = pal.border,
                                        cornerRadius = CornerRadius(18.dp.toPx()),
                                        style = Stroke(
                                            width = 2.dp.toPx(),
                                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
                                        )
                                    )
                                }
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(8.dp)
                                ) {
                                    Icon(Icons.Filled.Lock, contentDescription = "Locked", tint = pal.muted, modifier = Modifier.size(24.dp))
                                    Spacer(Modifier.height(6.dp))
                                    Text(badge.title, style = MaterialTheme.typography.labelMedium, color = pal.muted, textAlign = TextAlign.Center)
                                    Text(badge.subtitle, style = MaterialTheme.typography.labelSmall, color = pal.muted, textAlign = TextAlign.Center)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
