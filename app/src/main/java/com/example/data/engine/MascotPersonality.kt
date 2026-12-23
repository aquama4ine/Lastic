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
                if (days > 0) "Hmph! Don't ignore Rem! You're really going to throw away $days ${dayWord(days)} of hard work? Close it right now... you foolish hero!"
                else "Hmph! Rem is seriously mad! Close that before you ruin your fresh start on Day 0!"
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
                if (days > 0) "H-hey, eyes off that! I-it's not like I'm worried! I just hate seeing you lose $days ${dayWord(days)} of hard work over dumb pixels!"
                else "H-hey, cut it out! I-it's not like I care or anything — just don't ruin your start before Day 1!"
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
                if (days > 0) "Hmph... I'm really mad at you! You worked hard for $days ${dayWord(days)} — don't throw it all away! I-it's not like I'm watching you..."
                else "Hmph... I'm mad! Please close that right now before you throw away your fresh start!"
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
                if (days > 0) "Hmph, foolish! Close it before you shatter $days ${dayWord(days)} of hard work — n-not that I care!"
                else "Hmph, foolish! Close it before you fail on Day 0 — n-not that I care!"
            }
        )

        else -> MascotDialogueSet(
            homeZero = "Day 0. Every clean minute counts. Keep your streak steady!",
            homeDayOne = "Day 1 locked in. Keep going strong!",
            homeStreak = { days -> "$days days straight. Keep going strong!" },
            homeGoalReached = { days -> "$days days straight! Goal hit. Ready to go even further?" },
            urgePrompt = "Pick one. Right now. Finish it for +20 XP.",
            checkInPrompt = "So, how did it go? Be honest. I can tell.",
            honestWinHeadline = "You did it!",
            honestWinNote = "Clean win locked in. Keep building momentum!",
            honestFailMood = BlazeMood.CURIOUS,
            honestFailSpeech = { xp -> "Thank you for telling the truth. +$xp XP for honesty." },
            honestFailBody = "Honest failure logged. Your streak resets to 0, but telling the truth kept your record real and earned +5 XP.",
            stoppedEarlySpeech = { xp -> "Stopping mid-way takes real willpower. +$xp XP for honesty." },
            stoppedEarlyBody = "You pulled the plug early instead of spiraling. Honesty keeps your progress real.",
            caughtLyingHeadline = "You lied to a\nphone?",
            caughtLyingHard = "Lying to yourself is the weakest move there is. You couldn't beat the urge and you couldn't tell the truth. Do better.",
            caughtLyingMild = "Bold strategy tapping 'I beat the urge' after camping in a blocked tab. The timer disagrees.",
            videoWarningHeadline = "Are you really gonna\ndo this?",
            videoWarningBody = "Remember how you felt right after last time? You're better than this. Prove it.",
            stillWatchingHeadline = "You call that\nfreedom?",
            stillWatchingBody = "Freedom isn't doing whatever your hand wants. It's being the one who decides.",
            topStreakReminder = { days ->
                if (days > 0) "H-hey! Close that right now! You're really going to throw away $days ${dayWord(days)} of hard work?! N-not like I care, idiot!"
                else "H-hey! Close that right now! Don't throw away your fresh start before Day 1!"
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
