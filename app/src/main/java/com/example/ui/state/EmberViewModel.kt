package com.example.ui.state

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundEngine
import com.example.data.currency.CurrencyCatalog
import com.example.data.currency.CurrencyRateClient
import com.example.data.engine.CheckInClaim
import com.example.data.engine.CheckInOutcome
import com.example.data.engine.HonestyEngine
import com.example.data.local.GalleryImageStorage
import com.example.data.local.LocalPrefsStore
import com.example.data.local.LocalSecurityPrefs
import com.example.data.model.AppLogoStyle
import com.example.data.model.AppThemeStyle
import com.example.data.model.BuddyLink
import com.example.data.model.CoinPack
import com.example.data.model.CustomLogoSpec
import com.example.data.model.CustomMascotSpec
import com.example.data.model.CustomThemeSpec
import com.example.data.model.InsultLevel
import com.example.data.model.LeaderboardEntry
import com.example.data.model.MascotStyle
import com.example.data.model.MealLog
import com.example.data.model.SoundPack
import com.example.data.model.UiState
import com.example.data.model.UrgeSession
import com.example.data.model.UrgeTile
import com.example.data.model.UserProfile
import com.example.data.repo.EmberRepository
import com.example.protection.ProtectionMonitor
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate
import java.time.LocalTime

data class OnboardingDraft(
    val problemDuration: String = "1 to 2 years",
    val urgeTriggers: Set<String> = setOf("Late night"),
    val goalsWanted: Set<String> = setOf("Focus", "Confidence"),
    val goalDays: Long = 30L,
    val username: String = "",
    val password: String = "",
    val nickname: String = "",
    val adultConfirmed: Boolean = false,
    val pinEnabled: Boolean = false,
    val pinCode: String = ""
)

data class ActiveUrgeUiState(
    val active: Boolean = false,
    val startedAtMs: Long = 0L,
    val remainingSeconds: Int = 600,
    val selectedTile: UrgeTile? = null,
    val finishedActivity: Boolean = false,
    val pushupsDone: Boolean = false,
    val squatsDone: Boolean = false,
    val walkDone: Boolean = false,
    val resumePromptPending: Boolean = false
)

