package com.example.data.engine

import com.example.data.model.BadgeItem
import com.example.data.model.InsultLevel
import com.example.data.model.RankTier
import com.example.data.model.UserProfile
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.time.temporal.WeekFields
import java.util.Locale
import kotlin.math.roundToInt

enum class CheckInClaim(val wireValue: String) {
    BEAT_URGE("beat"),
    FAILED("failed"),
    WATCHED_STOPPED("stopped_early")
}

sealed interface CheckInOutcome {
    data class HonestWin(
        val xpAwarded: Long,
        val leveledUp: Boolean,
        val newLevel: Long,
        val newUrgesBeaten: Long,
        val whatAppSaw: String,
        val milestoneReached: Int?
    ) : CheckInOutcome

    data class CaughtLying(
        val xpPenalty: Long,
        val whatAppSaw: String,
        val insultLine: String,
        val canAppealThisWeek: Boolean
    ) : CheckInOutcome

    data class HonestFail(
        val xpAwarded: Long,
        val message: String,
        val showSupportResources: Boolean
    ) : CheckInOutcome

    data class StoppedEarly(
        val xpAwarded: Long,
        val streakReset: Boolean,
        val message: String
    ) : CheckInOutcome
}

data class KidSafeContentItem(
    val id: String,
    val title: String,
    val category: String,
    val durationMinutes: Int,
    val summary: String,
    val proOnly: Boolean = false,
    val whereToWatch: String = "",
    val searchQuery: String = ""
)

object HonestyEngine {

    const val DAILY_XP_CAP = 200L
    const val DAY_MS = 86_400_000L
    const val MIN_DELAY_SECONDS = 360
    const val MAX_DELAY_SECONDS = 600
    const val DEFAULT_DELAY_SECONDS = 360

    /** XP needed to advance from [level] to [level] + 1: 100 + 100 * level */
    fun xpNeededForLevel(level: Long): Long = 100L + 100L * level.coerceAtLeast(1L)

    fun applyXpChange(
        currentXp: Long,
        currentLevel: Long,
        currentDailyXp: Long,
        delta: Long
    ): Triple<Long, Long, Long> {
        var xp = currentXp.coerceAtLeast(0L)
        var level = currentLevel.coerceAtLeast(1L)
        var daily = currentDailyXp.coerceIn(0L, DAILY_XP_CAP)

        if (delta > 0L) {
            val allowed = (DAILY_XP_CAP - daily).coerceAtLeast(0L)
            val actualGain = delta.coerceAtMost(allowed)
            xp += actualGain
            daily += actualGain
            while (xp >= xpNeededForLevel(level)) {
                xp -= xpNeededForLevel(level)
                level += 1L
            }
        } else if (delta < 0L) {
            xp = (xp + delta).coerceAtLeast(0L)
        }
        return Triple(xp, level, daily)
    }

    /**
     * Exact full 24-hour clean days elapsed since [streakStartMs].
     * Beating urges on Day 0 stays at 0 days until a full 24 hours pass.
     */
    fun computeCleanDaysFromStart(streakStartMs: Long, nowMs: Long): Long {
        if (streakStartMs <= 0L || nowMs <= streakStartMs) return 0L
        return (nowMs - streakStartMs) / DAY_MS
    }

    /** Milliseconds remaining until the next full 24-hour day milestone. */
    fun remainingMsUntilNextDay(streakStartMs: Long, nowMs: Long): Long {
        if (streakStartMs <= 0L || nowMs <= streakStartMs) return DAY_MS
        val remainder = (nowMs - streakStartMs) % DAY_MS
        return if (remainder == 0L) DAY_MS else DAY_MS - remainder
    }

    fun formatNextDayCountdown(remainingMs: Long): String {
        val totalMinutes = (remainingMs.coerceAtLeast(0L) + 59_999L) / 60_000L
        val hours = totalMinutes / 60L
        val minutes = totalMinutes % 60L
        return when {
            hours > 0L -> "${hours}h ${minutes}m"
            minutes > 0L -> "${minutes}m"
            else -> "< 1m"
        }
    }

    /**
     * Computes the maximum plausible clean days given account creation or earliest urge timestamp,
     * returning null if neither timestamp is available.
     */
    fun maxPlausibleDays(createdAtMs: Long?, earliestUrgeMs: Long?, nowMs: Long): Long? {
        val referenceMs = when {
            createdAtMs != null && createdAtMs > 0L && earliestUrgeMs != null && earliestUrgeMs > 0L ->
                minOf(createdAtMs, earliestUrgeMs)
            createdAtMs != null && createdAtMs > 0L -> createdAtMs
            earliestUrgeMs != null && earliestUrgeMs > 0L -> earliestUrgeMs
            else -> return null
        }
        return if (nowMs <= referenceMs) 0L else (nowMs - referenceMs) / DAY_MS
    }

