package com.example.ads

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.example.BuildConfig
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Structured AdMob failure or timeout payload surfaced on-screen and in Logcat
 * so developers and testers can diagnose SDK, network, ID, DNS/ad-blocker, or no-fill errors.
 */
data class RewardedAdDiagnostic(
    val code: Int,
    val codeName: String,
    val title: String,
    val summary: String,
    val tip: String,
    val domain: String,
    val rawMessage: String,
    val responseId: String?,
    val responseInfo: String?,
    val adUnitId: String,
    val isTestMode: Boolean,
    val stage: String
) {
    val modeLabel: String
        get() = if (isTestMode) "TEST MODE" else "LIVE UNIT"

    val codeBadge: String
        get() = "CODE $code · $codeName"

    fun formatForClipboard(): String = buildString {
        appendLine("Lastic AdMob Diagnostics")
        appendLine("Mode: $modeLabel")
        appendLine("Stage: $stage")
        appendLine("Ad Unit: $adUnitId")
        appendLine("Error: $code ($codeName) — $title")
        if (domain.isNotBlank()) appendLine("Domain: $domain")
        if (rawMessage.isNotBlank()) appendLine("Message: $rawMessage")
        if (!responseId.isNullOrBlank()) appendLine("Response ID: $responseId")
        if (!responseInfo.isNullOrBlank()) appendLine("Response Info: $responseInfo")
        appendLine("Tip: $tip")
    }.trim()
}

/**
 * Pure Kotlin helper for AdMob unit selection and error-code mapping so
 * unit tests can verify behavior cleanly without an Android emulator.
 */
object AdMobErrorMapper {
    const val TEST_APP_ID = "ca-app-pub-3940256099942544~3347511713"
    const val TEST_BANNER_AD_UNIT_ID = "ca-app-pub-3940256099942544/6300978111"
    const val TEST_REWARDED_AD_UNIT_ID = "ca-app-pub-3940256099942544/5224354917"

    // User's live AdMob App ID & Rewarded Ad Unit ID
    const val LIVE_APP_ID = "ca-app-pub-2760745915877460~9360131912"
    const val LIVE_REWARDED_AD_UNIT_ID = "ca-app-pub-2760745915877460/4102568824"

    const val APP_ID = LIVE_APP_ID

    // Real rewarded ad unit enabled per user request; banner & all other formats stay on official test IDs
    const val USE_LIVE_REWARDED_UNIT = true

    // Local diagnostic sentinels (negative to stay distinct from AdMob SDK codes)
    const val ERROR_CODE_TIMEOUT = -100
    const val ERROR_CODE_EXCEPTION = -101
    const val ERROR_CODE_NO_ACTIVITY = -102
    const val ERROR_CODE_NOT_READY = -103

    // Mirror Google Mobile Ads AdRequest integer codes to keep JVM tests decoupled from SDK stubs
    private const val SDK_INTERNAL_ERROR = 0
    private const val SDK_INVALID_REQUEST = 1
    private const val SDK_NETWORK_ERROR = 2
    private const val SDK_NO_FILL = 3
    private const val SDK_APP_ID_MISSING = 8
    private const val SDK_MEDIATION_NO_FILL = 9
    private const val SDK_REQUEST_ID_MISMATCH = 10
    private const val SDK_INVALID_AD_STRING = 11

    fun activeAdUnitId(useLiveRewarded: Boolean = USE_LIVE_REWARDED_UNIT): String =
        if (useLiveRewarded) LIVE_REWARDED_AD_UNIT_ID else TEST_REWARDED_AD_UNIT_ID

    fun activeBannerAdUnitId(): String = TEST_BANNER_AD_UNIT_ID

