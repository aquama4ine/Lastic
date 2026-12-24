package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.currency.CurrencyCatalog
import com.example.data.model.AppLogoStyle
import com.example.data.model.AppThemeStyle
import com.example.data.model.CoinPack
import com.example.data.model.CustomLogoSpec
import com.example.data.model.CustomMascotSpec
import com.example.data.model.CustomThemeSpec
import com.example.data.model.MascotStyle
import com.example.data.model.MealLog
import com.example.data.model.UrgeSession
import com.example.data.model.UserProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.util.UUID

private val Context.emberDataStore by preferencesDataStore(name = "ember_local_prefs")

data class LocalSecurityPrefs(
    val pinHash: String = "",
    val wrongPinAttempts: Int = 0,
    val cooldownUntilMs: Long = 0L,
    val activeUrgeStartedAtMs: Long = 0L,
    val activeUrgeTile: String = "none",
    val activeUrgeFinishedActivity: Boolean = false,
    val delaySeconds: Int = 360,
    val neutralNotifications: Boolean = true,
    val freeReminderDismissedAtMs: Long = 0L,
    val strictMathGuard: Boolean = false,
    val permissionWizardDismissed: Boolean = false,
    val activeMascotKey: String = MascotStyle.HOLLOW_BUG.key,
    val unlockedMascots: Set<String> = MascotStyle.entries.filter { it.isFree }.map { it.key }.toSet(),
    val activeThemeKey: String = AppThemeStyle.HOLLOW_HALLOWNEST.key,
    val unlockedThemes: Set<String> = AppThemeStyle.entries.filter { it.isFree }.map { it.key }.toSet(),
    val activeLogoKey: String = AppLogoStyle.HOLLOW_CREST.key,
    val unlockedLogos: Set<String> = AppLogoStyle.entries.filter { it.isFree }.map { it.key }.toSet(),
    val customMascotEncoded: String = "",
    val customThemeEncoded: String = "",
    val customLogoEncoded: String = "",
    val unlockedCustomParts: Set<String> = emptySet(),
    val galleryMascotPath: String = "",
    val galleryMascotRevision: Int = 0,
    val galleryLogoPath: String = "",
    val galleryLogoRevision: Int = 0,
    val lasticCoins: Int = 100,
    val lastDailyBonusDate: String = "",
    val dailyBonusStreak: Int = 0,
    val adWatchProgressJson: String = "{}",
    val adsWatchedTotal: Int = 0,
    val arcadeBestBlitz: Int = 0,
    val arcadeBestStroop: Int = 0,
    val arcadeBestSchulteMs: Int = 0,
    val arcadeBestMemoryMoves: Int = 0,
    val arcadeBestRhythm: Int = 0,
    val arcadeBestWordleWins: Int = 0,
    val arcadeBestBlockBlast: Int = 0,
    val arcadeGamesPlayed: Int = 0,
    val arcadePlayDate: String = "",
    val arcadePlaysToday: Int = 0,
    val arcadeBonusPlaysToday: Int = 0,
    val activeLocalUsername: String = "",
    val pendingMigrationLocalUsername: String = "",
    val localAccountsJson: String = "{}",
    val cachedStreakDays: Long = 0L,
    val blockedSessionOpened: Boolean = false,
    val blockedDeclinedAll: Boolean = false,
    val blockedDeclineStartMs: Long = 0L,
    val blockedWatchPassUntilMs: Long = 0L,
    val pendingCheckInAfterClose: Boolean = false,
    val activeFlaggedBrowserPkg: String = "",
    val bgmEnabled: Boolean = true,
    val bgmVolume: Float = 0.30f,
    val audioSilentDefaultFixed: Boolean = false,
    val streakStartMsByUserJson: String = "{}",
    val currencyOverride: String = CurrencyCatalog.AUTO_CODE,
    val currencyRatesJson: String = "{}",
    val currencyRatesFetchedMs: Long = 0L
) {
    val activeMascot: MascotStyle get() = MascotStyle.fromKey(activeMascotKey)
    val activeTheme: AppThemeStyle get() = AppThemeStyle.fromKey(activeThemeKey)
    val activeLogo: AppLogoStyle get() = AppLogoStyle.fromKey(activeLogoKey)
    val customMascotSpec: CustomMascotSpec get() = CustomMascotSpec.decode(customMascotEncoded)
    val customThemeSpec: CustomThemeSpec get() = CustomThemeSpec.decode(customThemeEncoded)
    val customLogoSpec: CustomLogoSpec get() = CustomLogoSpec.decode(customLogoEncoded)

    fun isCustomPartUnlocked(partKey: String, isFree: Boolean): Boolean =
        isFree || partKey in unlockedCustomParts

    fun effectivePlaysToday(today: String): Int =
        if (arcadePlayDate == today) arcadePlaysToday else 0

    fun effectiveBonusPlaysToday(today: String): Int =
        if (arcadePlayDate == today) arcadeBonusPlaysToday else 0

    fun remainingArcadePlays(today: String, isPro: Boolean): Int {
        if (isPro) return Int.MAX_VALUE
        val cap = FREE_DAILY_GAMES + effectiveBonusPlaysToday(today)
        return (cap - effectivePlaysToday(today)).coerceAtLeast(0)
    }

    fun adProgressFor(category: String, key: String): Int {
        return try {
            val obj = JSONObject(adWatchProgressJson)
            obj.optInt("$category:$key", 0).coerceAtLeast(0)
        } catch (_: Exception) {
            0
        }
    }

    fun streakStartMsFor(userId: String): Long {
        if (userId.isBlank()) return 0L
        return try {
            JSONObject(streakStartMsByUserJson).optLong(userId, 0L).coerceAtLeast(0L)
        } catch (_: Exception) {
            0L
        }
    }

    companion object {
        const val FREE_DAILY_GAMES = 5
        const val AD_EXTRA_GAMES = 3
        const val DAILY_FREE_COINS_MIN = 50
        const val DAILY_FREE_COINS_MAX = 100

        /** Daily free coin reward strictly between 50 and 100 every single day. */
        fun dailyFreeCoinsForDay(streakDay: Int): Int = when (((streakDay - 1).coerceAtLeast(0) % 7) + 1) {
            1 -> 50
            2 -> 60
            3 -> 70
            4 -> 80
            5 -> 85
            6 -> 90
            else -> 100
        }
    }
}

data class LocalMigrationSnapshot(
    val profile: UserProfile?,
    val urges: List<UrgeSession>,
    val meals: List<MealLog>
)

class LocalPrefsStore(private val context: Context) {