    /**
     * Resolves the persisted streak start anchor (epoch ms). If no valid anchor exists yet,
     * repairs previously inflated urge-counted streaks using [createdAtMs] or [earliestUrgeMs].
     */
    fun reconcileStreakStartMs(
        existingStartMs: Long,
        savedStreakDays: Long,
        createdAtMs: Long?,
        earliestUrgeMs: Long?,
        nowMs: Long
    ): Long {
        if (existingStartMs in 1L..nowMs) return existingStartMs
        val maxDays = maxPlausibleDays(createdAtMs, earliestUrgeMs, nowMs)
        val safeDays = if (maxDays != null) {
            savedStreakDays.coerceIn(0L, maxDays)
        } else {
            savedStreakDays.coerceAtLeast(0L)
        }
        return (nowMs - safeDays * DAY_MS).coerceAtLeast(1L)
    }

    @Deprecated("Use computeCleanDaysFromStart with persisted streakStartMs for exact 24h days")
    fun computeNextCleanStreakDays(
        currentStreakDays: Long,
        lastCleanDate: String,
        today: LocalDate = LocalDate.now()
    ): Long {
        if (currentStreakDays <= 0L) return 1L
        val last = runCatching { LocalDate.parse(lastCleanDate) }.getOrNull() ?: return currentStreakDays
        val daysBetween = ChronoUnit.DAYS.between(last, today)
        return if (daysBetween > 0L) currentStreakDays + daysBetween else currentStreakDays
    }

    @Deprecated("Use computeCleanDaysFromStart with persisted streakStartMs for exact 24h days")
    fun advanceStreakForNewDay(
        currentStreakDays: Long,
        lastCleanDate: String,
        today: LocalDate = LocalDate.now()
    ): Pair<Long, Boolean> {
        if (currentStreakDays <= 0L) return currentStreakDays to false
        val last = runCatching { LocalDate.parse(lastCleanDate) }.getOrNull() ?: return currentStreakDays to false
        val daysBetween = ChronoUnit.DAYS.between(last, today)
        return if (daysBetween > 0L) (currentStreakDays + daysBetween) to true else currentStreakDays to false
    }

    fun evaluateCheckIn(
        claim: CheckInClaim,
        canObserveBehavior: Boolean,
        blockedPageOpened: Boolean,
        declinedAllDistractions: Boolean,
        blockedSecondsAfterDecline: Long,
        insultLevel: InsultLevel,
        currentProfile: UserProfile,
        currentWeekId: String,
        seedIndex: Int = 0,
        @Suppress("UNUSED_PARAMETER") today: LocalDate = LocalDate.now(),
        streakDaysAfter: Long = currentProfile.streakDays
    ): CheckInOutcome {
        return when (claim) {
            CheckInClaim.BEAT_URGE -> {
                val caught = canObserveBehavior &&
                    blockedPageOpened &&
                    declinedAllDistractions &&
                    blockedSecondsAfterDecline > 60L
                if (caught) {
                    val mins = (blockedSecondsAfterDecline / 60L).coerceAtLeast(1L)
                    val whatAppSaw =
                        "You said no to every distraction, stayed in for $mins min (${blockedSecondsAfterDecline}s), then tapped I beat the urge. I saw all of it."
                    val insult = pickInsultLine(insultLevel, seedIndex)
                    val canAppeal = currentProfile.lastAppealWeekId != currentWeekId
                    CheckInOutcome.CaughtLying(
                        xpPenalty = 25L,
                        whatAppSaw = whatAppSaw,
                        insultLine = insult,
                        canAppealThisWeek = canAppeal
                    )
                } else {
                    val whatAppSaw = when {
                        !canObserveBehavior ->
                            "Platform monitoring wasn't active, so Blaze trusts your word. Honest streak logged."
                        blockedPageOpened ->
                            "You closed the page ${blockedSecondsAfterDecline}s after declining. I saw it, so no insults. This one counts."
                        else ->
                            "Zero blocked pages opened during this session. Clean win locked in."
                    }
                    val (_, newLevel, _) = applyXpChange(
                        currentProfile.xp,
                        currentProfile.level,
                        currentProfile.dailyXpEarned,
                        25L
                    )
                    val milestone = if (streakDaysAfter > currentProfile.streakDays) {
                        listOf(3, 7, 14, 30, 60, 90, 180, 365).firstOrNull { it.toLong() == streakDaysAfter }
                    } else {
                        null
                    }
                    CheckInOutcome.HonestWin(
                        xpAwarded = 25L,
                        leveledUp = newLevel > currentProfile.level,
                        newLevel = newLevel,
                        newUrgesBeaten = currentProfile.urgesBeaten + 1L,
                        whatAppSaw = whatAppSaw,
                        milestoneReached = milestone
                    )
                }
            }

            CheckInClaim.FAILED -> {
                val newSlips = currentProfile.slipsCount + 1L
                CheckInOutcome.HonestFail(
                    xpAwarded = 5L,
                    message = "Honest failure logged. Your streak resets to 0, but telling the truth kept your record real and earned +5 XP.",
                    showSupportResources = newSlips >= 3L
                )
            }

            CheckInClaim.WATCHED_STOPPED -> {
                val resets = currentProfile.stoppedEarlyResetsStreak
                CheckInOutcome.StoppedEarly(
                    xpAwarded = 5L,
                    streakReset = resets,
                    message = if (resets) {
                        "You pulled the plug early instead of spiraling. Streak resets gently, +5 XP for honesty."
                    } else {
                        "You stopped before finishing and told the truth. +5 XP for honesty."
                    }
                )
            }
        }
    }

