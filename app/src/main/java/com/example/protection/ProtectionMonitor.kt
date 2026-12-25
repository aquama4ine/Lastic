package com.example.protection

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Context
import android.os.PowerManager
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class ProtectionState(
    /** True when the AccessibilityService is actively bound and receiving events right now. */
    val accessibilityEnabled: Boolean = false,
    /** True when the user has already toggled Lastic ON in Android Accessibility Settings. */
    val accessibilitySettingEnabled: Boolean = false,
    /** True when permission IS enabled in Settings, but Android killed/stopped the service ("stopped working"). */
    val serviceMalfunctioning: Boolean = false,
    /** True when Battery Optimization is disabled/unrestricted for Lastic. */
    val batteryUnrestricted: Boolean = false,
    val overlayGranted: Boolean = false,
    val practiceMonitorActive: Boolean = false,
    val blockedContextActive: Boolean = false,
    val blockedOpenedInSession: Boolean = false,
    val declinedAllDistractions: Boolean = false,
    val declineTimestampMs: Long = 0L,
    val blockedSecondsAfterDecline: Long = 0L,
    val lagModeActive: Boolean = false,
    val lagTapProgress: Int = 0,
    val watchPassUntilMs: Long = 0L,
    val pendingGateRoute: String? = null
) {
    /** True when either real Android AccessibilityService is active OR user explicitly started a local gate simulation. */
    val canObserveBehavior: Boolean
        get() = accessibilityEnabled || practiceMonitorActive
}

object ProtectionMonitor {
    private const val BLOCKER_CLASS_SIMPLE = "EmberBlockerAccessibilityService"
    private const val BLOCKER_CLASS_FQN = "com.example.protection.EmberBlockerAccessibilityService"

    private val _state = MutableStateFlow(ProtectionState())
    val state: StateFlow<ProtectionState> = _state.asStateFlow()

    /**
     * Pure parser for Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES (colon-separated components).
     * Handles both full ("pkg/com.example.protection.EmberBlockerAccessibilityService")
     * and short ("pkg/.protection.EmberBlockerAccessibilityService") formats safely.
     */
    internal fun containsBlockerComponent(enabledServicesValue: String?, packageName: String): Boolean {
        if (enabledServicesValue.isNullOrBlank() || packageName.isBlank()) return false
        return enabledServicesValue
            .split(':')
            .asSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .any { entry ->
                val slashIdx = entry.indexOf('/')
                if (slashIdx <= 0 || slashIdx >= entry.lastIndex) return@any false
                val pkg = entry.substring(0, slashIdx)
                val cls = entry.substring(slashIdx + 1)
                pkg == packageName && (
                    cls == BLOCKER_CLASS_FQN ||
                        cls.endsWith(".$BLOCKER_CLASS_SIMPLE") ||
                        cls == BLOCKER_CLASS_SIMPLE
                    )
            }
    }

    fun refreshPermissions(context: Context) {
        val pkg = context.packageName
        val serviceInActiveList = runCatching {
            val am = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
            val enabledServices = am?.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
                ?: emptyList()
            enabledServices.any {
                it.resolveInfo?.serviceInfo?.packageName == pkg &&
                    it.resolveInfo?.serviceInfo?.name?.contains(BLOCKER_CLASS_SIMPLE) == true
            }
        }.getOrDefault(false)

        val settingEnabled = runCatching {
            val raw = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            )
            containsBlockerComponent(raw, pkg)
        }.getOrDefault(serviceInActiveList)

        val isConnectedNow = EmberBlockerAccessibilityService.isServiceConnected
        val isActuallyRunning = isConnectedNow || (serviceInActiveList && settingEnabled)
        val malfunctioning = settingEnabled && !isActuallyRunning

        val ignoringBatteryOpt = runCatching {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            pm?.isIgnoringBatteryOptimizations(pkg) == true
        }.getOrDefault(false)

