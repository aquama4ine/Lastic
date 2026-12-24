package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.automirrored.filled.AddToHomeScreen
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.example.MainActivity
import com.example.audio.SoundEngine
import com.example.data.local.LocalSecurityPrefs
import com.example.data.model.AppLogoStyle
import com.example.data.model.AppThemeStyle
import com.example.data.model.BlazeMood
import com.example.data.model.CoinPack
import com.example.data.model.CustomAccessory
import com.example.data.model.CustomBaseShape
import com.example.data.model.CustomColorOption
import com.example.data.model.CustomCreatorCatalog
import com.example.data.model.CustomEyeStyle
import com.example.data.model.CustomLogoCatalog
import com.example.data.model.CustomLogoEmblem
import com.example.data.model.CustomLogoSpec
import com.example.data.model.CustomMascotSpec
import com.example.data.model.CustomThemeBase
import com.example.data.model.CustomThemeCatalog
import com.example.data.model.CustomThemeSpec
import com.example.data.model.MascotStyle
import com.example.ui.components.LasticLogoBadge
import com.example.ui.components.LasticMascot
import com.example.ui.components.ProgressPillBar
import com.example.ui.components.RewardedAdDialog
import com.example.ui.components.StickerButton
import com.example.ui.components.StickerButtonStyle
import com.example.ui.components.StickerCard
import com.example.ui.components.TopPillBadge
import com.example.ui.components.renderLogoBitmap
import com.example.ui.theme.LocalLasticPalette
import com.example.ui.theme.paletteFor

private sealed interface PendingShopPurchase {
    data class Mascot(val style: MascotStyle) : PendingShopPurchase
    data class Theme(val style: AppThemeStyle) : PendingShopPurchase
    data class Logo(val style: AppLogoStyle) : PendingShopPurchase
    data class CustomPart(
        val partKey: String,
        val label: String,
        val coinCost: Int,
        val onUnlocked: () -> Unit
    ) : PendingShopPurchase
    data class CoinBundle(val pack: CoinPack) : PendingShopPurchase
}

private sealed interface ActiveRewardedAdTarget {
    data class Mascot(val style: MascotStyle) : ActiveRewardedAdTarget
    data class Theme(val style: AppThemeStyle) : ActiveRewardedAdTarget
    data class Logo(val style: AppLogoStyle) : ActiveRewardedAdTarget
    data object BonusCoins : ActiveRewardedAdTarget
}