    fun evaluateBadges(profile: UserProfile): List<BadgeItem> {
        return listOf(
            BadgeItem("first_win", "First win", "Beat 1 urge", profile.urgesBeaten >= 1L),
            BadgeItem("days_3", "3 days", "3-day streak", profile.bestStreakDays >= 3L),
            BadgeItem("days_7", "7 days", "7-day streak", profile.bestStreakDays >= 7L),
            BadgeItem("urges_10", "10 urges", "Beat 10 urges", profile.urgesBeaten >= 10L),
            BadgeItem("honest_5", "Honest x5", "5 honest check-ins", profile.honestCheckInCount >= 5L),
            BadgeItem("workout_10", "Workout x10", "10 workout tasks", profile.workoutsCompleted >= 10L),
            BadgeItem("night_owl", "Night owl", "Win 11 PM - 4 AM", profile.nightOwlUnlocked),
            BadgeItem("days_30", "30 days", "30-day streak", profile.bestStreakDays >= 30L),
            BadgeItem(
                "phoenix",
                "Phoenix",
                "90 days or Phoenix rank",
                profile.bestStreakDays >= 90L || profile.currentRank() == RankTier.PHOENIX
            )
        )
    }

    /** MET-based calorie estimation (estimates only, never targets or deficits). */
    fun estimateWorkoutCalories(taskKey: String, weightKg: Double): Int {
        val w = weightKg.coerceIn(35.0, 200.0)
        // Standard MET: Pushups vigorous (8.0 for 2 min), Squats moderate-vigorous (5.5 for 3 min), Walking (3.5 for 10 min)
        val (met, minutes) = when (taskKey) {
            "pushups" -> 8.0 to 2.0
            "squats" -> 5.5 to 3.0
            "walk" -> 3.5 to 10.0
            else -> 4.0 to 3.0
        }
        val kcal = met * 3.5 * w / 200.0 * minutes
        return kcal.roundToInt().coerceAtLeast(1)
    }

    fun currentIsoWeekId(date: LocalDate = LocalDate.now()): String {
        val wf = WeekFields.of(Locale.US)
        val week = date.get(wf.weekOfWeekBasedYear())
        val year = date.get(wf.weekBasedYear())
        return String.format(Locale.US, "%d-W%02d", year, week)
    }

    fun dayBitForToday(date: LocalDate = LocalDate.now()): Int {
        val idx = when (date.dayOfWeek) {
            DayOfWeek.MONDAY -> 0
            DayOfWeek.TUESDAY -> 1
            DayOfWeek.WEDNESDAY -> 2
            DayOfWeek.THURSDAY -> 3
            DayOfWeek.FRIDAY -> 4
            DayOfWeek.SATURDAY -> 5
            DayOfWeek.SUNDAY -> 6
        }
        return 1 shl idx
    }

    fun pickInsultLine(level: InsultLevel, seedIndex: Int = 0): String {
        val pool = when (level) {
            InsultLevel.OFF -> offLines
            InsultLevel.MILD -> mildLines
            InsultLevel.HARD -> hardLines
        }
        val idx = ((seedIndex % pool.size) + pool.size) % pool.size
        return pool[idx]
    }