    private object Keys {
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val WRONG_PIN_ATTEMPTS = intPreferencesKey("wrong_pin_attempts")
        val COOLDOWN_UNTIL_MS = longPreferencesKey("cooldown_until_ms")
        val ACTIVE_URGE_START_MS = longPreferencesKey("active_urge_start_ms")
        val ACTIVE_URGE_TILE = stringPreferencesKey("active_urge_tile")
        val ACTIVE_URGE_FINISHED = booleanPreferencesKey("active_urge_finished")
        val DELAY_SECONDS = intPreferencesKey("delay_seconds")
        val NEUTRAL_NOTIFS = booleanPreferencesKey("neutral_notifs")
        val FREE_REMINDER_AT = longPreferencesKey("free_reminder_at")
        val STRICT_MATH_GUARD = booleanPreferencesKey("strict_math_guard")
        val PERMISSION_WIZARD_DISMISSED = booleanPreferencesKey("permission_wizard_dismissed")
        val ACTIVE_MASCOT = stringPreferencesKey("active_mascot")
        val UNLOCKED_MASCOTS = stringSetPreferencesKey("unlocked_mascots")
        val ACTIVE_THEME = stringPreferencesKey("active_theme")
        val UNLOCKED_THEMES = stringSetPreferencesKey("unlocked_themes")
        val ACTIVE_LOGO = stringPreferencesKey("active_logo")
        val UNLOCKED_LOGOS = stringSetPreferencesKey("unlocked_logos")
        val CUSTOM_MASCOT_SPEC = stringPreferencesKey("custom_mascot_spec")
        val CUSTOM_THEME_SPEC = stringPreferencesKey("custom_theme_spec")
        val CUSTOM_LOGO_SPEC = stringPreferencesKey("custom_logo_spec")
        val UNLOCKED_CUSTOM_PARTS = stringSetPreferencesKey("unlocked_custom_parts")
        val GALLERY_MASCOT_PATH = stringPreferencesKey("gallery_mascot_path")
        val GALLERY_MASCOT_REV = intPreferencesKey("gallery_mascot_rev")
        val GALLERY_LOGO_PATH = stringPreferencesKey("gallery_logo_path")
        val GALLERY_LOGO_REV = intPreferencesKey("gallery_logo_rev")
        val LASTIC_COINS = intPreferencesKey("lastic_coins")
        val LAST_DAILY_BONUS_DATE = stringPreferencesKey("last_daily_bonus_date")
        val DAILY_BONUS_STREAK = intPreferencesKey("daily_bonus_streak")
        val AD_WATCH_PROGRESS_JSON = stringPreferencesKey("ad_watch_progress_json")
        val ADS_WATCHED_TOTAL = intPreferencesKey("ads_watched_total")
        val ARCADE_BEST_BLITZ = intPreferencesKey("arcade_best_blitz")
        val ARCADE_BEST_STROOP = intPreferencesKey("arcade_best_stroop")
        val ARCADE_BEST_SCHULTE_MS = intPreferencesKey("arcade_best_schulte_ms")
        val ARCADE_BEST_MEMORY_MOVES = intPreferencesKey("arcade_best_memory_moves")
        val ARCADE_BEST_RHYTHM = intPreferencesKey("arcade_best_rhythm")
        val ARCADE_BEST_WORDLE = intPreferencesKey("arcade_best_wordle")
        val ARCADE_BEST_BLOCKBLAST = intPreferencesKey("arcade_best_blockblast")
        val ARCADE_GAMES_PLAYED = intPreferencesKey("arcade_games_played")
        val ARCADE_PLAY_DATE = stringPreferencesKey("arcade_play_date")
        val ARCADE_PLAYS_TODAY = intPreferencesKey("arcade_plays_today")
        val ARCADE_BONUS_PLAYS_TODAY = intPreferencesKey("arcade_bonus_plays_today")
        val ACTIVE_LOCAL_USERNAME = stringPreferencesKey("active_local_username")
        val PENDING_MIGRATION_LOCAL_USERNAME = stringPreferencesKey("pending_migration_local_username")
        val LOCAL_ACCOUNTS_JSON = stringPreferencesKey("local_accounts_json")
        val CACHED_STREAK_DAYS = longPreferencesKey("cached_streak_days")
        val BLOCKED_SESSION_OPENED = booleanPreferencesKey("blocked_session_opened")
        val BLOCKED_DECLINED_ALL = booleanPreferencesKey("blocked_declined_all")
        val BLOCKED_DECLINE_START_MS = longPreferencesKey("blocked_decline_start_ms")
        val BLOCKED_WATCH_PASS_UNTIL_MS = longPreferencesKey("blocked_watch_pass_until_ms")
        val PENDING_CHECK_IN_AFTER_CLOSE = booleanPreferencesKey("pending_check_in_after_close")
        val ACTIVE_FLAGGED_BROWSER_PKG = stringPreferencesKey("active_flagged_browser_pkg")
        val BGM_ENABLED = booleanPreferencesKey("bgm_enabled")
        val BGM_VOLUME = floatPreferencesKey("bgm_volume")
        val AUDIO_SILENT_DEFAULT_FIXED = booleanPreferencesKey("audio_silent_default_fixed")
        val STREAK_START_MS_BY_USER_JSON = stringPreferencesKey("streak_start_ms_by_user_json")
        val CURRENCY_OVERRIDE = stringPreferencesKey("currency_override")
        val CURRENCY_RATES_JSON = stringPreferencesKey("currency_rates_json")
        val CURRENCY_RATES_FETCHED_MS = longPreferencesKey("currency_rates_fetched_ms")
    }

    private val defaultFreeMascots = MascotStyle.entries.filter { it.isFree }.map { it.key }.toSet()
    private val defaultFreeThemes = AppThemeStyle.entries.filter { it.isFree }.map { it.key }.toSet()
    private val defaultFreeLogos = AppLogoStyle.entries.filter { it.isFree }.map { it.key }.toSet()

