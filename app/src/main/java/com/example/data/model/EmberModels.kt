package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class BlazeMood {
    HAPPY, PROUD, WORRIED, CURIOUS, ANGRY
}

enum class InsultLevel(val label: String, val description: String) {
    OFF("Off", "Firm neutral facts only"),
    MILD("Mild", "Dry sarcasm about the lie"),
    HARD("Hard", "Blunt callout when caught lying")
}

enum class RankTier(val displayName: String, val minLevel: Int, val minUrges: Int) {
    SPARK("Spark", 1, 0),
    EMBER("Ember", 2, 3),
    FLAME("Flame", 4, 10),
    BLAZE("Blaze", 7, 25),
    INFERNO("Inferno", 10, 50),
    PHOENIX("Phoenix", 15, 100);

    companion object {
        fun forProgress(level: Int, urgesBeaten: Int, streakDays: Int): RankTier {
            return when {
                streakDays >= 90 || (level >= 15 && urgesBeaten >= 100) -> PHOENIX
                level >= 10 || urgesBeaten >= 50 -> INFERNO
                level >= 7 || urgesBeaten >= 25 -> BLAZE
                level >= 4 || urgesBeaten >= 10 -> FLAME
                level >= 2 || urgesBeaten >= 3 -> EMBER
                else -> SPARK
            }
        }
    }
}

enum class UrgeTile(val key: String, val title: String, val subtitle: String) {
    CARTOONS("cartoons", "Show Ideas", "what to watch"),
    WORKOUT("workout", "Workout", "pushups, squats, walk"),
    COOK("cook", "Cook", "make something"),
    GAMES("games", "Games", "quick rounds"),
    REELS("reels", "Clean Clip Ideas", "safe topics");

    companion object {
        fun fromKey(key: String): UrgeTile? = entries.firstOrNull { it.key == key }
    }
}