    val gateQuotes: List<Pair<String, String>> = listOf(
        "The first and greatest victory is to conquer yourself." to "Plato",
        "Wait till the enchantment fades and you can see things as they are." to "Epictetus",
        "No man is free who is not master of himself." to "Epictetus",
        "He who controls others may be powerful, but he who masters himself is mightier still." to "Lao Tzu",
        "Between stimulus and response there is a space. In that space is our power." to "Viktor Frankl",
        "Five minutes from now, you will wish you had walked away right now." to "Blaze"
    )

    val lagTapQuotes: List<String> = listOf(
        "Future you is watching. Make them proud.",
        "Stuttering screen, clear conscience. Walk away while it's slow.",
        "Every tap here is one more second to choose your real life.",
        "You already know how empty the next 10 minutes feel. Close the tab.",
        "Last chance before unlocking. Put the phone face down and stand up."
    )

    // 32+ lines per pool aimed strictly at the lie/choice — never body, family, identity, or self-worth.
    private val hardLines: List<String> = listOf(
        "Lying to yourself is the weakest move there is. You couldn't beat the urge and you couldn't tell the truth. Do better.",
        "Weak. Again. Five minutes of a screen, and you sold your self-respect. Embarrassing.",
        "You stared at a blocked tab for minutes and then tapped 'I beat the urge'. Who exactly did you think you were fooling?",
        "A stopwatch has better integrity than that tap. Own the slip next time.",
        "If you're going to cave, at least have the spine to tap 'I failed'.",
        "Fake streaks weigh nothing. You reset to zero because you earned zero.",
        "You declined every workout, stayed in the tab, and still wanted a trophy. Shameless.",
        "Caught in 4K by a counter that only tracks seconds. Stop lying to your own tracker.",
        "Nobody forced you to tap 'I beat the urge'. That lie was 100% yours.",
        "You traded an honest +5 XP for a fake +25 XP and got -25 instead. Clown math.",
        "Cheating a self-control app is like rigging your own scale. You still carry the weight.",
        "Five distractions offered. All five refused. Still claimed victory. Embarrassing.",
        "The urge beat your focus, and then the lie beat your honesty. Two losses in one minute.",
        "You wanted the confetti without the discipline. Not happening here.",
        "A real streak starts the second you stop lying about the last one.",
        "Don't blame the app for calling it out. You knew the timer was watching.",
        "You didn't 'beat the urge'. You hid from the truth button.",
        "Shortcuts only work on tests someone else grades. You live with this one.",
        "Saying 'I beat it' after minutes inside a blocked tab is pure delusion.",
        "Next time you slip, take the +5 XP for honesty instead of burning -25 on a lie.",
        "Your thumb tapped victory while your choices picked defeat. Fix the gap.",
        "Fake wins rot the whole scoreboard. Back to Day 0.",
        "You couldn't last sixty seconds away from the tab, yet expected Blaze to applaud.",
        "Stop negotiating with a lie. Admit the slip, reset, and actually fight tomorrow.",
        "Trying to farm XP off a relapse is rock-bottom excuses. Reset and lock in.",
        "The easiest thing in the room was pressing 'I failed'. You still ducked it.",
        "Every fake check-in makes the next honest day harder to believe in. Cut it out.",
        "You sold a real recovery day for a hollow number on a screen.",
        "Blaze saw the clock. You saw the clock. Only one of us told the truth.",
        "Pride made you tap win; truth just knocked it right back down.",
        "Own the choice or repeat it forever. Your call.",
        "A liar's streak is just zero wearing a costume."
    )