    val prefsFlow: Flow<LocalSecurityPrefs> = context.emberDataStore.data.map { p ->
        LocalSecurityPrefs(
            pinHash = p[Keys.PIN_HASH] ?: "",
            wrongPinAttempts = p[Keys.WRONG_PIN_ATTEMPTS] ?: 0,
            cooldownUntilMs = p[Keys.COOLDOWN_UNTIL_MS] ?: 0L,
            activeUrgeStartedAtMs = p[Keys.ACTIVE_URGE_START_MS] ?: 0L,
            activeUrgeTile = p[Keys.ACTIVE_URGE_TILE] ?: "none",
            activeUrgeFinishedActivity = p[Keys.ACTIVE_URGE_FINISHED] ?: false,
            delaySeconds = (p[Keys.DELAY_SECONDS] ?: 360).coerceIn(360, 600),
            neutralNotifications = p[Keys.NEUTRAL_NOTIFS] ?: true,
            freeReminderDismissedAtMs = p[Keys.FREE_REMINDER_AT] ?: 0L,
            strictMathGuard = p[Keys.STRICT_MATH_GUARD] ?: false,
            permissionWizardDismissed = p[Keys.PERMISSION_WIZARD_DISMISSED] ?: false,
            activeMascotKey = p[Keys.ACTIVE_MASCOT] ?: MascotStyle.HOLLOW_BUG.key,
            unlockedMascots = (p[Keys.UNLOCKED_MASCOTS] ?: emptySet()) + defaultFreeMascots,
            activeThemeKey = p[Keys.ACTIVE_THEME] ?: AppThemeStyle.HOLLOW_HALLOWNEST.key,
            unlockedThemes = (p[Keys.UNLOCKED_THEMES] ?: emptySet()) + defaultFreeThemes,
            activeLogoKey = p[Keys.ACTIVE_LOGO] ?: AppLogoStyle.HOLLOW_CREST.key,
            unlockedLogos = (p[Keys.UNLOCKED_LOGOS] ?: emptySet()) + defaultFreeLogos,
            customMascotEncoded = p[Keys.CUSTOM_MASCOT_SPEC] ?: "",
            customThemeEncoded = p[Keys.CUSTOM_THEME_SPEC] ?: "",
            customLogoEncoded = p[Keys.CUSTOM_LOGO_SPEC] ?: "",
            unlockedCustomParts = p[Keys.UNLOCKED_CUSTOM_PARTS] ?: emptySet(),
            galleryMascotPath = p[Keys.GALLERY_MASCOT_PATH] ?: "",
            galleryMascotRevision = p[Keys.GALLERY_MASCOT_REV] ?: 0,
            galleryLogoPath = p[Keys.GALLERY_LOGO_PATH] ?: "",
            galleryLogoRevision = p[Keys.GALLERY_LOGO_REV] ?: 0,
            lasticCoins = p[Keys.LASTIC_COINS] ?: 100,
            lastDailyBonusDate = p[Keys.LAST_DAILY_BONUS_DATE] ?: "",
            dailyBonusStreak = p[Keys.DAILY_BONUS_STREAK] ?: 0,
            adWatchProgressJson = p[Keys.AD_WATCH_PROGRESS_JSON] ?: "{}",
            adsWatchedTotal = p[Keys.ADS_WATCHED_TOTAL] ?: 0,
            arcadeBestBlitz = p[Keys.ARCADE_BEST_BLITZ] ?: 0,
            arcadeBestStroop = p[Keys.ARCADE_BEST_STROOP] ?: 0,
            arcadeBestSchulteMs = p[Keys.ARCADE_BEST_SCHULTE_MS] ?: 0,
            arcadeBestMemoryMoves = p[Keys.ARCADE_BEST_MEMORY_MOVES] ?: 0,
            arcadeBestRhythm = p[Keys.ARCADE_BEST_RHYTHM] ?: 0,
            arcadeBestWordleWins = p[Keys.ARCADE_BEST_WORDLE] ?: 0,
            arcadeBestBlockBlast = p[Keys.ARCADE_BEST_BLOCKBLAST] ?: 0,
            arcadeGamesPlayed = p[Keys.ARCADE_GAMES_PLAYED] ?: 0,
            arcadePlayDate = p[Keys.ARCADE_PLAY_DATE] ?: "",
            arcadePlaysToday = p[Keys.ARCADE_PLAYS_TODAY] ?: 0,
            arcadeBonusPlaysToday = p[Keys.ARCADE_BONUS_PLAYS_TODAY] ?: 0,
            activeLocalUsername = p[Keys.ACTIVE_LOCAL_USERNAME] ?: "",
            pendingMigrationLocalUsername = p[Keys.PENDING_MIGRATION_LOCAL_USERNAME] ?: "",
            localAccountsJson = p[Keys.LOCAL_ACCOUNTS_JSON] ?: "{}",
            cachedStreakDays = p[Keys.CACHED_STREAK_DAYS] ?: 0L,
            blockedSessionOpened = p[Keys.BLOCKED_SESSION_OPENED] ?: false,
            blockedDeclinedAll = p[Keys.BLOCKED_DECLINED_ALL] ?: false,
            blockedDeclineStartMs = p[Keys.BLOCKED_DECLINE_START_MS] ?: 0L,
            blockedWatchPassUntilMs = p[Keys.BLOCKED_WATCH_PASS_UNTIL_MS] ?: 0L,
            pendingCheckInAfterClose = p[Keys.PENDING_CHECK_IN_AFTER_CLOSE] ?: false,
            activeFlaggedBrowserPkg = p[Keys.ACTIVE_FLAGGED_BROWSER_PKG] ?: "",
            bgmEnabled = p[Keys.BGM_ENABLED] ?: true,
            bgmVolume = (p[Keys.BGM_VOLUME] ?: 0.30f).coerceIn(0f, 1f),
            audioSilentDefaultFixed = p[Keys.AUDIO_SILENT_DEFAULT_FIXED] ?: false,
            streakStartMsByUserJson = p[Keys.STREAK_START_MS_BY_USER_JSON] ?: "{}",
            currencyOverride = p[Keys.CURRENCY_OVERRIDE] ?: CurrencyCatalog.AUTO_CODE,
            currencyRatesJson = p[Keys.CURRENCY_RATES_JSON] ?: "{}",
            currencyRatesFetchedMs = p[Keys.CURRENCY_RATES_FETCHED_MS] ?: 0L
        )
    }

    suspend fun setPin(pin: String?) {
        context.emberDataStore.edit { p ->
            if (pin.isNullOrBlank()) {
                p[Keys.PIN_HASH] = ""
                p[Keys.WRONG_PIN_ATTEMPTS] = 0
                p[Keys.COOLDOWN_UNTIL_MS] = 0L
            } else {
                p[Keys.PIN_HASH] = sha256(pin)
                p[Keys.WRONG_PIN_ATTEMPTS] = 0
                p[Keys.COOLDOWN_UNTIL_MS] = 0L
            }
        }
    }

    suspend fun verifyPin(attempt: String): Boolean {
        val current = prefsFlow.first()
        val now = System.currentTimeMillis()
        if (current.cooldownUntilMs > now) return false
        val matches = current.pinHash.isNotEmpty() && sha256(attempt) == current.pinHash
        context.emberDataStore.edit { p ->
            if (matches) {
                p[Keys.WRONG_PIN_ATTEMPTS] = 0
                p[Keys.COOLDOWN_UNTIL_MS] = 0L
            } else {
                val nextAttempts = (p[Keys.WRONG_PIN_ATTEMPTS] ?: 0) + 1
                p[Keys.WRONG_PIN_ATTEMPTS] = nextAttempts
                if (nextAttempts >= 5) {
                    p[Keys.COOLDOWN_UNTIL_MS] = now + 30_000L
                    p[Keys.WRONG_PIN_ATTEMPTS] = 0
                }
            }
        }
        return matches
    }

    suspend fun saveActiveUrge(startedAtMs: Long, tile: String, finishedActivity: Boolean) {
        context.emberDataStore.edit { p ->
            p[Keys.ACTIVE_URGE_START_MS] = startedAtMs
            p[Keys.ACTIVE_URGE_TILE] = tile
            p[Keys.ACTIVE_URGE_FINISHED] = finishedActivity
        }
    }

    suspend fun clearActiveUrge() {
        context.emberDataStore.edit { p ->
            p[Keys.ACTIVE_URGE_START_MS] = 0L
            p[Keys.ACTIVE_URGE_TILE] = "none"
            p[Keys.ACTIVE_URGE_FINISHED] = false
        }
    }

    suspend fun setDelaySeconds(seconds: Int) {
        context.emberDataStore.edit { p ->
            p[Keys.DELAY_SECONDS] = seconds.coerceIn(360, 600)
        }
    }

    suspend fun setNeutralNotifications(neutral: Boolean) {
        context.emberDataStore.edit { p ->
            p[Keys.NEUTRAL_NOTIFS] = neutral
        }
    }