enum class SoundPack(
    val key: String,
    val title: String,
    val subtitle: String,
    val proOnly: Boolean
) {
    EMBER_CLASSIC("ember_classic", "Fire Chime", "Warm crackle whoosh + bright chime (Free)", false),
    KAWAII_CHIME("kawaii_chime", "Kawaii Pop Chimes", "Sparkly idol bells & bubbly pop chords (Free)", false),
    MEME_BONK("meme_bonk", "Meme Bonk & Boom", "Classic bonk, bubbly pop & bass-boom wins (Free)", false),
    LOFI_PIANO("lofi_piano", "Lo-Fi Piano Notes", "Soft warm electric piano chords (Free)", false),
    ANIME_IDOL_SYNTH("anime_idol_synth", "Idol Synth Pop", "Bright J-pop synth lead & upbeat chords (Pro)", true),
    TAIKO_FOCUS("taiko_focus", "Taiko Drums", "Deep war-drum hits + wooden clack (Pro)", true),
    CRYSTAL_ZEN("crystal_zen", "Crystal Synth", "Harmonic crystal bell shimmer (Pro)", true),
    ARCADE_8BIT("arcade_8bit", "8-Bit Spark", "Crisp retro chiptune arpeggios & coin SFX (Pro)", true),
    THUNDER_FOCUS("thunder_focus", "Thunder Focus", "Low rumble + lightning snap chord (Pro)", true),
    VICTORY_ORCHESTRA("victory_orchestra", "Brass Fanfare", "Triumphant multi-chord victory song (Pro)", true);

    companion object {
        fun fromKey(key: String): SoundPack = entries.firstOrNull { it.key == key } ?: EMBER_CLASSIC
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val nickname: String = "LasticFriend",
    val adultConfirmed: Boolean = true,
    val problemDuration: String = "1 to 2 years",
    val urgeTriggers: List<String> = emptyList(),
    val goalsWanted: List<String> = emptyList(),
    val goalDays: Long = 30L,
    val streakDays: Long = 0L,
    val bestStreakDays: Long = 0L,
    val lastCleanDate: String = "",
    val xp: Long = 0L,
    val level: Long = 1L,
    val dailyXpEarned: Long = 0L,
    val dailyXpDate: String = "",
    val weeklyXp: Long = 0L,
    val urgesBeaten: Long = 0L,
    val slipsCount: Long = 0L,
    val stoppedEarlyCount: Long = 0L,
    val honestCheckInCount: Long = 0L,
    val workoutsCompleted: Long = 0L,
    val timeWonMinutes: Long = 0L,
    val nightOwlUnlocked: Boolean = false,
    val weeklyChestClaimedWeek: String = "",
    val weeklyCleanDaysMask: Long = 0L,
    val weeklyCleanWeekId: String = "",
    val dailyQuestDate: String = "",
    val dailyQuestUrgesDone: Long = 0L,
    val dailyQuestPushupsDone: Long = 0L,
    val dailyQuestHonestDone: Long = 0L,
    val dailyUrgeClaimed: Boolean = false,
    val dailyPushupsClaimed: Boolean = false,
    val dailyHonestClaimed: Boolean = false,
    val weeklyChestClaimed: Boolean = false,
    val proActive: Boolean = false,
    val proPlan: String = "free",
    val soundPack: String = "ember_classic",
    val insultLevel: String = "HARD",
    val delaySeconds: Long = 30L,
    val stoppedEarlyResetsStreak: Boolean = true,
    val leaderboardOptIn: Boolean = true,
    val caloriesEnabled: Boolean = false,
    val eatingSupportFlagged: Boolean = false,
    val weightKg: Double = 70.0,
    val caloriesBurnedToday: Long = 0L,
    val caloriesEatenToday: Long = 0L,
    val caloriesDate: String = "",
    val highContrast: Boolean = false,
    val reduceMotion: Boolean = false,
    val soundVolume: Double = 0.85,
    val soundMuted: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val respectSilentMode: Boolean = true,
    val notifyRiskHours: Boolean = true,
    val notifyQuietHours: Boolean = true,
    val neutralNotifications: Boolean = true,
    val pinEnabled: Boolean = false,
    val neutralAppIcon: Boolean = false,
    val lastAppealWeekId: String = "",
    val onboardingCompleted: Boolean = false,
    val buddyCode: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toFirestoreMap(isCreate: Boolean): Map<String, Any> {
        val map = mutableMapOf<String, Any>(
            "userId" to userId,
            "nickname" to nickname,
            "adultConfirmed" to adultConfirmed,
            "problemDuration" to problemDuration,
            "urgeTriggers" to urgeTriggers.take(10),
            "goalsWanted" to goalsWanted.take(10),
            "goalDays" to goalDays.coerceIn(1L, 3650L),
            "streakDays" to streakDays.coerceAtLeast(0L),
            "bestStreakDays" to bestStreakDays.coerceAtLeast(0L),
            "lastCleanDate" to lastCleanDate.take(20),
            "xp" to xp.coerceAtLeast(0L),
            "level" to level.coerceAtLeast(1L),
            "dailyXpEarned" to dailyXpEarned.coerceIn(0L, 200L),
            "dailyXpDate" to dailyXpDate.take(20),
            "weeklyXp" to weeklyXp.coerceAtLeast(0L),
            "urgesBeaten" to urgesBeaten.coerceAtLeast(0L),
            "slipsCount" to slipsCount.coerceAtLeast(0L),
            "stoppedEarlyCount" to stoppedEarlyCount.coerceAtLeast(0L),
            "honestCheckInCount" to honestCheckInCount.coerceAtLeast(0L),
            "workoutsCompleted" to workoutsCompleted.coerceAtLeast(0L),
            "timeWonMinutes" to timeWonMinutes.coerceAtLeast(0L),
            "nightOwlUnlocked" to nightOwlUnlocked,
            "weeklyChestClaimedWeek" to weeklyChestClaimedWeek.take(20),
            "weeklyCleanDaysMask" to weeklyCleanDaysMask.coerceIn(0L, 127L),
            "weeklyCleanWeekId" to weeklyCleanWeekId.take(20),
            "dailyQuestDate" to dailyQuestDate.take(20),
            "dailyQuestUrgesDone" to dailyQuestUrgesDone.coerceAtLeast(0L),
            "dailyQuestPushupsDone" to dailyQuestPushupsDone.coerceAtLeast(0L),
            "dailyQuestHonestDone" to dailyQuestHonestDone.coerceAtLeast(0L),
            "dailyUrgeClaimed" to dailyUrgeClaimed,
            "dailyPushupsClaimed" to dailyPushupsClaimed,
            "dailyHonestClaimed" to dailyHonestClaimed,
            "weeklyChestClaimed" to weeklyChestClaimed,
            "proActive" to proActive,
            "proPlan" to proPlan,
            "soundPack" to soundPack.take(30),
            "insultLevel" to insultLevel,
            "delaySeconds" to delaySeconds.coerceIn(10L, 60L),
            "stoppedEarlyResetsStreak" to stoppedEarlyResetsStreak,
            "leaderboardOptIn" to leaderboardOptIn,
            "caloriesEnabled" to caloriesEnabled,
            "eatingSupportFlagged" to eatingSupportFlagged,
            "weightKg" to weightKg.coerceIn(0.0, 350.0),
            "caloriesBurnedToday" to caloriesBurnedToday.coerceAtLeast(0L),
            "caloriesEatenToday" to caloriesEatenToday.coerceAtLeast(0L),
            "caloriesDate" to caloriesDate.take(20),
            "highContrast" to highContrast,
            "reduceMotion" to reduceMotion,
            "soundVolume" to soundVolume.coerceIn(0.0, 1.0),
            "soundMuted" to soundMuted,
            "hapticsEnabled" to hapticsEnabled,
            "respectSilentMode" to respectSilentMode,
            "notifyRiskHours" to notifyRiskHours,
            "notifyQuietHours" to notifyQuietHours,
            "neutralNotifications" to neutralNotifications,
            "pinEnabled" to pinEnabled,
            "neutralAppIcon" to neutralAppIcon,
            "lastAppealWeekId" to lastAppealWeekId.take(20),
            "onboardingCompleted" to onboardingCompleted,
            "buddyCode" to buddyCode.take(20),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        map["createdAt"] = if (isCreate || createdAt == null) {
            FieldValue.serverTimestamp()
        } else {
            createdAt
        }
        return map
    }

    fun resolvedInsultLevel(): InsultLevel =
        InsultLevel.entries.firstOrNull { it.name == insultLevel } ?: InsultLevel.HARD

    fun currentRank(): RankTier =
        RankTier.forProgress(level.toInt(), urgesBeaten.toInt(), streakDays.toInt())
}

@Keep
@IgnoreExtraProperties
data class UrgeSession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val startedAtMs: Long = 0L,
    val localDate: String = "",
    val hourOfDay: Long = 0L,
    val tileChosen: String = "none",
    val finishedActivity: Boolean = false,
    val blockedPageOpened: Boolean = false,
    val blockedSecondsAfterDecline: Long = 0L,
    val claim: String = "pending",
    val verdict: String = "pending",
    val xpDelta: Long = 0L,
    val caloriesBurned: Long = 0L,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MealLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val label: String = "",
    val calories: Long = 0L,
    val localDate: String = "",
    val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val nickname: String = "",
    val rankTier: String = "Spark",
    val weeklyXp: Long = 0L,
    val streakDays: Long = 0L,
    val leagueGroup: String = "",
    val visibleOnBoard: Boolean = true,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BuddyLink(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val ownerNickname: String = "",
    val buddyUid: String = "",
    val buddyNickname: String = "",
    val inviteCode: String = "",
    val status: String = "pending",
    val notifySlip: Boolean = true,
    val notifyLag: Boolean = true,
    val notifyMilestones: Boolean = true,
    val notifyWeekly: Boolean = false,
    val lastEventType: String = "none",
    val lastEventText: String = "",
    val memberUids: List<String> = emptyList(),
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

data class BadgeItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val earned: Boolean
)