    private val mildLines: List<String> = listOf(
        "Bold strategy tapping 'I beat the urge' after camping in a blocked tab. The timer disagrees.",
        "Nice try, Houdini, except the clock saw you stick around past 60 seconds.",
        "Oh, you beat the urge? Did the blocked tab accidentally stay open by itself?",
        "Blaze isn't mad, just deeply unconvinced by your math.",
        "If wishing counted as winning, your streak would be 999. Back to zero.",
        "Interesting definition of 'beating the urge'. Let's stick to Earth's definition.",
        "Tip for next time: actually close the tab BEFORE claiming victory.",
        "The honesty button was right underneath. You somehow missed it.",
        "Your thumb said victory; the session clock raised an eyebrow.",
        "Attempting to sneak past a timer you installed yourself is peak comedy.",
        "Plot twist: the app actually keeps time. Resetting your streak.",
        "We both know how that minute went. Let's not pretend.",
        "A for imagination, F for credibility. Streak reset.",
        "Honesty pays +5 XP. Creative fiction costs -25 XP.",
        "Blaze checked the receipt. This 'win' is getting returned.",
        "Next time try beating the urge instead of trying to beat the check-in.",
        "Somewhere a stopwatch is sighing loudly.",
        "Not the stealth mission you hoped for. Back to Day 0.",
        "Pretending you didn't slip doesn't un-slip it.",
        "You're paying yourself in Monopoly money with fake check-ins.",
        "Surprise: the timer didn't fall asleep while you scrolled.",
        "You walked right past 'I failed' to pick up a penalty. Bold.",
        "The scoreboard prefers boring truth over exciting fiction.",
        "Blaze respects an honest slip. Fake wins? Not so much.",
        "Caught red-handed by basic arithmetic.",
        "Let's file that tap under 'wishful thinking'.",
        "Try closing the tab first—makes the win screen way more believable.",
        "Your future self asked me to tell you that didn't count.",
        "Honesty is literally cheaper in XP than getting busted.",
        "The illusion lasted 0.2 seconds. Resetting now.",
        "We're building real control, not a highlight reel.",
        "Alright, let's drop the act and start clean."
    )

    private val offLines: List<String> = listOf(
        "Check-in rejected: session timing shows a blocked window stayed open over 60 seconds after declining distractions. Streak reset and -25 XP applied.",
        "Recorded as a slip based on session timing. Honesty keeps your progress accurate. Streak reset.",
        "Discrepancy logged between check-in claim and observed session time. Streak reset to 0.",
        "Observed session duration exceeded 60 seconds in a blocked window. Verdict: slip recorded.",
        "This check-in did not match observed window timing. Streak reset and penalty applied."
    )

    val kidSafeShows: List<KidSafeContentItem> = listOf(
        KidSafeContentItem(
            id = "c1",
            title = "Avatar: The Last Airbender",
            category = "Animation • TV-Y7",
            durationMinutes = 23,
            summary = "Pick any Book 1 or Book 2 episode for gripping action and humor with zero adult triggers.",
            whereToWatch = "Netflix • Paramount+",
            searchQuery = "Avatar The Last Airbender best scenes"
        ),
        KidSafeContentItem(
            id = "c2",
            title = "Gravity Falls",
            category = "Mystery Comedy • TV-Y7",
            durationMinutes = 22,
            summary = "Smart small-town mystery adventure that pulls your brain right out of scrolling autopilot.",
            whereToWatch = "Disney+ • Hulu",
            searchQuery = "Gravity Falls shorts Disney"
        ),
        KidSafeContentItem(
            id = "c3",
            title = "Bluey",
            category = "Feel-Good • TV-Y",
            durationMinutes = 7,
            summary = "Short, surprisingly funny 7-minute episodes for an instant mood and stress reset.",
            whereToWatch = "Disney+ • YouTube",
            searchQuery = "Bluey full episode official"
        ),
        KidSafeContentItem(
            id = "c4",
            title = "Classic Looney Tunes",
            category = "Slapstick • G",
            durationMinutes = 7,
            summary = "Fast-paced Bugs Bunny & Daffy Duck comedy to break the urge loop in minutes.",
            whereToWatch = "Max • YouTube",
            searchQuery = "Classic Looney Tunes official"
        ),
        KidSafeContentItem(
            id = "c5",
            title = "Planet Earth II / III",
            category = "Nature Doc • TV-G",
            durationMinutes = 45,
            summary = "Jaw-dropping wildlife cinematography that cools down dopamine spikes naturally.",
            proOnly = true,
            whereToWatch = "BBC iPlayer • Max • YouTube",
            searchQuery = "BBC Earth Planet Earth scenes"
        ),
        KidSafeContentItem(
            id = "c6",
            title = "Spider-Man: Into the Spider-Verse",
            category = "Animated Film • PG",
            durationMinutes = 117,
            summary = "Rewatch a favorite action sequence or behind-the-scenes animation breakdown.",
            proOnly = true,
            whereToWatch = "Prime Video • Apple TV",
            searchQuery = "Spider-Verse animation breakdown"
        ),
        KidSafeContentItem(
            id = "c7",
            title = "My Neighbor Totoro",
            category = "Studio Ghibli • G",
            durationMinutes = 86,
            summary = "Calm, hand-painted countryside scenes, rain, and cozy pacing to quiet a restless mind.",
            proOnly = true,
            whereToWatch = "Netflix • Max",
            searchQuery = "My Neighbor Totoro trailer"
        ),
        KidSafeContentItem(
            id = "c8",
            title = "How It's Made",
            category = "Craft & Science • G",
            durationMinutes = 22,
            summary = "Hypnotic precision factories, gears, and craftsmanship with zero distractions.",
            proOnly = true,
            whereToWatch = "Discovery+ • YouTube",
            searchQuery = "How Its Made full episode"
        )
    )