    suspend fun markFreeReminderTimestamp(ts: Long) {
        context.emberDataStore.edit { p ->
            p[Keys.FREE_REMINDER_AT] = ts
        }
    }

    suspend fun setStrictMathGuard(enabled: Boolean) {
        context.emberDataStore.edit { p ->
            p[Keys.STRICT_MATH_GUARD] = enabled
        }
    }

    suspend fun setPermissionWizardDismissed(dismissed: Boolean) {
        context.emberDataStore.edit { p ->
            p[Keys.PERMISSION_WIZARD_DISMISSED] = dismissed
        }
    }

    suspend fun setCachedStreakDays(days: Long) {
        context.emberDataStore.edit { p ->
            p[Keys.CACHED_STREAK_DAYS] = days.coerceAtLeast(0L)
        }
    }

    suspend fun setBgmEnabled(enabled: Boolean) {
        context.emberDataStore.edit { p ->
            p[Keys.BGM_ENABLED] = enabled
        }
    }

    suspend fun setBgmVolume(volume: Float) {
        context.emberDataStore.edit { p ->
            p[Keys.BGM_VOLUME] = volume.coerceIn(0f, 1f)
        }
    }

    suspend fun markAudioSilentDefaultFixed() {
        context.emberDataStore.edit { p ->
            p[Keys.AUDIO_SILENT_DEFAULT_FIXED] = true
        }
    }

    suspend fun setStreakStartMs(userId: String, epochMs: Long) {
        if (userId.isBlank()) return
        val safeMs = epochMs.coerceAtLeast(0L)
        context.emberDataStore.edit { p ->
            val root = parseAccountsJson(p[Keys.STREAK_START_MS_BY_USER_JSON])
            root.put(userId, safeMs)
            p[Keys.STREAK_START_MS_BY_USER_JSON] = root.toString()
        }
    }

    suspend fun markBlockedSessionDetected(browserPkg: String) {
        context.emberDataStore.edit { p ->
            p[Keys.BLOCKED_SESSION_OPENED] = true
            p[Keys.ACTIVE_FLAGGED_BROWSER_PKG] = browserPkg
        }
    }

    suspend fun grantWatchPassAfterDelay(browserPkg: String, passDurationMs: Long = 15 * 60_000L) {
        val now = System.currentTimeMillis()
        context.emberDataStore.edit { p ->
            p[Keys.BLOCKED_SESSION_OPENED] = true
            p[Keys.BLOCKED_DECLINED_ALL] = true
            p[Keys.BLOCKED_DECLINE_START_MS] = now
            p[Keys.BLOCKED_WATCH_PASS_UNTIL_MS] = now + passDurationMs
            p[Keys.PENDING_CHECK_IN_AFTER_CLOSE] = true
            p[Keys.ACTIVE_FLAGGED_BROWSER_PKG] = browserPkg
        }
    }

    suspend fun markPendingCheckInAfterClose() {
        context.emberDataStore.edit { p ->
            p[Keys.PENDING_CHECK_IN_AFTER_CLOSE] = true
            p[Keys.ACTIVE_FLAGGED_BROWSER_PKG] = ""
        }
    }

    suspend fun clearPendingCheckInFlag() {
        context.emberDataStore.edit { p ->
            p[Keys.PENDING_CHECK_IN_AFTER_CLOSE] = false
        }
    }

    suspend fun clearBlockerSessionEvidence() {
        context.emberDataStore.edit { p ->
            p[Keys.BLOCKED_SESSION_OPENED] = false
            p[Keys.BLOCKED_DECLINED_ALL] = false
            p[Keys.BLOCKED_DECLINE_START_MS] = 0L
            p[Keys.BLOCKED_WATCH_PASS_UNTIL_MS] = 0L
            p[Keys.PENDING_CHECK_IN_AFTER_CLOSE] = false
            p[Keys.ACTIVE_FLAGGED_BROWSER_PKG] = ""
        }
    }

    suspend fun unlockAndEquipMascot(style: MascotStyle) {
        context.emberDataStore.edit { p ->
            p[Keys.UNLOCKED_MASCOTS] = (p[Keys.UNLOCKED_MASCOTS] ?: emptySet()) + defaultFreeMascots + style.key
            p[Keys.ACTIVE_MASCOT] = style.key
        }
    }

    suspend fun unlockAndEquipTheme(style: AppThemeStyle) {
        context.emberDataStore.edit { p ->
            p[Keys.UNLOCKED_THEMES] = (p[Keys.UNLOCKED_THEMES] ?: emptySet()) + defaultFreeThemes + style.key
            p[Keys.ACTIVE_THEME] = style.key
        }
    }

    suspend fun unlockAndEquipLogo(style: AppLogoStyle) {
        context.emberDataStore.edit { p ->
            p[Keys.UNLOCKED_LOGOS] = (p[Keys.UNLOCKED_LOGOS] ?: emptySet()) + defaultFreeLogos + style.key
            p[Keys.ACTIVE_LOGO] = style.key
        }
    }

    suspend fun saveCustomMascot(spec: CustomMascotSpec, equipImmediately: Boolean = true) {
        context.emberDataStore.edit { p ->
            p[Keys.CUSTOM_MASCOT_SPEC] = spec.encode()
            if (equipImmediately) {
                p[Keys.UNLOCKED_MASCOTS] = (p[Keys.UNLOCKED_MASCOTS] ?: emptySet()) + defaultFreeMascots + MascotStyle.CUSTOM_MASCOT.key
                p[Keys.ACTIVE_MASCOT] = MascotStyle.CUSTOM_MASCOT.key
            }
        }
    }

    suspend fun saveCustomTheme(spec: CustomThemeSpec, equipImmediately: Boolean = true) {
        context.emberDataStore.edit { p ->
            p[Keys.CUSTOM_THEME_SPEC] = spec.encode()
            if (equipImmediately) {
                p[Keys.UNLOCKED_THEMES] = (p[Keys.UNLOCKED_THEMES] ?: emptySet()) + defaultFreeThemes + AppThemeStyle.CUSTOM_THEME.key
                p[Keys.ACTIVE_THEME] = AppThemeStyle.CUSTOM_THEME.key
            }
        }
    }

    suspend fun saveCustomLogo(spec: CustomLogoSpec, equipImmediately: Boolean = true) {
        context.emberDataStore.edit { p ->
            p[Keys.CUSTOM_LOGO_SPEC] = spec.encode()
            if (equipImmediately) {
                p[Keys.UNLOCKED_LOGOS] = (p[Keys.UNLOCKED_LOGOS] ?: emptySet()) + defaultFreeLogos + AppLogoStyle.CUSTOM_LOGO.key
                p[Keys.ACTIVE_LOGO] = AppLogoStyle.CUSTOM_LOGO.key
            }
        }
    }