    fun fromErrorDetails(
        code: Int,
        domain: String,
        message: String,
        responseId: String?,
        adUnitId: String,
        isTestMode: Boolean,
        stage: String = "LOAD",
        responseInfo: String? = null
    ): RewardedAdDiagnostic {
        val cleanMsg = message.trim()
        val (codeName, title, summary, tip) = when (code) {
            SDK_INTERNAL_ERROR -> Quad(
                codeName = "ERROR_CODE_INTERNAL_ERROR",
                title = "Internal AdMob Error",
                summary = "Google Mobile Ads hit an internal error while serving the request.",
                tip = if (isTestMode) {
                    "Retry once. If this repeats, check Google Play Services, Private DNS/ad blocker, and internet access."
                } else {
                    "Retry shortly. If persistent, verify your AdMob app setup and Play Services version."
                }
            )

            SDK_INVALID_REQUEST -> Quad(
                codeName = "ERROR_CODE_INVALID_REQUEST",
                title = "Invalid Ad Request",
                summary = "AdMob rejected the ad request parameters or unit configuration.",
                tip = if (isTestMode) {
                    "Confirm the test ad unit format and manifest App ID match Google's official test IDs."
                } else {
                    "Verify the ad unit ID matches your AdMob App ID and uses the correct ad format."
                }
            )

            SDK_NETWORK_ERROR -> Quad(
                codeName = "ERROR_CODE_NETWORK_ERROR",
                title = "Network Error",
                summary = "AdMob couldn't reach Google's ad servers.",
                tip = "Check your internet connection, VPN, Private DNS/ad blocker, or emulator network routing and tap Retry."
            )

            SDK_NO_FILL -> Quad(
                codeName = "ERROR_CODE_NO_FILL",
                title = "No Ad Fill",
                summary = "AdMob responded successfully, but no ad was available to show.",
                tip = if (isTestMode) {
                    "Wait a few seconds and tap Retry. Test ads normally fill unless Play Services, Private DNS, or region routing blocked delivery."
                } else {
                    "New live AdMob units can take 24–48 hours to fill and often return no fill on emulators or sideloaded APKs."
                }
            )

            SDK_APP_ID_MISSING -> Quad(
                codeName = "ERROR_CODE_APP_ID_MISSING",
                title = "Missing AdMob App ID",
                summary = "The Google Mobile Ads App ID was not detected in the app manifest.",
                tip = "Confirm APPLICATION_ID metadata is present inside <application> and reinstall the app."
            )

            SDK_MEDIATION_NO_FILL -> Quad(
                codeName = "ERROR_CODE_MEDIATION_NO_FILL",
                title = "Mediation No Fill",
                summary = "No mediation ad source returned an ad for this request.",
                tip = "Tap Retry shortly or check mediation waterfall status in AdMob."
            )

            SDK_REQUEST_ID_MISMATCH -> Quad(
                codeName = "ERROR_CODE_REQUEST_ID_MISMATCH",
                title = "Request ID Mismatch",
                summary = "The ad response did not match the active request identifier.",
                tip = "Tap Retry to issue a fresh ad request."
            )

            SDK_INVALID_AD_STRING -> Quad(
                codeName = "ERROR_CODE_INVALID_AD_STRING",
                title = "Invalid Ad Payload",
                summary = "The returned ad payload could not be parsed by the SDK.",
                tip = "Tap Retry to fetch a fresh ad payload."
            )

            else -> Quad(
                codeName = "ERROR_CODE_UNKNOWN_$code",
                title = if (stage == "SHOW") "Ad Failed to Display" else "Ad Unavailable",
                summary = cleanMsg.ifBlank { "AdMob returned an unexpected error (code $code)." },
                tip = "Check responseInfo and Logcat tag AdMobDebug to diagnose this error."
            )
        }

        return RewardedAdDiagnostic(
            code = code,
            codeName = codeName,
            title = title,
            summary = summary,
            tip = tip,
            domain = domain.ifBlank { "com.google.android.gms.ads" },
            rawMessage = cleanMsg.ifBlank { "No additional error message provided by SDK." },
            responseId = responseId?.takeIf { it.isNotBlank() },
            responseInfo = responseInfo?.takeIf { it.isNotBlank() },
            adUnitId = adUnitId,
            isTestMode = isTestMode,
            stage = stage
        )
    }