class EmberViewModel(
    private val repository: EmberRepository,
    private val localPrefs: LocalPrefsStore,
    val soundEngine: SoundEngine,
    private val currentUserId: String
) : ViewModel() {

    private var lastSeed = 0
    private val profileMutex = Mutex()
    private var isSubmittingCheckIn = false
    private val claimingQuestKeys = mutableSetOf<String>()
    private var isClaimingWeeklyChest = false
    private var isClaimingDailyBonus = false
    private var isStartingArcadePlay = false
    private var lastCachedStreak = -1L
    private var silentDefaultMigrationAttempted = false

    val profileState: StateFlow<UiState<UserProfile?>> = repository.observeProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { profile ->
            if (profile != null) {
                syncAudioSettings(profile)
                val safeDays = profile.streakDays.coerceAtLeast(0L)
                if (safeDays != lastCachedStreak) {
                    lastCachedStreak = safeDays
                    viewModelScope.launch {
                        localPrefs.setCachedStreakDays(safeDays)
                    }
                }
            }
            UiState.Success(profile)
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w("EmberVM", "Error observing profile", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load profile"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val urgesState: StateFlow<List<UrgeSession>> = repository.observeUrges(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w("EmberVM", "Error observing urges", firestoreError ?: error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val mealsState: StateFlow<List<MealLog>> = repository.observeMeals(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val leaderboardState: StateFlow<List<LeaderboardEntry>> = repository.observeLeaderboard(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val buddyLinksState: StateFlow<List<BuddyLink>> = repository.observeBuddyLinks(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val localPrefsState: StateFlow<LocalSecurityPrefs> = localPrefs.prefsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), LocalSecurityPrefs())

    private val _pinUnlocked = MutableStateFlow(false)
    val pinUnlocked: StateFlow<Boolean> = _pinUnlocked.asStateFlow()

    private val _activeUrge = MutableStateFlow(ActiveUrgeUiState())
    val activeUrge: StateFlow<ActiveUrgeUiState> = _activeUrge.asStateFlow()

    private val _lastOutcome = MutableStateFlow<CheckInOutcome?>(null)
    val lastOutcome: StateFlow<CheckInOutcome?> = _lastOutcome.asStateFlow()

    private val _lastUrgeSessionId = MutableStateFlow("")
    val lastUrgeSessionId: StateFlow<String> = _lastUrgeSessionId.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _chestRewardDialog = MutableStateFlow<String?>(null)
    val chestRewardDialog: StateFlow<String?> = _chestRewardDialog.asStateFlow()

    init {
        // Sync background music settings from DataStore into SoundEngine
        viewModelScope.launch {
            localPrefs.prefsFlow.collect { p ->
                soundEngine.setBgmPreferences(p.bgmEnabled, p.bgmVolume)
            }
        }

        // Refresh live USD exchange rates from Frankfurter if 12h cache is missing or expired
        viewModelScope.launch {
            refreshExchangeRatesIfNeeded(force = false)
        }

        // Resume interrupted urge session once at startup if app closed mid-urge
        viewModelScope.launch {
            val prefs = localPrefs.prefsFlow.first()
            if (prefs.activeUrgeStartedAtMs > 0L && !_activeUrge.value.active) {
                val elapsedSec = ((System.currentTimeMillis() - prefs.activeUrgeStartedAtMs) / 1000L).toInt()
                val remaining = (600 - elapsedSec).coerceAtLeast(0)
                _activeUrge.value = ActiveUrgeUiState(
                    active = true,
                    startedAtMs = prefs.activeUrgeStartedAtMs,
                    remainingSeconds = remaining,
                    selectedTile = UrgeTile.fromKey(prefs.activeUrgeTile),
                    finishedActivity = prefs.activeUrgeFinishedActivity,
                    resumePromptPending = remaining == 0
                )
            }
        }

        // Urge Mode 10-minute timer ticker
        viewModelScope.launch {
            while (true) {
                delay(1000L)
                val current = _activeUrge.value
                if (current.active && current.startedAtMs > 0L) {
                    val elapsedSec = ((System.currentTimeMillis() - current.startedAtMs) / 1000L).toInt()
                    val rem = (600 - elapsedSec).coerceAtLeast(0)
                    if (rem > 0 || !current.resumePromptPending) {
                        val justFinished = rem == 0 && !current.resumePromptPending
                        _activeUrge.update {
                            it.copy(
                                remainingSeconds = rem,
                                resumePromptPending = rem == 0
                            )
                        }
                        if (justFinished) {
                            soundEngine.playTimerDone()
                        }
                    }
                }
                ProtectionMonitor.tickBlockedSecondsIfActive()
            }
        }
    }

    private fun syncAudioSettings(profile: UserProfile) {
        soundEngine.volume = profile.soundVolume.toFloat()
        soundEngine.muted = profile.soundMuted
        soundEngine.hapticsEnabled = profile.hapticsEnabled
        soundEngine.respectSilentMode = profile.respectSilentMode
        soundEngine.soundPack = SoundPack.fromKey(profile.soundPack)
        soundEngine.onAudioSettingsChanged()

        if (!silentDefaultMigrationAttempted) {
            silentDefaultMigrationAttempted = true
            viewModelScope.launch {
                val prefs = localPrefs.prefsFlow.first()
                if (!prefs.audioSilentDefaultFixed) {
                    localPrefs.markAudioSilentDefaultFixed()
                    if (profile.respectSilentMode) {
                        soundEngine.respectSilentMode = false
                        soundEngine.onAudioSettingsChanged()
                        profileMutex.withLock {
                            val fresh = currentProfileOrNull() ?: return@withLock
                            if (fresh.respectSilentMode) {
                                repository.saveUserProfile(
                                    fresh.copy(respectSilentMode = false),
                                    isCreate = false
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    fun setBgmEnabled(enabled: Boolean) {
        viewModelScope.launch {
            val vol = localPrefs.prefsFlow.first().bgmVolume
            soundEngine.setBgmPreferences(enabled, vol)
            localPrefs.setBgmEnabled(enabled)
        }
    }

    fun setBgmVolume(vol: Float) {
        val clamped = vol.coerceIn(0f, 1f)
        viewModelScope.launch {
            val enabled = localPrefs.prefsFlow.first().bgmEnabled
            soundEngine.setBgmPreferences(enabled, clamped)
            localPrefs.setBgmVolume(clamped)
        }
    }

    fun refreshDailyState() {
        val current = currentProfileOrNull() ?: return
        checkDailyAndWeeklyReset(current)
    }

    fun showBanner(message: String) {
        _statusBanner.value = message
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun dismissChestDialog() {
        _chestRewardDialog.value = null
    }

    fun migrateLocalAccountIfNeeded(localUsername: String, googleEmail: String) {
        if (localUsername.isBlank() || currentUserId.startsWith("local_")) return
        viewModelScope.launch {
            val res = repository.migrateLocalAccountToFirestore(localUsername, googleEmail)
            if (res.isSuccess && res.getOrDefault(false)) {
                soundEngine.playMilestoneFanfare()
                _statusBanner.value = "Google account linked! Your streaks & progress are now backed up."
            } else if (res.isFailure) {
                _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Linked Google, but some local data failed to sync."
            }
        }
    }

    fun ensureProfileInitialized(draft: OnboardingDraft?, fallbackEmailName: String?) {
        if (currentUserId.startsWith("local_")) {
            val current = (profileState.value as? UiState.Success)?.data
            if (current != null) checkDailyAndWeeklyReset(current)
            return
        }
        val current = (profileState.value as? UiState.Success)?.data
        if (current != null) {
            checkDailyAndWeeklyReset(current)
            return
        }
        val today = LocalDate.now().toString()
        val weekId = HonestyEngine.currentIsoWeekId()
        val rawNick = draft?.nickname?.trim().orEmpty()
            .ifBlank { fallbackEmailName?.substringBefore("@")?.take(16).orEmpty() }
            .ifBlank { "LasticFriend" }
        val profile = UserProfile(
            userId = currentUserId,
            nickname = rawNick.take(24),
            adultConfirmed = true,
            problemDuration = draft?.problemDuration ?: "1 to 2 years",
            urgeTriggers = draft?.urgeTriggers?.toList() ?: listOf("Late night"),
            goalsWanted = draft?.goalsWanted?.toList() ?: listOf("Focus"),
            goalDays = draft?.goalDays ?: 30L,
            lastCleanDate = today,
            dailyXpDate = today,
            dailyQuestDate = today,
            caloriesDate = today,
            weeklyCleanWeekId = weekId,
            pinEnabled = draft?.pinEnabled ?: false,
            onboardingCompleted = false
        )
        viewModelScope.launch {
            if (draft?.pinEnabled == true && draft.pinCode.length == 4) {
                localPrefs.setPin(draft.pinCode)
                _pinUnlocked.value = true
            }
            val result = repository.saveUserProfile(profile, isCreate = true)
            if (result.isFailure) {
                _statusBanner.value = result.exceptionOrNull()?.localizedMessage ?: "Failed to create profile"
            }
        }
    }

    private fun checkDailyAndWeeklyReset(@Suppress("UNUSED_PARAMETER") profile: UserProfile) {
        val nowMs = System.currentTimeMillis()
        val todayDate = LocalDate.now()
        val today = todayDate.toString()
        val weekId = HonestyEngine.currentIsoWeekId(todayDate)
        viewModelScope.launch {
            profileMutex.withLock {
                val fresh = currentProfileOrNull() ?: return@withLock
                val prefs = localPrefs.prefsFlow.first()
                val existingAnchor = prefs.streakStartMsFor(currentUserId)
                val createdAtMs = fresh.createdAt?.toDate()?.time
                val earliestUrgeMs = urgesState.value.minOfOrNull { it.startedAtMs }
                val maxPlausible = HonestyEngine.maxPlausibleDays(createdAtMs, earliestUrgeMs, nowMs)
                val anchorMs = HonestyEngine.reconcileStreakStartMs(
                    existingStartMs = existingAnchor,
                    savedStreakDays = fresh.streakDays,
                    createdAtMs = createdAtMs,
                    earliestUrgeMs = earliestUrgeMs,
                    nowMs = nowMs
                )
                if (anchorMs != existingAnchor) {
                    localPrefs.setStreakStartMs(currentUserId, anchorMs)
                }

                var latest = fresh
                var stillChanged = false
                val realDays = HonestyEngine.computeCleanDaysFromStart(anchorMs, nowMs)
                if (realDays != fresh.streakDays) {
                    val repairedBest = if (existingAnchor <= 0L && maxPlausible != null && fresh.bestStreakDays > maxPlausible) {
                        maxOf(realDays, maxPlausible)
                    } else {
                        maxOf(fresh.bestStreakDays, realDays)
                    }
                    latest = latest.copy(
                        streakDays = realDays,
                        bestStreakDays = repairedBest,
                        lastCleanDate = today
                    )
                    stillChanged = true
                }
                if (fresh.dailyQuestDate != today) {
                    latest = latest.copy(
                        dailyQuestDate = today,
                        dailyXpDate = today,
                        dailyXpEarned = 0L,
                        dailyQuestUrgesDone = 0L,
                        dailyQuestPushupsDone = 0L,
                        dailyQuestHonestDone = 0L,
                        dailyUrgeClaimed = false,
                        dailyPushupsClaimed = false,
                        dailyHonestClaimed = false
                    )
                    stillChanged = true
                }
                if (fresh.caloriesDate != today) {
                    latest = latest.copy(
                        caloriesDate = today,
                        caloriesBurnedToday = 0L,
                        caloriesEatenToday = 0L
                    )
                    stillChanged = true
                }
                if (fresh.weeklyCleanWeekId != weekId) {
                    latest = latest.copy(
                        weeklyCleanWeekId = weekId,
                        weeklyCleanDaysMask = 0L,
                        weeklyXp = 0L,
                        weeklyChestClaimed = false
                    )
                    stillChanged = true
                }
                if (stillChanged) {
                    repository.saveUserProfile(latest, isCreate = false)
                }
            }
        }
    }

    fun finishFreeVsPro(plan: String, proActive: Boolean) {
        viewModelScope.launch {
            profileMutex.withLock {
                val profile = currentProfileOrNull() ?: return@withLock
                val updated = profile.copy(
                    onboardingCompleted = true,
                    proActive = proActive,
                    proPlan = plan
                )
                repository.saveUserProfile(updated, isCreate = false)
                localPrefs.markFreeReminderTimestamp(System.currentTimeMillis())
            }
        }
    }

    fun startOrResumeUrgeMode(): Boolean {
        val current = _activeUrge.value
        if (current.active && current.startedAtMs > 0L) {
            // Double-tap guard: keep existing session
            return false
        }
        val now = System.currentTimeMillis()
        _activeUrge.value = ActiveUrgeUiState(
            active = true,
            startedAtMs = now,
            remainingSeconds = 600
        )
        viewModelScope.launch {
            localPrefs.saveActiveUrge(now, "none", false)
        }
        return true
    }

    fun selectUrgeTile(tile: UrgeTile) {
        _activeUrge.update { it.copy(selectedTile = tile) }
        val start = _activeUrge.value.startedAtMs
        if (start > 0L) {
            viewModelScope.launch {
                localPrefs.saveActiveUrge(start, tile.key, _activeUrge.value.finishedActivity)
            }
        }
    }

    fun completeUrgeActivity() {
        if (_activeUrge.value.finishedActivity) return
        _activeUrge.update { it.copy(finishedActivity = true) }

        viewModelScope.launch {
            localPrefs.saveActiveUrge(
                _activeUrge.value.startedAtMs,
                _activeUrge.value.selectedTile?.key ?: "none",
                true
            )
            profileMutex.withLock {
                val profile = currentProfileOrNull() ?: return@withLock
                val (newXp, newLevel, newDaily) = HonestyEngine.applyXpChange(
                    profile.xp, profile.level, profile.dailyXpEarned, 20L
                )
                val leveledUp = newLevel > profile.level
                val gained = (newDaily - profile.dailyXpEarned).coerceAtLeast(0L)
                val updated = profile.copy(
                    xp = newXp,
                    level = newLevel,
                    dailyXpEarned = newDaily,
                    weeklyXp = profile.weeklyXp + gained
                )
                repository.saveUserProfile(updated, isCreate = false)
                if (leveledUp) soundEngine.playLevelUp() else soundEngine.playQuestComplete()
            }
        }
    }

    fun completeWorkoutTask(taskKey: String) {
        val current = _activeUrge.value
        val alreadyDone = when (taskKey) {
            "pushups" -> current.pushupsDone
            "squats" -> current.squatsDone
            "walk" -> current.walkDone
            else -> false
        }
        if (alreadyDone) return

        val updatedUrge = when (taskKey) {
            "pushups" -> current.copy(pushupsDone = true)
            "squats" -> current.copy(squatsDone = true)
            "walk" -> current.copy(walkDone = true)
            else -> current
        }
        val allThree = updatedUrge.pushupsDone && updatedUrge.squatsDone && updatedUrge.walkDone
        _activeUrge.value = updatedUrge.copy(finishedActivity = updatedUrge.finishedActivity || allThree)

        viewModelScope.launch {
            profileMutex.withLock {
                val profile = currentProfileOrNull() ?: return@withLock
                val kcal = HonestyEngine.estimateWorkoutCalories(taskKey, profile.weightKg)
                val (newXp, newLevel, newDaily) = HonestyEngine.applyXpChange(
                    profile.xp, profile.level, profile.dailyXpEarned, 10L
                )
                val gained = (newDaily - profile.dailyXpEarned).coerceAtLeast(0L)
                val pushupsInc = if (taskKey == "pushups") 20L else 0L

                val updatedProfile = profile.copy(
                    xp = newXp,
                    level = newLevel,
                    dailyXpEarned = newDaily,
                    weeklyXp = profile.weeklyXp + gained,
                    workoutsCompleted = profile.workoutsCompleted + 1L,
                    dailyQuestPushupsDone = profile.dailyQuestPushupsDone + pushupsInc,
                    caloriesBurnedToday = profile.caloriesBurnedToday + kcal
                )
                repository.saveUserProfile(updatedProfile, isCreate = false)
                if (newLevel > profile.level) soundEngine.playLevelUp() else soundEngine.playQuestComplete()
            }
        }
    }

    fun submitCheckIn(claim: CheckInClaim, onOutcomeReady: (CheckInOutcome) -> Unit) {
        if (isSubmittingCheckIn) return
        isSubmittingCheckIn = true
        viewModelScope.launch {
            try {
                val (outcome, updatedProfile, session) = profileMutex.withLock {
                    val profile = currentProfileOrNull() ?: return@withLock null
                    val protection = ProtectionMonitor.state.value
                    val blockedSecs = ProtectionMonitor.currentBlockedSecondsAfterDecline()
                    val weekId = HonestyEngine.currentIsoWeekId()
                    val todayDate = LocalDate.now()
                    val today = todayDate.toString()
                    val currentHour = LocalTime.now().hour
                    val urgeState = _activeUrge.value

                    val nowMs = System.currentTimeMillis()
                    val prefs = localPrefs.prefsFlow.first()
                    val existingAnchor = prefs.streakStartMsFor(currentUserId)
                    val anchorMs = HonestyEngine.reconcileStreakStartMs(
                        existingStartMs = existingAnchor,
                        savedStreakDays = profile.streakDays,
                        createdAtMs = profile.createdAt?.toDate()?.time,
                        earliestUrgeMs = urgesState.value.minOfOrNull { it.startedAtMs },
                        nowMs = nowMs
                    )
                    val realDays = HonestyEngine.computeCleanDaysFromStart(anchorMs, nowMs)

                    lastSeed += 1
                    val evaluated = HonestyEngine.evaluateCheckIn(
                        claim = claim,
                        canObserveBehavior = protection.canObserveBehavior,
                        blockedPageOpened = protection.blockedOpenedInSession,
                        declinedAllDistractions = protection.declinedAllDistractions,
                        blockedSecondsAfterDecline = blockedSecs,
                        insultLevel = profile.resolvedInsultLevel(),
                        currentProfile = profile,
                        currentWeekId = weekId,
                        seedIndex = lastSeed,
                        today = todayDate,
                        streakDaysAfter = realDays
                    )
                    _lastOutcome.value = evaluated

                    val xpDelta = when (evaluated) {
                        is CheckInOutcome.HonestWin -> evaluated.xpAwarded
                        is CheckInOutcome.CaughtLying -> -evaluated.xpPenalty
                        is CheckInOutcome.HonestFail -> evaluated.xpAwarded
                        is CheckInOutcome.StoppedEarly -> evaluated.xpAwarded
                    }

                    val (newXp, newLevel, newDaily) = HonestyEngine.applyXpChange(
                        profile.xp, profile.level, profile.dailyXpEarned, xpDelta
                    )
                    val todayBit = HonestyEngine.dayBitForToday(todayDate)

                    val nextProfile = when (evaluated) {
                        is CheckInOutcome.HonestWin -> {
                            // Never bump day streak from beating urges — only persist exact 24h elapsed days
                            if (anchorMs != existingAnchor) {
                                localPrefs.setStreakStartMs(currentUserId, anchorMs)
                            }
                            val isNightOwl = currentHour >= 23 || currentHour < 4
                            profile.copy(
                                xp = newXp,
                                level = newLevel,
                                dailyXpEarned = newDaily,
                                weeklyXp = profile.weeklyXp + (newDaily - profile.dailyXpEarned).coerceAtLeast(0L),
                                streakDays = realDays,
                                bestStreakDays = maxOf(profile.bestStreakDays, realDays),
                                lastCleanDate = today,
                                urgesBeaten = profile.urgesBeaten + 1L,
                                honestCheckInCount = profile.honestCheckInCount + 1L,
                                timeWonMinutes = profile.timeWonMinutes + 25L,
                                nightOwlUnlocked = profile.nightOwlUnlocked || isNightOwl,
                                dailyQuestUrgesDone = profile.dailyQuestUrgesDone + 1L,
                                dailyQuestHonestDone = profile.dailyQuestHonestDone + 1L,
                                weeklyCleanDaysMask = profile.weeklyCleanDaysMask or todayBit.toLong()
                            )
                        }

                        is CheckInOutcome.CaughtLying -> {
                            localPrefs.setStreakStartMs(currentUserId, nowMs)
                            profile.copy(
                                xp = newXp,
                                level = newLevel,
                                dailyXpEarned = newDaily,
                                weeklyXp = (profile.weeklyXp - 25L).coerceAtLeast(0L),
                                streakDays = 0L,
                                lastCleanDate = today,
                                slipsCount = profile.slipsCount + 1L,
                                weeklyCleanDaysMask = 0L
                            )
                        }

                        is CheckInOutcome.HonestFail -> {
                            localPrefs.setStreakStartMs(currentUserId, nowMs)
                            profile.copy(
                                xp = newXp,
                                level = newLevel,
                                dailyXpEarned = newDaily,
                                weeklyXp = profile.weeklyXp + (newDaily - profile.dailyXpEarned).coerceAtLeast(0L),
                                streakDays = 0L,
                                lastCleanDate = today,
                                slipsCount = profile.slipsCount + 1L,
                                honestCheckInCount = profile.honestCheckInCount + 1L,
                                dailyQuestHonestDone = profile.dailyQuestHonestDone + 1L,
                                weeklyCleanDaysMask = 0L
                            )
                        }

                        is CheckInOutcome.StoppedEarly -> {
                            if (evaluated.streakReset) {
                                localPrefs.setStreakStartMs(currentUserId, nowMs)
                            }
                            profile.copy(
                                xp = newXp,
                                level = newLevel,
                                dailyXpEarned = newDaily,
                                weeklyXp = profile.weeklyXp + (newDaily - profile.dailyXpEarned).coerceAtLeast(0L),
                                streakDays = if (evaluated.streakReset) 0L else realDays,
                                lastCleanDate = if (evaluated.streakReset) today else profile.lastCleanDate,
                                stoppedEarlyCount = profile.stoppedEarlyCount + 1L,
                                honestCheckInCount = profile.honestCheckInCount + 1L,
                                dailyQuestHonestDone = profile.dailyQuestHonestDone + 1L
                            )
                        }
                    }

                    val verdictStr = when (evaluated) {
                        is CheckInOutcome.HonestWin -> "honest_win"
                        is CheckInOutcome.CaughtLying -> "caught_lying"
                        is CheckInOutcome.HonestFail -> "honest_fail"
                        is CheckInOutcome.StoppedEarly -> "stopped_early"
                    }

                    val sess = UrgeSession(
                        userId = currentUserId,
                        startedAtMs = if (urgeState.startedAtMs > 0L) urgeState.startedAtMs else System.currentTimeMillis(),
                        localDate = today,
                        hourOfDay = currentHour.toLong(),
                        tileChosen = urgeState.selectedTile?.key ?: "none",
                        finishedActivity = urgeState.finishedActivity,
                        blockedPageOpened = protection.blockedOpenedInSession,
                        blockedSecondsAfterDecline = blockedSecs,
                        claim = claim.wireValue,
                        verdict = verdictStr,
                        xpDelta = xpDelta,
                        caloriesBurned = 0L
                    )

                    repository.saveUserProfile(nextProfile, isCreate = false)
                    Triple(evaluated, profile, sess)
                } ?: return@launch

                val idRes = repository.logUrgeSession(session)
                _lastUrgeSessionId.value = idRes.getOrDefault("")
                localPrefs.clearActiveUrge()
                localPrefs.clearBlockerSessionEvidence()
                _activeUrge.value = ActiveUrgeUiState()
                ProtectionMonitor.resetSessionEvidence()

                when (outcome) {
                    is CheckInOutcome.HonestWin -> {
                        localPrefs.addCoins(35)
                        if (outcome.milestoneReached != null) {
                            soundEngine.playMilestoneFanfare()
                            repository.postBuddyEventIfEnabled(
                                currentUserId,
                                "milestone",
                                "${updatedProfile.nickname} hit a ${outcome.milestoneReached}-day clean streak!"
                            )
                        } else if (outcome.leveledUp) {
                            soundEngine.playLevelUp()
                        } else {
                            soundEngine.playHonestWin()
                        }
                    }
                    is CheckInOutcome.CaughtLying -> {
                        val speak = updatedProfile.resolvedInsultLevel() != InsultLevel.OFF
                        soundEngine.playCaughtLyingBuzzerAndVoice(outcome.insultLine, speak)
                        repository.postBuddyEventIfEnabled(
                            currentUserId,
                            "slip",
                            "${updatedProfile.nickname} had a slip today."
                        )
                    }
                    is CheckInOutcome.HonestFail -> {
                        soundEngine.playTap()
                        repository.postBuddyEventIfEnabled(
                            currentUserId,
                            "slip",
                            "${updatedProfile.nickname} checked in honestly about a slip today."
                        )
                    }
                    is CheckInOutcome.StoppedEarly -> soundEngine.playTap()
                }

                onOutcomeReady(outcome)
            } finally {
                isSubmittingCheckIn = false
            }
        }
    }

    fun appealLastCaughtLie() {
        viewModelScope.launch {
            profileMutex.withLock {
                val profile = currentProfileOrNull() ?: return@withLock
                val weekId = HonestyEngine.currentIsoWeekId()
                if (profile.lastAppealWeekId == weekId) {
                    _statusBanner.value = "You already used this week's platform-reliability appeal."
                    return@withLock
                }
                val (newXp, newLevel, newDaily) = HonestyEngine.applyXpChange(
                    profile.xp, profile.level, profile.dailyXpEarned, 25L
                )
                val updated = profile.copy(
                    xp = newXp,
                    level = newLevel,
                    dailyXpEarned = newDaily,
                    lastAppealWeekId = weekId,
                    slipsCount = (profile.slipsCount - 1L).coerceAtLeast(0L)
                )
                repository.saveUserProfile(updated, isCreate = false)
                repository.appealCaughtLieSession(currentUserId, _lastUrgeSessionId.value)
                _statusBanner.value = "Penalty refunded via weekly appeal."
            }
        }
    }

    fun claimDailyQuest(questKey: String) {
        if (!claimingQuestKeys.add(questKey)) return
        viewModelScope.launch {
            try {
                profileMutex.withLock {
                    val profile = currentProfileOrNull() ?: return@withLock
                    val (eligible, alreadyClaimed, rewardXp) = when (questKey) {
                        "urge" -> Triple(profile.dailyQuestUrgesDone >= 1L, profile.dailyUrgeClaimed, 20L)
                        "pushups" -> Triple(profile.dailyQuestPushupsDone >= 20L, profile.dailyPushupsClaimed, 10L)
                        "honest" -> Triple(profile.dailyQuestHonestDone >= 1L, profile.dailyHonestClaimed, 10L)
                        else -> Triple(false, true, 0L)
                    }
                    if (!eligible || alreadyClaimed) return@withLock

                    val (newXp, newLevel, newDaily) = HonestyEngine.applyXpChange(
                        profile.xp, profile.level, profile.dailyXpEarned, rewardXp
                    )
                    val updated = when (questKey) {
                        "urge" -> profile.copy(
                            xp = newXp, level = newLevel, dailyXpEarned = newDaily,
                            weeklyXp = profile.weeklyXp + (newDaily - profile.dailyXpEarned).coerceAtLeast(0L),
                            dailyUrgeClaimed = true
                        )
                        "pushups" -> profile.copy(
                            xp = newXp, level = newLevel, dailyXpEarned = newDaily,
                            weeklyXp = profile.weeklyXp + (newDaily - profile.dailyXpEarned).coerceAtLeast(0L),
                            dailyPushupsClaimed = true
                        )
                        else -> profile.copy(
                            xp = newXp, level = newLevel, dailyXpEarned = newDaily,
                            weeklyXp = profile.weeklyXp + (newDaily - profile.dailyXpEarned).coerceAtLeast(0L),
                            dailyHonestClaimed = true
                        )
                    }
                    localPrefs.addCoins(15)
                    repository.saveUserProfile(updated, isCreate = false)
                    if (newLevel > profile.level) soundEngine.playLevelUp() else soundEngine.playQuestComplete()
                }
            } finally {
                claimingQuestKeys.remove(questKey)
            }
        }
    }

    fun claimWeeklyChest() {
        if (isClaimingWeeklyChest) return
        isClaimingWeeklyChest = true
        viewModelScope.launch {
            try {
                profileMutex.withLock {
                    val profile = currentProfileOrNull() ?: return@withLock
                    val weekId = HonestyEngine.currentIsoWeekId()
                    val cleanDays = Integer.bitCount(profile.weeklyCleanDaysMask.toInt())
                    if (cleanDays < 7 && profile.streakDays < 7L) {
                        _statusBanner.value = "Keep 7 slip-free days to unlock the weekly chest."
                        return@withLock
                    }
                    if (profile.weeklyChestClaimed || profile.weeklyChestClaimedWeek == weekId) return@withLock
                    val (newXp, newLevel, newDaily) = HonestyEngine.applyXpChange(
                        profile.xp, profile.level, profile.dailyXpEarned, 100L
                    )
                    val updated = profile.copy(
                        xp = newXp,
                        level = newLevel,
                        dailyXpEarned = newDaily,
                        weeklyXp = profile.weeklyXp + 100L,
                        weeklyChestClaimed = true,
                        weeklyChestClaimedWeek = weekId
                    )
                    localPrefs.addCoins(75)
                    repository.saveUserProfile(updated, isCreate = false)
                    soundEngine.playMilestoneFanfare()
                    _chestRewardDialog.value = "Weekly Chest Opened! +100 XP & +75 Lastic Coins unlocked."
                }
            } finally {
                isClaimingWeeklyChest = false
            }
        }
    }

    fun updateProfile(transform: (UserProfile) -> UserProfile) {
        viewModelScope.launch {
            profileMutex.withLock {
                val profile = currentProfileOrNull() ?: return@withLock
                val next = transform(profile)
                if (next.delaySeconds != profile.delaySeconds) {
                    localPrefs.setDelaySeconds(next.delaySeconds.toInt())
                }
                if (next.neutralNotifications != profile.neutralNotifications) {
                    localPrefs.setNeutralNotifications(next.neutralNotifications)
                }
                val res = repository.saveUserProfile(next, isCreate = false)
                if (res.isFailure) {
                    _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to save changes"
                }
            }
        }
    }

    fun logMeal(label: String, calories: Long) {
        viewModelScope.launch {
            profileMutex.withLock {
                val profile = currentProfileOrNull() ?: return@withLock
                val res = repository.logMeal(currentUserId, label, calories)
                if (res.isSuccess) {
                    val updated = profile.copy(caloriesEatenToday = profile.caloriesEatenToday + calories)
                    repository.saveUserProfile(updated, isCreate = false)
                    soundEngine.playTap()
                } else {
                    _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Could not log meal"
                }
            }
        }
    }

    fun flagEatingSupportAndDisableCalories() {
        updateProfile {
            it.copy(caloriesEnabled = false, eatingSupportFlagged = true)
        }
    }

    fun createBuddyInvite() {
        val profile = currentProfileOrNull() ?: return
        viewModelScope.launch {
            val res = repository.createBuddyInvite(currentUserId, profile.nickname)
            if (res.isSuccess) {
                val code = res.getOrThrow()
                updateProfile { it.copy(buddyCode = code) }
                _statusBanner.value = "Buddy invite code created: $code"
            } else {
                _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Could not create invite"
            }
        }
    }

    fun acceptBuddyInvite(code: String) {
        val profile = currentProfileOrNull() ?: return
        viewModelScope.launch {
            val res = repository.acceptBuddyInvite(currentUserId, code, profile.nickname)
            if (res.isSuccess) {
                _statusBanner.value = "Buddy linked! You can disconnect anytime."
            } else {
                _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Invalid invite code"
            }
        }
    }

    fun updateBuddyToggles(link: BuddyLink, slip: Boolean, lag: Boolean, milestones: Boolean, weekly: Boolean) {
        viewModelScope.launch {
            repository.updateBuddyToggles(link.id, slip, lag, milestones, weekly)
        }
    }

    fun disconnectBuddy(linkId: String) {
        viewModelScope.launch {
            repository.disconnectBuddy(linkId)
            updateProfile { it.copy(buddyCode = "") }
            _statusBanner.value = "Buddy link disconnected."
        }
    }

    fun setPinCode(pin: String?) {
        viewModelScope.launch {
            localPrefs.setPin(pin)
            _pinUnlocked.value = true
            updateProfile { it.copy(pinEnabled = !pin.isNullOrBlank()) }
        }
    }

    suspend fun verifyPin(attempt: String): Boolean {
        val ok = localPrefs.verifyPin(attempt)
        if (ok) _pinUnlocked.value = true
        return ok
    }

    fun unlockPinBypassForNoPin() {
        _pinUnlocked.value = true
    }

    fun setStrictMathGuard(enabled: Boolean) {
        viewModelScope.launch {
            localPrefs.setStrictMathGuard(enabled)
        }
    }

    fun dismissPermissionWizard() {
        viewModelScope.launch {
            localPrefs.setPermissionWizardDismissed(true)
        }
    }

    fun selectOrUnlockMascot(style: MascotStyle, isNewPurchase: Boolean) {
        viewModelScope.launch {
            localPrefs.unlockAndEquipMascot(style)
            if (isNewPurchase) soundEngine.playMilestoneFanfare() else soundEngine.playTap()
            _statusBanner.value = if (isNewPurchase) "${style.title} unlocked & equipped!" else "${style.title} equipped!"
        }
    }

    fun selectOrUnlockTheme(style: AppThemeStyle, isNewPurchase: Boolean) {
        viewModelScope.launch {
            localPrefs.unlockAndEquipTheme(style)
            if (isNewPurchase) soundEngine.playMilestoneFanfare() else soundEngine.playTap()
            _statusBanner.value = if (isNewPurchase) "${style.title} theme unlocked & applied!" else "${style.title} theme applied!"
        }
    }

    fun selectOrUnlockLogo(style: AppLogoStyle, isNewPurchase: Boolean) {
        viewModelScope.launch {
            localPrefs.unlockAndEquipLogo(style)
            if (isNewPurchase) soundEngine.playMilestoneFanfare() else soundEngine.playTap()
            _statusBanner.value = if (isNewPurchase) "${style.title} logo unlocked!" else "${style.title} logo selected!"
        }
    }

    fun saveCustomMascot(spec: CustomMascotSpec, isNewPurchase: Boolean) {
        viewModelScope.launch {
            localPrefs.saveCustomMascot(spec, equipImmediately = true)
            if (isNewPurchase) soundEngine.playShopUnlockJingle() else soundEngine.playQuestComplete()
            _statusBanner.value = "${spec.name} is now your active companion!"
        }
    }

    fun saveCustomTheme(spec: CustomThemeSpec) {
        viewModelScope.launch {
            localPrefs.saveCustomTheme(spec, equipImmediately = true)
            soundEngine.playQuestComplete()
            _statusBanner.value = "Custom theme applied!"
        }
    }

    fun saveCustomLogo(spec: CustomLogoSpec) {
        viewModelScope.launch {
            localPrefs.saveCustomLogo(spec, equipImmediately = true)
            soundEngine.playQuestComplete()
            _statusBanner.value = "Custom logo applied!"
        }
    }

    fun setCurrencyPreference(code: String) {
        viewModelScope.launch {
            localPrefs.saveCurrencyOverride(code)
            soundEngine.playTap()
            refreshExchangeRatesIfNeeded(force = false)
        }
    }

    private suspend fun refreshExchangeRatesIfNeeded(force: Boolean) {
        val prefs = localPrefs.prefsFlow.first()
        val now = System.currentTimeMillis()
        val cachedRates = CurrencyCatalog.decodeRatesJson(prefs.currencyRatesJson)
        val isFresh = cachedRates.size > 1 &&
            prefs.currencyRatesFetchedMs > 0L &&
            (now - prefs.currencyRatesFetchedMs) < CurrencyCatalog.CACHE_TTL_MS
        if (!force && isFresh) return

        val fetched = CurrencyRateClient.fetchLatestUsdRates()
        if (fetched != null) {
            localPrefs.saveCurrencyRates(fetched, now)
        }
    }

    fun buyCustomPartWithCoins(partKey: String, label: String, coinCost: Int, onUnlocked: () -> Unit = {}) {
        viewModelScope.launch {
            if (localPrefs.spendCoinsAndUnlockCustomPart(partKey, coinCost)) {
                soundEngine.playShopUnlockJingle()
                _statusBanner.value = "$label unlocked for $coinCost Coins!"
                onUnlocked()
            } else {
                _statusBanner.value = "Need $coinCost Coins for $label!"
            }
        }
    }

    fun purchaseCoinPack(pack: CoinPack) {
        viewModelScope.launch {
            val next = localPrefs.purchaseCoinPack(pack)
            soundEngine.playShopUnlockJingle()
            _statusBanner.value = "Purchased ${pack.title}! +${pack.coins} Coins (Balance: $next)"
        }
    }

    fun uploadGalleryMascot(context: Context, uri: Uri) {
        viewModelScope.launch {
            val res = GalleryImageStorage.saveMascotFromUri(context.applicationContext, uri)
            if (res.isSuccess) {
                localPrefs.saveGalleryMascotImage(res.getOrThrow())
                soundEngine.playShopUnlockJingle()
                _statusBanner.value = "Gallery Photo Buddy updated & equipped!"
            } else {
                _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Could not load photo."
            }
        }
    }

    fun uploadGalleryLogo(context: Context, uri: Uri) {
        viewModelScope.launch {
            val res = GalleryImageStorage.saveLogoFromUri(context.applicationContext, uri)
            if (res.isSuccess) {
                localPrefs.saveGalleryLogoImage(res.getOrThrow())
                soundEngine.playShopUnlockJingle()
                _statusBanner.value = "Custom gallery logo applied!"
            } else {
                _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Could not load logo photo."
            }
        }
    }

    fun claimDailyBonus() {
        if (isClaimingDailyBonus) return
        isClaimingDailyBonus = true
        viewModelScope.launch {
            try {
                val today = LocalDate.now().toString()
                val (coins, streakDay) = localPrefs.claimDailyBonus(today)
                if (coins > 0) {
                    soundEngine.playShopUnlockJingle()
                    _statusBanner.value = "Day $streakDay Daily Gift! +$coins Lastic Coins added!"
                } else {
                    _statusBanner.value = "Today's daily chest is already claimed. Come back tomorrow!"
                }
            } finally {
                isClaimingDailyBonus = false
            }
        }
    }

    fun buyMascotWithCoins(style: MascotStyle, onUnlocked: () -> Unit = {}) {
        viewModelScope.launch {
            if (localPrefs.spendCoinsAndUnlockMascot(style)) {
                soundEngine.playShopUnlockJingle()
                _statusBanner.value = "${style.title} unlocked with ${style.coinPrice} Coins!"
                onUnlocked()
            } else {
                _statusBanner.value = "Need ${style.coinPrice} Coins. Play Arcade mini-games or watch ads!"
            }
        }
    }

    fun buyThemeWithCoins(style: AppThemeStyle) {
        viewModelScope.launch {
            if (localPrefs.spendCoinsAndUnlockTheme(style)) {
                soundEngine.playShopUnlockJingle()
                _statusBanner.value = "${style.title} unlocked with ${style.coinPrice} Coins!"
            } else {
                _statusBanner.value = "Need ${style.coinPrice} Coins. Play Arcade mini-games or watch ads!"
            }
        }
    }

    fun buyLogoWithCoins(style: AppLogoStyle, onUnlocked: () -> Unit = {}) {
        viewModelScope.launch {
            if (localPrefs.spendCoinsAndUnlockLogo(style)) {
                soundEngine.playShopUnlockJingle()
                _statusBanner.value = "${style.title} unlocked with ${style.coinPrice} Coins!"
                onUnlocked()
            } else {
                _statusBanner.value = "Need ${style.coinPrice} Coins. Play Arcade mini-games or watch ads!"
            }
        }
    }

    fun recordWatchedAdForMascot(style: MascotStyle, onUnlockedNow: () -> Unit = {}) {
        viewModelScope.launch {
            val (count, unlocked) = localPrefs.recordWatchedAdForMascot(style)
            localPrefs.addCoins(5)
            if (unlocked) {
                soundEngine.playShopUnlockJingle()
                _statusBanner.value = "${style.title} unlocked via ${style.adsRequired} Ads! (+5 bonus Coins)"
                onUnlockedNow()
            } else {
                soundEngine.playCoinPickup()
                _statusBanner.value = "${style.title}: $count/${style.adsRequired} ads watched (+5 Coins!)"
            }
        }
    }

    fun recordWatchedAdForTheme(style: AppThemeStyle) {
        viewModelScope.launch {
            val (count, unlocked) = localPrefs.recordWatchedAdForTheme(style)
            localPrefs.addCoins(5)
            if (unlocked) {
                soundEngine.playShopUnlockJingle()
                _statusBanner.value = "${style.title} unlocked via ${style.adsRequired} Ads! (+5 bonus Coins)"
            } else {
                soundEngine.playCoinPickup()
                _statusBanner.value = "${style.title}: $count/${style.adsRequired} ads watched (+5 Coins!)"
            }
        }
    }

    fun recordWatchedAdForLogo(style: AppLogoStyle, onUnlockedNow: () -> Unit = {}) {
        viewModelScope.launch {
            val (count, unlocked) = localPrefs.recordWatchedAdForLogo(style)
            localPrefs.addCoins(5)
            if (unlocked) {
                soundEngine.playShopUnlockJingle()
                _statusBanner.value = "${style.title} unlocked via ${style.adsRequired} Ads! (+5 bonus Coins)"
                onUnlockedNow()
            } else {
                soundEngine.playCoinPickup()
                _statusBanner.value = "${style.title}: $count/${style.adsRequired} ads watched (+5 Coins!)"
            }
        }
    }

    fun claimBonusCoinsFromAd(coins: Int = 15) {
        viewModelScope.launch {
            localPrefs.addCoins(coins)
            localPrefs.incrementAdsWatchedTotal()
            soundEngine.playCoinPickup()
            _statusBanner.value = "+$coins Lastic Coins added from rewarded ad!"
        }
    }

    fun claimDoubleArcadeCoins(extraCoins: Int) {
        if (extraCoins <= 0) return
        viewModelScope.launch {
            localPrefs.addCoins(extraCoins)
            localPrefs.incrementAdsWatchedTotal()
            soundEngine.playShopUnlockJingle()
            _statusBanner.value = "2x Reward! +$extraCoins bonus Lastic Coins added!"
        }
    }

    fun tryConsumeArcadePlay(isPro: Boolean, onAllowed: () -> Unit, onLimitReached: () -> Unit) {
        if (isStartingArcadePlay) return
        isStartingArcadePlay = true
        viewModelScope.launch {
            try {
                val today = LocalDate.now().toString()
                if (localPrefs.consumeArcadePlay(today, isPro)) {
                    onAllowed()
                } else {
                    soundEngine.playMemeBonk()
                    onLimitReached()
                }
            } finally {
                isStartingArcadePlay = false
            }
        }
    }

    fun grantExtraArcadeGamesFromAd() {
        viewModelScope.launch {
            val today = LocalDate.now().toString()
            localPrefs.grantExtraArcadePlaysFromAd(today, LocalSecurityPrefs.AD_EXTRA_GAMES)
            soundEngine.playShopUnlockJingle()
            _statusBanner.value = "+${LocalSecurityPrefs.AD_EXTRA_GAMES} extra Arcade games unlocked for today!"
        }
    }

    fun submitArcadeWin(gameKey: String, scoreOrMs: Int, coinsEarned: Int, xpBonus: Long = 10L) {
        viewModelScope.launch {
            localPrefs.recordArcadeResult(gameKey, scoreOrMs, coinsEarned)
            profileMutex.withLock {
                val profile = currentProfileOrNull()
                if (profile != null && xpBonus > 0L) {
                    val (newXp, newLevel, newDaily) = HonestyEngine.applyXpChange(
                        profile.xp, profile.level, profile.dailyXpEarned, xpBonus
                    )
                    val gained = (newDaily - profile.dailyXpEarned).coerceAtLeast(0L)
                    val updated = profile.copy(
                        xp = newXp,
                        level = newLevel,
                        dailyXpEarned = newDaily,
                        weeklyXp = profile.weeklyXp + gained
                    )
                    repository.saveUserProfile(updated, isCreate = false)
                    if (newLevel > profile.level) {
                        soundEngine.playLevelUp()
                    } else {
                        soundEngine.playCoinPickup()
                    }
                } else {
                    soundEngine.playCoinPickup()
                }
            }
            _statusBanner.value = "Arcade Win! +$coinsEarned Lastic Coins earned!"
        }
    }

    fun deleteAllMyData(onDeleted: () -> Unit) {
        viewModelScope.launch {
            val res = repository.deleteAllUserData(currentUserId)
            localPrefs.clearAll()
            ProtectionMonitor.resetSessionEvidence()
            if (res.isSuccess) {
                onDeleted()
            } else {
                _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to delete data"
            }
        }
    }

    fun currentProfileOrNull(): UserProfile? =
        (profileState.value as? UiState.Success)?.data
}