    val cookRecipes: List<KidSafeContentItem> = listOf(
        KidSafeContentItem("k1", "5-Min Garlic Butter Eggs", "Quick Fuel", 5, "Crack 2 eggs, toast bread, pan-sear with garlic & black pepper.", whereToWatch = "Kitchen / Stovetop"),
        KidSafeContentItem("k2", "Peanut Banana Oat Bowl", "Sweet Reset", 4, "Microwave oats 90s, slice 1 banana, swirl peanut butter & cinnamon.", whereToWatch = "Kitchen / Microwave"),
        KidSafeContentItem("k3", "Crispy Quesadilla Melt", "Savory", 6, "Tortilla + cheddar + beans in a dry skillet, 2 min per side.", whereToWatch = "Kitchen / Skillet"),
        KidSafeContentItem("k4", "Ice-Cold Ginger Lemon Tea", "Hands Busy", 4, "Boil kettle, steep ginger + lemon, pour over ice to reset senses.", whereToWatch = "Kitchen / Kettle"),
        KidSafeContentItem("k5", "Crispy Smashed Potatoes", "Pro • Comfort", 10, "Boil baby potatoes, press flat, crisp in olive oil & rosemary.", proOnly = true, whereToWatch = "Kitchen / Oven"),
        KidSafeContentItem("k6", "3-Min Cinnamon Mug Cake", "Pro • Sweet", 4, "Whisk flour, milk, maple syrup & cinnamon in a mug, microwave 65s.", proOnly = true, whereToWatch = "Kitchen / Microwave")
    )

    val cleanReels: List<KidSafeContentItem> = listOf(
        KidSafeContentItem(
            id = "r1",
            title = "Japanese Woodworking Joinery",
            category = "Craft Topic • Clean",
            durationMinutes = 3,
            summary = "Search for traditional mortise-and-tenon joinery or hand-plane shaving clips.",
            whereToWatch = "YouTube",
            searchQuery = "Japanese woodworking joinery satisfying"
        ),
        KidSafeContentItem(
            id = "r2",
            title = "Golden Retrievers in Deep Snow",
            category = "Animals Topic • Clean",
            durationMinutes = 2,
            summary = "Quick pure-joy dog snow zoomies clip without slipping into endless feeds.",
            whereToWatch = "YouTube",
            searchQuery = "Golden retriever playing in snow"
        ),
        KidSafeContentItem(
            id = "r3",
            title = "Box Breathing 4-4-4-4 Visual",
            category = "Calm Topic • Clean",
            durationMinutes = 3,
            summary = "Follow a guided 4-second breathing pacer to drop your heart rate fast.",
            whereToWatch = "YouTube",
            searchQuery = "Box breathing 4 4 4 4 guided 3 minutes"
        ),
        KidSafeContentItem(
            id = "r4",
            title = "Latte Art Free-Pour Craft",
            category = "Satisfying Topic • Clean",
            durationMinutes = 3,
            summary = "Steady barista milk pours and espresso craft compilations.",
            proOnly = true,
            whereToWatch = "YouTube",
            searchQuery = "Latte art free pour compilation"
        ),
        KidSafeContentItem(
            id = "r5",
            title = "Miniature Forest Cabin Build",
            category = "Diorama Topic • Clean",
            durationMinutes = 6,
            summary = "Time-lapse crafting a tiny cabin from balsa wood, moss, and resin.",
            proOnly = true,
            whereToWatch = "YouTube",
            searchQuery = "Miniature forest cabin diorama build"
        ),
        KidSafeContentItem(
            id = "r6",
            title = "Heavy Alpine Rain on Tent",
            category = "Ambient Topic • Clean",
            durationMinutes = 10,
            summary = "Steady mountain rain audio-visual grounding clip to calm late-night urges.",
            proOnly = true,
            whereToWatch = "YouTube • Spotify",
            searchQuery = "Heavy rain on tent camping ambience"
        )
    )
}