    fun timeoutDiagnostic(
        adUnitId: String,
        isTestMode: Boolean,
        timeoutMs: Long,
        stage: String = "LOAD"
    ): RewardedAdDiagnostic {
        val seconds = (timeoutMs / 1000L).coerceAtLeast(1L)
        return RewardedAdDiagnostic(
            code = ERROR_CODE_TIMEOUT,
            codeName = "ERROR_CODE_LOAD_TIMEOUT",
            title = "Ad Request Timed Out",
            summary = "Google Mobile Ads did not respond within ${seconds}s.",
            tip = "The emulator or network may be slow to initialize Play Services. Tap Retry to try again.",
            domain = "local.lastic.admob",
            rawMessage = "Timed out waiting for SDK response during $stage after ${seconds}s.",
            responseId = null,
            responseInfo = null,
            adUnitId = adUnitId,
            isTestMode = isTestMode,
            stage = stage
        )
    }

    fun localErrorDiagnostic(
        code: Int,
        codeName: String,
        title: String,
        message: String,
        tip: String,
        adUnitId: String,
        isTestMode: Boolean,
        stage: String
    ): RewardedAdDiagnostic = RewardedAdDiagnostic(
        code = code,
        codeName = codeName,
        title = title,
        summary = message,
        tip = tip,
        domain = "local.lastic.admob",
        rawMessage = message,
        responseId = null,
        responseInfo = null,
        adUnitId = adUnitId,
        isTestMode = isTestMode,
        stage = stage
    )

    private data class Quad(
        val codeName: String,
        val title: String,
        val summary: String,
        val tip: String
    )
}

object AdMobRewardedManager {
    const val APP_ID = AdMobErrorMapper.APP_ID
    const val TEST_BANNER_AD_UNIT_ID = AdMobErrorMapper.TEST_BANNER_AD_UNIT_ID
    const val LIVE_REWARDED_AD_UNIT_ID = AdMobErrorMapper.LIVE_REWARDED_AD_UNIT_ID
    const val TEST_REWARDED_AD_UNIT_ID = AdMobErrorMapper.TEST_REWARDED_AD_UNIT_ID
    const val LOAD_TIMEOUT_MS = 15_000L

    const val LOG_TAG = "AdMobDebug"

    val isTestMode: Boolean
        get() = !AdMobErrorMapper.USE_LIVE_REWARDED_UNIT

    val isBannerTestMode: Boolean = true

    val activeUnitId: String
        get() = AdMobErrorMapper.activeAdUnitId()

    val activeBannerUnitId: String
        get() = AdMobErrorMapper.activeBannerAdUnitId()

    private enum class SdkInitState {
        NOT_STARTED,
        INITIALIZING,
        READY,
        FAILED
    }

    private data class LoadListener(
        val onLoaded: () -> Unit,
        val onFailed: (RewardedAdDiagnostic) -> Unit
    )

    private val mainHandler = Handler(Looper.getMainLooper())
    private var initState = SdkInitState.NOT_STARTED
    private var cachedAd: RewardedAd? = null
    private var isLoading = false
    private var loadGeneration = 0
    private var activeTimeoutRunnable: Runnable? = null
    private var initTimeoutRunnable: Runnable? = null

    private val _sdkInitialized = MutableStateFlow(false)
    val sdkInitialized: StateFlow<Boolean> = _sdkInitialized.asStateFlow()

    private val _initError = MutableStateFlow<RewardedAdDiagnostic?>(null)
    val initError: StateFlow<RewardedAdDiagnostic?> = _initError.asStateFlow()

    private val _adReady = MutableStateFlow(false)
    val adReady: StateFlow<Boolean> = _adReady.asStateFlow()

