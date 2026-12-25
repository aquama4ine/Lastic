package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ads.AdMobErrorMapper
import com.example.ads.AdMobRewardedManager
import com.example.ads.RewardedAdDiagnostic
import com.example.ads.findActivity
import com.example.audio.SoundEngine
import com.example.data.model.BlazeMood
import com.example.ui.theme.LocalLasticPalette
import kotlinx.coroutines.delay

private enum class RewardedAdUiState {
    LOADING,
    SHOWING,
    EARNED,
    CLOSED_EARLY,
    ERROR
}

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
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val isTestMode = remember { AdMobRewardedManager.isTestMode }

    var uiState by remember(rewardTitle, progressCurrent) { mutableStateOf(RewardedAdUiState.LOADING) }
    var diagnostic by remember(rewardTitle, progressCurrent) { mutableStateOf<RewardedAdDiagnostic?>(null) }
    var detailsExpanded by remember(rewardTitle, progressCurrent) { mutableStateOf(false) }
    var copiedFeedback by remember(rewardTitle, progressCurrent) { mutableStateOf(false) }
    var attemptNonce by remember(rewardTitle, progressCurrent) { mutableIntStateOf(0) }
    var rewardGranted by remember(rewardTitle, progressCurrent) { mutableStateOf(false) }

    LaunchedEffect(copiedFeedback) {
        if (copiedFeedback) {
            delay(2000L)
            copiedFeedback = false
        }
    }

    LaunchedEffect(rewardTitle, progressCurrent, attemptNonce) {
        if (uiState == RewardedAdUiState.EARNED) return@LaunchedEffect
        val hostActivity = activity
        if (hostActivity == null) {
            uiState = RewardedAdUiState.ERROR
            diagnostic = AdMobErrorMapper.localErrorDiagnostic(
                code = AdMobErrorMapper.ERROR_CODE_NO_ACTIVITY,
                codeName = "ERROR_CODE_NO_ACTIVITY",
                title = "Screen Unavailable",
                message = "Unable to open the fullscreen ad screen right now.",
                tip = "Close this dialog and try tapping the rewarded ad button again.",
                adUnitId = AdMobRewardedManager.activeUnitId,
                isTestMode = isTestMode,
                stage = "HOST"
            )
            return@LaunchedEffect
        }

        uiState = RewardedAdUiState.LOADING
        diagnostic = null
        copiedFeedback = false

        AdMobRewardedManager.preload(
            context = hostActivity,
            onLoaded = {
                uiState = RewardedAdUiState.SHOWING
                AdMobRewardedManager.show(
                    activity = hostActivity,
                    onRewardEarned = {
                        rewardGranted = true
                        soundEngine?.playQuestComplete()
                    },
                    onDismissed = { earned ->
                        uiState = if (earned || rewardGranted) {
                            RewardedAdUiState.EARNED
                        } else {
                            RewardedAdUiState.CLOSED_EARLY
                        }
                    },
                    onFailedToShow = { diag ->
                        uiState = RewardedAdUiState.ERROR
                        diagnostic = diag
                        Toast.makeText(
                            hostActivity,
                            "AdMob Error ${diag.code}: ${diag.rawMessage}",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                )
            },
            onFailed = { diag ->
                uiState = RewardedAdUiState.ERROR
                diagnostic = diag
                Toast.makeText(
                    hostActivity,
                    "AdMob Error ${diag.code}: ${diag.rawMessage}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        )
    }

    AlertDialog(
        onDismissRequest = {
            if (uiState != RewardedAdUiState.SHOWING) onDismiss()
        },
        containerColor = pal.softSurface,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (uiState == RewardedAdUiState.ERROR) {
                            Icons.Filled.ErrorOutline
                        } else {
                            Icons.Filled.PlayCircle
                        },
                        contentDescription = if (uiState == RewardedAdUiState.ERROR) {
                            "Ad error"
                        } else {
                            "Rewarded Ad"
                        },
                        tint = if (uiState == RewardedAdUiState.ERROR) {
                            MaterialTheme.colorScheme.error
                        } else {
                            pal.accent
                        }
                    )
                    Text(
                        text = when (uiState) {
                            RewardedAdUiState.LOADING -> "Loading Rewarded Ad..."
                            RewardedAdUiState.SHOWING -> "Playing Ad..."
                            RewardedAdUiState.EARNED -> "Reward Ready!"
                            RewardedAdUiState.CLOSED_EARLY -> "Ad Closed Early"
                            RewardedAdUiState.ERROR -> diagnostic?.title ?: "Ad Unavailable"
                        },
                        style = MaterialTheme.typography.headlineMedium,
                        color = pal.heading
                    )
                }

                if (isTestMode) {
                    TopPillBadge(
                        text = "TEST AD MODE",
                        icon = Icons.Filled.BugReport,
                        backgroundColor = pal.accentSoft,
                        borderColor = pal.accent
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BlazeSpeechRow(
                    mood = when (uiState) {
                        RewardedAdUiState.EARNED -> BlazeMood.PROUD
                        RewardedAdUiState.CLOSED_EARLY, RewardedAdUiState.ERROR -> BlazeMood.WORRIED
                        else -> BlazeMood.CURIOUS
                    },
                    mascotSize = 54.dp,
                    message = when (uiState) {
                        RewardedAdUiState.LOADING -> {
                            if (isTestMode) {
                                "Fetching a safe test rewarded video from Google AdMob..."
                            } else {
                                "Fetching your rewarded video from Google AdMob..."
                            }
                        }
                        RewardedAdUiState.SHOWING -> "Finish watching the ad to unlock your reward!"
                        RewardedAdUiState.EARNED -> "Awesome! Tap Claim Reward to collect it."
                        RewardedAdUiState.CLOSED_EARLY -> "You closed the ad before it finished, so no reward was granted yet."
                        RewardedAdUiState.ERROR -> diagnostic?.summary ?: "No ad available right now. Please try again in a moment."
                    }
                )

                val activeDiagnostic = diagnostic
                if (uiState == RewardedAdUiState.ERROR && activeDiagnostic != null) {
                    DiagnosticErrorCard(
                        diagnostic = activeDiagnostic,
                        expanded = detailsExpanded,
                        copied = copiedFeedback,
                        onToggleExpanded = { detailsExpanded = !detailsExpanded },
                        onCopy = {
                            val clipboard = context.getSystemService(ClipboardManager::class.java)
                            val clip = ClipData.newPlainText(
                                "AdMob Diagnostics",
                                activeDiagnostic.formatForClipboard()
                            )
                            clipboard?.setPrimaryClip(clip)
                            copiedFeedback = true
                        }
                    )
                }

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

                if (uiState == RewardedAdUiState.LOADING || uiState == RewardedAdUiState.SHOWING) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            color = pal.accent,
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.5.dp
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = if (uiState == RewardedAdUiState.LOADING) {
                                "Connecting to AdMob..."
                            } else {
                                "Ad active..."
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = pal.muted
                        )
                    }
                }
            }
        },
        confirmButton = {
            when (uiState) {
                RewardedAdUiState.EARNED -> {
                    StickerButton(
                        text = "Claim Reward",
                        style = StickerButtonStyle.EMBER_ORANGE,
                        height = 48.dp,
                        onClick = onClaimReward,
                        testTag = "rewarded_ad_claim_button"
                    )
                }
                RewardedAdUiState.CLOSED_EARLY, RewardedAdUiState.ERROR -> {
                    StickerButton(
                        text = if (uiState == RewardedAdUiState.CLOSED_EARLY) "Watch Again" else "Retry Ad",
                        leadingIcon = Icons.Filled.Refresh,
                        style = StickerButtonStyle.EMBER_ORANGE,
                        height = 48.dp,
                        onClick = { attemptNonce += 1 },
                        testTag = "rewarded_ad_retry_button"
                    )
                }
                else -> {
                    StickerButton(
                        text = "Loading...",
                        enabled = false,
                        style = StickerButtonStyle.SECONDARY_WHITE,
                        height = 48.dp,
                        onClick = {},
                        testTag = "rewarded_ad_claim_button"
                    )
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(
                    text = if (uiState == RewardedAdUiState.EARNED) "CLOSE" else "CANCEL",
                    color = pal.secondary
                )
            }
        }
    )
}

@Composable
private fun DiagnosticErrorCard(
    diagnostic: RewardedAdDiagnostic,
    expanded: Boolean,
    copied: Boolean,
    onToggleExpanded: () -> Unit,
    onCopy: () -> Unit
) {
    val pal = LocalLasticPalette.current
    val errorColor = MaterialTheme.colorScheme.error
    val errorBg = MaterialTheme.colorScheme.errorContainer

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(errorBg.copy(alpha = 0.65f))
            .border(1.5.dp, errorColor.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = diagnostic.codeBadge,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    ),
                    color = errorColor,
                    modifier = Modifier.testTag("rewarded_ad_error_code_badge")
                )
                Text(
                    text = "${diagnostic.modeLabel} · STAGE: ${diagnostic.stage}",
                    style = MaterialTheme.typography.labelSmall,
                    color = pal.secondary
                )
            }

            IconButton(
                onClick = onCopy,
                modifier = Modifier.testTag("rewarded_ad_copy_details_button")
            ) {
                Icon(
                    imageVector = if (copied) Icons.Filled.Check else Icons.Filled.ContentCopy,
                    contentDescription = if (copied) "Diagnostics copied" else "Copy AdMob diagnostics",
                    tint = if (copied) pal.accent else pal.heading,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Text(
            text = diagnostic.tip,
            style = MaterialTheme.typography.bodySmall,
            color = pal.heading
        )

        if (copied) {
            Text(
                text = "Copied diagnostics to clipboard.",
                style = MaterialTheme.typography.labelSmall,
                color = pal.accent
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onToggleExpanded)
                .padding(horizontal = 4.dp)
                .testTag("rewarded_ad_toggle_details_button"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (expanded) "Hide Technical Details" else "Show Technical Details",
                style = MaterialTheme.typography.labelMedium,
                color = pal.secondary
            )
            Icon(
                imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                contentDescription = if (expanded) "Hide technical details" else "Show technical details",
                tint = pal.secondary
            )
        }

        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(pal.background)
                    .border(1.dp, pal.muted.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                DiagnosticRow("Unit", diagnostic.adUnitId)
                DiagnosticRow("Domain", diagnostic.domain)
                DiagnosticRow("Message", diagnostic.rawMessage)
                if (!diagnostic.responseId.isNullOrBlank()) {
                    DiagnosticRow("Response ID", diagnostic.responseId)
                }
                if (!diagnostic.responseInfo.isNullOrBlank()) {
                    DiagnosticRow("Response Info", diagnostic.responseInfo)
                }
            }
        }
    }
}

@Composable
private fun DiagnosticRow(label: String, value: String) {
    val pal = LocalLasticPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = pal.muted
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
            color = pal.heading
        )
    }
}