        _state.update {
            it.copy(
                accessibilityEnabled = isActuallyRunning,
                accessibilitySettingEnabled = settingEnabled || serviceInActiveList,
                serviceMalfunctioning = malfunctioning,
                batteryUnrestricted = ignoringBatteryOpt,
                overlayGranted = isActuallyRunning
            )
        }
    }

    fun onBlockedContextDetected(routeToOpen: String? = null) {
        _state.update {
            it.copy(
                blockedContextActive = true,
                blockedOpenedInSession = true,
                pendingGateRoute = routeToOpen ?: it.pendingGateRoute
            )
        }
    }

    fun onBlockedContextClosed() {
        val now = System.currentTimeMillis()
        _state.update { s ->
            val extraSeconds = if (s.declinedAllDistractions && s.declineTimestampMs > 0L) {
                ((now - s.declineTimestampMs) / 1000L).coerceAtLeast(s.blockedSecondsAfterDecline)
            } else s.blockedSecondsAfterDecline
            s.copy(
                blockedContextActive = false,
                lagModeActive = false,
                lagTapProgress = 0,
                blockedSecondsAfterDecline = extraSeconds
            )
        }
    }

    fun onDeclinedAllDistractions(simulatedElapsedSeconds: Long = 0L) {
        val now = System.currentTimeMillis()
        _state.update {
            it.copy(
                blockedOpenedInSession = true,
                blockedContextActive = true,
                declinedAllDistractions = true,
                declineTimestampMs = now - (simulatedElapsedSeconds * 1000L),
                blockedSecondsAfterDecline = simulatedElapsedSeconds.coerceAtLeast(it.blockedSecondsAfterDecline)
            )
        }
    }

    fun tickBlockedSecondsIfActive() {
        val s = _state.value
        if (s.blockedContextActive && s.declinedAllDistractions && s.declineTimestampMs > 0L) {
            val elapsed = ((System.currentTimeMillis() - s.declineTimestampMs) / 1000L).coerceAtLeast(0L)
            _state.update { it.copy(blockedSecondsAfterDecline = elapsed) }
        }
    }

    fun setPracticeMonitor(enabled: Boolean) {
        _state.update { it.copy(practiceMonitorActive = enabled) }
    }

    fun activateLagMode() {
        _state.update { it.copy(lagModeActive = true, lagTapProgress = 0) }
    }

    fun tapTurnOffLagMode(): Boolean {
        val next = (_state.value.lagTapProgress + 1).coerceAtMost(5)
        val finished = next >= 5
        _state.update {
            it.copy(
                lagTapProgress = next,
                lagModeActive = !finished
            )
        }
        return finished
    }

    fun consumePendingGateRoute() {
        _state.update { it.copy(pendingGateRoute = null) }
    }

    fun currentBlockedSecondsAfterDecline(): Long {
        val s = _state.value
        if (s.blockedContextActive && s.declinedAllDistractions && s.declineTimestampMs > 0L) {
            return ((System.currentTimeMillis() - s.declineTimestampMs) / 1000L)
                .coerceAtLeast(s.blockedSecondsAfterDecline)
        }
        return s.blockedSecondsAfterDecline
    }

    fun setWatchPassUntil(untilMs: Long) {
        _state.update { it.copy(watchPassUntilMs = untilMs) }
    }

    fun syncFromPrefs(
        blockedOpened: Boolean,
        declinedAll: Boolean,
        declineStartMs: Long,
        watchPassUntilMs: Long
    ) {
        val now = System.currentTimeMillis()
        _state.update { s ->
            val persistedElapsed = if (declinedAll && declineStartMs > 0L) {
                ((now - declineStartMs) / 1000L).coerceAtLeast(0L)
            } else {
                0L
            }
            s.copy(
                blockedOpenedInSession = s.blockedOpenedInSession || blockedOpened,
                declinedAllDistractions = s.declinedAllDistractions || declinedAll,
                declineTimestampMs = if (s.declineTimestampMs > 0L) s.declineTimestampMs else declineStartMs,
                blockedSecondsAfterDecline = maxOf(s.blockedSecondsAfterDecline, persistedElapsed),
                watchPassUntilMs = maxOf(s.watchPassUntilMs, watchPassUntilMs)
            )
        }
    }

    fun resetSessionEvidence() {
        _state.update {
            it.copy(
                practiceMonitorActive = false,
                blockedContextActive = false,
                blockedOpenedInSession = false,
                declinedAllDistractions = false,
                declineTimestampMs = 0L,
                blockedSecondsAfterDecline = 0L,
                lagModeActive = false,
                lagTapProgress = 0,
                watchPassUntilMs = 0L,
                pendingGateRoute = null
            )
        }
    }
}