    private val pendingListeners = mutableListOf<LoadListener>()

    fun initialize(context: Context) {
        val appContext = context.applicationContext
        runOnMain {
            if (initState == SdkInitState.READY || initState == SdkInitState.INITIALIZING) {
                return@runOnMain
            }
            initState = SdkInitState.INITIALIZING
            _initError.value = null
            cancelInitTimeout()

            // Guard against environments where MobileAds.initialize never invokes its callback
            val timeoutTask = Runnable {
                if (initState == SdkInitState.INITIALIZING) {
                    initState = SdkInitState.FAILED
                    _sdkInitialized.value = false
                    val diag = AdMobErrorMapper.timeoutDiagnostic(
                        adUnitId = activeUnitId,
                        isTestMode = isTestMode,
                        timeoutMs = LOAD_TIMEOUT_MS,
                        stage = "INIT"
                    )
                    _initError.value = diag
                    Log.e(LOG_TAG, "MobileAds.initialize timed out after ${LOAD_TIMEOUT_MS}ms. appId=$APP_ID")
                    dispatchFailure(diag)
                }
            }
            initTimeoutRunnable = timeoutTask
            mainHandler.postDelayed(timeoutTask, LOAD_TIMEOUT_MS)

            try {
                Log.i(LOG_TAG, "Starting MobileAds.initialize (appId=$APP_ID, testMode=$isTestMode)")
                MobileAds.initialize(appContext) { initializationStatus ->
                    runOnMain {
                        cancelInitTimeout()
                        initState = SdkInitState.READY
                        _initError.value = null
                        _sdkInitialized.value = true
                        val adapters = initializationStatus.adapterStatusMap.entries.joinToString { (name, st) ->
                            "$name=${st.initializationState}(${st.description})"
                        }
                        Log.i(
                            LOG_TAG,
                            "MobileAds.initialize complete (mode=${if (isTestMode) "TEST" else "LIVE"}, " +
                                "rewardedUnit=$activeUnitId, bannerUnit=$activeBannerUnitId, adapters=[$adapters])"
                        )
                        if (cachedAd == null && !isLoading) {
                            performLoad(appContext)
                        } else if (cachedAd != null) {
                            dispatchLoaded()
                        }
                    }
                }
            } catch (t: Throwable) {
                cancelInitTimeout()
                initState = SdkInitState.FAILED
                _sdkInitialized.value = false
                val diag = AdMobErrorMapper.localErrorDiagnostic(
                    code = AdMobErrorMapper.ERROR_CODE_EXCEPTION,
                    codeName = "ERROR_CODE_INIT_EXCEPTION",
                    title = "AdMob Setup Failed",
                    message = t.localizedMessage ?: "Couldn't initialize Google Mobile Ads.",
                    tip = "Confirm Google Play Services is available and tap Retry.",
                    adUnitId = activeUnitId,
                    isTestMode = isTestMode,
                    stage = "INIT"
                )
                _initError.value = diag
                Log.e(LOG_TAG, "MobileAds.initialize threw: ${t.message}", t)
                dispatchFailure(diag)
            }
        }
    }

    fun preload(
        context: Context,
        onLoaded: (() -> Unit)? = null,
        onFailed: ((RewardedAdDiagnostic) -> Unit)? = null
    ) {
        val appContext = context.applicationContext
        runOnMain {
            if (cachedAd != null) {
                _adReady.value = true
                onLoaded?.invoke()
                return@runOnMain
            }

            if (onLoaded != null || onFailed != null) {
                pendingListeners.add(
                    LoadListener(
                        onLoaded = onLoaded ?: {},
                        onFailed = onFailed ?: {}
                    )
                )
            }

            when (initState) {
                SdkInitState.READY -> {
                    if (!isLoading) performLoad(appContext)
                }
                SdkInitState.INITIALIZING -> {
                    // Wait for MobileAds.initialize callback to trigger performLoad cleanly
                }
                SdkInitState.NOT_STARTED, SdkInitState.FAILED -> {
                    initialize(appContext)
                }
            }
        }
    }