    suspend fun spendCoinsAndUnlockCustomPart(partKey: String, coinCost: Int): Boolean {
        var ok = false
        context.emberDataStore.edit { p ->
            val unlocked = p[Keys.UNLOCKED_CUSTOM_PARTS] ?: emptySet()
            if (partKey in unlocked || coinCost <= 0) {
                p[Keys.UNLOCKED_CUSTOM_PARTS] = unlocked + partKey
                ok = true
                return@edit
            }
            val currentCoins = p[Keys.LASTIC_COINS] ?: 100
            if (currentCoins >= coinCost) {
                p[Keys.LASTIC_COINS] = currentCoins - coinCost
                p[Keys.UNLOCKED_CUSTOM_PARTS] = unlocked + partKey
                ok = true
            }
        }
        return ok
    }

    suspend fun purchaseCoinPack(pack: CoinPack): Int {
        return addCoins(pack.coins)
    }

    suspend fun incrementAdsWatchedTotal(delta: Int = 1) {
        context.emberDataStore.edit { p ->
            p[Keys.ADS_WATCHED_TOTAL] = (p[Keys.ADS_WATCHED_TOTAL] ?: 0) + delta
        }
    }

    suspend fun saveGalleryMascotImage(path: String) {
        context.emberDataStore.edit { p ->
            p[Keys.GALLERY_MASCOT_PATH] = path
            p[Keys.GALLERY_MASCOT_REV] = (p[Keys.GALLERY_MASCOT_REV] ?: 0) + 1
            p[Keys.UNLOCKED_MASCOTS] = (p[Keys.UNLOCKED_MASCOTS] ?: emptySet()) + defaultFreeMascots + MascotStyle.GALLERY_MASCOT.key
            p[Keys.ACTIVE_MASCOT] = MascotStyle.GALLERY_MASCOT.key
        }
    }

    suspend fun saveGalleryLogoImage(path: String) {
        context.emberDataStore.edit { p ->
            p[Keys.GALLERY_LOGO_PATH] = path
            p[Keys.GALLERY_LOGO_REV] = (p[Keys.GALLERY_LOGO_REV] ?: 0) + 1
            p[Keys.UNLOCKED_LOGOS] = (p[Keys.UNLOCKED_LOGOS] ?: emptySet()) + defaultFreeLogos + AppLogoStyle.CUSTOM_GALLERY_LOGO.key
            p[Keys.ACTIVE_LOGO] = AppLogoStyle.CUSTOM_GALLERY_LOGO.key
        }
    }

    // --- Lastic Coins, Daily Gift Chest, Rewarded Ads & Arcade ---

    suspend fun addCoins(delta: Int): Int {
        var nextBalance = 0
        context.emberDataStore.edit { p ->
            val current = p[Keys.LASTIC_COINS] ?: 100
            nextBalance = (current + delta).coerceAtLeast(0)
            p[Keys.LASTIC_COINS] = nextBalance
        }
        return nextBalance
    }

    suspend fun claimDailyBonus(today: String): Pair<Int, Int> {
        var awarded = 0
        var newStreak = 0
        context.emberDataStore.edit { p ->
            val lastDate = p[Keys.LAST_DAILY_BONUS_DATE] ?: ""
            val streak = p[Keys.DAILY_BONUS_STREAK] ?: 0
            if (lastDate == today) {
                awarded = 0
                newStreak = streak
                return@edit
            }
            newStreak = (streak % 7) + 1
            awarded = LocalSecurityPrefs.dailyFreeCoinsForDay(newStreak)
            val currentCoins = p[Keys.LASTIC_COINS] ?: 100
            p[Keys.LASTIC_COINS] = currentCoins + awarded
            p[Keys.LAST_DAILY_BONUS_DATE] = today
            p[Keys.DAILY_BONUS_STREAK] = newStreak
        }
        return awarded to newStreak
    }

    suspend fun spendCoinsAndUnlockMascot(style: MascotStyle): Boolean {
        var ok = false
        context.emberDataStore.edit { p ->
            val currentCoins = p[Keys.LASTIC_COINS] ?: 100
            val cost = style.coinPrice
            if (currentCoins >= cost) {
                p[Keys.LASTIC_COINS] = currentCoins - cost
                p[Keys.UNLOCKED_MASCOTS] = (p[Keys.UNLOCKED_MASCOTS] ?: emptySet()) + defaultFreeMascots + style.key
                p[Keys.ACTIVE_MASCOT] = style.key
                ok = true
            }
        }
        return ok
    }

    suspend fun spendCoinsAndUnlockTheme(style: AppThemeStyle): Boolean {
        var ok = false
        context.emberDataStore.edit { p ->
            val currentCoins = p[Keys.LASTIC_COINS] ?: 100
            val cost = style.coinPrice
            if (currentCoins >= cost) {
                p[Keys.LASTIC_COINS] = currentCoins - cost
                p[Keys.UNLOCKED_THEMES] = (p[Keys.UNLOCKED_THEMES] ?: emptySet()) + defaultFreeThemes + style.key
                p[Keys.ACTIVE_THEME] = style.key
                ok = true
            }
        }
        return ok
    }

    suspend fun spendCoinsAndUnlockLogo(style: AppLogoStyle): Boolean {
        var ok = false
        context.emberDataStore.edit { p ->
            val currentCoins = p[Keys.LASTIC_COINS] ?: 100
            val cost = style.coinPrice
            if (currentCoins >= cost) {
                p[Keys.LASTIC_COINS] = currentCoins - cost
                p[Keys.UNLOCKED_LOGOS] = (p[Keys.UNLOCKED_LOGOS] ?: emptySet()) + defaultFreeLogos + style.key
                p[Keys.ACTIVE_LOGO] = style.key
                ok = true
            }
        }
        return ok
    }

    suspend fun recordWatchedAdForMascot(style: MascotStyle): Pair<Int, Boolean> {
        var nextCount = 0
        var unlockedNow = false
        context.emberDataStore.edit { p ->
            val root = parseAccountsJson(p[Keys.AD_WATCH_PROGRESS_JSON])
            val mapKey = "mascot:${style.key}"
            nextCount = root.optInt(mapKey, 0) + 1
            root.put(mapKey, nextCount)
            p[Keys.AD_WATCH_PROGRESS_JSON] = root.toString()
            p[Keys.ADS_WATCHED_TOTAL] = (p[Keys.ADS_WATCHED_TOTAL] ?: 0) + 1
            if (nextCount >= style.adsRequired) {
                p[Keys.UNLOCKED_MASCOTS] = (p[Keys.UNLOCKED_MASCOTS] ?: emptySet()) + defaultFreeMascots + style.key
                p[Keys.ACTIVE_MASCOT] = style.key
                unlockedNow = true
            }
        }
        return nextCount to unlockedNow
    }

    suspend fun recordWatchedAdForTheme(style: AppThemeStyle): Pair<Int, Boolean> {
        var nextCount = 0
        var unlockedNow = false
        context.emberDataStore.edit { p ->
            val root = parseAccountsJson(p[Keys.AD_WATCH_PROGRESS_JSON])
            val mapKey = "theme:${style.key}"
            nextCount = root.optInt(mapKey, 0) + 1
            root.put(mapKey, nextCount)
            p[Keys.AD_WATCH_PROGRESS_JSON] = root.toString()
            p[Keys.ADS_WATCHED_TOTAL] = (p[Keys.ADS_WATCHED_TOTAL] ?: 0) + 1
            if (nextCount >= style.adsRequired) {
                p[Keys.UNLOCKED_THEMES] = (p[Keys.UNLOCKED_THEMES] ?: emptySet()) + defaultFreeThemes + style.key
                p[Keys.ACTIVE_THEME] = style.key
                unlockedNow = true
            }
        }
        return nextCount to unlockedNow
    }

