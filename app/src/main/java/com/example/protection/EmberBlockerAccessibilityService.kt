package com.example.protection

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.example.MainActivity
import com.example.R
import com.example.data.engine.MascotPersonality
import com.example.data.local.LocalPrefsStore
import com.example.data.model.MascotStyle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Privacy-first browser friction engine.
 * Detects incognito/private browser windows, adult website cues, and video playback
 * to immediately post a STOP notification and launch Delay Gate / Overlay / Lag Mode.
 * NEVER logs or stores URLs, page titles, or browsing content.
 */
class EmberBlockerAccessibilityService : AccessibilityService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var localPrefsStore: LocalPrefsStore? = null
    private var overlayBlocker: EmberOverlayBlocker? = null

    private val mainHandler = Handler(Looper.getMainLooper())
    private var blockedStartedMs: Long = 0L
    private var lastGateLaunchMs: Long = 0L
    private var lastStopNotifMs: Long = 0L
    private var lastTreeScanMs: Long = 0L
    private var lastAlertWasVideo: Boolean = false
    private var lastAlertWasAdult: Boolean = false
    private var warningShownForCurrentVisit: Boolean = false
    private var topReminderSnoozeUntilMs: Long = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        localPrefsStore = LocalPrefsStore(this)
        overlayBlocker = EmberOverlayBlocker(this)
        ProtectionMonitor.refreshPermissions(this)
        StopAlertNotifier.ensureChannels(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val pkg = event.packageName?.toString() ?: return
        if (pkg == packageName) return

        val eventNow = System.currentTimeMillis()
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
            eventNow - lastTreeScanMs < 400L
        ) {
            return
        }
        lastTreeScanMs = eventNow

        val root = rootInActiveWindow ?: return
        val cue = scanTreeForPrivateOrVideoCue(root)
        val inBrowser = isBrowserPackage(pkg)
        val shouldWarnStop = cue.isIncognito || cue.isAdultSite || (cue.hasVideoPlayback && inBrowser)

        if (shouldWarnStop) {
            val now = System.currentTimeMillis()
            val escalated = (cue.hasVideoPlayback && !lastAlertWasVideo) || (cue.isAdultSite && !lastAlertWasAdult)
            if (now - lastStopNotifMs >= 12_000L || escalated) {
                lastStopNotifMs = now
                lastAlertWasVideo = cue.hasVideoPlayback
                lastAlertWasAdult = cue.isAdultSite
                serviceScope.launch {
                    val prefs = try {
                        localPrefsStore?.prefsFlow?.first()
                    } catch (_: Throwable) {
                        null
                    }
                    StopAlertNotifier.postStopNotification(
                        context = this@EmberBlockerAccessibilityService,
                        isVideoDetected = cue.hasVideoPlayback,
                        isAdultSiteDetected = cue.isAdultSite,
                        isIncognitoDetected = cue.isIncognito,
                        neutralMode = prefs?.neutralNotifications ?: true,
                        streakDays = prefs?.cachedStreakDays ?: 0L
                    )
                }
            }
        }

        val shouldBlockSession = cue.isIncognito || cue.isAdultSite

        if (shouldBlockSession) {
            val now = System.currentTimeMillis()
            if (blockedStartedMs == 0L) {
                blockedStartedMs = now
                warningShownForCurrentVisit = false
                ProtectionMonitor.onBlockedContextDetected()
            }

            // Trigger Delay Gate Overlay or Activity if not recently shown
            if (now - lastGateLaunchMs > 25_000L && overlayBlocker?.isShowing != true) {
                lastGateLaunchMs = now
                StopAlertNotifier.postOngoingGateNotification(this, isVideoDetected = cue.hasVideoPlayback)
                serviceScope.launch {
                    val configuredDelay = try {
                        localPrefsStore?.prefsFlow?.first()?.delaySeconds ?: 30
                    } catch (_: Throwable) {
                        30
                    }
                    val canOverlay = Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(this@EmberBlockerAccessibilityService)
                    if (canOverlay && overlayBlocker != null) {
                        overlayBlocker?.show(
                            delaySeconds = configuredDelay,
                            onCloseIncognito = {
                                performGlobalAction(GLOBAL_ACTION_BACK)
                                performGlobalAction(GLOBAL_ACTION_HOME)
                                ProtectionMonitor.onBlockedContextClosed()
                                StopAlertNotifier.cancelOngoingGateNotification(this@EmberBlockerAccessibilityService)
                                mainHandler.postDelayed({ launchGateRoute("check_in") }, 220L)
                            },
                            onContinueAfterDelay = {
                                ProtectionMonitor.onDeclinedAllDistractions()
                                ProtectionMonitor.activateLagMode()
                                showTopStreakReminderIfAllowed()
                                launchGateRoute("lag_mode")
                            }
                        )
                    } else {
                        launchGateRoute("delay_gate")
                    }
                }
            } else {
                // Keep a compact angry tsundere streak reminder floating at the top while watching
                if (overlayBlocker?.isShowing != true &&
                    (cue.isAdultSite || cue.hasVideoPlayback) &&
                    now >= topReminderSnoozeUntilMs
                ) {
                    showTopStreakReminderIfAllowed()
                }
                if (
                    cue.hasVideoPlayback &&
                    !warningShownForCurrentVisit &&
                    now - blockedStartedMs >= 20_000L
                ) {
                    warningShownForCurrentVisit = true
                    launchGateRoute("video_warning")
                }
            }
            ProtectionMonitor.tickBlockedSecondsIfActive()
        } else if (blockedStartedMs != 0L && event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            blockedStartedMs = 0L
            warningShownForCurrentVisit = false
            topReminderSnoozeUntilMs = 0L
            lastAlertWasVideo = false
            lastAlertWasAdult = false
            overlayBlocker?.dismiss()
            ProtectionMonitor.onBlockedContextClosed()
            StopAlertNotifier.cancelOngoingGateNotification(this)
        } else if (!shouldWarnStop && event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            lastAlertWasVideo = false
            lastAlertWasAdult = false
            overlayBlocker?.dismissTopReminder()
        }
    }

    private fun showTopStreakReminderIfAllowed() {
        val canOverlay = Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(this)
        if (!canOverlay || overlayBlocker == null) return
        serviceScope.launch {
            val prefs = try {
                localPrefsStore?.prefsFlow?.first()
            } catch (_: Throwable) {
                null
            }
            val style = prefs?.activeMascot ?: MascotStyle.HOLLOW_BUG
            val streakDays = prefs?.cachedStreakDays ?: 0L
            val persona = MascotPersonality.forStyle(style)
            val msg = persona.topStreakReminder(streakDays)
            overlayBlocker?.showTopReminder(
                mascotDrawableRes = mascotDrawableFor(style),
                galleryMascotPath = if (style == MascotStyle.GALLERY_MASCOT) prefs?.galleryMascotPath else null,
                galleryMascotRev = prefs?.galleryMascotRevision ?: 0,
                streakDays = streakDays,
                message = msg,
                onCloseTab = {
                    performGlobalAction(GLOBAL_ACTION_BACK)
                    performGlobalAction(GLOBAL_ACTION_HOME)
                    ProtectionMonitor.onBlockedContextClosed()
                    StopAlertNotifier.cancelOngoingGateNotification(this@EmberBlockerAccessibilityService)
                    mainHandler.postDelayed({ launchGateRoute("check_in") }, 220L)
                },
                onDismissTemporarily = {
                    topReminderSnoozeUntilMs = System.currentTimeMillis() + 20_000L
                }
            )
        }
    }

    private fun mascotDrawableFor(style: MascotStyle): Int? = when (style) {
        MascotStyle.MIKU_IDOL -> R.drawable.photo_idol_miku
        MascotStyle.TETO_DRILL -> R.drawable.photo_idol_teto
        MascotStyle.WAGURI_SWEET -> R.drawable.photo_idol_waguri
        MascotStyle.REM_MAID -> R.drawable.photo_idol_rem
        MascotStyle.BEAKO_LIBRARY -> R.drawable.photo_idol_beako
        else -> null
    }

    override fun onInterrupt() {
        blockedStartedMs = 0L
        lastAlertWasVideo = false
        lastAlertWasAdult = false
        overlayBlocker?.dismiss()
    }

    override fun onDestroy() {
        super.onDestroy()
        mainHandler.removeCallbacksAndMessages(null)
        overlayBlocker?.dismiss()
        serviceScope.cancel()
    }

    private data class ScanCue(
        val isIncognito: Boolean,
        val isAdultSite: Boolean,
        val hasVideoPlayback: Boolean
    )

    private fun isBrowserPackage(pkg: String): Boolean {
        val lower = pkg.lowercase()
        return lower.contains("chrome") ||
            lower.contains("brave") ||
            lower.contains("firefox") ||
            lower.contains("opera") ||
            lower.contains("edge") ||
            lower.contains("emmx") ||
            lower.contains("duckduckgo") ||
            lower.contains("sbrowser") ||
            lower.contains("browser") ||
            lower.contains("kiwi") ||
            lower.contains("vivaldi") ||
            lower.contains("ucmobile") ||
            lower.contains("youtube")
    }

    private fun scanTreeForPrivateOrVideoCue(node: AccessibilityNodeInfo, depth: Int = 0): ScanCue {
        if (depth > 12) return ScanCue(isIncognito = false, isAdultSite = false, hasVideoPlayback = false)
        var isIncognito = false
        var isAdultSite = false
        var hasVideo = false

        val text = node.text?.toString()?.lowercase() ?: ""
        val desc = node.contentDescription?.toString()?.lowercase() ?: ""
        val viewId = node.viewIdResourceName?.lowercase() ?: ""

        if (
            text.contains("incognito") ||
            text.contains("you've gone incognito") ||
            text.contains("private browsing") ||
            text.contains("private tab") ||
            text.contains("secret mode") ||
            text.contains("inprivate") ||
            desc.contains("incognito") ||
            desc.contains("private tab") ||
            desc.contains("private browsing") ||
            desc.contains("secret mode") ||
            viewId.contains("incognito") ||
            viewId.contains("private_browsing") ||
            viewId.contains("close_all_incognito")
        ) {
            isIncognito = true
        }

        if (
            ADULT_SITE_KEYWORDS.any { kw -> text.contains(kw) || desc.contains(kw) }
        ) {
            isAdultSite = true
        }

        if (
            viewId.contains("video") ||
            viewId.contains("media_controls") ||
            viewId.contains("player_control") ||
            viewId.contains("exo_play") ||
            viewId.contains("exo_pause") ||
            desc.contains("pause video") ||
            desc.contains("play video") ||
            desc.contains("fullscreen video") ||
            desc.contains("exit fullscreen") ||
            desc.contains("mute video") ||
            text.contains("playing video")
        ) {
            hasVideo = true
        }

        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val childCue = scanTreeForPrivateOrVideoCue(child, depth + 1)
            if (childCue.isIncognito) isIncognito = true
            if (childCue.isAdultSite) isAdultSite = true
            if (childCue.hasVideoPlayback) hasVideo = true
            if (isIncognito && isAdultSite && hasVideo) break
        }
        return ScanCue(isIncognito, isAdultSite, hasVideo)
    }

    private fun launchGateRoute(route: String) {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
            putExtra(EXTRA_GATE_ROUTE, route)
        }
        startActivity(intent)
    }

    companion object {
        const val EXTRA_GATE_ROUTE = "ember_gate_route"
        private val ADULT_SITE_KEYWORDS = listOf(
            "porn", "xxx", "nsfw", "hentai", "onlyfans", "chaturbate",
            "xvideos", "pornhub", "xnxx", "redtube", "youporn", "rule34",
            "nhentai", "adult video", "18+ video", "xhamster"
        )
    }
}
