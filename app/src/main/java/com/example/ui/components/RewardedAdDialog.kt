package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.audio.SoundEngine
import com.example.data.model.BlazeMood
import com.example.ui.theme.LocalLasticPalette
import kotlinx.coroutines.delay

@Composable
fun RewardedAdDialog(
    rewardTitle: String,
    rewardSubtitle: String,
    progressCurrent: Int?,
    progressTotal: Int?,
    soundEngine: SoundEngine?,
    onClaimReward: () -> Unit,
    onDismiss: () -> Unit
) {
    val pal = LocalLasticPalette.current
    val totalSeconds = 5
    var secondsLeft by remember(rewardTitle, progressCurrent) { mutableIntStateOf(totalSeconds) }

    LaunchedEffect(rewardTitle, progressCurrent) {
        secondsLeft = totalSeconds
        while (secondsLeft > 0) {
            delay(1000L)
            secondsLeft -= 1
            if (secondsLeft > 0) {
                soundEngine?.playCountdownTick()
            } else {
                soundEngine?.playQuestComplete()
            }
        }
    }

    val done = secondsLeft <= 0
    val progress = ((totalSeconds - secondsLeft).toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f)

    AlertDialog(
        onDismissRequest = { if (done) onDismiss() },
        containerColor = pal.softSurface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.PlayCircle,
                    contentDescription = "Sponsored Focus Break",
                    tint = pal.accent
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (done) "Reward Ready!" else "Watching Ad Break...",
                    style = MaterialTheme.typography.headlineMedium,
                    color = pal.heading
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                BlazeSpeechRow(
                    mood = if (done) BlazeMood.PROUD else BlazeMood.CURIOUS,
                    mascotSize = 56.dp,
                    message = if (done) {
                        "Nice patience! Tap Claim to collect your reward."
                    } else {
                        "Short sponsor spot (${secondsLeft}s)... every second builds toward your free unlock!"
                    }
                )

                StickerCard(
                    modifier = Modifier.fillMaxWidth(),
                    backgroundColor = pal.accentSoft,
                    borderColor = pal.accent
                ) {
                    Text(rewardTitle, style = MaterialTheme.typography.titleMedium, color = pal.heading)
                    Text(rewardSubtitle, style = MaterialTheme.typography.bodyMedium, color = pal.secondary)
                    if (progressCurrent != null && progressTotal != null && progressTotal > 0) {
                        Spacer(Modifier.height(6.dp))
                        TopPillBadge(
                            text = "PROGRESS: $progressCurrent / $progressTotal ADS",
                            icon = Icons.Filled.MonetizationOn,
                            backgroundColor = pal.background,
                            borderColor = pal.accent
                        )
                    }
                }

                ProgressPillBar(progress = progress, height = 14.dp)

                Text(
                    text = if (done) "100% watched • Reward unlocked!" else "Remaining: ${secondsLeft}s",
                    style = MaterialTheme.typography.labelMedium,
                    color = pal.muted,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        },
        confirmButton = {
            StickerButton(
                text = if (done) "Claim Reward" else "Wait ${secondsLeft}s...",
                enabled = done,
                style = StickerButtonStyle.EMBER_ORANGE,
                height = 46.dp,
                onClick = onClaimReward,
                testTag = "rewarded_ad_claim_button"
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (done) "CLOSE" else "SKIP (NO REWARD)", color = pal.secondary)
            }
        }
    )
}