    suspend fun recordWatchedAdForLogo(style: AppLogoStyle): Pair<Int, Boolean> {
        var nextCount = 0
        var unlockedNow = false
        context.emberDataStore.edit { p ->
            val root = parseAccountsJson(p[Keys.AD_WATCH_PROGRESS_JSON])
            val mapKey = "logo:${style.key}"
            nextCount = root.optInt(mapKey, 0) + 1
            root.put(mapKey, nextCount)
            p[Keys.AD_WATCH_PROGRESS_JSON] = root.toString()
            p[Keys.ADS_WATCHED_TOTAL] = (p[Keys.ADS_WATCHED_TOTAL] ?: 0) + 1
            if (nextCount >= style.adsRequired) {
                p[Keys.UNLOCKED_LOGOS] = (p[Keys.UNLOCKED_LOGOS] ?: emptySet()) + defaultFreeLogos + style.key
                p[Keys.ACTIVE_LOGO] = style.key
                unlockedNow = true
            }
        }
        return nextCount to unlockedNow
    }

    suspend fun consumeArcadePlay(today: String, isPro: Boolean): Boolean {
        if (isPro) return true
        var allowed = false
        context.emberDataStore.edit { p ->
            val storedDate = p[Keys.ARCADE_PLAY_DATE] ?: ""
            val currentPlays = if (storedDate == today) (p[Keys.ARCADE_PLAYS_TODAY] ?: 0) else 0
            val currentBonus = if (storedDate == today) (p[Keys.ARCADE_BONUS_PLAYS_TODAY] ?: 0) else 0
            val cap = LocalSecurityPrefs.FREE_DAILY_GAMES + currentBonus
            if (storedDate != today) {
                p[Keys.ARCADE_PLAY_DATE] = today
                p[Keys.ARCADE_BONUS_PLAYS_TODAY] = 0
            }
            if (currentPlays < cap) {
                p[Keys.ARCADE_PLAYS_TODAY] = currentPlays + 1
                allowed = true
            } else {
                p[Keys.ARCADE_PLAYS_TODAY] = currentPlays
            }
        }
        return allowed
    }

    suspend fun grantExtraArcadePlaysFromAd(today: String, extra: Int = LocalSecurityPrefs.AD_EXTRA_GAMES) {
        context.emberDataStore.edit { p ->
            val storedDate = p[Keys.ARCADE_PLAY_DATE] ?: ""
            val currentPlays = if (storedDate == today) (p[Keys.ARCADE_PLAYS_TODAY] ?: 0) else 0
            val currentBonus = if (storedDate == today) (p[Keys.ARCADE_BONUS_PLAYS_TODAY] ?: 0) else 0
            p[Keys.ARCADE_PLAY_DATE] = today
            p[Keys.ARCADE_PLAYS_TODAY] = currentPlays
            p[Keys.ARCADE_BONUS_PLAYS_TODAY] = currentBonus + extra
            p[Keys.ADS_WATCHED_TOTAL] = (p[Keys.ADS_WATCHED_TOTAL] ?: 0) + 1
        }
    }

    suspend fun recordArcadeResult(gameKey: String, scoreOrMs: Int, coinsEarned: Int) {
        context.emberDataStore.edit { p ->
            val currentCoins = p[Keys.LASTIC_COINS] ?: 100
            p[Keys.LASTIC_COINS] = currentCoins + coinsEarned.coerceAtLeast(0)
            p[Keys.ARCADE_GAMES_PLAYED] = (p[Keys.ARCADE_GAMES_PLAYED] ?: 0) + 1
            when (gameKey) {
                "blitz" -> {
                    val prev = p[Keys.ARCADE_BEST_BLITZ] ?: 0
                    if (scoreOrMs > prev) p[Keys.ARCADE_BEST_BLITZ] = scoreOrMs
                }
                "stroop" -> {
                    val prev = p[Keys.ARCADE_BEST_STROOP] ?: 0
                    if (scoreOrMs > prev) p[Keys.ARCADE_BEST_STROOP] = scoreOrMs
                }
                "schulte" -> {
                    val prev = p[Keys.ARCADE_BEST_SCHULTE_MS] ?: 0
                    if (scoreOrMs > 0 && (prev == 0 || scoreOrMs < prev)) {
                        p[Keys.ARCADE_BEST_SCHULTE_MS] = scoreOrMs
                    }
                }
                "memory" -> {
                    val prev = p[Keys.ARCADE_BEST_MEMORY_MOVES] ?: 0
                    if (scoreOrMs > 0 && (prev == 0 || scoreOrMs < prev)) {
                        p[Keys.ARCADE_BEST_MEMORY_MOVES] = scoreOrMs
                    }
                }
                "rhythm" -> {
                    val prev = p[Keys.ARCADE_BEST_RHYTHM] ?: 0
                    if (scoreOrMs > prev) p[Keys.ARCADE_BEST_RHYTHM] = scoreOrMs
                }
                "wordle" -> {
                    if (scoreOrMs > 0) {
                        p[Keys.ARCADE_BEST_WORDLE] = (p[Keys.ARCADE_BEST_WORDLE] ?: 0) + 1
                    }
                }
                "blockblast" -> {
                    val prev = p[Keys.ARCADE_BEST_BLOCKBLAST] ?: 0
                    if (scoreOrMs > prev) p[Keys.ARCADE_BEST_BLOCKBLAST] = scoreOrMs
                }
            }
        }
    }

    // --- Local Username + Password Account Support (No Google Required) ---

    suspend fun createLocalAccount(
        username: String,
        password: String,
        initialProfile: UserProfile
    ): Result<String> {
        LocalAccountCrypto.validateUsername(username)?.let { return Result.failure(IllegalArgumentException(it)) }
        LocalAccountCrypto.validatePassword(password)?.let { return Result.failure(IllegalArgumentException(it)) }

        val norm = LocalAccountCrypto.normalizeUsername(username)
        var duplicate = false

        context.emberDataStore.edit { p ->
            val root = parseAccountsJson(p[Keys.LOCAL_ACCOUNTS_JSON])
            if (root.has(norm)) {
                duplicate = true
                return@edit
            }
            val salt = LocalAccountCrypto.generateSaltHex()
            val hash = LocalAccountCrypto.hashPassword(salt, password)
            val cleanProfile = initialProfile.copy(
                id = "local_$norm",
                userId = "local_$norm",
                nickname = initialProfile.nickname.trim().take(24).ifBlank { username.trim().take(24) }
            )
            val entry = JSONObject().apply {
                put("username", norm)
                put("displayUsername", username.trim())
                put("salt", salt)
                put("passwordHash", hash)
                put("linkedGoogleUid", "")
                put("linkedGoogleEmail", "")
                put("profile", LocalAccountJsonCodec.encodeProfile(cleanProfile))
                put("urges", JSONArray())
                put("meals", JSONArray())
            }
            root.put(norm, entry)
            p[Keys.LOCAL_ACCOUNTS_JSON] = root.toString()
            p[Keys.ACTIVE_LOCAL_USERNAME] = norm
            p[Keys.PENDING_MIGRATION_LOCAL_USERNAME] = ""
        }

        return if (duplicate) {
            Result.failure(IllegalArgumentException("That username is already taken. Try logging in instead."))
        } else {
            Result.success(norm)
        }
    }

