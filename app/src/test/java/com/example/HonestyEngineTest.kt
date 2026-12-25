package com.example

import com.example.ads.AdMobErrorMapper
import com.example.data.currency.CurrencyCatalog
import com.example.data.engine.CheckInClaim
import com.example.data.engine.CheckInOutcome
import com.example.data.engine.HonestyEngine
import com.example.data.engine.MascotPersonality
import com.example.data.local.LocalAccountCrypto
import com.example.data.local.LocalSecurityPrefs
import com.example.data.model.AppLogoStyle
import com.example.data.model.AppThemeStyle
import com.example.data.model.CoinPack
import com.example.data.model.CustomAccessory
import com.example.data.model.CustomAuraStyle
import com.example.data.model.CustomBaseShape
import com.example.data.model.CustomBlushStyle
import com.example.data.model.CustomCreatorCatalog
import com.example.data.model.CustomEyeStyle
import com.example.data.model.CustomFaceGear
import com.example.data.model.CustomLogoEmblem
import com.example.data.model.CustomLogoSpec
import com.example.data.model.CustomMascotSpec
import com.example.data.model.CustomMouthStyle
import com.example.data.model.CustomOutfitStyle
import com.example.data.model.CustomThemeBase
import com.example.data.model.CustomThemeSpec
import com.example.data.model.MascotDoodleStroke
import com.example.data.model.InsultLevel
import com.example.data.model.MascotStyle
import com.example.data.model.SoundPack
import com.example.data.model.UserProfile
import com.example.protection.EmberBlockerAccessibilityService
import com.example.protection.ProtectionMonitor
import com.example.ui.screens.PianoTrack
import com.example.ui.screens.RhythmDifficulty
import com.example.ui.screens.WordleEngine
import com.example.ui.screens.WordleTileState
import com.example.ui.screens.computeRhythmCoins
import com.example.ui.screens.generatePianoChart
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class HonestyEngineTest {

    @Test
    fun `xp formula follows 100 plus 100 times level and respects daily cap`() {
        assertEquals(200L, HonestyEngine.xpNeededForLevel(1L))
        assertEquals(500L, HonestyEngine.xpNeededForLevel(4L))

        val (xp, lvl, daily) = HonestyEngine.applyXpChange(190L, 1L, 180L, 25L)
        // Daily cap 200 allows +20 XP -> 190 + 20 = 210 -> levels up to level 2 with 10 XP left
        assertEquals(2L, lvl)
        assertEquals(10L, xp)
        assertEquals(200L, daily)
    }

    @Test
    fun `beat urge after declining all and staying over 60s triggers CaughtLying`() {
        val profile = UserProfile(userId = "u1", streakDays = 10L, xp = 100L, level = 2L)
        val outcome = HonestyEngine.evaluateCheckIn(
            claim = CheckInClaim.BEAT_URGE,
            canObserveBehavior = true,
            blockedPageOpened = true,
            declinedAllDistractions = true,
            blockedSecondsAfterDecline = 90L,
            insultLevel = InsultLevel.HARD,
            currentProfile = profile,
            currentWeekId = "2026-W50"
        )
        assertTrue(outcome is CheckInOutcome.CaughtLying)
        assertEquals(25L, (outcome as CheckInOutcome.CaughtLying).xpPenalty)
    }

    @Test
    fun `beat urge when closed within 40s triggers HonestWin`() {
        val profile = UserProfile(userId = "u1", streakDays = 5L, xp = 50L, level = 1L)
        val outcome = HonestyEngine.evaluateCheckIn(
            claim = CheckInClaim.BEAT_URGE,
            canObserveBehavior = true,
            blockedPageOpened = true,
            declinedAllDistractions = true,
            blockedSecondsAfterDecline = 40L,
            insultLevel = InsultLevel.HARD,
            currentProfile = profile,
            currentWeekId = "2026-W50"
        )
        assertTrue(outcome is CheckInOutcome.HonestWin)
        assertEquals(25L, (outcome as CheckInOutcome.HonestWin).xpAwarded)
    }

    @Test
    fun `unsupported platform never insults even with blocked seconds`() {
        val profile = UserProfile(userId = "u1", streakDays = 5L, xp = 50L, level = 1L)
        val outcome = HonestyEngine.evaluateCheckIn(
            claim = CheckInClaim.BEAT_URGE,
            canObserveBehavior = false,
            blockedPageOpened = true,
            declinedAllDistractions = true,
            blockedSecondsAfterDecline = 120L,
            insultLevel = InsultLevel.HARD,
            currentProfile = profile,
            currentWeekId = "2026-W50"
        )
        assertTrue(outcome is CheckInOutcome.HonestWin)
    }

    @Test
    fun `failed and watched stopped award +5 XP and never insult`() {
        val profile = UserProfile(userId = "u1", streakDays = 3L)
        val failOutcome = HonestyEngine.evaluateCheckIn(
            claim = CheckInClaim.FAILED,
            canObserveBehavior = true,
            blockedPageOpened = true,
            declinedAllDistractions = true,
            blockedSecondsAfterDecline = 200L,
            insultLevel = InsultLevel.HARD,
            currentProfile = profile,
            currentWeekId = "2026-W50"
        )
        assertTrue(failOutcome is CheckInOutcome.HonestFail)
        assertEquals(5L, (failOutcome as CheckInOutcome.HonestFail).xpAwarded)

        val stoppedOutcome = HonestyEngine.evaluateCheckIn(
            claim = CheckInClaim.WATCHED_STOPPED,
            canObserveBehavior = true,
            blockedPageOpened = true,
            declinedAllDistractions = true,
            blockedSecondsAfterDecline = 200L,
            insultLevel = InsultLevel.HARD,
            currentProfile = profile,
            currentWeekId = "2026-W50"
        )
        assertTrue(stoppedOutcome is CheckInOutcome.StoppedEarly)
        assertEquals(5L, (stoppedOutcome as CheckInOutcome.StoppedEarly).xpAwarded)
    }

    @Test
    fun `hard and mild insult pools contain at least 30 unique lines`() {
        val hardSet = (0 until 32).map { HonestyEngine.pickInsultLine(InsultLevel.HARD, it) }.toSet()
        val mildSet = (0 until 32).map { HonestyEngine.pickInsultLine(InsultLevel.MILD, it) }.toSet()
        assertTrue(hardSet.size >= 30)
        assertTrue(mildSet.size >= 30)
    }

    @Test
    fun `custom mascot, theme, and logo specs round-trip via encode and decode`() {
        val original = CustomMascotSpec(
            name = "Aqua | Knight",
            baseShape = CustomBaseShape.ANIME_CHIBI,
            shellColorHex = 0xFFE9FBFCL,
            cloakColorHex = 0xFF39C5BBL,
            accentColorHex = 0xFFFF6E9CL,
            eyeStyle = CustomEyeStyle.SPARKLE_ANIME,
            accessory = CustomAccessory.TWIN_PIGTAILS
        )
        val decoded = CustomMascotSpec.decode(original.encode())
        assertEquals("Aqua   Knight", decoded.name)
        assertEquals(CustomBaseShape.ANIME_CHIBI, decoded.baseShape)
        assertEquals(0xFFE9FBFCL, decoded.shellColorHex)
        assertEquals(0xFF39C5BBL, decoded.cloakColorHex)
        assertEquals(0xFFFF6E9CL, decoded.accentColorHex)
        assertEquals(CustomEyeStyle.SPARKLE_ANIME, decoded.eyeStyle)
        assertEquals(CustomAccessory.TWIN_PIGTAILS, decoded.accessory)

        val themeSpec = CustomThemeSpec(base = CustomThemeBase.OBSIDIAN_NIGHT, accentHex = 0xFF8B5CF6L)
        val decodedTheme = CustomThemeSpec.decode(themeSpec.encode())
        assertEquals(CustomThemeBase.OBSIDIAN_NIGHT, decodedTheme.base)
        assertEquals(0xFF8B5CF6L, decodedTheme.accentHex)

        val logoSpec = CustomLogoSpec(emblem = CustomLogoEmblem.CROWN, bgHex = 0xFF3E1828L, iconHex = 0xFFFFD354L)
        val decodedLogo = CustomLogoSpec.decode(logoSpec.encode())
        assertEquals(CustomLogoEmblem.CROWN, decodedLogo.emblem)
        assertEquals(0xFF3E1828L, decodedLogo.bgHex)
        assertEquals(0xFFFFD354L, decodedLogo.iconHex)
    }

    @Test
    fun `customization store enforces free, coin-unlockable, paid-only tiers and daily arcade limits`() {
        // Free starters
        listOf(
            MascotStyle.HOLLOW_BUG,
            MascotStyle.CUSTOM_MASCOT
        ).forEach { style ->
            assertTrue("${style.key} should be free", style.isFree)
            assertFalse(style.isPaidOnly)
        }

        // Coin-unlockable anime & shop mascots (15-25+ games worth at ~20c/game)
        listOf(
            MascotStyle.MIKU_IDOL,
            MascotStyle.TETO_DRILL,
            MascotStyle.WAGURI_SWEET,
            MascotStyle.BEAKO_LIBRARY
        ).forEach { style ->
            assertFalse(style.isFree)
            assertFalse(style.isPaidOnly)
            assertTrue("${style.key} should cost >= 440 coins", style.coinPrice >= 440)
            assertEquals(10, style.adsRequired)
        }

        // Paid-only exclusive characters & gallery uploads
        listOf(
            MascotStyle.REM_MAID,
            MascotStyle.BABY_HORNET,
            MascotStyle.GALLERY_MASCOT
        ).forEach { style ->
            assertTrue("${style.key} should be paid-only", style.isPaidOnly)
            assertFalse(style.isFree)
            assertEquals(0, style.coinPrice)
            assertEquals(0, style.adsRequired)
            assertTrue(style.priceUsd > 0.0)
        }

        // Themes & Logos follow the same Free / Coin-or-Ad / Paid-only + Free Custom Studio split
        assertTrue(AppThemeStyle.HOLLOW_HALLOWNEST.isFree)
        assertTrue(AppThemeStyle.CUSTOM_THEME.isFree)
        assertFalse(AppThemeStyle.MIKU_CYAN.isFree)
        assertFalse(AppThemeStyle.MIKU_CYAN.isPaidOnly)
        assertTrue(AppThemeStyle.MIKU_CYAN.coinPrice >= 400)
        assertTrue(AppThemeStyle.HORNET_SILK.isPaidOnly)
        assertTrue(AppThemeStyle.CYBER_ARCADE.isPaidOnly)
        assertTrue(AppThemeStyle.MIDNIGHT_KNIGHT.isPaidOnly)

        assertTrue(AppLogoStyle.HOLLOW_CREST.isFree)
        assertTrue(AppLogoStyle.CALCULATOR_STEALTH.isFree)
        assertTrue(AppLogoStyle.CUSTOM_LOGO.isFree)
        assertFalse(AppLogoStyle.CYAN_NOTE.isPaidOnly)
        assertTrue(AppLogoStyle.CYAN_NOTE.coinPrice >= 280)
        assertTrue(AppLogoStyle.KNIGHT_SEAL.isPaidOnly)
        assertTrue(AppLogoStyle.HORNET_MASK.isPaidOnly)
        assertTrue(AppLogoStyle.CUSTOM_GALLERY_LOGO.isPaidOnly)

        // Custom studio has free & coin-locked parts
        assertTrue(CustomAccessory.entries.any { it.isFree } && CustomAccessory.entries.any { !it.isFree })
        assertTrue(CustomCreatorCatalog.shellColors.any { it.isFree } && CustomCreatorCatalog.shellColors.any { !it.isFree })
        assertEquals(3, CoinPack.entries.size)

        // Daily Arcade Limit: 5/day free, +3 per ad, unlimited Pro
        assertEquals(5, LocalSecurityPrefs.FREE_DAILY_GAMES)
        assertEquals(3, LocalSecurityPrefs.AD_EXTRA_GAMES)
        val prefs = LocalSecurityPrefs(arcadePlayDate = "2026-12-14", arcadePlaysToday = 5, arcadeBonusPlaysToday = 0)
        assertEquals(0, prefs.remainingArcadePlays("2026-12-14", isPro = false))
        assertEquals(3, prefs.copy(arcadeBonusPlaysToday = 3).remainingArcadePlays("2026-12-14", isPro = false))
        assertEquals(Int.MAX_VALUE, prefs.remainingArcadePlays("2026-12-14", isPro = true))

        // Sound packs & fallback keys
        assertTrue(SoundPack.entries.size >= 10)
        assertFalse(SoundPack.KAWAII_CHIME.proOnly)
        assertEquals(MascotStyle.HOLLOW_BUG, MascotStyle.fromKey("unknown_key"))
        assertEquals(AppThemeStyle.HOLLOW_HALLOWNEST, AppThemeStyle.fromKey("unknown_key"))
        assertEquals(AppLogoStyle.HOLLOW_CREST, AppLogoStyle.fromKey("unknown_key"))
    }

    @Test
    fun `local account crypto validates usernames and verifies salted password hashes`() {
        assertNotNull(LocalAccountCrypto.validateUsername("ab"))
        assertNotNull(LocalAccountCrypto.validateUsername("bad name!"))
        assertNotNull(LocalAccountCrypto.validateUsername("guest"))
        assertNotNull(LocalAccountCrypto.validateUsername("  Guest "))
        assertNull(LocalAccountCrypto.validateUsername("Steady_Bug9"))
        assertEquals("steady_bug9", LocalAccountCrypto.normalizeUsername("  Steady_Bug9 "))

        assertNotNull(LocalAccountCrypto.validatePassword("12345"))
        assertNull(LocalAccountCrypto.validatePassword("secret123"))

        val salt = LocalAccountCrypto.generateSaltHex()
        val hash = LocalAccountCrypto.hashPassword(salt, "secret123")
        assertTrue(LocalAccountCrypto.verifyPassword(salt, "secret123", hash))
        assertFalse(LocalAccountCrypto.verifyPassword(salt, "wrongpass", hash))
        assertFalse(LocalAccountCrypto.verifyPassword("", "secret123", hash))
    }

    @Test
    fun `wordle evaluates exact, present, and duplicate letters accurately`() {
        assertTrue(WordleEngine.targetWords.size >= 200)
        assertTrue(WordleEngine.targetWords.all { it.length == 5 && it.all { ch -> ch in 'A'..'Z' } })

        // Exact win
        assertEquals(
            List(5) { WordleTileState.CORRECT },
            WordleEngine.evaluateWordleGuess("CRANE", "CRANE")
        )

        // Duplicate 'L' & 'A' in guess when target ("PLANT") only has one of each -> extras are ABSENT
        assertEquals(
            listOf(
                WordleTileState.ABSENT,
                WordleTileState.CORRECT,
                WordleTileState.CORRECT,
                WordleTileState.ABSENT,
                WordleTileState.ABSENT
            ),
            WordleEngine.evaluateWordleGuess("LLAMA", "PLANT")
        )

        // Duplicate 'T' in guess ("OTTER") when target ("BATTY") has two Ts (one misplaced, one exact)
        assertEquals(
            listOf(
                WordleTileState.ABSENT,
                WordleTileState.PRESENT,
                WordleTileState.CORRECT,
                WordleTileState.ABSENT,
                WordleTileState.ABSENT
            ),
            WordleEngine.evaluateWordleGuess("OTTER", "BATTY")
        )

        assertTrue(WordleEngine.isPlausibleWordleGuess("CRANE"))
        assertFalse(WordleEngine.isPlausibleWordleGuess("AAAAA"))
        assertFalse(WordleEngine.isPlausibleWordleGuess("ZZZZZ"))
        assertFalse(WordleEngine.isPlausibleWordleGuess("CAT"))
        assertTrue(WordleEngine.targetWords.contains("CHIME"))
        assertFalse(WordleEngine.targetWords.contains("CALIF"))
    }

    @Test
    fun `mascot titles and personalities match kept characters and rhythm coin helper stays bounded`() {
        assertTrue(MascotStyle.MIKU_IDOL.title.contains("Miku"))
        assertTrue(MascotStyle.TETO_DRILL.title.contains("Teto"))
        assertTrue(MascotStyle.WAGURI_SWEET.title.contains("Waguri"))
        assertTrue(MascotStyle.REM_MAID.title.contains("Rem"))
        assertTrue(MascotStyle.BEAKO_LIBRARY.title.contains("Beako"))

        // Verify unprovided mascots were removed
        val keys = MascotStyle.entries.map { it.key }.toSet()
        listOf("marin_cosplay", "alya_silver", "ai_hoshino", "aqua_hoshino", "ram_maid").forEach { removed ->
            assertFalse("$removed should have been removed", removed in keys)
        }

        // Verify custom personalities
        val beako = MascotPersonality.forStyle(MascotStyle.BEAKO_LIBRARY)
        assertEquals(com.example.data.model.BlazeMood.ANGRY, beako.honestFailMood)
        assertTrue(beako.honestFailSpeech(5L).contains("I suppose"))
        assertTrue(beako.honestFailBody.contains("in fact"))

        val rem = MascotPersonality.forStyle(MascotStyle.REM_MAID)
        assertTrue(rem.honestFailSpeech(5L).contains("from zero"))
        assertTrue(rem.honestFailBody.contains("start from zero"))

        assertEquals(10, computeRhythmCoins(hp = 0, score = 0))
        assertEquals(16, computeRhythmCoins(hp = 0, score = 9000))
        assertEquals(15, computeRhythmCoins(hp = 40, score = 0))
        assertEquals(25, computeRhythmCoins(hp = 100, score = 12000))
    }

    @Test
    fun `day streak counts exact 24h elapsed days and auto-repairs inflated streaks`() {
        val dayMs = HonestyEngine.DAY_MS
        val startMs = 1_766_000_000_000L

        // Beating urges within the first 23h59m stays strictly at Day 0
        assertEquals(0L, HonestyEngine.computeCleanDaysFromStart(startMs, startMs))
        assertEquals(0L, HonestyEngine.computeCleanDaysFromStart(startMs, startMs + 5 * 60_000L))
        assertEquals(0L, HonestyEngine.computeCleanDaysFromStart(startMs, startMs + dayMs - 1_000L))

        // Only crossing a full 24h boundary increments the day streak
        assertEquals(1L, HonestyEngine.computeCleanDaysFromStart(startMs, startMs + dayMs))
        assertEquals(3L, HonestyEngine.computeCleanDaysFromStart(startMs, startMs + 3 * dayMs + 60_000L))

        // Remaining countdown formatting
        assertEquals(dayMs - 5 * 60_000L, HonestyEngine.remainingMsUntilNextDay(startMs, startMs + 5 * 60_000L))
        assertEquals("1h 0m", HonestyEngine.formatNextDayCountdown(60 * 60_000L))
        assertEquals("45m", HonestyEngine.formatNextDayCountdown(45 * 60_000L))
        assertEquals("< 1m", HonestyEngine.formatNextDayCountdown(0L))

        // Inflated 8-day streak on a brand-new account auto-repairs to 0 days
        val repairedAnchor = HonestyEngine.reconcileStreakStartMs(
            existingStartMs = 0L,
            savedStreakDays = 8L,
            createdAtMs = startMs - 2 * 60 * 60_000L,
            earliestUrgeMs = null,
            nowMs = startMs
        )
        assertEquals(0L, HonestyEngine.computeCleanDaysFromStart(repairedAnchor, startMs))

        // Existing valid anchor is preserved as-is
        val keptAnchor = HonestyEngine.reconcileStreakStartMs(
            existingStartMs = startMs - 2 * dayMs,
            savedStreakDays = 0L,
            createdAtMs = startMs - 10 * dayMs,
            earliestUrgeMs = null,
            nowMs = startMs
        )
        assertEquals(2L, HonestyEngine.computeCleanDaysFromStart(keptAnchor, startMs))

        // HonestWin on Day 0 (even on 10th urge) never triggers a day milestone
        val profile = UserProfile(userId = "u1", streakDays = 0L, urgesBeaten = 9L)
        val sameDayWin = HonestyEngine.evaluateCheckIn(
            claim = CheckInClaim.BEAT_URGE,
            canObserveBehavior = false,
            blockedPageOpened = false,
            declinedAllDistractions = false,
            blockedSecondsAfterDecline = 0L,
            insultLevel = InsultLevel.OFF,
            currentProfile = profile,
            currentWeekId = "2026-W51",
            streakDaysAfter = 0L
        ) as CheckInOutcome.HonestWin
        assertNull(sameDayWin.milestoneReached)

        // Crossing into Day 3 triggers the 3-day milestone
        val day3Profile = UserProfile(userId = "u1", streakDays = 2L)
        val day3Win = HonestyEngine.evaluateCheckIn(
            claim = CheckInClaim.BEAT_URGE,
            canObserveBehavior = false,
            blockedPageOpened = false,
            declinedAllDistractions = false,
            blockedSecondsAfterDecline = 0L,
            insultLevel = InsultLevel.OFF,
            currentProfile = day3Profile,
            currentWeekId = "2026-W51",
            streakDaysAfter = 3L
        ) as CheckInOutcome.HonestWin
        assertEquals(3, day3Win.milestoneReached)
    }

    @Test
    fun `every mascot has a unique personality and only Beako and Teto are tsundere`() {
        val allStyles = MascotStyle.entries
        val homeZeros = allStyles.map { MascotPersonality.forStyle(it).homeZero }.toSet()
        val reminders = allStyles.map { MascotPersonality.forStyle(it).topStreakReminder(5L) }.toSet()
        assertEquals("Each mascot should have a distinct homeZero line", allStyles.size, homeZeros.size)
        assertEquals("Each mascot should have a distinct reminder line", allStyles.size, reminders.size)

        val tsundereStyles = setOf(MascotStyle.BEAKO_LIBRARY, MascotStyle.TETO_DRILL)
        val tsundereMarkers = listOf("not like", "n-not", "hmph", "baka", "idiot")
        allStyles.forEach { style ->
            val reminder = MascotPersonality.forStyle(style).topStreakReminder(5L).lowercase()
            if (style in tsundereStyles) {
                assertTrue("${style.key} should keep tsundere tone", tsundereMarkers.any { it in reminder })
            } else {
                tsundereMarkers.forEach { marker ->
                    assertFalse("${style.key} should NOT sound tsundere (found '$marker')", marker in reminder)
                }
            }
        }
    }

    @Test
    fun `delay gate bounds stay at least 6 to 10 minutes`() {
        assertEquals(360, HonestyEngine.MIN_DELAY_SECONDS)
        assertEquals(600, HonestyEngine.MAX_DELAY_SECONDS)
        assertTrue(HonestyEngine.DEFAULT_DELAY_SECONDS in 360..600)
        assertEquals(360L, UserProfile().delaySeconds)
        assertEquals(360, LocalSecurityPrefs().delaySeconds)
    }

    @Test
    fun `adult url detector blocks adult sites while allowing normal tabs and recovery queries`() {
        // Adult domains must be blocked
        assertTrue(EmberBlockerAccessibilityService.isAdultUrlOrQuery("https://www.pornhub.com/view_video.php"))
        assertTrue(EmberBlockerAccessibilityService.isAdultUrlOrQuery("xvideos.com"))
        assertTrue(EmberBlockerAccessibilityService.isAdultUrlOrQuery("xnxx.com/video-123"))
        assertTrue(EmberBlockerAccessibilityService.isAdultUrlOrQuery("reddit.com/r/nsfw"))
        assertTrue(EmberBlockerAccessibilityService.isAdultUrlOrQuery("spankbang.com"))
        assertTrue(EmberBlockerAccessibilityService.isAdultUrlOrQuery("nhentai.net"))

        // Normal tabs & safe words & recovery searches must NOT be blocked
        assertFalse(EmberBlockerAccessibilityService.isAdultUrlOrQuery("https://www.google.com/search?q=weather"))
        assertFalse(EmberBlockerAccessibilityService.isAdultUrlOrQuery("https://www.youtube.com/watch?v=dQw4w9WgXcQ"))
        assertFalse(EmberBlockerAccessibilityService.isAdultUrlOrQuery("https://en.wikipedia.org/wiki/Essex"))
        assertFalse(EmberBlockerAccessibilityService.isAdultUrlOrQuery("sussex university admissions"))
        assertFalse(EmberBlockerAccessibilityService.isAdultUrlOrQuery("how to quit porn addiction"))
        assertFalse(EmberBlockerAccessibilityService.isAdultUrlOrQuery("stop watching porn tips"))
        assertFalse(EmberBlockerAccessibilityService.isAdultUrlOrQuery("Search or type URL"))
    }

    @Test
    fun `piano tiles provides 12 synced songs and 6 escalating difficulties`() {
        assertEquals(12, PianoTrack.entries.size)
        assertEquals(6, RhythmDifficulty.entries.size)

        PianoTrack.entries.forEach { track ->
            val events = track.beatEvents
            assertTrue("${track.name} should have real beat events", events.size >= 50)
            for (i in 1 until events.size) {
                assertTrue(
                    "${track.name} events must be chronological",
                    events[i].timeSec >= events[i - 1].timeSec
                )
            }
            val easyCount = generatePianoChart(track, RhythmDifficulty.EASY).size
            val hardCount = generatePianoChart(track, RhythmDifficulty.HARD).size
            val insaneCount = generatePianoChart(track, RhythmDifficulty.INSANE).size
            assertTrue("${track.name} Hard ($hardCount) should exceed Easy ($easyCount)", hardCount > easyCount)
            assertTrue("${track.name} Insane ($insaneCount) should exceed Hard ($hardCount)", insaneCount > hardCount)
        }
    }

    @Test
    fun `daily free coins stay strictly between 50 and 100 every day`() {
        for (day in 1..14) {
            val coins = LocalSecurityPrefs.dailyFreeCoinsForDay(day)
            assertTrue("Day $day daily coins ($coins) must be in 50..100", coins in 50..100)
        }
        assertEquals(50, LocalSecurityPrefs.DAILY_FREE_COINS_MIN)
        assertEquals(100, LocalSecurityPrefs.DAILY_FREE_COINS_MAX)
        assertEquals(50, LocalSecurityPrefs.dailyFreeCoinsForDay(1))
        assertEquals(100, LocalSecurityPrefs.dailyFreeCoinsForDay(7))
    }

    @Test
    fun `custom mascot editor supports legacy specs, expanded parts, and vector doodles`() {
        // Legacy 7-part format remains backward-compatible
        val legacy = CustomMascotSpec.decode("Mochi|bunny|fff7f7fa|ff2e354c|ff67d6e6|star|ears")
        assertEquals("Mochi", legacy.name)
        assertEquals(CustomBaseShape.FLOPPY_BUNNY, legacy.baseShape)
        assertEquals(CustomEyeStyle.STAR_EYES, legacy.eyeStyle)
        assertEquals(CustomAccessory.CAT_EARS, legacy.accessory)
        assertEquals(CustomMouthStyle.AUTO_MOOD, legacy.mouthStyle)
        assertEquals(CustomOutfitStyle.COZY_CLOAK, legacy.outfitStyle)
        assertFalse(legacy.doodleOnly)
        assertTrue(legacy.doodleStrokes.isEmpty())

        // Expanded v2 format roundtrips all new customization fields and doodle strokes
        val strokes = listOf(
            MascotDoodleStroke(
                colorHex = 0xFFFF7A2FL,
                widthNorm = 0.045f,
                points = listOf(0.15f to 0.20f, 0.50f to 0.55f, 0.85f to 0.22f)
            ),
            MascotDoodleStroke(
                colorHex = 0xFF141722L,
                widthNorm = 0.024f,
                points = listOf(0.42f to 0.48f)
            )
        )
        val rich = CustomMascotSpec(
            name = "Star Froggy",
            baseShape = CustomBaseShape.FROGGY_PAL,
            shellColorHex = 0xFFB7E4C7L,
            cloakColorHex = 0xFF4A90D9L,
            accentColorHex = 0xFFFF88AEL,
            eyeStyle = CustomEyeStyle.HEART_EYES,
            accessory = CustomAccessory.WIZARD_HAT,
            mouthStyle = CustomMouthStyle.CAT_W,
            blushStyle = CustomBlushStyle.FRECKLES,
            outfitStyle = CustomOutfitStyle.SCARF_WRAP,
            auraStyle = CustomAuraStyle.SPARKLES,
            faceGear = CustomFaceGear.ROUND_GLASSES,
            eyeColorHex = 0xFFE84F82L,
            outlineColorHex = 0xFF3E2D26L,
            doodleOnly = true,
            doodleStrokes = strokes
        )
        val decoded = CustomMascotSpec.decode(rich.encode())
        assertEquals(rich.name, decoded.name)
        assertEquals(rich.baseShape, decoded.baseShape)
        assertEquals(rich.eyeStyle, decoded.eyeStyle)
        assertEquals(rich.accessory, decoded.accessory)
        assertEquals(rich.mouthStyle, decoded.mouthStyle)
        assertEquals(rich.blushStyle, decoded.blushStyle)
        assertEquals(rich.outfitStyle, decoded.outfitStyle)
        assertEquals(rich.auraStyle, decoded.auraStyle)
        assertEquals(rich.faceGear, decoded.faceGear)
        assertEquals(rich.eyeColorHex, decoded.eyeColorHex)
        assertEquals(rich.outlineColorHex, decoded.outlineColorHex)
        assertTrue(decoded.doodleOnly)
        assertEquals(2, decoded.doodleStrokes.size)
        assertEquals(3, decoded.doodleStrokes[0].points.size)
        assertEquals(0xFFFF7A2FL, decoded.doodleStrokes[0].colorHex)
    }

    @Test
    fun `currency detection, formatting, cache codec, and USD fallback work accurately`() {
        assertEquals("INR", CurrencyCatalog.detectCurrencyCode(Locale.US, "Asia/Kolkata"))
        assertEquals("GBP", CurrencyCatalog.detectCurrencyCode(Locale.US, "Europe/London"))
        assertEquals("EUR", CurrencyCatalog.detectCurrencyCode(Locale.US, "Europe/Berlin"))
        assertEquals("EUR", CurrencyCatalog.detectCurrencyCode(Locale.FRANCE, "UTC"))
        assertEquals("USD", CurrencyCatalog.detectCurrencyCode(Locale.US, "America/New_York"))

        val parsed = CurrencyCatalog.parseFrankfurterRatesResponse(
            """{"amount":1.0,"base":"USD","date":"2026-12-24","rates":{"EUR":0.92,"GBP":0.79,"INR":85.0,"JPY":154.0}}"""
        )
        assertNotNull(parsed)
        assertEquals(85.0, parsed?.get("INR") ?: 0.0, 0.001)

        val sampleRates = mapOf("USD" to 1.0, "INR" to 85.0, "EUR" to 0.92, "GBP" to 0.79, "JPY" to 154.0)
        val roundtrip = CurrencyCatalog.decodeRatesJson(CurrencyCatalog.encodeRatesJson(sampleRates))
        assertEquals(85.0, roundtrip["INR"] ?: 0.0, 0.001)
        assertEquals(0.92, roundtrip["EUR"] ?: 0.0, 0.001)

        val inrText = CurrencyCatalog.formatAmount(1.99, "INR", roundtrip)
        assertTrue("Expected INR symbol in '$inrText'", inrText.contains("₹"))
        val eurText = CurrencyCatalog.formatAmount(4.99, "EUR", roundtrip, "/mo")
        assertTrue("Expected EUR symbol and suffix in '$eurText'", eurText.contains("€") && eurText.endsWith("/mo"))
        val gbpText = CurrencyCatalog.formatAmount(29.99, "GBP", roundtrip, "/yr")
        assertTrue("Expected GBP symbol and suffix in '$gbpText'", gbpText.contains("£") && gbpText.endsWith("/yr"))
        val jpyText = CurrencyCatalog.formatAmount(1.00, "JPY", roundtrip)
        assertTrue("Expected JPY with no decimals in '$jpyText'", !jpyText.contains("."))

        // Missing rate falls back gracefully to USD
        val fallback = CurrencyCatalog.formatAmount(4.99, "INR", mapOf("USD" to 1.0))
        assertTrue("Expected USD fallback in '$fallback'", fallback.contains("$") && fallback.contains("4.99"))

        assertEquals(12L * 60L * 60L * 1000L, CurrencyCatalog.CACHE_TTL_MS)
    }

    @Test
    fun `admob unit routing and error diagnostic mapping cover codes, timeout, and clipboard export`() {
        assertEquals(
            AdMobErrorMapper.LIVE_REWARDED_AD_UNIT_ID,
            AdMobErrorMapper.activeAdUnitId()
        )
        assertEquals(
            AdMobErrorMapper.TEST_REWARDED_AD_UNIT_ID,
            AdMobErrorMapper.activeAdUnitId(useLiveRewarded = false)
        )
        assertEquals(
            AdMobErrorMapper.TEST_BANNER_AD_UNIT_ID,
            AdMobErrorMapper.activeBannerAdUnitId()
        )
        assertEquals(
            AdMobErrorMapper.LIVE_APP_ID,
            AdMobErrorMapper.APP_ID
        )

        val internal = AdMobErrorMapper.fromErrorDetails(
            code = 0,
            domain = "com.google.android.gms.ads",
            message = "Internal error",
            responseId = null,
            adUnitId = AdMobErrorMapper.TEST_REWARDED_AD_UNIT_ID,
            isTestMode = true
        )
        assertEquals("ERROR_CODE_INTERNAL_ERROR", internal.codeName)
        assertEquals("CODE 0 · ERROR_CODE_INTERNAL_ERROR", internal.codeBadge)

        val invalid = AdMobErrorMapper.fromErrorDetails(
            code = 1,
            domain = "com.google.android.gms.ads",
            message = "Invalid unit",
            responseId = null,
            adUnitId = AdMobErrorMapper.LIVE_REWARDED_AD_UNIT_ID,
            isTestMode = false
        )
        assertEquals("ERROR_CODE_INVALID_REQUEST", invalid.codeName)

        val network = AdMobErrorMapper.fromErrorDetails(
            code = 2,
            domain = "com.google.android.gms.ads",
            message = "Network unreachable",
            responseId = null,
            adUnitId = AdMobErrorMapper.TEST_REWARDED_AD_UNIT_ID,
            isTestMode = true
        )
        assertEquals("ERROR_CODE_NETWORK_ERROR", network.codeName)

        val noFillLive = AdMobErrorMapper.fromErrorDetails(
            code = 3,
            domain = "com.google.android.gms.ads",
            message = "No ad config.",
            responseId = "resp-abc-123",
            adUnitId = AdMobErrorMapper.LIVE_REWARDED_AD_UNIT_ID,
            isTestMode = false,
            responseInfo = """{"Response ID":"resp-abc-123","Adapter":"AdMob"}"""
        )
        assertEquals("ERROR_CODE_NO_FILL", noFillLive.codeName)
        assertTrue(noFillLive.tip.contains("24–48 hours"))
        val copied = noFillLive.formatForClipboard()
        assertTrue(copied.contains("LIVE UNIT"))
        assertTrue(copied.contains(AdMobErrorMapper.LIVE_REWARDED_AD_UNIT_ID))
        assertTrue(copied.contains("resp-abc-123"))
        assertTrue(copied.contains("Response Info:"))
        assertTrue(copied.contains("ERROR_CODE_NO_FILL"))

        val unknown = AdMobErrorMapper.fromErrorDetails(
            code = 99,
            domain = "com.google.android.gms.ads",
            message = "Custom error",
            responseId = null,
            adUnitId = AdMobErrorMapper.TEST_REWARDED_AD_UNIT_ID,
            isTestMode = true,
            stage = "SHOW"
        )
        assertEquals("ERROR_CODE_UNKNOWN_99", unknown.codeName)
        assertEquals("SHOW", unknown.stage)

        val timeout = AdMobErrorMapper.timeoutDiagnostic(
            adUnitId = AdMobErrorMapper.TEST_REWARDED_AD_UNIT_ID,
            isTestMode = true,
            timeoutMs = 15_000L
        )
        assertEquals(AdMobErrorMapper.ERROR_CODE_TIMEOUT, timeout.code)
        assertEquals("ERROR_CODE_LOAD_TIMEOUT", timeout.codeName)
        assertTrue(timeout.summary.contains("15s"))
    }

    @Test
    fun `accessibility settings parser detects short and full component names accurately`() {
        val pkg = "com.aistudio.emberprotocol.mzvqkx"
        assertTrue(
            ProtectionMonitor.containsBlockerComponent(
                "com.other/.Service:$pkg/com.example.protection.EmberBlockerAccessibilityService",
                pkg
            )
        )
        assertTrue(
            ProtectionMonitor.containsBlockerComponent(
                "$pkg/.protection.EmberBlockerAccessibilityService",
                pkg
            )
        )
        assertFalse(
            ProtectionMonitor.containsBlockerComponent(
                "com.other.app/com.example.protection.EmberBlockerAccessibilityService",
                pkg
            )
        )
        assertFalse(ProtectionMonitor.containsBlockerComponent("", pkg))
        assertFalse(ProtectionMonitor.containsBlockerComponent(null, pkg))
    }
}