@Composable
fun CustomizeShopScreen(
    localPrefs: LocalSecurityPrefs,
    isProActive: Boolean,
    soundEngine: SoundEngine?,
    onSelectOrUnlockMascot: (MascotStyle, Boolean) -> Unit,
    onSelectOrUnlockTheme: (AppThemeStyle, Boolean) -> Unit,
    onSelectOrUnlockLogo: (AppLogoStyle, Boolean) -> Unit,
    onBuyMascotWithCoins: (MascotStyle, () -> Unit) -> Unit,
    onBuyThemeWithCoins: (AppThemeStyle) -> Unit,
    onBuyLogoWithCoins: (AppLogoStyle, () -> Unit) -> Unit,
    onBuyCustomPart: (partKey: String, label: String, coinCost: Int, onUnlocked: () -> Unit) -> Unit,
    onBuyCoinPack: (CoinPack) -> Unit,
    onWatchAdForMascot: (MascotStyle, () -> Unit) -> Unit,
    onWatchAdForTheme: (AppThemeStyle) -> Unit,
    onWatchAdForLogo: (AppLogoStyle, () -> Unit) -> Unit,
    onWatchBonusCoinsAd: () -> Unit,
    onSaveCustomMascot: (CustomMascotSpec, Boolean) -> Unit,
    onSaveCustomTheme: (CustomThemeSpec) -> Unit,
    onSaveCustomLogo: (CustomLogoSpec) -> Unit,
    onUploadGalleryMascotUri: (Uri) -> Unit,
    onUploadGalleryLogoUri: (Uri) -> Unit,
    onOpenArcade: () -> Unit,
    onOpenPro: () -> Unit
) {
    val palette = LocalLasticPalette.current
    val context = LocalContext.current
    val scroll = rememberScrollState()

    var sectionTab by remember { mutableIntStateOf(0) } // 0 = Mascots, 1 = Themes, 2 = Logos, 3 = Coins
    var mascotCategory by remember { mutableStateOf("All") }
    var previewMood by remember { mutableStateOf(BlazeMood.HAPPY) }
    var pendingPurchase by remember { mutableStateOf<PendingShopPurchase?>(null) }
    var activeAdTarget by remember { mutableStateOf<ActiveRewardedAdTarget?>(null) }

    var draftSpec by remember(localPrefs.customMascotEncoded) {
        mutableStateOf(localPrefs.customMascotSpec)
    }
    var draftThemeSpec by remember(localPrefs.customThemeEncoded) {
        mutableStateOf(localPrefs.customThemeSpec)
    }
    var draftLogoSpec by remember(localPrefs.customLogoEncoded) {
        mutableStateOf(localPrefs.customLogoSpec)
    }

    val mascotPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onUploadGalleryMascotUri(uri)
        }
    }

    val logoPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onUploadGalleryLogoUri(uri)
        }
    }

    val galleryMascotUnlocked = MascotStyle.GALLERY_MASCOT.key in localPrefs.unlockedMascots
    val galleryLogoUnlocked = AppLogoStyle.CUSTOM_GALLERY_LOGO.key in localPrefs.unlockedLogos

    // Rewarded Ad Player Dialog
    activeAdTarget?.let { adTarget ->
        val (title, subtitle, cur, total) = when (adTarget) {
            is ActiveRewardedAdTarget.Mascot -> {
                val watched = localPrefs.adProgressFor("mascot", adTarget.style.key)
                Quad(
                    "Unlock ${adTarget.style.title}",
                    "Adds +1 ad progress & +5 bonus Lastic Coins!",
                    watched,
                    adTarget.style.adsRequired
                )
            }
            is ActiveRewardedAdTarget.Theme -> {
                val watched = localPrefs.adProgressFor("theme", adTarget.style.key)
                Quad(
                    "Unlock ${adTarget.style.title}",
                    "Adds +1 ad progress & +5 bonus Lastic Coins!",
                    watched,
                    adTarget.style.adsRequired
                )
            }
            is ActiveRewardedAdTarget.Logo -> {
                val watched = localPrefs.adProgressFor("logo", adTarget.style.key)
                Quad(
                    "Unlock ${adTarget.style.title}",
                    "Adds +1 ad progress & +5 bonus Lastic Coins!",
                    watched,
                    adTarget.style.adsRequired
                )
            }
            ActiveRewardedAdTarget.BonusCoins -> Quad(
                "+15 Lastic Coins",
                "Watch once to earn 15 Coins toward Anime Companions, themes & custom parts!",
                null,
                null
            )
        }

        RewardedAdDialog(
            rewardTitle = title,
            rewardSubtitle = subtitle,
            progressCurrent = cur,
            progressTotal = total,
            soundEngine = soundEngine,
            onClaimReward = {
                when (adTarget) {
                    is ActiveRewardedAdTarget.Mascot -> {
                        onWatchAdForMascot(adTarget.style) {
                            if (adTarget.style == MascotStyle.GALLERY_MASCOT && localPrefs.galleryMascotPath.isBlank()) {
                                mascotPhotoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        }
                    }
                    is ActiveRewardedAdTarget.Theme -> onWatchAdForTheme(adTarget.style)
                    is ActiveRewardedAdTarget.Logo -> {
                        onWatchAdForLogo(adTarget.style) {
                            if (adTarget.style == AppLogoStyle.CUSTOM_GALLERY_LOGO && localPrefs.galleryLogoPath.isBlank()) {
                                logoPhotoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        }
                    }
                    ActiveRewardedAdTarget.BonusCoins -> onWatchBonusCoinsAd()
                }
                activeAdTarget = null
            },
            onDismiss = { activeAdTarget = null }
        )
    }

    // Unlock / Purchase Dialog (handles Paid-Only, Coins-or-Ads, Custom Parts, and Coin Packs)
    pendingPurchase?.let { pending ->
        when (pending) {
            is PendingShopPurchase.CustomPart -> {
                val canAfford = localPrefs.lasticCoins >= pending.coinCost
                AlertDialog(
                    onDismissRequest = { pendingPurchase = null },
                    containerColor = palette.softSurface,
                    title = {
                        Text("Unlock ${pending.label}", style = MaterialTheme.typography.headlineMedium, color = palette.heading)
                    },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                "Unlock '${pending.label}' permanently for your Custom Studio.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.secondary
                            )
                            TopPillBadge(
                                text = "YOU HAVE: ${localPrefs.lasticCoins} COINS",
                                icon = Icons.Filled.MonetizationOn,
                                backgroundColor = Color(0xFFFFF3C9),
                                textColor = Color(0xFF141722),
                                borderColor = Color(0xFFE0A800)
                            )
                            StickerButton(
                                text = if (canAfford) {
                                    "Unlock for ${pending.coinCost} Coins"
                                } else {
                                    "Need ${pending.coinCost - localPrefs.lasticCoins} more Coins → Play Arcade"
                                },
                                leadingIcon = if (canAfford) Icons.Filled.MonetizationOn else Icons.Filled.SportsEsports,
                                style = if (canAfford) StickerButtonStyle.EMBER_ORANGE else StickerButtonStyle.SECONDARY_WHITE,
                                height = 46.dp,
                                onClick = {
                                    if (canAfford) {
                                        onBuyCustomPart(pending.partKey, pending.label, pending.coinCost, pending.onUnlocked)
                                        pendingPurchase = null
                                    } else {
                                        pendingPurchase = null
                                        onOpenArcade()
                                    }
                                },
                                testTag = "shop_unlock_custom_part"
                            )
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            pendingPurchase = null
                            sectionTab = 3
                        }) {
                            Text("GET COINS", color = palette.accent)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { pendingPurchase = null }) {
                            Text("CANCEL", color = palette.secondary)
                        }
                    }
                )
            }

            is PendingShopPurchase.CoinBundle -> {
                val pack = pending.pack
                AlertDialog(
                    onDismissRequest = { pendingPurchase = null },
                    containerColor = palette.softSurface,
                    title = {
                        Text(pack.title, style = MaterialTheme.typography.headlineMedium, color = palette.heading)
                    },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            TopPillBadge(
                                text = "${pack.badge} • +${pack.coins} COINS",
                                icon = Icons.Filled.MonetizationOn,
                                backgroundColor = Color(0xFFFFF3C9),
                                textColor = Color(0xFF141722),
                                borderColor = Color(0xFFE0A800)
                            )
                            Text(
                                "Add +${pack.coins} Lastic Coins to your wallet (${pack.priceLabel}). Google Play Billing processes real purchases on Play Store builds; dev builds grant preview access.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.secondary
                            )
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            onBuyCoinPack(pack)
                            pendingPurchase = null
                        }) {
                            Text("BUY ${pack.priceLabel}", color = palette.accent)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { pendingPurchase = null }) {
                            Text("CANCEL", color = palette.secondary)
                        }
                    }
                )
            }

            is PendingShopPurchase.Mascot, is PendingShopPurchase.Theme, is PendingShopPurchase.Logo -> {
                val itemName: String
                val priceText: String
                val detailText: String
                val isPaidOnly: Boolean
                val coinCost: Int
                val adProgress: Int
                val adsNeeded: Int

                when (pending) {
                    is PendingShopPurchase.Mascot -> {
                        itemName = pending.style.title
                        priceText = pending.style.priceLabel
                        detailText = pending.style.subtitle
                        isPaidOnly = pending.style.isPaidOnly
                        coinCost = pending.style.coinPrice
                        adProgress = localPrefs.adProgressFor("mascot", pending.style.key)
                        adsNeeded = pending.style.adsRequired
                    }
                    is PendingShopPurchase.Theme -> {
                        itemName = pending.style.title
                        priceText = pending.style.priceLabel
                        detailText = pending.style.subtitle
                        isPaidOnly = pending.style.isPaidOnly
                        coinCost = pending.style.coinPrice
                        adProgress = localPrefs.adProgressFor("theme", pending.style.key)
                        adsNeeded = pending.style.adsRequired
                    }
                    is PendingShopPurchase.Logo -> {
                        itemName = pending.style.title
                        priceText = pending.style.priceLabel
                        detailText = pending.style.subtitle
                        isPaidOnly = pending.style.isPaidOnly
                        coinCost = pending.style.coinPrice
                        adProgress = localPrefs.adProgressFor("logo", pending.style.key)
                        adsNeeded = pending.style.adsRequired
                    }
                }
                val canAffordCoins = localPrefs.lasticCoins >= coinCost

                AlertDialog(
                    onDismissRequest = { pendingPurchase = null },
                    containerColor = palette.softSurface,
                    title = {
                        Text("Unlock $itemName", style = MaterialTheme.typography.headlineMedium, color = palette.heading)
                    },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(detailText, style = MaterialTheme.typography.bodyMedium, color = palette.secondary)

                            if (isPaidOnly) {
                                TopPillBadge(
                                    text = "PAID EXCLUSIVE • $priceText",
                                    icon = Icons.Filled.Star,
                                    backgroundColor = palette.accentSoft,
                                    textColor = palette.heading,
                                    borderColor = palette.accent
                                )
                                Text(
                                    "This premium release is a paid exclusive ($priceText). Google Play Billing handles real charges on Play Store release builds.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.heading
                                )
                            } else {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    TopPillBadge(
                                        text = "YOU HAVE: ${localPrefs.lasticCoins} COINS",
                                        icon = Icons.Filled.MonetizationOn,
                                        backgroundColor = Color(0xFFFFF3C9),
                                        textColor = Color(0xFF141722),
                                        borderColor = Color(0xFFE0A800)
                                    )
                                }

                                StickerButton(
                                    text = if (canAffordCoins) {
                                        "Buy with $coinCost Coins"
                                    } else {
                                        "Need ${coinCost - localPrefs.lasticCoins} more Coins → Play Arcade"
                                    },
                                    leadingIcon = if (canAffordCoins) Icons.Filled.MonetizationOn else Icons.Filled.SportsEsports,
                                    style = if (canAffordCoins) StickerButtonStyle.EMBER_ORANGE else StickerButtonStyle.SECONDARY_WHITE,
                                    height = 46.dp,
                                    onClick = {
                                        if (canAffordCoins) {
                                            when (pending) {
                                                is PendingShopPurchase.Mascot -> onBuyMascotWithCoins(pending.style) {
                                                    if (pending.style == MascotStyle.GALLERY_MASCOT && localPrefs.galleryMascotPath.isBlank()) {
                                                        mascotPhotoPicker.launch(
                                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                        )
                                                    }
                                                }
                                                is PendingShopPurchase.Theme -> onBuyThemeWithCoins(pending.style)
                                                is PendingShopPurchase.Logo -> onBuyLogoWithCoins(pending.style) {
                                                    if (pending.style == AppLogoStyle.CUSTOM_GALLERY_LOGO && localPrefs.galleryLogoPath.isBlank()) {
                                                        logoPhotoPicker.launch(
                                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                        )
                                                    }
                                                }
                                            }
                                            pendingPurchase = null
                                        } else {
                                            pendingPurchase = null
                                            onOpenArcade()
                                        }
                                    },
                                    testTag = "shop_unlock_with_coins"
                                )

                                StickerCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    backgroundColor = palette.accentSoft,
                                    borderColor = palette.accent
                                ) {
                                    Text(
                                        text = "Watch Ads Progress: $adProgress / $adsNeeded",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = palette.heading
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    ProgressPillBar(
                                        progress = (adProgress.toFloat() / adsNeeded.coerceAtLeast(1).toFloat()),
                                        height = 10.dp
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    StickerButton(
                                        text = "Watch Ad (+1/$adsNeeded + 5 Coins)",
                                        leadingIcon = Icons.Filled.PlayCircle,
                                        style = StickerButtonStyle.PRIMARY_BLACK,
                                        height = 44.dp,
                                        onClick = {
                                            activeAdTarget = when (pending) {
                                                is PendingShopPurchase.Mascot -> ActiveRewardedAdTarget.Mascot(pending.style)
                                                is PendingShopPurchase.Theme -> ActiveRewardedAdTarget.Theme(pending.style)
                                                is PendingShopPurchase.Logo -> ActiveRewardedAdTarget.Logo(pending.style)
                                            }
                                            pendingPurchase = null
                                        },
                                        testTag = "shop_watch_ad_unlock"
                                    )
                                }
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            when (pending) {
                                is PendingShopPurchase.Mascot -> {
                                    onSelectOrUnlockMascot(pending.style, true)
                                    if (pending.style == MascotStyle.GALLERY_MASCOT) {
                                        mascotPhotoPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    }
                                }
                                is PendingShopPurchase.Theme -> onSelectOrUnlockTheme(pending.style, true)
                                is PendingShopPurchase.Logo -> {
                                    onSelectOrUnlockLogo(pending.style, true)
                                    if (pending.style == AppLogoStyle.CUSTOM_GALLERY_LOGO) {
                                        logoPhotoPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    }
                                }
                            }
                            pendingPurchase = null
                        }) {
                            Text(if (isPaidOnly) "BUY NOW ($priceText)" else "INSTANT ($priceText)", color = palette.accent)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { pendingPurchase = null }) {
                            Text("CANCEL", color = palette.secondary)
                        }
                    }
                )
            }
        }
    }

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
                Text("Lastic Studio", style = MaterialTheme.typography.headlineLarge, color = palette.heading)
                Text("Free starters, Coin unlocks, & exclusive Paid drops!", style = MaterialTheme.typography.bodyMedium, color = palette.muted)
            }
            LasticLogoBadge(logoStyle = localPrefs.activeLogo, size = 40.dp)
        }

        Spacer(Modifier.height(10.dp))

        // Coin Wallet & Quick Earn Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TopPillBadge(
                text = "${localPrefs.lasticCoins} COINS",
                icon = Icons.Filled.MonetizationOn,
                backgroundColor = Color(0xFFFFF3C9),
                textColor = Color(0xFF141722),
                borderColor = Color(0xFFE0A800),
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .clickable { sectionTab = 3 }
                    .testTag("shop_coins_badge")
            )
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = palette.accentSoft,
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .clickable { onOpenArcade() }
                    .testTag("shop_play_arcade_pill")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Filled.SportsEsports, contentDescription = "Play Arcade", tint = palette.accent, modifier = Modifier.size(14.dp))
                    Text("PLAY ARCADE", style = MaterialTheme.typography.labelSmall, color = palette.heading)
                }
            }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = palette.softFill,
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .clickable { activeAdTarget = ActiveRewardedAdTarget.BonusCoins }
                    .testTag("shop_bonus_coins_ad")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Filled.PlayCircle, contentDescription = "Free Coins Ad", tint = palette.accent, modifier = Modifier.size(14.dp))
                    Text("+15 AD", style = MaterialTheme.typography.labelSmall, color = palette.heading)
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            StickerButton(
                text = "Mascots",
                onClick = { sectionTab = 0 },
                style = if (sectionTab == 0) StickerButtonStyle.PRIMARY_BLACK else StickerButtonStyle.SECONDARY_WHITE,
                height = 42.dp,
                modifier = Modifier.weight(1f).testTag("shop_tab_mascots")
            )
            StickerButton(
                text = "Themes",
                onClick = { sectionTab = 1 },
                style = if (sectionTab == 1) StickerButtonStyle.PRIMARY_BLACK else StickerButtonStyle.SECONDARY_WHITE,
                height = 42.dp,
                modifier = Modifier.weight(1f).testTag("shop_tab_themes")
            )
            StickerButton(
                text = "Logos",
                onClick = { sectionTab = 2 },
                style = if (sectionTab == 2) StickerButtonStyle.PRIMARY_BLACK else StickerButtonStyle.SECONDARY_WHITE,
                height = 42.dp,
                modifier = Modifier.weight(1f).testTag("shop_tab_logos")
            )
            StickerButton(
                text = "Coins",
                onClick = { sectionTab = 3 },
                style = if (sectionTab == 3) StickerButtonStyle.EMBER_ORANGE else StickerButtonStyle.SECONDARY_WHITE,
                height = 42.dp,
                modifier = Modifier.weight(0.9f).testTag("shop_tab_coins")
            )
        }

        Spacer(Modifier.height(14.dp))

        when (sectionTab) {
            0 -> {
                StickerCard(
                    modifier = Modifier.fillMaxWidth(),
                    backgroundColor = palette.accentSoft,
                    borderColor = palette.accent
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LasticMascot(
                            style = localPrefs.activeMascot,
                            mood = previewMood,
                            customSpec = localPrefs.customMascotSpec,
                            size = 86.dp
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            TopPillBadge(text = "ACTIVE COMPANION", backgroundColor = palette.background)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = if (localPrefs.activeMascot == MascotStyle.CUSTOM_MASCOT) {
                                    localPrefs.customMascotSpec.name
                                } else {
                                    localPrefs.activeMascot.title
                                },
                                style = MaterialTheme.typography.titleLarge,
                                color = palette.heading
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                BlazeMood.entries.forEach { m ->
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (previewMood == m) palette.primary else palette.background,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .clickable { previewMood = m }
                                    ) {
                                        Text(
                                            text = m.name.lowercase().replaceFirstChar { it.uppercase() },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (previewMood == m) palette.onPrimary else palette.heading,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                Text("BROWSE COMPANIONS", style = MaterialTheme.typography.labelLarge, color = palette.secondary)
                Spacer(Modifier.height(6.dp))

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("All", "Classic", "Anime Girls").forEach { cat ->
                        val selected = mascotCategory == cat
                        TopPillBadge(
                            text = cat,
                            backgroundColor = if (selected) palette.primary else palette.softFill,
                            textColor = if (selected) palette.onPrimary else palette.heading,
                            borderColor = if (selected) palette.heading else palette.border,
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { mascotCategory = cat }
                                .testTag("shop_cat_${cat.lowercase().replace(" ", "_")}")
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))

                MascotStyle.entries
                    .filter {
                        it != MascotStyle.CUSTOM_MASCOT &&
                            it != MascotStyle.GALLERY_MASCOT &&
                            (mascotCategory == "All" || it.category == mascotCategory)
                    }
                    .forEach { style ->
                        val unlocked = style.isFree || style.key in localPrefs.unlockedMascots
                        val active = localPrefs.activeMascot == style
                        val adCount = localPrefs.adProgressFor("mascot", style.key)
                        StickerCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 5.dp)
                                .testTag("shop_mascot_${style.key}"),
                            selected = active,
                            borderColor = if (active) palette.accent else palette.border,
                            onClick = {
                                if (unlocked) {
                                    onSelectOrUnlockMascot(style, false)
                                } else {
                                    pendingPurchase = PendingShopPurchase.Mascot(style)
                                }
                            }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                LasticMascot(style = style, mood = previewMood, size = 64.dp)
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(style.title, style = MaterialTheme.typography.titleMedium, color = palette.heading)
                                    Text(style.subtitle, style = MaterialTheme.typography.bodyMedium, color = palette.muted)
                                    if (!unlocked) {
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = if (style.isPaidOnly) {
                                                "Paid Exclusive • ${style.priceLabel}"
                                            } else {
                                                "${style.coinPrice} Coins • $adCount/${style.adsRequired} Ads"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.accent
                                        )
                                    }
                                }
                                Spacer(Modifier.width(8.dp))
                                if (active) {
                                    TopPillBadge(
                                        text = "EQUIPPED",
                                        icon = Icons.Filled.Check,
                                        backgroundColor = palette.accent,
                                        textColor = palette.onAccent,
                                        borderColor = palette.accent
                                    )
                                } else if (unlocked) {
                                    TopPillBadge(text = if (style.isFree) "FREE" else "OWNED")
                                } else if (style.isPaidOnly) {
                                    TopPillBadge(
                                        text = style.priceLabel,
                                        icon = Icons.Filled.Lock,
                                        backgroundColor = palette.softFill,
                                        borderColor = palette.heading
                                    )
                                } else {
                                    TopPillBadge(
                                        text = "${style.coinPrice}c",
                                        icon = Icons.Filled.Lock,
                                        backgroundColor = palette.accentSoft,
                                        borderColor = palette.accent
                                    )
                                }
                            }
                        }
                    }

                Spacer(Modifier.height(14.dp))
                Text("UPLOAD FROM GALLERY (PAID EXCLUSIVE)", style = MaterialTheme.typography.labelLarge, color = palette.accent)
                Spacer(Modifier.height(8.dp))

                val galleryActive = localPrefs.activeMascot == MascotStyle.GALLERY_MASCOT
                StickerCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("shop_mascot_gallery_mascot"),
                    selected = galleryActive,
                    backgroundColor = palette.accentSoft,
                    borderColor = palette.accent,
                    onClick = {
                        if (galleryMascotUnlocked) {
                            if (localPrefs.galleryMascotPath.isNotBlank()) {
                                onSelectOrUnlockMascot(MascotStyle.GALLERY_MASCOT, false)
                            } else {
                                mascotPhotoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        } else {
                            pendingPurchase = PendingShopPurchase.Mascot(MascotStyle.GALLERY_MASCOT)
                        }
                    }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LasticMascot(
                            style = MascotStyle.GALLERY_MASCOT,
                            mood = previewMood,
                            size = 72.dp
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(MascotStyle.GALLERY_MASCOT.title, style = MaterialTheme.typography.titleLarge, color = palette.heading)
                            Text(MascotStyle.GALLERY_MASCOT.subtitle, style = MaterialTheme.typography.bodyMedium, color = palette.secondary)
                            if (!galleryMascotUnlocked) {
                                Text(
                                    text = "Paid Exclusive • ${MascotStyle.GALLERY_MASCOT.priceLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.accent
                                )
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        if (galleryActive) {
                            TopPillBadge(
                                text = "EQUIPPED",
                                icon = Icons.Filled.Check,
                                backgroundColor = palette.accent,
                                textColor = palette.onAccent,
                                borderColor = palette.accent
                            )
                        } else if (galleryMascotUnlocked) {
                            TopPillBadge(text = "OWNED")
                        } else {
                            TopPillBadge(
                                text = MascotStyle.GALLERY_MASCOT.priceLabel,
                                icon = Icons.Filled.Lock,
                                backgroundColor = palette.background,
                                borderColor = palette.accent
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    StickerButton(
                        text = when {
                            !galleryMascotUnlocked -> "Unlock Gallery Buddy (${MascotStyle.GALLERY_MASCOT.priceLabel})"
                            localPrefs.galleryMascotPath.isBlank() -> "Pick Photo from Gallery"
                            else -> "Change Gallery Photo"
                        },
                        leadingIcon = if (galleryMascotUnlocked) Icons.Filled.PhotoLibrary else Icons.Filled.Lock,
                        style = if (galleryMascotUnlocked) StickerButtonStyle.PRIMARY_BLACK else StickerButtonStyle.EMBER_ORANGE,
                        height = 46.dp,
                        onClick = {
                            if (galleryMascotUnlocked) {
                                mascotPhotoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            } else {
                                pendingPurchase = PendingShopPurchase.Mascot(MascotStyle.GALLERY_MASCOT)
                            }
                        },
                        testTag = "shop_gallery_mascot_pick_button"
                    )
                }

                Spacer(Modifier.height(14.dp))
                Text("CUSTOM MASCOT CREATOR (FREE BASE + COIN PARTS)", style = MaterialTheme.typography.labelLarge, color = palette.heading)
                Spacer(Modifier.height(8.dp))

                StickerCard(
                    modifier = Modifier.fillMaxWidth(),
                    backgroundColor = palette.noteBg,
                    borderColor = palette.accent
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Custom Companion Studio", style = MaterialTheme.typography.titleLarge, color = palette.heading)
                            }
                            Text(
                                "Starter studio is free! Unlock extra hairstyles & vibrant colors with Coins.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.secondary
                            )
                        }
                        TopPillBadge(
                            text = "FREE",
                            backgroundColor = palette.accent,
                            textColor = palette.onAccent,
                            borderColor = palette.accent
                        )
                    }

                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LasticMascot(
                            style = MascotStyle.CUSTOM_MASCOT,
                            mood = previewMood,
                            customSpec = draftSpec,
                            size = 90.dp
                        )
                        Spacer(Modifier.width(12.dp))
                        OutlinedTextField(
                            value = draftSpec.name,
                            onValueChange = { draftSpec = draftSpec.copy(name = it.take(24)) },
                            label = { Text("Companion name") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = palette.heading,
                                unfocusedBorderColor = palette.border,
                                focusedTextColor = palette.heading,
                                unfocusedTextColor = palette.heading
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    Text("BASE SHAPE (FREE)", style = MaterialTheme.typography.labelSmall, color = palette.secondary)
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CustomBaseShape.entries.forEach { shape ->
                            val selected = draftSpec.baseShape == shape
                            TopPillBadge(
                                text = shape.label,
                                backgroundColor = if (selected) palette.primary else palette.background,
                                textColor = if (selected) palette.onPrimary else palette.heading,
                                borderColor = palette.border,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable { draftSpec = draftSpec.copy(baseShape = shape) }
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Text("HEAD ACCESSORY (TAP LOCKED TO UNLOCK WITH COINS)", style = MaterialTheme.typography.labelSmall, color = palette.secondary)
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CustomAccessory.entries.forEach { acc ->
                            val partKey = "acc:${acc.key}"
                            val unlocked = localPrefs.isCustomPartUnlocked(partKey, acc.isFree)
                            val selected = draftSpec.accessory == acc
                            TopPillBadge(
                                text = if (unlocked) acc.label else "${acc.label} (${acc.coinPrice}c)",
                                icon = if (!unlocked) Icons.Filled.Lock else null,
                                backgroundColor = when {
                                    selected -> palette.primary
                                    !unlocked -> palette.accentSoft
                                    else -> palette.background
                                },
                                textColor = if (selected) palette.onPrimary else palette.heading,
                                borderColor = if (!unlocked) palette.accent else palette.border,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable {
                                        if (unlocked) {
                                            draftSpec = draftSpec.copy(accessory = acc)
                                        } else {
                                            pendingPurchase = PendingShopPurchase.CustomPart(
                                                partKey = partKey,
                                                label = acc.label,
                                                coinCost = acc.coinPrice,
                                                onUnlocked = { draftSpec = draftSpec.copy(accessory = acc) }
                                            )
                                        }
                                    }
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Text("EYE EXPRESSION (FREE)", style = MaterialTheme.typography.labelSmall, color = palette.secondary)
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CustomEyeStyle.entries.forEach { eye ->
                            val selected = draftSpec.eyeStyle == eye
                            TopPillBadge(
                                text = eye.label,
                                backgroundColor = if (selected) palette.primary else palette.background,
                                textColor = if (selected) palette.onPrimary else palette.heading,
                                borderColor = palette.border,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable { draftSpec = draftSpec.copy(eyeStyle = eye) }
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    CustomColorSwatchRow(
                        label = "HEAD / HAIR COLOR (LOCKED COLORS COST COINS)",
                        options = CustomCreatorCatalog.shellColors,
                        selectedHex = draftSpec.shellColorHex,
                        isUnlocked = { opt -> localPrefs.isCustomPartUnlocked(opt.key, opt.isFree) },
                        onSelect = { opt -> draftSpec = draftSpec.copy(shellColorHex = opt.hex) },
                        onRequestUnlock = { opt ->
                            pendingPurchase = PendingShopPurchase.CustomPart(
                                partKey = opt.key,
                                label = "${opt.label} Color",
                                coinCost = opt.coinPrice,
                                onUnlocked = { draftSpec = draftSpec.copy(shellColorHex = opt.hex) }
                            )
                        }
                    )
                    Spacer(Modifier.height(8.dp))
                    CustomColorSwatchRow(
                        label = "CLOAK / OUTFIT COLOR",
                        options = CustomCreatorCatalog.cloakColors,
                        selectedHex = draftSpec.cloakColorHex,
                        isUnlocked = { opt -> localPrefs.isCustomPartUnlocked(opt.key, opt.isFree) },
                        onSelect = { opt -> draftSpec = draftSpec.copy(cloakColorHex = opt.hex) },
                        onRequestUnlock = { opt ->
                            pendingPurchase = PendingShopPurchase.CustomPart(
                                partKey = opt.key,
                                label = "${opt.label} Outfit",
                                coinCost = opt.coinPrice,
                                onUnlocked = { draftSpec = draftSpec.copy(cloakColorHex = opt.hex) }
                            )
                        }
                    )
                    Spacer(Modifier.height(8.dp))
                    CustomColorSwatchRow(
                        label = "ACCENT / TAILS COLOR",
                        options = CustomCreatorCatalog.accentColors,
                        selectedHex = draftSpec.accentColorHex,
                        isUnlocked = { opt -> localPrefs.isCustomPartUnlocked(opt.key, opt.isFree) },
                        onSelect = { opt -> draftSpec = draftSpec.copy(accentColorHex = opt.hex) },
                        onRequestUnlock = { opt ->
                            pendingPurchase = PendingShopPurchase.CustomPart(
                                partKey = opt.key,
                                label = "${opt.label} Accent",
                                coinCost = opt.coinPrice,
                                onUnlocked = { draftSpec = draftSpec.copy(accentColorHex = opt.hex) }
                            )
                        }
                    )

                    Spacer(Modifier.height(14.dp))
                    StickerButton(
                        text = "Save & Equip Custom (FREE)",
                        onClick = { onSaveCustomMascot(draftSpec, false) },
                        style = StickerButtonStyle.EMBER_ORANGE,
                        testTag = "shop_custom_save_button"
                    )
                }
            }

            1 -> {
                Text("APP COLOR THEMES (FREE, COINS/ADS, OR PAID)", style = MaterialTheme.typography.labelLarge, color = palette.secondary)
                Spacer(Modifier.height(8.dp))

                AppThemeStyle.entries
                    .filter { it != AppThemeStyle.CUSTOM_THEME }
                    .forEach { theme ->
                        val unlocked = theme.isFree || theme.key in localPrefs.unlockedThemes
                        val active = localPrefs.activeTheme == theme
                        val previewPal = paletteFor(theme)
                        val adCount = localPrefs.adProgressFor("theme", theme.key)

                        StickerCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 5.dp)
                                .testTag("shop_theme_${theme.key}"),
                            selected = active,
                            borderColor = if (active) palette.accent else palette.border,
                            onClick = {
                                if (unlocked) {
                                    onSelectOrUnlockTheme(theme, false)
                                } else {
                                    pendingPurchase = PendingShopPurchase.Theme(theme)
                                }
                            }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy((-8).dp)) {
                                    listOf(previewPal.background, previewPal.primary, previewPal.accent).forEach { c ->
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(c)
                                                .border(2.dp, palette.heading, CircleShape)
                                        )
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(theme.title, style = MaterialTheme.typography.titleMedium, color = palette.heading)
                                    Text(theme.subtitle, style = MaterialTheme.typography.bodyMedium, color = palette.muted)
                                    if (!unlocked) {
                                        Text(
                                            text = if (theme.isPaidOnly) {
                                                "Paid Exclusive • ${theme.priceLabel}"
                                            } else {
                                                "${theme.coinPrice} Coins • $adCount/${theme.adsRequired} Ads"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.accent
                                        )
                                    }
                                }
                                Spacer(Modifier.width(8.dp))
                                if (active) {
                                    TopPillBadge(
                                        text = "ACTIVE",
                                        icon = Icons.Filled.Check,
                                        backgroundColor = palette.accent,
                                        textColor = palette.onAccent,
                                        borderColor = palette.accent
                                    )
                                } else if (unlocked) {
                                    TopPillBadge(text = if (theme.isFree) "FREE" else "OWNED")
                                } else if (theme.isPaidOnly) {
                                    TopPillBadge(
                                        text = theme.priceLabel,
                                        icon = Icons.Filled.Lock,
                                        backgroundColor = palette.softFill,
                                        borderColor = palette.heading
                                    )
                                } else {
                                    TopPillBadge(
                                        text = "${theme.coinPrice}c",
                                        icon = Icons.Filled.Lock,
                                        backgroundColor = palette.accentSoft,
                                        borderColor = palette.accent
                                    )
                                }
                            }
                        }
                    }

                Spacer(Modifier.height(14.dp))
                Text("CUSTOM THEME STUDIO (FREE BASE + COIN COLORS)", style = MaterialTheme.typography.labelLarge, color = palette.heading)
                Spacer(Modifier.height(8.dp))

                val customThemePreview = paletteFor(AppThemeStyle.CUSTOM_THEME, draftThemeSpec)
                StickerCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("shop_theme_custom_theme"),
                    selected = localPrefs.activeTheme == AppThemeStyle.CUSTOM_THEME,
                    backgroundColor = palette.noteBg,
                    borderColor = palette.accent
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Row(horizontalArrangement = Arrangement.spacedBy((-6).dp)) {
                                listOf(customThemePreview.background, customThemePreview.heading, customThemePreview.accent).forEach { c ->
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(c)
                                            .border(2.dp, palette.heading, CircleShape)
                                    )
                                }
                            }
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("Custom Theme Studio", style = MaterialTheme.typography.titleLarge, color = palette.heading)
                                Text("Starter crisp/cream bases are free!", style = MaterialTheme.typography.bodySmall, color = palette.secondary)
                            }
                        }
                        TopPillBadge(
                            text = if (localPrefs.activeTheme == AppThemeStyle.CUSTOM_THEME) "ACTIVE" else "FREE",
                            backgroundColor = palette.accent,
                            textColor = palette.onAccent,
                            borderColor = palette.accent
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    Text("BACKGROUND BASE", style = MaterialTheme.typography.labelSmall, color = palette.secondary)
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CustomThemeBase.entries.forEach { base ->
                            val unlocked = localPrefs.isCustomPartUnlocked(base.partKey, base.isFree)
                            val selected = draftThemeSpec.base == base
                            TopPillBadge(
                                text = if (unlocked) base.label else "${base.label} (${base.coinPrice}c)",
                                icon = if (!unlocked) Icons.Filled.Lock else null,
                                backgroundColor = when {
                                    selected -> palette.primary
                                    !unlocked -> palette.accentSoft
                                    else -> palette.background
                                },
                                textColor = if (selected) palette.onPrimary else palette.heading,
                                borderColor = if (!unlocked) palette.accent else palette.border,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable {
                                        if (unlocked) {
                                            draftThemeSpec = draftThemeSpec.copy(base = base)
                                        } else {
                                            pendingPurchase = PendingShopPurchase.CustomPart(
                                                partKey = base.partKey,
                                                label = "${base.label} Theme Base",
                                                coinCost = base.coinPrice,
                                                onUnlocked = { draftThemeSpec = draftThemeSpec.copy(base = base) }
                                            )
                                        }
                                    }
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    CustomColorSwatchRow(
                        label = "PRIMARY ACCENT COLOR",
                        options = CustomThemeCatalog.accentOptions,
                        selectedHex = draftThemeSpec.accentHex,
                        isUnlocked = { opt -> localPrefs.isCustomPartUnlocked(opt.key, opt.isFree) },
                        onSelect = { opt -> draftThemeSpec = draftThemeSpec.copy(accentHex = opt.hex) },
                        onRequestUnlock = { opt ->
                            pendingPurchase = PendingShopPurchase.CustomPart(
                                partKey = opt.key,
                                label = "${opt.label} Theme Accent",
                                coinCost = opt.coinPrice,
                                onUnlocked = { draftThemeSpec = draftThemeSpec.copy(accentHex = opt.hex) }
                            )
                        }
                    )

                    Spacer(Modifier.height(12.dp))
                    StickerButton(
                        text = "Save & Apply Custom Theme (FREE)",
                        onClick = { onSaveCustomTheme(draftThemeSpec) },
                        style = StickerButtonStyle.EMBER_ORANGE,
                        testTag = "shop_custom_theme_save"
                    )
                }
            }

            2 -> {
                Text("APP LOGOS & HOME SCREEN SHORTCUT", style = MaterialTheme.typography.labelLarge, color = palette.secondary)
                Spacer(Modifier.height(8.dp))

                AppLogoStyle.entries
                    .filter { it != AppLogoStyle.CUSTOM_LOGO }
                    .forEach { logo ->
                        val unlocked = logo.isFree || logo.key in localPrefs.unlockedLogos
                        val active = localPrefs.activeLogo == logo
                        val isGalleryLogo = logo == AppLogoStyle.CUSTOM_GALLERY_LOGO
                        val adCount = localPrefs.adProgressFor("logo", logo.key)

                        StickerCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 5.dp)
                                .testTag("shop_logo_${logo.key}"),
                            selected = active,
                            borderColor = if (active) palette.accent else palette.border,
                            onClick = {
                                when {
                                    isGalleryLogo && !galleryLogoUnlocked -> {
                                        pendingPurchase = PendingShopPurchase.Logo(logo)
                                    }
                                    isGalleryLogo && galleryLogoUnlocked -> {
                                        if (localPrefs.galleryLogoPath.isNotBlank()) {
                                            onSelectOrUnlockLogo(logo, false)
                                        } else {
                                            logoPhotoPicker.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        }
                                    }
                                    unlocked -> onSelectOrUnlockLogo(logo, false)
                                    else -> pendingPurchase = PendingShopPurchase.Logo(logo)
                                }
                            }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                LasticLogoBadge(logoStyle = logo, size = 48.dp)
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(logo.title, style = MaterialTheme.typography.titleMedium, color = palette.heading)
                                    Text(logo.subtitle, style = MaterialTheme.typography.bodyMedium, color = palette.muted)
                                    Text(
                                        text = "Home screen name: ${logo.launcherLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.secondary
                                    )
                                    if (!unlocked) {
                                        Text(
                                            text = if (logo.isPaidOnly) {
                                                "Paid Exclusive • ${logo.priceLabel}"
                                            } else {
                                                "${logo.coinPrice} Coins • $adCount/${logo.adsRequired} Ads"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.accent
                                        )
                                    }
                                }
                                Spacer(Modifier.width(8.dp))
                                if (active) {
                                    TopPillBadge(
                                        text = "ACTIVE",
                                        icon = Icons.Filled.Check,
                                        backgroundColor = palette.accent,
                                        textColor = palette.onAccent,
                                        borderColor = palette.accent
                                    )
                                } else if (unlocked) {
                                    TopPillBadge(text = if (logo.isFree) "FREE" else "OWNED")
                                } else if (logo.isPaidOnly) {
                                    TopPillBadge(
                                        text = logo.priceLabel,
                                        icon = Icons.Filled.Lock,
                                        backgroundColor = palette.softFill,
                                        borderColor = palette.heading
                                    )
                                } else {
                                    TopPillBadge(
                                        text = "${logo.coinPrice}c",
                                        icon = Icons.Filled.Lock,
                                        backgroundColor = palette.accentSoft,
                                        borderColor = palette.accent
                                    )
                                }
                            }
                            if (isGalleryLogo) {
                                Spacer(Modifier.height(10.dp))
                                StickerButton(
                                    text = when {
                                        !galleryLogoUnlocked -> "Unlock Paid Gallery Logo (${logo.priceLabel})"
                                        localPrefs.galleryLogoPath.isBlank() -> "Pick Logo from Gallery"
                                        else -> "Change Gallery Logo"
                                    },
                                    leadingIcon = if (galleryLogoUnlocked) Icons.Filled.PhotoLibrary else Icons.Filled.Lock,
                                    style = if (galleryLogoUnlocked) StickerButtonStyle.PRIMARY_BLACK else StickerButtonStyle.EMBER_ORANGE,
                                    height = 44.dp,
                                    onClick = {
                                        if (galleryLogoUnlocked) {
                                            logoPhotoPicker.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        } else {
                                            pendingPurchase = PendingShopPurchase.Logo(logo)
                                        }
                                    },
                                    testTag = "shop_gallery_logo_pick_button"
                                )
                            }
                        }
                    }

                Spacer(Modifier.height(14.dp))
                Text("CUSTOM LOGO STUDIO (FREE BASE + COIN EMBLEMS)", style = MaterialTheme.typography.labelLarge, color = palette.heading)
                Spacer(Modifier.height(8.dp))

                StickerCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("shop_logo_custom_logo"),
                    selected = localPrefs.activeLogo == AppLogoStyle.CUSTOM_LOGO,
                    backgroundColor = palette.noteBg,
                    borderColor = palette.accent
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LasticLogoBadge(
                            logoStyle = AppLogoStyle.CUSTOM_LOGO,
                            customLogoOverride = draftLogoSpec,
                            size = 64.dp
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Custom Logo Studio", style = MaterialTheme.typography.titleLarge, color = palette.heading)
                            Text("Crystal & Star emblems are free; unlock more emblems & colors with Coins!", style = MaterialTheme.typography.bodySmall, color = palette.secondary)
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Text("EMBLEM", style = MaterialTheme.typography.labelSmall, color = palette.secondary)
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CustomLogoEmblem.entries.forEach { emb ->
                            val unlocked = localPrefs.isCustomPartUnlocked(emb.partKey, emb.isFree)
                            val selected = draftLogoSpec.emblem == emb
                            TopPillBadge(
                                text = if (unlocked) emb.label else "${emb.label} (${emb.coinPrice}c)",
                                icon = if (!unlocked) Icons.Filled.Lock else null,
                                backgroundColor = when {
                                    selected -> palette.primary
                                    !unlocked -> palette.accentSoft
                                    else -> palette.background
                                },
                                textColor = if (selected) palette.onPrimary else palette.heading,
                                borderColor = if (!unlocked) palette.accent else palette.border,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable {
                                        if (unlocked) {
                                            draftLogoSpec = draftLogoSpec.copy(emblem = emb)
                                        } else {
                                            pendingPurchase = PendingShopPurchase.CustomPart(
                                                partKey = emb.partKey,
                                                label = "${emb.label} Emblem",
                                                coinCost = emb.coinPrice,
                                                onUnlocked = { draftLogoSpec = draftLogoSpec.copy(emblem = emb) }
                                            )
                                        }
                                    }
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    CustomColorSwatchRow(
                        label = "CREST BACKGROUND COLOR",
                        options = CustomLogoCatalog.bgColors,
                        selectedHex = draftLogoSpec.bgHex,
                        isUnlocked = { opt -> localPrefs.isCustomPartUnlocked("lbg_${opt.key}", opt.isFree) },
                        onSelect = { opt -> draftLogoSpec = draftLogoSpec.copy(bgHex = opt.hex) },
                        onRequestUnlock = { opt ->
                            pendingPurchase = PendingShopPurchase.CustomPart(
                                partKey = "lbg_${opt.key}",
                                label = "${opt.label} Crest BG",
                                coinCost = opt.coinPrice,
                                onUnlocked = { draftLogoSpec = draftLogoSpec.copy(bgHex = opt.hex) }
                            )
                        }
                    )

                    Spacer(Modifier.height(8.dp))
                    CustomColorSwatchRow(
                        label = "EMBLEM ICON COLOR",
                        options = CustomLogoCatalog.iconColors,
                        selectedHex = draftLogoSpec.iconHex,
                        isUnlocked = { opt -> localPrefs.isCustomPartUnlocked("lfg_${opt.key}", opt.isFree) },
                        onSelect = { opt -> draftLogoSpec = draftLogoSpec.copy(iconHex = opt.hex) },
                        onRequestUnlock = { opt ->
                            pendingPurchase = PendingShopPurchase.CustomPart(
                                partKey = "lfg_${opt.key}",
                                label = "${opt.label} Crest Icon",
                                coinCost = opt.coinPrice,
                                onUnlocked = { draftLogoSpec = draftLogoSpec.copy(iconHex = opt.hex) }
                            )
                        }
                    )

                    Spacer(Modifier.height(12.dp))
                    StickerButton(
                        text = "Save & Apply Custom Logo (FREE)",
                        onClick = { onSaveCustomLogo(draftLogoSpec) },
                        style = StickerButtonStyle.EMBER_ORANGE,
                        testTag = "shop_custom_logo_save"
                    )
                }

                Spacer(Modifier.height(12.dp))
                StickerButton(
                    text = "Pin '${localPrefs.activeLogo.title}' Icon to Home",
                    leadingIcon = Icons.AutoMirrored.Filled.AddToHomeScreen,
                    style = StickerButtonStyle.PRIMARY_BLACK,
                    onClick = {
                        val bmp = renderLogoBitmap(
                            logoStyle = localPrefs.activeLogo,
                            sizePx = 192,
                            customLogoSpec = localPrefs.customLogoSpec,
                            galleryLogoPath = localPrefs.galleryLogoPath,
                            galleryLogoRevision = localPrefs.galleryLogoRevision
                        )
                        val label = localPrefs.activeLogo.launcherLabel
                        val launchIntent = Intent(context, MainActivity::class.java).apply {
                            action = Intent.ACTION_VIEW
                        }
                        val shortcut = ShortcutInfoCompat.Builder(context, "lastic_custom_${localPrefs.activeLogo.key}")
                            .setShortLabel(label)
                            .setIcon(IconCompat.createWithBitmap(bmp))
                            .setIntent(launchIntent)
                            .build()
                        val pinned = ShortcutManagerCompat.requestPinShortcut(context, shortcut, null)
                        Toast.makeText(
                            context,
                            if (pinned) "Shortcut request sent to launcher!" else "Your launcher pinned icons aren't supported here — active in-app crest updated.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                )
            }

            else -> {
                // Coins Store + Rewarded Ads
                StickerCard(
                    modifier = Modifier.fillMaxWidth(),
                    backgroundColor = Color(0xFFFFF7DC),
                    borderColor = Color(0xFFE0A800)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Lastic Coin Vault", style = MaterialTheme.typography.titleLarge, color = Color(0xFF141722))
                            Text(
                                "Grind 10–25 Coins per Arcade game, watch rewarded ads, or grab a Coin Pack!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFF474E66)
                            )
                        }
                        TopPillBadge(
                            text = "${localPrefs.lasticCoins}c",
                            icon = Icons.Filled.MonetizationOn,
                            backgroundColor = Color(0xFFFFE48C),
                            textColor = Color(0xFF141722),
                            borderColor = Color(0xFFE0A800)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StickerButton(
                            text = "Watch Ad (+15c)",
                            leadingIcon = Icons.Filled.PlayCircle,
                            style = StickerButtonStyle.EMBER_ORANGE,
                            height = 44.dp,
                            onClick = { activeAdTarget = ActiveRewardedAdTarget.BonusCoins },
                            modifier = Modifier.weight(1f),
                            testTag = "shop_coins_watch_ad"
                        )
                        StickerButton(
                            text = "Play Arcade",
                            leadingIcon = Icons.Filled.SportsEsports,
                            style = StickerButtonStyle.PRIMARY_BLACK,
                            height = 44.dp,
                            onClick = onOpenArcade,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))
                Text("BUY LASTIC COIN PACKS", style = MaterialTheme.typography.labelLarge, color = palette.secondary)
                Spacer(Modifier.height(8.dp))

                CoinPack.entries.forEach { pack ->
                    StickerCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp)
                            .testTag("shop_coin_pack_${pack.key}"),
                        borderColor = if (pack == CoinPack.CHEST_2000) palette.accent else palette.border,
                        onClick = { pendingPurchase = PendingShopPurchase.CoinBundle(pack) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                TopPillBadge(
                                    text = pack.badge,
                                    backgroundColor = palette.accentSoft,
                                    borderColor = palette.accent
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(pack.title, style = MaterialTheme.typography.titleMedium, color = palette.heading)
                                Text("+${pack.coins} Lastic Coins", style = MaterialTheme.typography.bodyMedium, color = palette.accent)
                            }
                            TopPillBadge(
                                text = pack.priceLabel,
                                icon = Icons.Filled.MonetizationOn,
                                backgroundColor = palette.primary,
                                textColor = palette.onPrimary,
                                borderColor = palette.heading
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                Text(
                    "Total rewarded ads watched: ${localPrefs.adsWatchedTotal}",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.muted
                )
            }
        }

        if (!isProActive) {
            Spacer(Modifier.height(14.dp))
            StickerCard(
                modifier = Modifier.fillMaxWidth(),
                backgroundColor = palette.softFill,
                borderColor = palette.border,
                onClick = onOpenPro
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "SPONSORED FOCUS AD • REVENUE SUPPORTS LASTIC",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.muted
                        )
                        Text(
                            "Go Lastic Pro for Unlimited Arcade & Ad-Free Studio",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.heading
                        )
                    }
                    TopPillBadge(text = "PRO", backgroundColor = palette.accent, textColor = palette.onAccent)
                }
            }
        }

        Spacer(Modifier.height(24.dp))
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
private fun CustomColorSwatchRow(
    label: String,
    options: List<CustomColorOption>,
    selectedHex: Long,
    isUnlocked: (CustomColorOption) -> Boolean,
    onSelect: (CustomColorOption) -> Unit,
    onRequestUnlock: (CustomColorOption) -> Unit
) {
    val palette = LocalLasticPalette.current
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = palette.secondary)
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            options.forEach { opt ->
                val unlocked = isUnlocked(opt)
                val active = opt.hex == selectedHex && unlocked
                val swatchColor = Color(opt.hex)
                val lockTint = if (swatchColor.luminance() > 0.5f) Color(0xFF141722) else Color.White

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(if (active) 36.dp else 32.dp)
                            .clip(CircleShape)
                            .background(swatchColor)
                            .border(
                                width = if (active) 3.dp else 1.5.dp,
                                color = if (active) palette.accent else palette.border,
                                shape = CircleShape
                            )
                            .clickable {
                                if (unlocked) onSelect(opt) else onRequestUnlock(opt)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (!unlocked) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = "Unlock ${opt.label} for ${opt.coinPrice} Coins",
                                tint = lockTint,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                    if (!unlocked) {
                        Text(
                            text = "${opt.coinPrice}c",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.accent
                        )
                    }
                }
            }
        }
    }
}