    private fun performLoad(appContext: Context) {
        if (isLoading || cachedAd != null) return

        val unitId = activeUnitId
        val testMode = isTestMode
        isLoading = true
        val gen = ++loadGeneration
        cancelLoadTimeout()

        val timeoutTask = Runnable {
            if (loadGeneration == gen && isLoading) {
                isLoading = false
                cachedAd = null
                _adReady.value = false
                val diag = AdMobErrorMapper.timeoutDiagnostic(
                    adUnitId = unitId,
                    isTestMode = testMode,
                    timeoutMs = LOAD_TIMEOUT_MS,
                    stage = "LOAD"
                )
                Log.e(LOG_TAG, "Rewarded ad load timed out (unit=$unitId, mode=${diag.modeLabel})")
                dispatchFailure(diag)
            }
        }
        activeTimeoutRunnable = timeoutTask
        mainHandler.postDelayed(timeoutTask, LOAD_TIMEOUT_MS)

        try {
            val request = AdRequest.Builder().build()
            Log.i(LOG_TAG, "Loading rewarded ad (unit=$unitId, mode=${if (testMode) "TEST" else "LIVE"})")
            RewardedAd.load(
                appContext,
                unitId,
                request,
                object : RewardedAdLoadCallback() {
                    override fun onAdLoaded(rewardedAd: RewardedAd) {
                        runOnMain {
                            if (loadGeneration == gen) {
                                cancelLoadTimeout()
                                isLoading = false
                                cachedAd = rewardedAd
                                _adReady.value = true
                                Log.i(
                                    LOG_TAG,
                                    "Rewarded ad loaded (mode=${if (testMode) "TEST" else "LIVE"}, " +
                                        "unit=$unitId, responseInfo=${rewardedAd.responseInfo})"
                                )
                                dispatchLoaded()
                            } else if (cachedAd == null) {
                                cachedAd = rewardedAd
                                _adReady.value = true
                                Log.i(LOG_TAG, "Late rewarded ad cached for next open.")
                                dispatchLoaded()
                            }
                        }
                    }

                    override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                        runOnMain {
                            if (loadGeneration != gen) {
                                Log.d(LOG_TAG, "Ignoring stale rewarded ad failure from generation $gen.")
                                return@runOnMain
                            }
                            cancelLoadTimeout()
                            isLoading = false
                            cachedAd = null
                            _adReady.value = false
                            val responseInfoStr = loadAdError.responseInfo?.toString()
                            val diag = AdMobErrorMapper.fromErrorDetails(
                                code = loadAdError.code,
                                domain = loadAdError.domain,
                                message = loadAdError.message,
                                responseId = loadAdError.responseInfo?.responseId,
                                adUnitId = unitId,
                                isTestMode = testMode,
                                stage = "LOAD",
                                responseInfo = responseInfoStr
                            )
                            Log.e(
                                LOG_TAG,
                                "Rewarded ad failed: code=${diag.code} (${diag.codeName}) " +
                                    "domain=${diag.domain} mode=${diag.modeLabel} message=${diag.rawMessage} " +
                                    "responseInfo=${responseInfoStr ?: "null"}"
                            )
                            dispatchFailure(diag)
                        }
                    }
                }
            )
        } catch (t: Throwable) {
            cancelLoadTimeout()
            isLoading = false
            cachedAd = null
            _adReady.value = false
            val diag = AdMobErrorMapper.localErrorDiagnostic(
                code = AdMobErrorMapper.ERROR_CODE_EXCEPTION,
                codeName = "ERROR_CODE_LOAD_EXCEPTION",
                title = "Ad Request Crashed",
                message = t.localizedMessage ?: "Unexpected error while requesting the rewarded ad.",
                tip = "Tap Retry. If it repeats, copy the diagnostics for debugging.",
                adUnitId = unitId,
                isTestMode = testMode,
                stage = "LOAD"
            )
            Log.e(LOG_TAG, "RewardedAd.load threw: ${t.message}", t)
            dispatchFailure(diag)
        }
    }

    fun show(
        activity: Activity,
        onRewardEarned: () -> Unit,
        onDismissed: (earnedReward: Boolean) -> Unit,
        onFailedToShow: (RewardedAdDiagnostic) -> Unit
    ) {
        val unitId = activeUnitId
        val testMode = isTestMode
        val ad = cachedAd
        if (ad == null) {
            val diag = AdMobErrorMapper.localErrorDiagnostic(
                code = AdMobErrorMapper.ERROR_CODE_NOT_READY,
                codeName = "ERROR_CODE_AD_NOT_READY",
                title = "Ad Not Ready",
                message = "No rewarded ad is cached yet. Tap Retry to fetch one.",
                tip = "Wait a moment for the ad to finish preloading and try again.",
                adUnitId = unitId,
                isTestMode = testMode,
                stage = "SHOW"
            )
            Log.e(LOG_TAG, "Rewarded show failed: ${diag.codeName} (${diag.rawMessage})")
            onFailedToShow(diag)
            return
        }

        cachedAd = null
        _adReady.value = false
        var earned = false

        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() {
                Log.i(LOG_TAG, "Rewarded ad showing fullscreen (mode=${if (testMode) "TEST" else "LIVE"}).")
            }

            override fun onAdDismissedFullScreenContent() {
                Log.i(LOG_TAG, "Rewarded ad dismissed (earned=$earned).")
                preload(activity.applicationContext)
                onDismissed(earned)
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                val diag = AdMobErrorMapper.fromErrorDetails(
                    code = adError.code,
                    domain = adError.domain,
                    message = adError.message,
                    responseId = null,
                    adUnitId = unitId,
                    isTestMode = testMode,
                    stage = "SHOW",
                    responseInfo = null
                )
                Log.e(LOG_TAG, "Rewarded ad failed to show: code=${diag.code} (${diag.codeName}) msg=${diag.rawMessage}")
                preload(activity.applicationContext)
                onFailedToShow(diag)
            }
        }

        try {
            ad.show(activity) { _ ->
                earned = true
                Log.i(LOG_TAG, "User earned rewarded ad reward!")
                onRewardEarned()
            }
        } catch (t: Throwable) {
            preload(activity.applicationContext)
            val diag = AdMobErrorMapper.localErrorDiagnostic(
                code = AdMobErrorMapper.ERROR_CODE_EXCEPTION,
                codeName = "ERROR_CODE_SHOW_EXCEPTION",
                title = "Couldn't Open Ad",
                message = t.localizedMessage ?: "Failed to open the fullscreen ad.",
                tip = "Tap Retry to load a fresh rewarded video.",
                adUnitId = unitId,
                isTestMode = testMode,
                stage = "SHOW"
            )
            Log.e(LOG_TAG, "RewardedAd.show threw: ${t.message}", t)
            onFailedToShow(diag)
        }
    }

    private fun dispatchLoaded() {
        val listeners = pendingListeners.toList()
        pendingListeners.clear()
        listeners.forEach { it.onLoaded() }
    }

    private fun dispatchFailure(diagnostic: RewardedAdDiagnostic) {
        val listeners = pendingListeners.toList()
        pendingListeners.clear()
        listeners.forEach { it.onFailed(diagnostic) }
    }

    private fun cancelLoadTimeout() {
        activeTimeoutRunnable?.let { mainHandler.removeCallbacks(it) }
        activeTimeoutRunnable = null
    }

    private fun cancelInitTimeout() {
        initTimeoutRunnable?.let { mainHandler.removeCallbacks(it) }
        initTimeoutRunnable = null
    }

    private fun runOnMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            mainHandler.post(block)
        }
    }
}

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
