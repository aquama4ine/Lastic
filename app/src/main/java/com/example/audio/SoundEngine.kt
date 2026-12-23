package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import com.example.data.model.SoundPack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

class SoundEngine(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private var tts: TextToSpeech? = null
    private var ttsReady = false

    @Volatile var volume: Float = 0.85f
    @Volatile var muted: Boolean = false
    @Volatile var hapticsEnabled: Boolean = true
    @Volatile var respectSilentMode: Boolean = true
    @Volatile var soundPack: SoundPack = SoundPack.EMBER_CLASSIC

    @Volatile private var lastTapMs: Long = 0L
    @Volatile private var suppressTapUntilMs: Long = 0L
    @Volatile private var tapStep: Int = 0

    init {
        tts = TextToSpeech(appContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.US
                ttsReady = true
            }
        }
    }

    private fun shouldPlayAudio(): Boolean {
        if (muted || volume <= 0.01f) return false
        if (respectSilentMode) {
            val ringer = audioManager?.ringerMode ?: AudioManager.RINGER_MODE_NORMAL
            if (ringer == AudioManager.RINGER_MODE_SILENT || ringer == AudioManager.RINGER_MODE_VIBRATE) {
                return false
            }
        }
        return true
    }

    private fun markSpecialSoundFired(windowMs: Long = 180L) {
        suppressTapUntilMs = System.currentTimeMillis() + windowMs
    }

    fun vibrateTap(durationMs: Long = 16L) {
        if (!hapticsEnabled) return
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        } ?: return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(durationMs)
        }
    }

    fun playTap(packOverride: SoundPack = soundPack) {
        val now = System.currentTimeMillis()
        if (now < suppressTapUntilMs || now - lastTapMs < 45L) return
        lastTapMs = now
        val step = tapStep++
        vibrateTap(14L)
        if (!shouldPlayAudio()) return

        val pentatonic = doubleArrayOf(523.25, 587.33, 659.25, 783.99, 880.0, 1046.50)
        val note = pentatonic[step % pentatonic.size]

        scope.launch {
            when (packOverride) {
                SoundPack.EMBER_CLASSIC -> playHarmonicBurst(note, 28, 0.22f * volume, overtone = 1.5)
                SoundPack.KAWAII_CHIME -> {
                    playHarmonicBurst(note * 1.5, 42, 0.24f * volume, overtone = 2.0)
                }
                SoundPack.MEME_BONK -> {
                    if (step % 2 == 0) playMemeBonkInternal(gainScale = 0.72f)
                    else playMemePopInternal(gainScale = 0.75f)
                }
                SoundPack.LOFI_PIANO -> playChordBurst(listOf(note * 0.5, note * 0.75), 68, 0.22f * volume)
                SoundPack.ANIME_IDOL_SYNTH -> playHarmonicBurst(note * 1.25, 44, 0.26f * volume, overtone = 2.5)
                SoundPack.TAIKO_FOCUS -> playDrumHit(145.0 + (step % 3) * 18.0, 52, 0.36f * volume)
                SoundPack.CRYSTAL_ZEN -> playHarmonicBurst(note * 1.6, 54, 0.22f * volume, overtone = 3.0)
                SoundPack.ARCADE_8BIT -> playSquareBurst(note * 1.25, 28, 0.20f * volume)
                SoundPack.THUNDER_FOCUS -> playHarmonicBurst(310.0 + (step % 4) * 35.0, 34, 0.26f * volume, overtone = 1.25)
                SoundPack.VICTORY_ORCHESTRA -> playChordBurst(listOf(note * 0.75, note), 48, 0.24f * volume)
            }
        }
    }

    fun playMemeBonk() {
        markSpecialSoundFired()
        vibrateTap(32L)
        if (!shouldPlayAudio()) return
        scope.launch {
            playMemeBonkInternal(gainScale = 1.0f)
        }
    }

    fun playMemePop() {
        markSpecialSoundFired()
        vibrateTap(22L)
        if (!shouldPlayAudio()) return
        scope.launch {
            playMemePopInternal(gainScale = 1.0f)
        }
    }

    fun playVfxSparkle() {
        markSpecialSoundFired()
        vibrateTap(28L)
        if (!shouldPlayAudio()) return
        scope.launch {
            val sparkleNotes = listOf(783.99, 987.77, 1174.66, 1567.98)
            for (n in sparkleNotes) {
                playHarmonicBurst(n, 70, 0.28f * volume, overtone = 2.5)
                delay(48)
            }
        }
    }

    fun playShopUnlockJingle() {
        markSpecialSoundFired(350L)
        vibrateTap(40L)
        if (!shouldPlayAudio()) return
        scope.launch {
            playChordBurst(listOf(523.25, 659.25, 783.99), 110, 0.36f * volume)
            delay(90)
            playChordBurst(listOf(659.25, 783.99, 987.77), 110, 0.38f * volume)
            delay(95)
            playChordBurst(listOf(783.99, 1046.50, 1318.51), 320, 0.44f * volume)
        }
    }

    fun playComboHit(combo: Int) {
        markSpecialSoundFired(100L)
        vibrateTap((14L + combo.coerceAtMost(8) * 2L))
        if (!shouldPlayAudio()) return
        scope.launch {
            val scale = doubleArrayOf(523.25, 587.33, 659.25, 698.46, 783.99, 880.0, 987.77, 1046.50, 1174.66, 1318.51)
            val freq = scale[(combo - 1).coerceIn(0, scale.lastIndex)]
            playHarmonicBurst(freq, 72, (0.30f + (combo.coerceAtMost(6) * 0.02f)) * volume, overtone = 2.0)
        }
    }

    fun playCoinPickup() {
        markSpecialSoundFired(180L)
        vibrateTap(22L)
        if (!shouldPlayAudio()) return
        scope.launch {
            playHarmonicBurst(987.77, 55, 0.34f * volume, overtone = 2.0)
            delay(48)
            playHarmonicBurst(1318.51, 145, 0.40f * volume, overtone = 2.0)
        }
    }

    fun playRhythmNote(lane: Int, isCrit: Boolean = false) {
        markSpecialSoundFired(110L)
        vibrateTap(if (isCrit) 28L else 16L)
        if (!shouldPlayAudio()) return
        scope.launch {
            val laneFreqs = doubleArrayOf(523.25, 659.25, 783.99, 1046.50)
            val freq = laneFreqs[lane.coerceIn(0, 3)]
            if (isCrit) {
                playChordBurst(listOf(freq, freq * 1.25), 90, 0.38f * volume)
            } else {
                playHarmonicBurst(freq, 70, 0.32f * volume, overtone = 2.5)
            }
        }
    }

    fun playDashJump() {
        markSpecialSoundFired(120L)
        vibrateTap(18L)
        if (!shouldPlayAudio()) return
        scope.launch {
            playMemePopInternal(gainScale = 0.85f)
        }
    }

    fun playDashCrash() {
        markSpecialSoundFired(260L)
        vibrateTap(50L)
        if (!shouldPlayAudio()) return
        scope.launch {
            playMemeBonkInternal(gainScale = 1.0f)
        }
    }

    fun playCountdownTick() {
        markSpecialSoundFired()
        vibrateTap(22L)
        if (!shouldPlayAudio()) return
        scope.launch {
            when (soundPack) {
                SoundPack.TAIKO_FOCUS -> playDrumHit(190.0, 45, 0.38f * volume)
                SoundPack.ARCADE_8BIT -> playSquareBurst(620.0, 35, 0.28f * volume)
                SoundPack.MEME_BONK -> playMemePopInternal(0.85f)
                else -> playHarmonicBurst(680.0, 36, 0.32f * volume, overtone = 1.5)
            }
        }
    }

    /** Firm shield-lock sound when incognito/blocked tab triggers Delay Gate. */
    fun playGateBlocked() {
        markSpecialSoundFired(400L)
        vibrateTap(55L)
        if (!shouldPlayAudio()) return
        scope.launch {
            playDrumHit(115.0, 120, 0.55f * volume)
            delay(70)
            playHarmonicBurst(330.0, 130, 0.45f * volume, overtone = 1.5)
            delay(100)
            playHarmonicBurst(247.0, 220, 0.48f * volume, overtone = 1.5)
        }
    }

    /** Rising tension blip as user works through 1..5 moving taps in Lag Mode. */
    fun playLagStepTap(step: Int) {
        markSpecialSoundFired()
        vibrateTap(28L)
        if (!shouldPlayAudio()) return
        scope.launch {
            val base = 360.0 + (step.coerceIn(1, 5) * 95.0)
            when (soundPack) {
                SoundPack.ARCADE_8BIT -> playSquareBurst(base, 65, 0.32f * volume)
                SoundPack.TAIKO_FOCUS -> playDrumHit(base * 0.45, 85, 0.48f * volume)
                SoundPack.MEME_BONK -> playMemeBonkInternal(0.95f)
                else -> playHarmonicBurst(base, 70, 0.36f * volume, overtone = 1.5)
            }
        }
    }

    /** Crisp punchy blip for workout reps & Urge Mode reflex/math hits. */
    fun playWorkoutRep() {
        markSpecialSoundFired()
        vibrateTap(24L)
        if (!shouldPlayAudio()) return
        scope.launch {
            when (soundPack) {
                SoundPack.ARCADE_8BIT -> {
                    playSquareBurst(659.25, 45, 0.30f * volume)
                    delay(40)
                    playSquareBurst(987.77, 75, 0.34f * volume)
                }
                SoundPack.MEME_BONK -> {
                    playMemePopInternal(0.9f)
                    delay(45)
                    playMemeBonkInternal(0.9f)
                }
                SoundPack.TAIKO_FOCUS -> {
                    playDrumHit(160.0, 75, 0.45f * volume)
                    delay(55)
                    playHarmonicBurst(440.0, 60, 0.30f * volume, overtone = 1.5)
                }
                else -> {
                    playHarmonicBurst(587.33, 55, 0.34f * volume, overtone = 1.5)
                    delay(45)
                    playHarmonicBurst(880.0, 85, 0.38f * volume, overtone = 2.0)
                }
            }
        }
    }

    /** Distinct alert chime when the 10-minute Urge Mode timer hits zero. */
    fun playTimerDone() {
        markSpecialSoundFired(350L)
        vibrateTap(60L)
        if (!shouldPlayAudio()) return
        scope.launch {
            val freqs = listOf(783.99, 987.77, 1174.66)
            for (f in freqs) {
                playHarmonicBurst(f, 130, 0.46f * volume, overtone = 2.0)
                delay(115)
            }
        }
    }

    fun playQuestComplete() {
        markSpecialSoundFired(300L)
        vibrateTap(30L)
        if (!shouldPlayAudio()) return
        scope.launch {
            when (soundPack) {
                SoundPack.ARCADE_8BIT -> {
                    playSquareBurst(783.99, 75, 0.34f * volume)
                    delay(65)
                    playSquareBurst(1318.51, 180, 0.40f * volume)
                }
                SoundPack.MEME_BONK -> {
                    playMemeBonkInternal(0.95f)
                    delay(80)
                    playChordBurst(listOf(523.25, 659.25, 783.99), 220, 0.42f * volume)
                }
                SoundPack.TAIKO_FOCUS -> {
                    playDrumHit(140.0, 90, 0.50f * volume)
                    delay(80)
                    playHarmonicBurst(587.33, 210, 0.48f * volume, overtone = 1.5)
                }
                else -> {
                    playHarmonicBurst(987.77, 90, 0.42f * volume, overtone = 2.0)
                    delay(75)
                    playHarmonicBurst(1318.51, 220, 0.50f * volume, overtone = 2.0)
                }
            }
        }
    }

    fun playLevelUp(packOverride: SoundPack = soundPack) {
        markSpecialSoundFired(450L)
        vibrateTap(45L)
        if (!shouldPlayAudio()) return
        scope.launch {
            playPackFanfareInternal(packOverride)
        }
    }

    fun playHonestWin(packOverride: SoundPack = soundPack) {
        markSpecialSoundFired(500L)
        vibrateTap(40L)
        if (!shouldPlayAudio()) return
        scope.launch {
            when (packOverride) {
                SoundPack.EMBER_CLASSIC -> {
                    playNoiseWhoosh(360, 0.32f * volume)
                    val notes = listOf(587.33, 739.99, 880.0, 1174.66)
                    for ((i, f) in notes.withIndex()) {
                        playHarmonicBurst(f, if (i == notes.lastIndex) 380 else 120, 0.48f * volume, overtone = 2.0)
                        delay(88)
                    }
                }
                SoundPack.KAWAII_CHIME -> {
                    val notes = listOf(783.99, 987.77, 1174.66, 1318.51, 1567.98)
                    for ((i, f) in notes.withIndex()) {
                        playHarmonicBurst(f, if (i == notes.lastIndex) 360 else 95, 0.40f * volume, overtone = 2.0)
                        delay(72)
                    }
                    playChordBurst(listOf(783.99, 987.77, 1174.66), 340, 0.38f * volume)
                }
                SoundPack.MEME_BONK -> {
                    playMemePopInternal(0.95f)
                    delay(85)
                    playMemePopInternal(1.05f)
                    delay(85)
                    playMemeBonkInternal(1.0f)
                    delay(95)
                    playDrumHit(78.0, 260, 0.60f * volume) // Vine-boom style deep drop!
                    playChordBurst(listOf(523.25, 659.25, 783.99), 280, 0.36f * volume)
                }
                SoundPack.LOFI_PIANO -> {
                    playChordBurst(listOf(261.63, 329.63, 392.0, 493.88), 240, 0.36f * volume) // Cmaj7
                    delay(200)
                    playChordBurst(listOf(293.66, 349.23, 440.0, 523.25), 240, 0.36f * volume) // Dm7
                    delay(200)
                    playChordBurst(listOf(392.0, 493.88, 587.33, 659.25), 420, 0.40f * volume) // G6
                }
                SoundPack.ANIME_IDOL_SYNTH -> {
                    val melody = listOf(659.25, 783.99, 880.0, 1046.50, 987.77, 1318.51)
                    val durs = listOf(80, 80, 80, 110, 90, 380)
                    for (i in melody.indices) {
                        playHarmonicBurst(melody[i], durs[i], 0.42f * volume, overtone = 2.5)
                        delay(75)
                    }
                }
                SoundPack.TAIKO_FOCUS -> {
                    playDrumHit(110.0, 140, 0.58f * volume)
                    delay(110)
                    playDrumHit(150.0, 110, 0.54f * volume)
                    delay(95)
                    val notes = listOf(392.0, 493.88, 587.33, 783.99)
                    for ((i, f) in notes.withIndex()) {
                        playHarmonicBurst(f, if (i == notes.lastIndex) 400 else 120, 0.46f * volume, overtone = 1.5)
                        delay(85)
                    }
                }
                SoundPack.CRYSTAL_ZEN -> {
                    val notes = listOf(659.25, 830.61, 987.77, 1318.51)
                    for ((i, f) in notes.withIndex()) {
                        playHarmonicBurst(f, if (i == notes.lastIndex) 520 else 160, 0.44f * volume, overtone = 3.0)
                        delay(105)
                    }
                }
                SoundPack.ARCADE_8BIT -> {
                    val notes = listOf(523.25, 659.25, 783.99, 1046.50, 1318.51)
                    for ((i, f) in notes.withIndex()) {
                        playSquareBurst(f, if (i == notes.lastIndex) 260 else 75, 0.36f * volume)
                        delay(65)
                    }
                }
                SoundPack.THUNDER_FOCUS -> {
                    playNoiseWhoosh(320, 0.40f * volume, lowRumble = true)
                    val notes = listOf(293.66, 440.0, 587.33, 880.0)
                    for ((i, f) in notes.withIndex()) {
                        playHarmonicBurst(f, if (i == notes.lastIndex) 420 else 110, 0.50f * volume, overtone = 1.5)
                        delay(85)
                    }
                }
                SoundPack.VICTORY_ORCHESTRA -> {
                    playChordBurst(listOf(392.0, 493.88, 587.33), 130, 0.42f * volume)
                    delay(120)
                    playChordBurst(listOf(440.0, 523.25, 659.25), 130, 0.44f * volume)
                    delay(120)
                    playChordBurst(listOf(523.25, 659.25, 783.99, 1046.50), 460, 0.50f * volume)
                }
            }
        }
    }

    /** Auditions a specific SoundPack live from Settings or the Pro tab even before purchasing/switching. */
    fun previewSoundPack(pack: SoundPack) {
        playHonestWin(packOverride = pack)
    }

    fun playMilestoneFanfare() {
        markSpecialSoundFired(600L)
        vibrateTap(55L)
        if (!shouldPlayAudio()) return
        scope.launch {
            val notes = listOf(523.25, 523.25, 659.25, 783.99, 1046.50)
            val durs = listOf(90, 90, 120, 120, 420)
            for (i in notes.indices) {
                playHarmonicBurst(notes[i], durs[i], 0.52f * volume, overtone = 2.0)
                delay(durs[i].toLong())
            }
        }
    }

    fun playCaughtLyingBuzzerAndVoice(lineToRead: String, speakVoice: Boolean) {
        markSpecialSoundFired(600L)
        vibrateTap(70L)
        if (!shouldPlayAudio()) return
        scope.launch {
            playBuzzer(520, 0.58f * volume)
            delay(560)
            if (speakVoice && ttsReady) {
                tts?.setSpeechRate(0.95f)
                tts?.speak(lineToRead, TextToSpeech.QUEUE_FLUSH, null, "ember_insult")
            }
        }
    }

    fun release() {
        tts?.stop()
        tts?.shutdown()
        tts = null
    }

    private suspend fun playPackFanfareInternal(pack: SoundPack) {
        when (pack) {
            SoundPack.MEME_BONK,
            SoundPack.KAWAII_CHIME,
            SoundPack.LOFI_PIANO,
            SoundPack.ANIME_IDOL_SYNTH,
            SoundPack.VICTORY_ORCHESTRA -> playHonestWin(pack)
            SoundPack.TAIKO_FOCUS -> {
                val notes = listOf(392.0, 493.88, 587.33, 783.99)
                for ((i, n) in notes.withIndex()) {
                    playHarmonicBurst(n, if (i == notes.lastIndex) 320 else 105, 0.48f * volume, overtone = 2.0)
                    delay(85)
                }
            }
            SoundPack.CRYSTAL_ZEN -> {
                val notes = listOf(659.25, 830.61, 987.77, 1318.51)
                for ((i, n) in notes.withIndex()) {
                    playHarmonicBurst(n, if (i == notes.lastIndex) 320 else 105, 0.48f * volume, overtone = 2.0)
                    delay(85)
                }
            }
            else -> {
                val notes = listOf(523.25, 659.25, 783.99, 1046.50)
                for ((i, n) in notes.withIndex()) {
                    val dur = if (i == notes.lastIndex) 320 else 105
                    if (pack == SoundPack.ARCADE_8BIT) {
                        playSquareBurst(n, dur, 0.38f * volume)
                    } else {
                        playHarmonicBurst(n, dur, 0.48f * volume, overtone = 2.0)
                    }
                    delay(85)
                }
            }
        }
    }

    private fun playMemeBonkInternal(gainScale: Float) {
        // Hollow wooden bonk: rapid pitch drop from ~660 Hz to ~185 Hz with short resonant thud
        val sampleRate = 22050
        val count = (sampleRate * 95 / 1000).coerceAtLeast(1)
        val samples = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val progress = i.toDouble() / count
            val freq = 660.0 * exp(-2.4 * progress) + 170.0
            phase += 2.0 * PI * freq / sampleRate
            val env = exp(-5.8 * progress)
            val body = sin(phase) + sin(phase * 1.92) * 0.35
            val raw = body * 0.75 * env * volume * gainScale
            samples[i] = (raw * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        writePcmTrack(samples, sampleRate)
    }

    private fun playMemePopInternal(gainScale: Float) {
        // Bubble/mouth pop: sharp upward chirp from ~320 Hz to ~1150 Hz
        val sampleRate = 22050
        val count = (sampleRate * 65 / 1000).coerceAtLeast(1)
        val samples = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val progress = i.toDouble() / count
            val freq = 320.0 + 830.0 * (progress * progress)
            phase += 2.0 * PI * freq / sampleRate
            val env = sin(PI * progress) * exp(-2.5 * progress)
            val raw = sin(phase) * 0.9 * env * volume * gainScale
            samples[i] = (raw * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        writePcmTrack(samples, sampleRate)
    }

    private fun playChordBurst(freqsHz: List<Double>, durationMs: Int, gain: Float) {
        if (freqsHz.isEmpty()) return
        val sampleRate = 22050
        val count = (sampleRate * durationMs / 1000).coerceAtLeast(1)
        val samples = ShortArray(count)
        val inv = 1.0 / freqsHz.size
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val attack = (i / (sampleRate * 0.012)).coerceAtMost(1.0)
            val decay = exp(-3.4 * i / count)
            var sum = 0.0
            for (f in freqsHz) {
                sum += sin(2.0 * PI * f * t) + sin(2.0 * PI * f * 2.0 * t) * 0.16
            }
            val raw = sum * inv * attack * decay * gain
            samples[i] = (raw * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        writePcmTrack(samples, sampleRate)
    }

    private fun playHarmonicBurst(freqHz: Double, durationMs: Int, gain: Float, overtone: Double = 2.0) {
        val sampleRate = 22050
        val count = (sampleRate * durationMs / 1000).coerceAtLeast(1)
        val samples = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val attack = (i / (sampleRate * 0.008)).coerceAtMost(1.0)
            val decay = exp(-4.2 * i / count)
            val env = attack * decay
            val fund = sin(2.0 * PI * freqHz * t)
            val harm = sin(2.0 * PI * freqHz * overtone * t) * 0.28
            val raw = (fund + harm) * 0.78 * env * gain
            samples[i] = (raw * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        writePcmTrack(samples, sampleRate)
    }

    private fun playSquareBurst(freqHz: Double, durationMs: Int, gain: Float) {
        val sampleRate = 22050
        val count = (sampleRate * durationMs / 1000).coerceAtLeast(1)
        val samples = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val env = exp(-3.2 * i / count)
            val sq = if (sin(2.0 * PI * freqHz * t) >= 0.0) 0.7 else -0.7
            val raw = sq * env * gain
            samples[i] = (raw * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        writePcmTrack(samples, sampleRate)
    }

    private fun playDrumHit(startFreqHz: Double, durationMs: Int, gain: Float) {
        val sampleRate = 22050
        val count = (sampleRate * durationMs / 1000).coerceAtLeast(1)
        val samples = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val progress = i.toDouble() / count
            val freq = startFreqHz * (1.0 - 0.45 * progress)
            phase += 2.0 * PI * freq / sampleRate
            val env = exp(-5.0 * progress)
            val raw = sin(phase) * env * gain
            samples[i] = (raw * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        writePcmTrack(samples, sampleRate)
    }

    private fun playNoiseWhoosh(durationMs: Int, gain: Float, lowRumble: Boolean = false) {
        val sampleRate = 22050
        val count = (sampleRate * durationMs / 1000).coerceAtLeast(1)
        val samples = ShortArray(count)
        var lp = 0.0
        val rng = Random(42)
        for (i in 0 until count) {
            val progress = i.toDouble() / count
            val alpha = if (lowRumble) 0.04 + 0.14 * progress else 0.05 + 0.35 * progress
            val white = rng.nextDouble(-1.0, 1.0)
            lp += alpha * (white - lp)
            val env = sin(PI * progress) * gain
            samples[i] = (lp * env * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        writePcmTrack(samples, sampleRate)
    }

    private fun playBuzzer(durationMs: Int, gain: Float) {
        val sampleRate = 22050
        val count = (sampleRate * durationMs / 1000).coerceAtLeast(1)
        val samples = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val sq1 = if (sin(2.0 * PI * 138.0 * t) >= 0) 1.0 else -1.0
            val sq2 = if (sin(2.0 * PI * 145.0 * t) >= 0) 1.0 else -1.0
            val env = if (i > count * 0.85) (count - i).toDouble() / (count * 0.15) else 1.0
            val raw = ((sq1 + sq2) * 0.4) * env * gain
            samples[i] = (raw * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        writePcmTrack(samples, sampleRate)
    }

    private fun writePcmTrack(samples: ShortArray, sampleRate: Int) {
        try {
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(samples.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(samples, 0, samples.size)
            track.play()
            Thread.sleep((samples.size * 1000L / sampleRate) + 25L)
            track.release()
        } catch (_: Throwable) {
            // Audio device unavailable in headless tests
        }
    }
}