    suspend fun signInLocalAccount(username: String, password: String): Result<String> {
        val norm = LocalAccountCrypto.normalizeUsername(username)
        if (norm.isBlank() || password.isBlank()) {
            return Result.failure(IllegalArgumentException("Enter both username and password."))
        }
        val current = prefsFlow.first()
        val root = parseAccountsJson(current.localAccountsJson)
        val entry = root.optJSONObject(norm)
            ?: return Result.failure(IllegalArgumentException("No local account found for @$norm."))

        val salt = entry.optString("salt", "")
        val hash = entry.optString("passwordHash", "")
        if (!LocalAccountCrypto.verifyPassword(salt, password, hash)) {
            return Result.failure(IllegalArgumentException("Incorrect password for @$norm."))
        }

        context.emberDataStore.edit { p ->
            p[Keys.ACTIVE_LOCAL_USERNAME] = norm
            p[Keys.PENDING_MIGRATION_LOCAL_USERNAME] = ""
        }
        return Result.success(norm)
    }

    suspend fun enterGuestAccount(initialProfile: UserProfile): Result<String> {
        val guestKey = LocalAccountCrypto.GUEST_USERNAME
        context.emberDataStore.edit { p ->
            val root = parseAccountsJson(p[Keys.LOCAL_ACCOUNTS_JSON])
            val existing = root.optJSONObject(guestKey)
            val hasExistingProfile = existing?.optJSONObject("profile") != null
            if (!hasExistingProfile) {
                val cleanProfile = initialProfile.copy(
                    id = "local_$guestKey",
                    userId = "local_$guestKey",
                    nickname = initialProfile.nickname.trim().take(24).ifBlank { "Guest" },
                    adultConfirmed = true
                )
                val entry = JSONObject().apply {
                    put("username", guestKey)
                    put("displayUsername", "Guest")
                    put("isGuest", true)
                    put("salt", "")
                    put("passwordHash", "")
                    put("linkedGoogleUid", "")
                    put("linkedGoogleEmail", "")
                    put("profile", LocalAccountJsonCodec.encodeProfile(cleanProfile))
                    put("urges", JSONArray())
                    put("meals", JSONArray())
                }
                root.put(guestKey, entry)
                p[Keys.LOCAL_ACCOUNTS_JSON] = root.toString()
            }
            p[Keys.ACTIVE_LOCAL_USERNAME] = guestKey
            p[Keys.PENDING_MIGRATION_LOCAL_USERNAME] = ""
        }
        return Result.success(guestKey)
    }

    suspend fun upgradeGuestToLocalAccount(
        username: String,
        password: String
    ): Result<String> {
        LocalAccountCrypto.validateUsername(username)?.let { return Result.failure(IllegalArgumentException(it)) }
        LocalAccountCrypto.validatePassword(password)?.let { return Result.failure(IllegalArgumentException(it)) }

        val norm = LocalAccountCrypto.normalizeUsername(username)
        var duplicate = false
        var missingGuest = false

        context.emberDataStore.edit { p ->
            val root = parseAccountsJson(p[Keys.LOCAL_ACCOUNTS_JSON])
            if (root.has(norm)) {
                duplicate = true
                return@edit
            }
            val guestEntry = root.optJSONObject(LocalAccountCrypto.GUEST_USERNAME)
            if (guestEntry == null) {
                missingGuest = true
                return@edit
            }
            val salt = LocalAccountCrypto.generateSaltHex()
            val hash = LocalAccountCrypto.hashPassword(salt, password)
            val existingProfile = LocalAccountJsonCodec.decodeProfile(guestEntry.optJSONObject("profile"))
                ?: UserProfile()
            val upgradedNickname = existingProfile.nickname
                .takeIf { it.isNotBlank() && !it.equals("Guest", ignoreCase = true) }
                ?: username.trim().take(24)
            val upgradedProfile = existingProfile.copy(
                id = "local_$norm",
                userId = "local_$norm",
                nickname = upgradedNickname
            )
            val upgradedUrges = LocalAccountJsonCodec.decodeUrges(guestEntry.optJSONArray("urges"))
                .map { it.copy(userId = "local_$norm") }
            val upgradedMeals = LocalAccountJsonCodec.decodeMeals(guestEntry.optJSONArray("meals"))
                .map { it.copy(userId = "local_$norm") }

            val entry = JSONObject().apply {
                put("username", norm)
                put("displayUsername", username.trim())
                put("isGuest", false)
                put("salt", salt)
                put("passwordHash", hash)
                put("linkedGoogleUid", "")
                put("linkedGoogleEmail", "")
                put("profile", LocalAccountJsonCodec.encodeProfile(upgradedProfile))
                put("urges", LocalAccountJsonCodec.encodeUrges(upgradedUrges))
                put("meals", LocalAccountJsonCodec.encodeMeals(upgradedMeals))
            }
            root.put(norm, entry)
            root.remove(LocalAccountCrypto.GUEST_USERNAME)
            p[Keys.LOCAL_ACCOUNTS_JSON] = root.toString()
            p[Keys.ACTIVE_LOCAL_USERNAME] = norm
            p[Keys.PENDING_MIGRATION_LOCAL_USERNAME] = ""
        }

        return when {
            duplicate -> Result.failure(IllegalArgumentException("That username is already taken. Pick another one."))
            missingGuest -> Result.failure(IllegalStateException("Guest session was not found."))
            else -> Result.success(norm)
        }
    }

    suspend fun signOutLocalAccount() {
        context.emberDataStore.edit { p ->
            p[Keys.ACTIVE_LOCAL_USERNAME] = ""
            p[Keys.PENDING_MIGRATION_LOCAL_USERNAME] = ""
        }
    }

    suspend fun setPendingGoogleLinkMigration(username: String) {
        context.emberDataStore.edit { p ->
            p[Keys.PENDING_MIGRATION_LOCAL_USERNAME] = LocalAccountCrypto.normalizeUsername(username)
        }
    }

    suspend fun markLocalAccountLinkedToGoogle(username: String, googleUid: String, googleEmail: String) {
        val norm = LocalAccountCrypto.normalizeUsername(username)
        context.emberDataStore.edit { p ->
            val root = parseAccountsJson(p[Keys.LOCAL_ACCOUNTS_JSON])
            if (norm == LocalAccountCrypto.GUEST_USERNAME) {
                root.remove(norm)
                p[Keys.LOCAL_ACCOUNTS_JSON] = root.toString()
            } else {
                val entry = root.optJSONObject(norm)
                if (entry != null) {
                    entry.put("linkedGoogleUid", googleUid)
                    entry.put("linkedGoogleEmail", googleEmail)
                    root.put(norm, entry)
                    p[Keys.LOCAL_ACCOUNTS_JSON] = root.toString()
                }
            }
            p[Keys.ACTIVE_LOCAL_USERNAME] = ""
            p[Keys.PENDING_MIGRATION_LOCAL_USERNAME] = ""
        }
    }

