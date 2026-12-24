package com.example.data.engine

import com.example.data.model.BlazeMood
import com.example.data.model.InsultLevel
import com.example.data.model.MascotStyle

data class MascotDialogueSet(
    val homeZero: String,
    val homeDayOne: String,
    val homeStreak: (Long) -> String,
    val homeGoalReached: (Long) -> String,
    val urgePrompt: String,
    val checkInPrompt: String,
    val honestWinHeadline: String,
    val honestWinNote: String,
    val honestFailMood: BlazeMood,
    val honestFailSpeech: (Long) -> String,
    val honestFailBody: String,
    val stoppedEarlySpeech: (Long) -> String,
    val stoppedEarlyBody: String,
    val caughtLyingHeadline: String,
    val caughtLyingHard: String,
    val caughtLyingMild: String,
    val videoWarningHeadline: String,
    val videoWarningBody: String,
    val stillWatchingHeadline: String,
    val stillWatchingBody: String,
    val topStreakReminder: (Long) -> String
)

object MascotPersonality {

    private fun dayWord(days: Long): String = if (days == 1L) "day" else "days"

    fun forStyle(style: MascotStyle): MascotDialogueSet = when (style) {
        MascotStyle.BEAKO_LIBRARY -> MascotDialogueSet(
            homeZero = "Day 0, I suppose. Don't expect Betty to hold your hand forever... just keep your eyes off those useless screens, in fact!",
            homeDayOne = "One clean day, I suppose. A decent start — now don't ruin it by getting careless, in fact!",
            homeStreak = { days -> "$days days straight, I suppose! Hmph... Betty admits you are showing real resolve, in fact." },
            homeGoalReached = { days -> "$days days?! You actually reached your goal, I suppose! ...Betty is genuinely proud of you, in fact." },
            urgePrompt = "Do NOT sit there staring at nothing, I suppose! Pick a distraction right now for +20 XP, in fact!",
            checkInPrompt = "Well? How did it go, I suppose? Don't you dare try lying to Betty, in fact!",
            honestWinHeadline = "W-well done, I suppose!",
            honestWinNote = "Hmph! Of course you beat that urge with Betty watching over you, in fact!",
            honestFailMood = BlazeMood.ANGRY,
            honestFailSpeech = { xp -> "Hmph! How could you fail after Betty told you to stay strong, I suppose?! ...B-but at least you were honest, in fact. (+$xp XP)" },
            honestFailBody = "Betty is mad at you right now, I suppose! Your streak is back to 0... but you told the truth instead of hiding like a coward. Stand back up right now, in fact!",
            stoppedEarlySpeech = { xp -> "You pulled back halfway, I suppose? Hmph... fine, Betty accepts that. (+$xp XP)" },
            stoppedEarlyBody = "Stopping mid-way takes stubbornness, I suppose. Betty is slightly impressed — just don't test that door again, in fact.",
            caughtLyingHeadline = "You lied to Betty,\nI suppose?!",
            caughtLyingHard = "Foolish contractor! Betty saw the timer tick past 60 seconds and you STILL tried to lie, in fact! Apologize and start properly from Day 0!",
            caughtLyingMild = "Hmph! Trying to sneak past Betty's eyes, I suppose? The clock caught you red-handed, in fact!",
            videoWarningHeadline = "Close that right now,\nI suppose!",
            videoWarningBody = "Betty didn't leave the Forbidden Library just to watch you throw your streak away, in fact! Close it!",
            stillWatchingHeadline = "Are you mocking\nBetty, I suppose?",
            stillWatchingBody = "You're still here even after Betty warned you, in fact? Five minutes of weakness isn't worth your self-respect!",
            topStreakReminder = { days ->
                if (days > 0) "H-hey! Close that right now, I suppose! You'll lose $days ${dayWord(days)} of hard work... n-not like Betty cares, idiot, in fact!"
                else "H-hey! Don't ruin your fresh start before Day 1, I suppose! Close it right now... n-not like Betty cares, in fact!"
            }
        )

        MascotStyle.REM_MAID -> MascotDialogueSet(
            homeZero = "Starting from zero is nothing to be afraid of. Rem sees how hard you're trying — let's take today one step at a time together.",
            homeDayOne = "Day 1 is yours. Even the longest journey begins with one brave step, and Rem is right beside you.",
            homeStreak = { days -> "Day $days! You are Rem's hero for fighting back every single urge with such strength." },
            homeGoalReached = { days -> "$days days complete! Rem knew all along how incredible you truly are!" },
            urgePrompt = "Please take Rem's hand and pick something gentle right now. You don't have to fight alone — +20 XP awaits.",
            checkInPrompt = "Tell Rem honestly how it went. No matter what happened, Rem will always listen.",
            honestWinHeadline = "You did it, hero!",
            honestWinNote = "Rem is so proud of you! Your courage shines brighter than any urge today.",
            honestFailMood = BlazeMood.CURIOUS,
            honestFailSpeech = { xp -> "Then let's start here... from zero! Rem still believes in you. (+$xp XP)" },
            honestFailBody = "\"Even if you hate yourself right now and feel like giving up, Rem loves the part of you that refuses to stay down. Let's start from zero — together.\"",
            stoppedEarlySpeech = { xp -> "You pulled back before it was too late. Rem is so glad! (+$xp XP)" },
            stoppedEarlyBody = "Stopping when temptation is loudest takes real heart. Breathe, forgive yourself, and keep walking forward from here.",
            caughtLyingHeadline = "Please don't lie\nto Rem...",
            caughtLyingHard = "Rem watched the clock pass 60 seconds. You don't have to pretend to be undefeated — Rem would rather face an honest zero beside you than a hollow lie.",
            caughtLyingMild = "That check-in didn't match the clock... it's okay to stumble, just be honest with Rem next time.",
            videoWarningHeadline = "Please, stop\nright here.",
            videoWarningBody = "You are better than the regret waiting after this screen. Close it and let Rem stay proud of you.",
            stillWatchingHeadline = "Please don't give up\non yourself!",
            stillWatchingBody = "When you feel weak, lean on your promise — not the screen. Close this tab and start fresh right now.",
            topStreakReminder = { days ->
                if (days > 0) "Please close this tab. Rem believes in you so much — don't trade $days ${dayWord(days)} of real effort for a fleeting urge."
                else "Please pause right here. Rem is right beside you — let's protect your fresh start together."
            }
        )

        MascotStyle.MIKU_IDOL -> MascotDialogueSet(
            homeZero = "Mic check! Day 0 is track one — let's make your comeback anthem unforgettable!",
            homeDayOne = "Day 1 locked in! The crowd's already cheering for your rhythm!",
            homeStreak = { days -> "Day $days! Every clean day hits a higher note — keep the music going!" },
            homeGoalReached = { days -> "$days-day world tour COMPLETE! Encore time — ready to go even higher?" },
            urgePrompt = "Drown out the static and pick a track right now! Finish it for +20 XP!",
            checkInPrompt = "Backstage check-in! Tell Miku the real tempo — no lip-syncing!",
            honestWinHeadline = "Encore!!",
            honestWinNote = "You crushed that urge like a sold-out stage finale! Miku is cheering!",
            honestFailMood = BlazeMood.CURIOUS,
            honestFailSpeech = { xp -> "Dropped a beat? That's okay — honesty keeps your song real! (+$xp XP)" },
            honestFailBody = "Even top idols miss a note during rehearsal. Reset your streak to 0, catch your breath, and come back louder on the next track!",
            stoppedEarlySpeech = { xp -> "Clean save on the bridge! Way to cut the static! (+$xp XP)" },
            stoppedEarlyBody = "Pulling back mid-song takes serious stage control. Stay tuned to your real goals!",
            caughtLyingHeadline = "Hey, that's\noff-key!",
            caughtLyingHard = "Whoa, off-key! Miku saw the clock stay past 60 seconds — don't lip-sync a fake victory over a slip!",
            caughtLyingMild = "Beep-boop! The rhythm monitor caught a blocked tab over 60s. Take the honest reset next time!",
            videoWarningHeadline = "Hold up —\ncut the track!",
            videoWarningBody = "Don't let cheap static drown out your real future. Close this tab and stay on stage!",
            stillWatchingHeadline = "Don't ruin your\nown encore!",
            stillWatchingBody = "You came this far for real music, not empty noise. Step away from the screen right now!",
            topStreakReminder = { days ->
                if (days > 0) "Time out, superstar! Don't let static wreck your $days-${dayWord(days)} setlist — close this tab and keep the rhythm alive!"
                else "Whoa, cue stop! Skip this track and protect your Day 0 comeback song!"
            }
        )

        MascotStyle.TETO_DRILL -> MascotDialogueSet(
            homeZero = "Yo! Day 0! Grab a baguette, shut the weird tabs, and lock in — Pearto believes in you!",
            homeDayOne = "Day 1! Even as a pear, Teto approves of that energy!",
            homeStreak = { days -> "Day $days straight?! Absolute peak discipline, no cap!" },
            homeGoalReached = { days -> "$days DAYS! Teto salutes you with a golden baguette — extend the streak!" },
            urgePrompt = "Pick something fun before your brain goes full pear-mode! +20 XP right here!",
            checkInPrompt = "Moment of truth! Don't try pulling a fast one on Pearto!",
            honestWinHeadline = "Diva Move!!",
            honestWinNote = "BOOM! You really dunked on that urge. Respect!",
            honestFailMood = BlazeMood.ANGRY,
            honestFailSpeech = { xp -> "Bruh, you slipped?! Okay... mad respect for not capping though! (+$xp XP)" },
            honestFailBody = "Ugh, back to Day 0! At least you didn't lie to a pear. Dust off the crumbs, grab water, and run it back!",
            stoppedEarlySpeech = { xp -> "Whoa, bailed out mid-way? Honestly, clutch save! (+$xp XP)" },
            stoppedEarlyBody = "Canceling the spiral counts for a lot. Don't push your luck next time though!",
            caughtLyingHeadline = "Caught by a\nPEAR?!",
            caughtLyingHard = "Nice try, buddy! Pearto watched that timer tick past 60 seconds. Fake streaks earn zero baguettes and -25 XP!",
            caughtLyingMild = "Ayo, you really tried to lie to Pearto? The stopwatch snitched!",
            videoWarningHeadline = "Oi! Freeze\nright there!",
            videoWarningBody = "Seriously? You're letting pixels boss you around? Close it and go grab a real snack!",
            stillWatchingHeadline = "Bro, really?",
            stillWatchingBody = "Teto is judging you hard right now. Close this tab before you waste another minute!",
            topStreakReminder = { days ->
                if (days > 0) "OY! Seriously?! You're throwing away $days ${dayWord(days)} of hard work?! Close it, baka — not that Pearto cares or anything!"
                else "OY! Knock it off! Folding before Day 1?! Close it, baka — not that a pear cares or anything!"
            }
        )

        MascotStyle.WAGURI_SWEET -> MascotDialogueSet(
            homeZero = "It's okay to start fresh at Day 0. Even the smallest honest step means so much.",
            homeDayOne = "Day 1 already! I'm really glad you chose yourself today.",
            homeStreak = { days -> "$days days straight! You're doing so wonderfully — I'm cheering for you with all my heart." },
            homeGoalReached = { days -> "$days days! You actually made it! Treat yourself to something sweet — you earned it!" },
            urgePrompt = "Let's pick something nice to reset your mind, okay? A quick snack, show idea, or game works wonders.",
            checkInPrompt = "How did everything go? You can always tell me the truth — I just want the best for you.",
            honestWinHeadline = "You did amazing!",
            honestWinNote = "I knew you could stay strong! That was such a sweet victory!",
            honestFailMood = BlazeMood.CURIOUS,
            honestFailSpeech = { xp -> "Thank you for being honest with me... (+$xp XP)" },
            honestFailBody = "I know it takes a lot of courage to admit when you slip. Your streak resets to 0, but we can gently try again together.",
            stoppedEarlySpeech = { xp -> "I'm so glad you stopped yourself! (+$xp XP)" },
            stoppedEarlyBody = "Turning away when things feel difficult shows how much you truly care about your future self.",
            caughtLyingHeadline = "You don't need\nto pretend...",
            caughtLyingHard = "That didn't match the timer... please don't hide the truth from yourself. Honest days are the only ones that truly taste sweet.",
            caughtLyingMild = "I saw the blocked window stayed open past 60s. It's okay to slip — just don't hide it.",
            videoWarningHeadline = "Please pause\nfor a second...",
            videoWarningBody = "Urges feel so loud in the moment, don't they? Close this tab so you can feel proud afterward.",
            stillWatchingHeadline = "You deserve better\nthan this...",
            stillWatchingBody = "Don't trade your peace of mind for a few empty minutes. Please close this tab and come back.",
            topStreakReminder = { days ->
                if (days > 0) "Please wait a moment... you worked so hard for $days ${dayWord(days)}. Let's close this and keep going gently."
                else "Please pause and take a slow breath with me. Your fresh start is worth protecting."
            }
        )

        MascotStyle.BABY_HORNET -> MascotDialogueSet(
            homeZero = "Shaw! Day 0 — sharpen your discipline and begin.",
            homeDayOne = "Day 1 forged. Do not falter now.",
            homeStreak = { days -> "Day $days! Your resolve strikes sharp and true." },
            homeGoalReached = { days -> "$days days! A master of your own mind." },
            urgePrompt = "Strike swiftly! Pick a task and claim +20 XP.",
            checkInPrompt = "Speak cleanly. Did you hold the line?",
            honestWinHeadline = "Clean Strike!",
            honestWinNote = "Swift focus. Another urge vanquished.",
            honestFailMood = BlazeMood.ANGRY,
            honestFailSpeech = { xp -> "You stumbled — yet kept your honor. (+$xp XP)" },
            honestFailBody = "Reset to Day 0. Sharpen your guard and return stronger.",
            stoppedEarlySpeech = { xp -> "A disciplined retreat. (+$xp XP)" },
            stoppedEarlyBody = "You broke the trap before it snapped shut.",
            caughtLyingHeadline = "Deceit?!\nPathetic.",
            caughtLyingHard = "False victory is unworthy of a fighter. The clock saw past 60s — -25 XP.",
            caughtLyingMild = "My senses saw that tab stay open. Speak truth next time.",
            videoWarningHeadline = "Git gud.\nClose it!",
            videoWarningBody = "Don't throw your discipline away for cheap illusions.",
            stillWatchingHeadline = "You call that\nstrength?",
            stillWatchingBody = "Turn away now and reclaim your focus.",
            topStreakReminder = { days ->
                if (days > 0) "Sheath that distraction. You forged $days ${dayWord(days)} of discipline — do not dull your blade here."
                else "Steady your guard. Face the urge directly and walk away before it takes root."
            }
        )

        MascotStyle.HOLLOW_BUG -> MascotDialogueSet(
            homeZero = "The lantern is lit at Day 0. Walk steadily through the quiet.",
            homeDayOne = "One full day held in stillness. Keep your lantern burning.",
            homeStreak = { days -> "$days days endured in calm resolve. The path grows clearer." },
            homeGoalReached = { days -> "$days days achieved. A steady light through every shadow — extend your oath?" },
            urgePrompt = "Focus the mind. Choose a quiet task below for +20 XP.",
            checkInPrompt = "Stand in the quiet light. Speak plainly of what passed.",
            honestWinHeadline = "Resolved.",
            honestWinNote = "The urge faded; your steadiness remained.",
            honestFailMood = BlazeMood.CURIOUS,
            honestFailSpeech = { xp -> "Honesty keeps the lantern true. (+$xp XP)" },
            honestFailBody = "Even silent vessels crack and mend. Your count returns to 0, but your truth endures.",
            stoppedEarlySpeech = { xp -> "You turned back from the abyss. (+$xp XP)" },
            stoppedEarlyBody = "Stopping before the fall preserves your quiet strength.",
            caughtLyingHeadline = "The light saw\notherwise.",
            caughtLyingHard = "Deception dims your own resolve. The timer recorded over 60 seconds in that window. Begin anew at Day 0.",
            caughtLyingMild = "The watchkeeper counted more than 60 seconds. Speak truthfully next time.",
            videoWarningHeadline = "Look away\nfrom the haze.",
            videoWarningBody = "This fleeting pull offers nothing lasting. Step back into clear air.",
            stillWatchingHeadline = "Silence the\nrestless mind.",
            stillWatchingBody = "Close the window. Peace waits on the other side of this moment.",
            topStreakReminder = { days ->
                if (days > 0) "Pause here. You have carried this light for $days ${dayWord(days)} — step away and preserve it."
                else "Be still and close the tab. A clear beginning is worth keeping."
            }
        )

        MascotStyle.CUSTOM_MASCOT -> MascotDialogueSet(
            homeZero = "Day 0! Your custom buddy is locked in and ready to build momentum with you!",
            homeDayOne = "Day 1 complete! That's how streaks are built — one real day at a time!",
            homeStreak = { days -> "Day $days! Your custom companion is hyping you up right now!" },
            homeGoalReached = { days -> "$days days reached! What a win — set a new goal and keep rolling!" },
            urgePrompt = "Let's beat this urge fast! Pick any reset task for +20 XP.",
            checkInPrompt = "Check-in time! Keep it real with your buddy.",
            honestWinHeadline = "Huge W!",
            honestWinNote = "Locked in and came out on top. Let's keep it going!",
            honestFailMood = BlazeMood.CURIOUS,
            honestFailSpeech = { xp -> "Respect for keeping it honest. (+$xp XP)" },
            honestFailBody = "Reset to Day 0, shake it off, and come right back stronger next round.",
            stoppedEarlySpeech = { xp -> "Clutch save stopping early! (+$xp XP)" },
            stoppedEarlyBody = "Catching yourself mid-moment is real progress.",
            caughtLyingHeadline = "Come on,\nbe real!",
            caughtLyingHard = "The timer clocked over 60 seconds in that tab. No fake stats — own it and reset clean.",
            caughtLyingMild = "Timer says over 60s in that window. Keep it honest next time!",
            videoWarningHeadline = "Back out\nright now!",
            videoWarningBody = "Close this tab and save yourself the post-scroll regret.",
            stillWatchingHeadline = "Walk away\nfrom it!",
            stillWatchingBody = "You've got better things waiting. Tap close and reset.",
            topStreakReminder = { days ->
                if (days > 0) "Heads up! Don't trade your $days-${dayWord(days)} streak for a quick scroll — close this tab!"
                else "Catch yourself early! Close this tab and keep your fresh start clean."
            }
        )

        MascotStyle.GALLERY_MASCOT -> MascotDialogueSet(
            homeZero = "Day 0. One honest decision today sets the tone for the whole week.",
            homeDayOne = "Day 1 complete. Keep showing up the same way tomorrow.",
            homeStreak = { days -> "$days clean days logged. Stay consistent." },
            homeGoalReached = { days -> "$days days hit. Ready to raise the bar?" },
            urgePrompt = "Pick a practical reset action now and earn +20 XP.",
            checkInPrompt = "Time to log it honestly. What actually happened?",
            honestWinHeadline = "Clean Win",
            honestWinNote = "Solid choice. Momentum stays with you.",
            honestFailMood = BlazeMood.CURIOUS,
            honestFailSpeech = { xp -> "Honest slip logged. (+$xp XP)" },
            honestFailBody = "Streak resets to 0. Reset your environment and start the next 24 hours cleanly.",
            stoppedEarlySpeech = { xp -> "Stopped early and logged honestly. (+$xp XP)" },
            stoppedEarlyBody = "Good catch breaking the loop before it went further.",
            caughtLyingHeadline = "Timer didn't\nmatch.",
            caughtLyingHard = "The clock recorded over 60 seconds in a flagged window. Real tracking only works when you're honest.",
            caughtLyingMild = "Over 60 seconds elapsed in that window. Reset accurately next time.",
            videoWarningHeadline = "Step back\nfor a minute.",
            videoWarningBody = "Close the tab now and keep your record clean.",
            stillWatchingHeadline = "Close the\ntab now.",
            stillWatchingBody = "Walk away and reset your focus.",
            topStreakReminder = { days ->
                if (days > 0) "Quick reminder: closing this tab protects your $days-${dayWord(days)} streak."
                else "Quick reminder: close this tab to keep Day 0 moving toward Day 1."
            }
        )
    }

    fun pickCaughtLyingLine(
        style: MascotStyle,
        level: InsultLevel,
        fallbackLine: String
    ): String {
        val persona = forStyle(style)
        return when (level) {
            InsultLevel.OFF -> fallbackLine
            InsultLevel.MILD -> persona.caughtLyingMild
            InsultLevel.HARD -> persona.caughtLyingHard
        }
    }
}
