package com.example.ui.components

import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ads.AdMobRewardedManager
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError

private enum class BannerLoadStatus {
    WAITING_FOR_INIT,
    LOADING,
    LOADED,
    FAILED
}

/**
 * Dedicated full-width AdMob Banner container that never collapses to 0dp,
 * waits for MobileAds initialization before loading, keeps the AdView visible
 * on failure, and surfaces exact error.code, error.message, and error.responseInfo
 * directly on-screen along with Logcat (tag: AdMobDebug) and a short Toast.
 */
@Composable
fun AdMobBannerBar(
    modifier: Modifier = Modifier
) {
    val isPreview = LocalInspectionMode.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val sdkInitialized by AdMobRewardedManager.sdkInitialized.collectAsStateWithLifecycle()
    val initError by AdMobRewardedManager.initError.collectAsStateWithLifecycle()
    val bannerUnitId = remember { AdMobRewardedManager.activeBannerUnitId }

    var status by remember { mutableStateOf(BannerLoadStatus.WAITING_FOR_INIT) }
    var errorText by remember { mutableStateOf<String?>(null) }
    var retryNonce by remember { mutableIntStateOf(0) }

    val adView = remember(context, isPreview) {
        if (isPreview) {
            null
        } else {
            AdView(context).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
                setAdSize(AdSize.BANNER)
                adUnitId = bannerUnitId
                visibility = View.VISIBLE
                adListener = object : AdListener() {
                    override fun onAdLoaded() {
                        visibility = View.VISIBLE
                        status = BannerLoadStatus.LOADED
                        errorText = null
                        Log.i(
                            AdMobRewardedManager.LOG_TAG,
                            "Banner ad loaded successfully (unit=$bannerUnitId, responseInfo=${responseInfo})"
                        )
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        // Do NOT set visibility = View.GONE on failure so errors stay visible for debugging
                        visibility = View.VISIBLE
                        val responseInfoText = error.responseInfo?.toString() ?: "null"
                        val display = buildString {
                            append("AdMob Error ${error.code}: ${error.message}")
                            append("\nresponseInfo: $responseInfoText")
                        }
                        status = BannerLoadStatus.FAILED
                        errorText = display
                        Log.e(
                            AdMobRewardedManager.LOG_TAG,
                            "Banner ad failed to load: code=${error.code}, domain=${error.domain}, " +
                                "message=${error.message}, unit=$bannerUnitId, responseInfo=$responseInfoText"
                        )
                        Toast.makeText(
                            context,
                            "AdMob Error ${error.code}: ${error.message}",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        }
    }

    DisposableEffect(lifecycleOwner, adView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> adView?.resume()
                Lifecycle.Event.ON_PAUSE -> adView?.pause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            adView?.destroy()
        }
    }

    // Trigger MobileAds.initialize if it has not completed yet, and only load once ready
    LaunchedEffect(sdkInitialized, retryNonce, adView) {
        if (isPreview || adView == null) return@LaunchedEffect
        if (!sdkInitialized) {
            status = BannerLoadStatus.WAITING_FOR_INIT
            AdMobRewardedManager.initialize(context)
            return@LaunchedEffect
        }
        status = BannerLoadStatus.LOADING
        errorText = null
        Log.i(AdMobRewardedManager.LOG_TAG, "Loading banner ad (unit=$bannerUnitId, attempt=${retryNonce + 1})")
        adView.loadAd(AdRequest.Builder().build())
    }

    val activeError = errorText ?: initError?.let {
        "AdMob Init Error ${it.code} (${it.codeName}): ${it.rawMessage}\nresponseInfo: ${it.responseInfo ?: "null"}"
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant)
            .testTag("admob_banner_container"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (isPreview) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "AdMob Test Banner Preview (60dp)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp),
                contentAlignment = Alignment.Center
            ) {
                if (status != BannerLoadStatus.LOADED) {
                    Text(
                        text = when {
                            activeError != null -> "Banner failed — details below"
                            status == BannerLoadStatus.WAITING_FOR_INIT -> "Initializing AdMob SDK..."
                            else -> "Loading AdMob test banner..."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                }

                if (adView != null) {
                    AndroidView(
                        factory = { adView },
                        update = { view ->
                            if (view.visibility != View.VISIBLE) {
                                view.visibility = View.VISIBLE
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(60.dp)
                    )
                }
            }

            if (activeError != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.errorContainer)
                        .padding(start = 10.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = activeError,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Medium
                        ),
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("admob_banner_error_text")
                    )
                    IconButton(
                        onClick = {
                            if (!sdkInitialized) {
                                AdMobRewardedManager.initialize(context)
                            }
                            retryNonce += 1
                        },
                        modifier = Modifier.testTag("admob_banner_retry_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Retry loading banner ad",
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}
