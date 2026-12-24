package com.example.protection

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.example.MainActivity
import com.example.R
import com.example.data.engine.HonestyEngine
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
 * - Detects ACTIVE incognito/private browser windows (ignoring normal menus/toggles)
 *   and adult domains in the URL bar/title (ignoring normal page body text).
 * - Works from the background even when Lastic is not open in Recents.
 * - Resets cleanly after exiting incognito so it fires every single time.
 * - Grants a real 15-minute watch pass after waiting out the full delay timer
 *   (leaving only a compact dismissible top streak reminder).
 * - Triggers the Honesty Check-In AFTER the user closes/leaves the browser.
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
    private var lastAlertWasAdult: Boolean = false
    private var topReminderSnoozeUntilMs: Long = 0L
    private var consecutiveCleanScans: Int = 0
    private var activeFlaggedBrowserPkg: String = ""
    private var watchPassUntilMs: Long = 0L
    private var pendingBrowserCloseCheck: Runnable? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        ensureInitialized()
        ProtectionMonitor.refreshPermissions(this)
        StopAlertNotifier.ensureChannels(this)
        serviceScope.launch {
            val prefs = runCatching { localPrefsStore?.prefsFlow?.first() }.getOrNull() ?: return@launch
            watchPassUntilMs = prefs.blockedWatchPassUntilMs
            if (prefs.activeFlaggedBrowserPkg.isNotBlank()) {
                activeFlaggedBrowserPkg = prefs.activeFlaggedBrowserPkg
            }
            ProtectionMonitor.syncFromPrefs(
                blockedOpened = prefs.blockedSessionOpened,
                declinedAll = prefs.blockedDeclinedAll,
                declineStartMs = prefs.blockedDeclineStartMs,
                watchPassUntilMs = prefs.blockedWatchPassUntilMs
            )
        }
    }

    private fun ensureInitialized() {
        if (localPrefsStore == null) {
            localPrefsStore = LocalPrefsStore(this)
        }
        if (overlayBlocker == null) {
            overlayBlocker = EmberOverlayBlocker(this)
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        ensureInitialized()
        val pkg = event.packageName?.toString() ?: return
        if (pkg == packageName) {
            // User switched into Lastic directly; cancel any duplicate close launch
            cancelPendingBrowserCloseCheck()
            return
        }
        if (isIgnoredTransientPackage(pkg)) return

        val inBrowser = isBrowserPackage(pkg)
        val eventNow = System.currentTimeMillis()

        // If user switched out of the flagged browser to another real app/home screen, schedule post-close check-in
        if (!inBrowser) {
            if (activeFlaggedBrowserPkg.isNotBlank() &&
                event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
            ) {
                scheduleCheckInAfterBrowserClosed()
            }
            return
        }

        // User is back inside a browser; cancel any pending close check-in
        cancelPendingBrowserCloseCheck()

        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
            eventNow - lastTreeScanMs < 350L
        ) {
            return
        }
        lastTreeScanMs = eventNow

        val cue = scanActiveBrowserWindows(pkg)
        val shouldBlockSession = cue.isIncognito || cue.isAdultSite

        if (shouldBlockSession) {
            consecutiveCleanScans = 0
            activeFlaggedBrowserPkg = pkg
            val now = System.currentTimeMillis()

            // Respect persisted 15-minute watch pass after user waited out the full delay timer
            val hasActivePass = watchPassUntilMs > now || ProtectionMonitor.state.value.watchPassUntilMs > now
            if (blockedStartedMs == 0L) {
                blockedStartedMs = now
                ProtectionMonitor.onBlockedContextDetected()
                serviceScope.launch {
                    localPrefsStore?.markBlockedSessionDetected(pkg)
                }
            }

            if (hasActivePass) {
                // User already waited out the full timer: let them browse, only show compact top tsundere banner
                if (now >= topReminderSnoozeUntilMs) {
                    showTopStreakReminderIfAllowed()
                }
                ProtectionMonitor.tickBlockedSecondsIfActive()
                return
            }

            // Warn via notification while blocked
            val escalated = cue.isAdultSite && !lastAlertWasAdult
            if (now - lastStopNotifMs >= 18_000L || escalated) {
                lastStopNotifMs = now
                lastAlertWasAdult = cue.isAdultSite
                serviceScope.launch {
                    val prefs = runCatching { localPrefsStore?.prefsFlow?.first() }.getOrNull()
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

            // Show full-screen Delay Gate Overlay (self-contained so it works even when Lastic is closed)
            if (overlayBlocker?.isShowing != true && now - lastGateLaunchMs > 1_500L) {
                lastGateLaunchMs = now
                StopAlertNotifier.postOngoingGateNotification(this, isVideoDetected = cue.hasVideoPlayback)
                serviceScope.launch {
                    val prefs = runCatching { localPrefsStore?.prefsFlow?.first() }.getOrNull()
                    val persistedPass = prefs?.blockedWatchPassUntilMs ?: 0L
                    if (persistedPass > System.currentTimeMillis()) {
                        watchPassUntilMs = persistedPass
                        ProtectionMonitor.setWatchPassUntil(persistedPass)
                        showTopStreakReminderIfAllowed()
                        return@launch
                    }
                    val configuredDelay = (prefs?.delaySeconds ?: HonestyEngine.DEFAULT_DELAY_SECONDS)
                        .coerceIn(HonestyEngine.MIN_DELAY_SECONDS, HonestyEngine.MAX_DELAY_SECONDS)
                    if (overlayBlocker != null) {
                        overlayBlocker?.show(
                            delaySeconds = configuredDelay,
                            isAdultSite = cue.isAdultSite,
                            onCloseIncognito = {
                                handleCloseIncognitoFromOverlay()
                            },
                            onContinueAfterDelay = {
                                handleWatchPassGranted(pkg)
                            }
                        )
                    } else {
                        launchGateRoute("delay_gate")
                    }
                }
            }
            ProtectionMonitor.tickBlockedSecondsIfActive()
        } else {
            // User is in a NORMAL (non-incognito, non-adult) tab of the browser
            consecutiveCleanScans += 1
            val isStateChange = event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
            val leftIncognito = blockedStartedMs != 0L && (isStateChange || consecutiveCleanScans >= 2)
            if (leftIncognito) {
                val hadPendingCheckIn = watchPassUntilMs > 0L || activeFlaggedBrowserPkg.isNotBlank()
                resetLocalGateState(clearWatchPass = true)
                overlayBlocker?.dismiss()
                StopAlertNotifier.cancelOngoingGateNotification(this)
                if (hadPendingCheckIn) {
                    scheduleCheckInAfterBrowserClosed()
                }
            } else if (isStateChange && overlayBlocker?.isShowing != true) {
                overlayBlocker?.dismissTopReminder()
            }
        }
    }

    private fun handleCloseIncognitoFromOverlay() {
        val pkgToLeave = activeFlaggedBrowserPkg
        resetLocalGateState(clearWatchPass = true)
        StopAlertNotifier.cancelOngoingGateNotification(this)
        performGlobalAction(GLOBAL_ACTION_BACK)
        mainHandler.postDelayed({
            performGlobalAction(GLOBAL_ACTION_HOME)
        }, 120L)
        if (pkgToLeave.isNotBlank()) {
            triggerPostBrowserCheckInNow()
        } else {
            ProtectionMonitor.onBlockedContextClosed()
            mainHandler.postDelayed({ launchGateRoute("check_in") }, 350L)
        }
    }

    private fun handleWatchPassGranted(browserPkg: String) {
        val passUntil = System.currentTimeMillis() + WATCH_PASS_DURATION_MS
        watchPassUntilMs = passUntil
        lastGateLaunchMs = 0L
        topReminderSnoozeUntilMs = 0L
        ProtectionMonitor.onDeclinedAllDistractions()
        ProtectionMonitor.setWatchPassUntil(passUntil)
        serviceScope.launch {
            localPrefsStore?.grantWatchPassAfterDelay(browserPkg, WATCH_PASS_DURATION_MS)
        }
        // Stay right inside the browser and display only the compact top tsundere streak reminder
        showTopStreakReminderIfAllowed()
    }

    private fun scheduleCheckInAfterBrowserClosed() {
        cancelPendingBrowserCloseCheck()
        val task = Runnable {
            pendingBrowserCloseCheck = null
            if (activeFlaggedBrowserPkg.isBlank() && blockedStartedMs == 0L) return@Runnable
            triggerPostBrowserCheckInNow()
        }
        pendingBrowserCloseCheck = task
        mainHandler.postDelayed(task, 700L)
    }

    private fun cancelPendingBrowserCloseCheck() {
        pendingBrowserCloseCheck?.let { mainHandler.removeCallbacks(it) }
        pendingBrowserCloseCheck = null
    }

    private fun triggerPostBrowserCheckInNow() {
        val shouldOpenCheckIn = activeFlaggedBrowserPkg.isNotBlank() || watchPassUntilMs > 0L
        resetLocalGateState(clearWatchPass = true)
        overlayBlocker?.dismiss()
        StopAlertNotifier.cancelOngoingGateNotification(this)
        ProtectionMonitor.onBlockedContextClosed()
        if (!shouldOpenCheckIn) return

        serviceScope.launch {
            val prefs = runCatching { localPrefsStore?.prefsFlow?.first() }.getOrNull()
            localPrefsStore?.markPendingCheckInAfterClose()
            StopAlertNotifier.postCheckInAfterCloseNotification(
                context = this@EmberBlockerAccessibilityService,
                streakDays = prefs?.cachedStreakDays ?: 0L
            )
            mainHandler.post {
                launchGateRoute("check_in")
            }
        }
    }

    private fun resetLocalGateState(clearWatchPass: Boolean) {
        blockedStartedMs = 0L
        lastGateLaunchMs = 0L
        topReminderSnoozeUntilMs = 0L
        lastAlertWasAdult = false
        consecutiveCleanScans = 0
        activeFlaggedBrowserPkg = ""
        if (clearWatchPass) {
            watchPassUntilMs = 0L
        }
    }

    private fun showTopStreakReminderIfAllowed() {
        if (overlayBlocker == null) return
        serviceScope.launch {
            val prefs = runCatching { localPrefsStore?.prefsFlow?.first() }.getOrNull()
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
                    handleCloseIncognitoFromOverlay()
                },
                onDismissTemporarily = {
                    topReminderSnoozeUntilMs = System.currentTimeMillis() + 30_000L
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
        cancelPendingBrowserCloseCheck()
        resetLocalGateState(clearWatchPass = false)
        overlayBlocker?.dismiss()
    }

    override fun onDestroy() {
        super.onDestroy()
        cancelPendingBrowserCloseCheck()
        mainHandler.removeCallbacksAndMessages(null)
        overlayBlocker?.dismiss()
        serviceScope.cancel()
    }

    private data class ScanCue(
        val isIncognito: Boolean,
        val isAdultSite: Boolean,
        val hasVideoPlayback: Boolean
    )

    private fun scanActiveBrowserWindows(targetPkg: String): ScanCue {
        var isIncognito = false
        var isAdult = false
        var hasVideo = false

        val roots = mutableListOf<AccessibilityNodeInfo>()
        rootInActiveWindow?.let { r ->
            if (r.packageName?.toString() == targetPkg) {
                roots.add(r)
            }
        }

        for (root in roots) {
            val cue = scanTreeForActiveIncognitoOrAdult(root)
            if (cue.isIncognito) isIncognito = true
            if (cue.isAdultSite) isAdult = true
            if (cue.hasVideoPlayback) hasVideo = true
            if (isIncognito && isAdult) break
        }
        return ScanCue(isIncognito, isAdult, hasVideo)
    }

    private fun isIgnoredTransientPackage(pkg: String): Boolean {
        val lower = pkg.lowercase()
        return lower == "com.android.systemui" ||
            lower.contains("inputmethod") ||
            lower.contains("keyboard") ||
            lower.contains("gboard") ||
            lower.contains("honeyboard") ||
            lower.contains("swiftkey") ||
            lower.contains("permissioncontroller")
    }

    private fun isBrowserPackage(pkg: String): Boolean {
        val lower = pkg.lowercase()
        return lower.contains("chrome") ||
            lower.contains("brave") ||
            lower.contains("firefox") ||
            lower.contains("fenix") ||
            lower.contains("opera") ||
            lower.contains("edge") ||
            lower.contains("emmx") ||
            lower.contains("duckduckgo") ||
            lower.contains("sbrowser") ||
            lower.contains("browser") ||
            lower.contains("kiwi") ||
            lower.contains("vivaldi") ||
            lower.contains("bromite") ||
            lower.contains("yandex") ||
            lower.contains("mark.via") ||
            lower.contains("uc.browser") ||
            lower.contains("ucmobile")
    }

    private fun scanTreeForActiveIncognitoOrAdult(
        node: AccessibilityNodeInfo,
        depth: Int = 0,
        insideChromeOrSwitcher: Boolean = false
    ): ScanCue {
        if (depth > 14 || !node.isVisibleToUser) {
            return ScanCue(isIncognito = false, isAdultSite = false, hasVideoPlayback = false)
        }
        var isIncognito = false
        var isAdultSite = false
        var hasVideo = false

        val text = node.text?.toString()?.lowercase()?.trim() ?: ""
        val desc = node.contentDescription?.toString()?.lowercase()?.trim() ?: ""
        val viewId = node.viewIdResourceName?.lowercase() ?: ""
        val combinedLabel = "$text $desc"

        val inSwitcherNow = insideChromeOrSwitcher ||
            TAB_SWITCHER_OR_CHROME_IDS.any { viewId.contains(it) }

        // Only detect genuine active incognito/private windows — NEVER normal-tab menus, icons, or tab switcher pills
        val isMenuOrToggleButton =
            inSwitcherNow ||
                INCOGNITO_FALSE_POSITIVE_PHRASES.any { combinedLabel.contains(it) } ||
                INCOGNITO_FALSE_POSITIVE_IDS.any { viewId.contains(it) } ||
                node.isCheckable ||
                ((node.isClickable || node.isLongClickable) && !ACTIVE_INCOGNITO_BANNER_ONLY.any { combinedLabel.contains(it) })

        if (!isMenuOrToggleButton) {
            if (
                ACTIVE_INCOGNITO_PHRASES.any { combinedLabel.contains(it) } ||
                ACTIVE_INCOGNITO_VIEW_IDS.any { viewId.endsWith(it) || viewId.contains(":id/$it") }
            ) {
                isIncognito = true
            }
        }

        // Strict adult URL check: ONLY inspect address/URL bar text & contentDescription (never webpage body or hints)
        val isAddressBar = URL_BAR_VIEW_IDS.any { viewId.contains(it) }
        if (isAddressBar) {
            if (text.isNotBlank() && isAdultUrlOrQuery(text)) {
                isAdultSite = true
            } else if (desc.isNotBlank() && isAdultUrlOrQuery(desc)) {
                isAdultSite = true
            }
        }

        if (
            viewId.contains("media_controls") ||
            viewId.contains("player_control") ||
            viewId.contains("exo_play") ||
            viewId.contains("exo_pause") ||
            desc.contains("pause video") ||
            desc.contains("exit fullscreen")
        ) {
            hasVideo = true
        }

        val count = node.childCount
        for (i in 0 until count) {
            val child = node.getChild(i) ?: continue
            val childCue = scanTreeForActiveIncognitoOrAdult(child, depth + 1, inSwitcherNow)
            if (childCue.isIncognito) isIncognito = true
            if (childCue.isAdultSite) isAdultSite = true
            if (childCue.hasVideoPlayback) hasVideo = true
            if (isIncognito && isAdultSite && hasVideo) break
        }
        return ScanCue(isIncognito, isAdultSite, hasVideo)
    }

    private fun launchGateRoute(route: String) {
        try {
            val intent = Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
                putExtra(EXTRA_GATE_ROUTE, route)
            }
            startActivity(intent)
        } catch (_: Throwable) {
            // Android 10-15 background activity launch restriction; notification already posted
        }
    }

    companion object {
        const val EXTRA_GATE_ROUTE = "ember_gate_route"
        private const val WATCH_PASS_DURATION_MS = 15 * 60_000L

        private val TAB_SWITCHER_OR_CHROME_IDS = listOf(
            "tab_switcher",
            "tab_strip",
            "tab_list",
            "hub_pane_host",
            "grid_tab_switcher",
            "toolbar_buttons",
            "menu_button",
            "overflow",
            "incognito_toggle",
            "tab_group"
        )

        private val INCOGNITO_FALSE_POSITIVE_PHRASES = listOf(
            "new incognito",
            "open incognito",
            "open in incognito",
            "switch to incognito",
            "new private tab",
            "new private window",
            "open in private",
            "new secret",
            "turn on secret",
            "leave incognito",
            "exit incognito",
            "incognito tabs",
            "close all incognito",
            "normal tabs",
            "standard tabs"
        )

        private val INCOGNITO_FALSE_POSITIVE_IDS = listOf(
            "incognito_toggle",
            "incognito_switch",
            "incognito_menu",
            "new_incognito",
            "promo",
            "option",
            "tab_switcher_incognito",
            "toggle_button",
            "optional_toolbar_button"
        )

        private val ACTIVE_INCOGNITO_BANNER_ONLY = listOf(
            "you've gone incognito",
            "you’ve gone incognito",
            "you are incognito",
            "private browsing is on",
            "you're browsing inprivate",
            "you’re browsing inprivate",
            "secret mode is turned on"
        )

        private val ACTIVE_INCOGNITO_PHRASES = ACTIVE_INCOGNITO_BANNER_ONLY

        private val ACTIVE_INCOGNITO_VIEW_IDS = listOf(
            "incognito_ntp",
            "incognito_indicator",
            "private_browsing_indicator",
            "secret_mode_indicator",
            "inprivate_indicator"
        )

        private val URL_BAR_VIEW_IDS = listOf(
            "url_bar",
            "url_field",
            "url_text",
            "toolbar_url",
            "location_bar",
            "location_bar_edit_text",
            "address_bar",
            "addressbar",
            "omnibox",
            "omnibartextinput",
            "mozac_browser_toolbar_url_view",
            "mozac_browser_toolbar_origin_view",
            "search_box_text"
        )

        private val RECOVERY_ALLOW_PHRASES = listOf(
            "quit porn",
            "stop porn",
            "stop watching porn",
            "porn addiction",
            "quit fap",
            "nofap",
            "recover from",
            "how to quit",
            "how to stop"
        )

        private val ADULT_DOMAIN_REGEX = Regex(
            """\b(pornhub|xvideos|xnxx|redtube|youporn|xhamster|spankbang|eporner|porntrex|tnaflix|tube8|txxx|hqporner|beeg|chaturbate|stripchat|bongacams|cam4|camsoda|myfreecams|livejasmin|onlyfans|fansly|manyvids|pornpics|brazzers|bangbros|realitykings|naughtyamerica|blacked|vixen|tushy|deeper|mylf|mofos|fakehub|twistys|teamskeet|rule34|nhentai|hanime|hentaihaven|e-hentai|hitomi|danbooru|gelbooru|e621|fapello|coomer|erome|motherless|heavy-r|efukt|youjizz|jizzbunker|thumbzilla|gotporn|slutload|drtuber|pornmd|missav|jable|javhd|redgifs|xbooru|sankakucomplex|pornhd|porn300|4tube|sexvid|cliphunter|faphouse|camwhores|daftsex|upornia|hclips|zbporn|nuvid|sunporno|vjav|supjav|javbus|javmost|javlibrary|pornhat|pornone|ixxx|empflix|spankwire|keezmovies|extremetube|xcafe|playboy|hustler|penthouse)\b""",
            RegexOption.IGNORE_CASE
        )

        private val ADULT_DOMAIN_PATTERN_REGEX = Regex(
            """\b(porn|xxx|hentai|nsfw|sex|cams|adult|escort|nude|nudes|ok\.xxx)\.(com|net|org|tv|io|xxx|me|cc|to|co|tube|site|vip|pro|live|club|info|xyz|adult|sex|porn)\b|\b(r/(nsfw|gonewild|hentai|rule34|porn|realgirls|ecchi|boobs|ass|cumsluts))\b|\b(ok\.xxx|sex\.com)\b|https?://[^\s/]*(porn|xxx|hentai|xvideo|xnxx|xhamster)""",
            RegexOption.IGNORE_CASE
        )

        internal fun isAdultUrlOrQuery(raw: String): Boolean {
            val lower = raw.lowercase().trim()
            if (lower.isEmpty()) return false
            if (RECOVERY_ALLOW_PHRASES.any { lower.contains(it) }) return false
            return ADULT_DOMAIN_REGEX.containsMatchIn(lower) ||
                ADULT_DOMAIN_PATTERN_REGEX.containsMatchIn(lower)
        }
    }
}