    fun observeLocalProfile(username: String): Flow<UserProfile?> = prefsFlow.map { prefs ->
        val norm = LocalAccountCrypto.normalizeUsername(username)
        val entry = parseAccountsJson(prefs.localAccountsJson).optJSONObject(norm) ?: return@map null
        LocalAccountJsonCodec.decodeProfile(entry.optJSONObject("profile"))
    }

    fun observeLocalUrges(username: String): Flow<List<UrgeSession>> = prefsFlow.map { prefs ->
        val norm = LocalAccountCrypto.normalizeUsername(username)
        val entry = parseAccountsJson(prefs.localAccountsJson).optJSONObject(norm) ?: return@map emptyList()
        LocalAccountJsonCodec.decodeUrges(entry.optJSONArray("urges"))
    }

    fun observeLocalMeals(username: String): Flow<List<MealLog>> = prefsFlow.map { prefs ->
        val norm = LocalAccountCrypto.normalizeUsername(username)
        val entry = parseAccountsJson(prefs.localAccountsJson).optJSONObject(norm) ?: return@map emptyList()
        LocalAccountJsonCodec.decodeMeals(entry.optJSONArray("meals"))
    }

    suspend fun saveLocalProfile(username: String, profile: UserProfile) {
        val norm = LocalAccountCrypto.normalizeUsername(username)
        context.emberDataStore.edit { p ->
            val root = parseAccountsJson(p[Keys.LOCAL_ACCOUNTS_JSON])
            val entry = root.optJSONObject(norm) ?: return@edit
            val clean = profile.copy(
                id = "local_$norm",
                userId = "local_$norm",
                nickname = profile.nickname.trim().take(24).ifBlank { "LasticFriend" },
                adultConfirmed = true
            )
            entry.put("profile", LocalAccountJsonCodec.encodeProfile(clean))
            root.put(norm, entry)
            p[Keys.LOCAL_ACCOUNTS_JSON] = root.toString()
        }
    }

    suspend fun logLocalUrge(username: String, session: UrgeSession): String {
        val norm = LocalAccountCrypto.normalizeUsername(username)
        val id = session.id.ifBlank { UUID.randomUUID().toString().take(12) }
        context.emberDataStore.edit { p ->
            val root = parseAccountsJson(p[Keys.LOCAL_ACCOUNTS_JSON])
            val entry = root.optJSONObject(norm) ?: return@edit
            val existing = LocalAccountJsonCodec.decodeUrges(entry.optJSONArray("urges")).toMutableList()
            val stored = session.copy(id = id, userId = "local_$norm")
            val idx = existing.indexOfFirst { it.id == id }
            if (idx >= 0) existing[idx] = stored else existing.add(0, stored)
            entry.put("urges", LocalAccountJsonCodec.encodeUrges(existing))
            root.put(norm, entry)
            p[Keys.LOCAL_ACCOUNTS_JSON] = root.toString()
        }
        return id
    }

    suspend fun appealLocalUrge(username: String, sessionId: String) {
        if (sessionId.isBlank()) return
        val norm = LocalAccountCrypto.normalizeUsername(username)
        context.emberDataStore.edit { p ->
            val root = parseAccountsJson(p[Keys.LOCAL_ACCOUNTS_JSON])
            val entry = root.optJSONObject(norm) ?: return@edit
            val existing = LocalAccountJsonCodec.decodeUrges(entry.optJSONArray("urges")).map { s ->
                if (s.id == sessionId) s.copy(verdict = "appealed", xpDelta = 0L) else s
            }
            entry.put("urges", LocalAccountJsonCodec.encodeUrges(existing))
            root.put(norm, entry)
            p[Keys.LOCAL_ACCOUNTS_JSON] = root.toString()
        }
    }

    suspend fun logLocalMeal(username: String, meal: MealLog) {
        val norm = LocalAccountCrypto.normalizeUsername(username)
        val id = meal.id.ifBlank { UUID.randomUUID().toString().take(12) }
        context.emberDataStore.edit { p ->
            val root = parseAccountsJson(p[Keys.LOCAL_ACCOUNTS_JSON])
            val entry = root.optJSONObject(norm) ?: return@edit
            val existing = LocalAccountJsonCodec.decodeMeals(entry.optJSONArray("meals")).toMutableList()
            existing.add(0, meal.copy(id = id, userId = "local_$norm"))
            entry.put("meals", LocalAccountJsonCodec.encodeMeals(existing))
            root.put(norm, entry)
            p[Keys.LOCAL_ACCOUNTS_JSON] = root.toString()
        }
    }

    suspend fun getLocalSnapshotForMigration(username: String): LocalMigrationSnapshot {
        val norm = LocalAccountCrypto.normalizeUsername(username)
        val prefs = prefsFlow.first()
        val entry = parseAccountsJson(prefs.localAccountsJson).optJSONObject(norm)
            ?: return LocalMigrationSnapshot(null, emptyList(), emptyList())
        return LocalMigrationSnapshot(
            profile = LocalAccountJsonCodec.decodeProfile(entry.optJSONObject("profile")),
            urges = LocalAccountJsonCodec.decodeUrges(entry.optJSONArray("urges")),
            meals = LocalAccountJsonCodec.decodeMeals(entry.optJSONArray("meals"))
        )
    }

    suspend fun deleteLocalAccount(username: String) {
        val norm = LocalAccountCrypto.normalizeUsername(username)
        context.emberDataStore.edit { p ->
            val root = parseAccountsJson(p[Keys.LOCAL_ACCOUNTS_JSON])
            root.remove(norm)
            p[Keys.LOCAL_ACCOUNTS_JSON] = root.toString()
            if (p[Keys.ACTIVE_LOCAL_USERNAME] == norm) p[Keys.ACTIVE_LOCAL_USERNAME] = ""
            if (p[Keys.PENDING_MIGRATION_LOCAL_USERNAME] == norm) p[Keys.PENDING_MIGRATION_LOCAL_USERNAME] = ""
        }
    }

    suspend fun saveCurrencyOverride(code: String) {
        context.emberDataStore.edit { p ->
            p[Keys.CURRENCY_OVERRIDE] = code.ifBlank { CurrencyCatalog.AUTO_CODE }.uppercase()
        }
    }

    suspend fun saveCurrencyRates(rates: Map<String, Double>, fetchedAtMs: Long) {
        context.emberDataStore.edit { p ->
            p[Keys.CURRENCY_RATES_JSON] = CurrencyCatalog.encodeRatesJson(rates)
            p[Keys.CURRENCY_RATES_FETCHED_MS] = fetchedAtMs
        }
    }

    suspend fun clearAll() {
        context.emberDataStore.edit { it.clear() }
    }

    private fun parseAccountsJson(raw: String?): JSONObject {
        if (raw.isNullOrBlank()) return JSONObject()
        return try {
            JSONObject(raw)
        } catch (_: Exception) {
            JSONObject()
        }
    }

    private fun sha256(raw: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
