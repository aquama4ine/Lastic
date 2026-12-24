package com.example.data.local

import com.example.data.model.MealLog
import com.example.data.model.UrgeSession
import com.example.data.model.UserProfile
import org.json.JSONArray
import org.json.JSONObject

object LocalAccountJsonCodec {

    fun encodeProfile(p: UserProfile): JSONObject = JSONObject().apply {
        put("userId", p.userId)
        put("nickname", p.nickname)
        put("adultConfirmed", p.adultConfirmed)
        put("problemDuration", p.problemDuration)
        put("urgeTriggers", JSONArray(p.urgeTriggers))
        put("goalsWanted", JSONArray(p.goalsWanted))
        put("goalDays", p.goalDays)
        put("streakDays", p.streakDays)
        put("bestStreakDays", p.bestStreakDays)
        put("lastCleanDate", p.lastCleanDate)
        put("xp", p.xp)
        put("level", p.level)
        put("dailyXpEarned", p.dailyXpEarned)
        put("dailyXpDate", p.dailyXpDate)
        put("weeklyXp", p.weeklyXp)
        put("urgesBeaten", p.urgesBeaten)
        put("slipsCount", p.slipsCount)
        put("stoppedEarlyCount", p.stoppedEarlyCount)
        put("honestCheckInCount", p.honestCheckInCount)
        put("workoutsCompleted", p.workoutsCompleted)
        put("timeWonMinutes", p.timeWonMinutes)
        put("nightOwlUnlocked", p.nightOwlUnlocked)
        put("weeklyChestClaimedWeek", p.weeklyChestClaimedWeek)
        put("weeklyCleanDaysMask", p.weeklyCleanDaysMask)
        put("weeklyCleanWeekId", p.weeklyCleanWeekId)
        put("dailyQuestDate", p.dailyQuestDate)
        put("dailyQuestUrgesDone", p.dailyQuestUrgesDone)
        put("dailyQuestPushupsDone", p.dailyQuestPushupsDone)
        put("dailyQuestHonestDone", p.dailyQuestHonestDone)
        put("dailyUrgeClaimed", p.dailyUrgeClaimed)
        put("dailyPushupsClaimed", p.dailyPushupsClaimed)
        put("dailyHonestClaimed", p.dailyHonestClaimed)
        put("weeklyChestClaimed", p.weeklyChestClaimed)
        put("proActive", p.proActive)
        put("proPlan", p.proPlan)
        put("soundPack", p.soundPack)
        put("insultLevel", p.insultLevel)
        put("delaySeconds", p.delaySeconds)
        put("stoppedEarlyResetsStreak", p.stoppedEarlyResetsStreak)
        put("leaderboardOptIn", p.leaderboardOptIn)
        put("caloriesEnabled", p.caloriesEnabled)
        put("eatingSupportFlagged", p.eatingSupportFlagged)
        put("weightKg", p.weightKg)
        put("caloriesBurnedToday", p.caloriesBurnedToday)
        put("caloriesEatenToday", p.caloriesEatenToday)
        put("caloriesDate", p.caloriesDate)
        put("highContrast", p.highContrast)
        put("reduceMotion", p.reduceMotion)
        put("soundVolume", p.soundVolume)
        put("soundMuted", p.soundMuted)
        put("hapticsEnabled", p.hapticsEnabled)
        put("respectSilentMode", p.respectSilentMode)
        put("notifyRiskHours", p.notifyRiskHours)
        put("notifyQuietHours", p.notifyQuietHours)
        put("neutralNotifications", p.neutralNotifications)
        put("pinEnabled", p.pinEnabled)
        put("neutralAppIcon", p.neutralAppIcon)
        put("lastAppealWeekId", p.lastAppealWeekId)
        put("onboardingCompleted", p.onboardingCompleted)
        put("buddyCode", p.buddyCode)
    }

    fun decodeProfile(obj: JSONObject?): UserProfile? {
        if (obj == null) return null
        val triggers = mutableListOf<String>()
        obj.optJSONArray("urgeTriggers")?.let { arr ->
            for (i in 0 until arr.length()) triggers.add(arr.optString(i))
        }
        val goals = mutableListOf<String>()
        obj.optJSONArray("goalsWanted")?.let { arr ->
            for (i in 0 until arr.length()) goals.add(arr.optString(i))
        }
        return UserProfile(
            id = obj.optString("userId", ""),
            userId = obj.optString("userId", ""),
            nickname = obj.optString("nickname", "LasticFriend"),
            adultConfirmed = obj.optBoolean("adultConfirmed", true),
            problemDuration = obj.optString("problemDuration", "1 to 2 years"),
            urgeTriggers = triggers,
            goalsWanted = goals,
            goalDays = obj.optLong("goalDays", 30L),
            streakDays = obj.optLong("streakDays", 0L),
            bestStreakDays = obj.optLong("bestStreakDays", 0L),
            lastCleanDate = obj.optString("lastCleanDate", ""),
            xp = obj.optLong("xp", 0L),
            level = obj.optLong("level", 1L),
            dailyXpEarned = obj.optLong("dailyXpEarned", 0L),
            dailyXpDate = obj.optString("dailyXpDate", ""),
            weeklyXp = obj.optLong("weeklyXp", 0L),
            urgesBeaten = obj.optLong("urgesBeaten", 0L),
            slipsCount = obj.optLong("slipsCount", 0L),
            stoppedEarlyCount = obj.optLong("stoppedEarlyCount", 0L),
            honestCheckInCount = obj.optLong("honestCheckInCount", 0L),
            workoutsCompleted = obj.optLong("workoutsCompleted", 0L),
            timeWonMinutes = obj.optLong("timeWonMinutes", 0L),
            nightOwlUnlocked = obj.optBoolean("nightOwlUnlocked", false),
            weeklyChestClaimedWeek = obj.optString("weeklyChestClaimedWeek", ""),
            weeklyCleanDaysMask = obj.optLong("weeklyCleanDaysMask", 0L),
            weeklyCleanWeekId = obj.optString("weeklyCleanWeekId", ""),
            dailyQuestDate = obj.optString("dailyQuestDate", ""),
            dailyQuestUrgesDone = obj.optLong("dailyQuestUrgesDone", 0L),
            dailyQuestPushupsDone = obj.optLong("dailyQuestPushupsDone", 0L),
            dailyQuestHonestDone = obj.optLong("dailyQuestHonestDone", 0L),
            dailyUrgeClaimed = obj.optBoolean("dailyUrgeClaimed", false),
            dailyPushupsClaimed = obj.optBoolean("dailyPushupsClaimed", false),
            dailyHonestClaimed = obj.optBoolean("dailyHonestClaimed", false),
            weeklyChestClaimed = obj.optBoolean("weeklyChestClaimed", false),
            proActive = obj.optBoolean("proActive", false),
            proPlan = obj.optString("proPlan", "free"),
            soundPack = obj.optString("soundPack", "ember_classic"),
            insultLevel = obj.optString("insultLevel", "HARD"),
            delaySeconds = obj.optLong("delaySeconds", 360L).coerceIn(360L, 600L),
            stoppedEarlyResetsStreak = obj.optBoolean("stoppedEarlyResetsStreak", true),
            leaderboardOptIn = obj.optBoolean("leaderboardOptIn", true),
            caloriesEnabled = obj.optBoolean("caloriesEnabled", false),
            eatingSupportFlagged = obj.optBoolean("eatingSupportFlagged", false),
            weightKg = obj.optDouble("weightKg", 70.0),
            caloriesBurnedToday = obj.optLong("caloriesBurnedToday", 0L),
            caloriesEatenToday = obj.optLong("caloriesEatenToday", 0L),
            caloriesDate = obj.optString("caloriesDate", ""),
            highContrast = obj.optBoolean("highContrast", false),
            reduceMotion = obj.optBoolean("reduceMotion", false),
            soundVolume = obj.optDouble("soundVolume", 0.85),
            soundMuted = obj.optBoolean("soundMuted", false),
            hapticsEnabled = obj.optBoolean("hapticsEnabled", true),
            respectSilentMode = obj.optBoolean("respectSilentMode", false),
            notifyRiskHours = obj.optBoolean("notifyRiskHours", true),
            notifyQuietHours = obj.optBoolean("notifyQuietHours", true),
            neutralNotifications = obj.optBoolean("neutralNotifications", true),
            pinEnabled = obj.optBoolean("pinEnabled", false),
            neutralAppIcon = obj.optBoolean("neutralAppIcon", false),
            lastAppealWeekId = obj.optString("lastAppealWeekId", ""),
            onboardingCompleted = obj.optBoolean("onboardingCompleted", false),
            buddyCode = obj.optString("buddyCode", "")
        )
    }

    fun encodeUrges(list: List<UrgeSession>): JSONArray = JSONArray().apply {
        list.forEach { u ->
            put(JSONObject().apply {
                put("id", u.id)
                put("userId", u.userId)
                put("startedAtMs", u.startedAtMs)
                put("localDate", u.localDate)
                put("hourOfDay", u.hourOfDay)
                put("tileChosen", u.tileChosen)
                put("finishedActivity", u.finishedActivity)
                put("blockedPageOpened", u.blockedPageOpened)
                put("blockedSecondsAfterDecline", u.blockedSecondsAfterDecline)
                put("claim", u.claim)
                put("verdict", u.verdict)
                put("xpDelta", u.xpDelta)
                put("caloriesBurned", u.caloriesBurned)
            })
        }
    }

    fun decodeUrges(arr: JSONArray?): List<UrgeSession> {
        if (arr == null) return emptyList()
        val result = mutableListOf<UrgeSession>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            result.add(
                UrgeSession(
                    id = o.optString("id", ""),
                    userId = o.optString("userId", ""),
                    startedAtMs = o.optLong("startedAtMs", 0L),
                    localDate = o.optString("localDate", ""),
                    hourOfDay = o.optLong("hourOfDay", 0L),
                    tileChosen = o.optString("tileChosen", "none"),
                    finishedActivity = o.optBoolean("finishedActivity", false),
                    blockedPageOpened = o.optBoolean("blockedPageOpened", false),
                    blockedSecondsAfterDecline = o.optLong("blockedSecondsAfterDecline", 0L),
                    claim = o.optString("claim", "pending"),
                    verdict = o.optString("verdict", "pending"),
                    xpDelta = o.optLong("xpDelta", 0L),
                    caloriesBurned = o.optLong("caloriesBurned", 0L)
                )
            )
        }
        return result.sortedByDescending { it.startedAtMs }
    }

    fun encodeMeals(list: List<MealLog>): JSONArray = JSONArray().apply {
        list.forEach { m ->
            put(JSONObject().apply {
                put("id", m.id)
                put("userId", m.userId)
                put("label", m.label)
                put("calories", m.calories)
                put("localDate", m.localDate)
            })
        }
    }

    fun decodeMeals(arr: JSONArray?): List<MealLog> {
        if (arr == null) return emptyList()
        val result = mutableListOf<MealLog>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            result.add(
                MealLog(
                    id = o.optString("id", ""),
                    userId = o.optString("userId", ""),
                    label = o.optString("label", ""),
                    calories = o.optLong("calories", 0L),
                    localDate = o.optString("localDate", "")
                )
            )
        }
        return result
    }
}
