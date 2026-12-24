package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import com.example.R
import com.example.data.model.SoundPack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

enum class BgmMode {
    CHILL,
    ARCADE,
    OFF
}

/**
 * Plays real CC0 UI sound effects (Kenney Interface Sounds) via low-latency SoundPool
 * plus verified Public Domain piano background music and Piano Tiles tracks via MediaPlayer.
 * Uses USAGE_MEDIA so sounds and music play cleanly even when the phone ringer is on silent/vibrate.
 */
class SoundEngine(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private var tts: TextToSpeech? = null
    private var ttsReady = false

    private var soundPool: SoundPool? = null
    private val loadedIds = mutableSetOf<Int>()

    private var bgmPlayer: MediaPlayer? = null
    private var activeBgmResId: Int = 0
    private var currentBgmMode: BgmMode = BgmMode.CHILL
    private var appInForeground: Boolean = true
    private var pianoPlayer: MediaPlayer? = null
    private var pianoTrackActive: Boolean = false

    private var sfxTap = 0
    private var sfxBack = 0
    private var sfxToggle = 0
    private var sfxPop = 0
    private var sfxBonk = 0
    private var sfxError = 0
    private var sfxSparkle = 0
    private var sfxCoin = 0
    private var sfxTick = 0
    private var sfxBlocked = 0
    private var sfxConfirm = 0
    private var sfxWin = 0
    private var sfxMilestone = 0
    private var sfxCrash = 0

    @Volatile var volume: Float = 0.85f
    @Volatile var muted: Boolean = false
    @Volatile var hapticsEnabled: Boolean = true
    @Volatile var respectSilentMode: Boolean = false
    @Volatile var bgmEnabled: Boolean = true
    @Volatile var bgmVolume: Float = 0.30f
    @Volatile var soundPack: SoundPack = SoundPack.EMBER_CLASSIC

    @Volatile private var lastTapMs: Long = 0L
    @Volatile private var suppressTapUntilMs: Long = 0L

    private val mediaAudioAttrs: AudioAttributes by lazy {
        AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()
    }

    init {
        initSoundPool()
        tts = try {
            TextToSpeech(appContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    tts?.language = Locale.US
                    ttsReady = true
                }
            }
        } catch (_: Throwable) {
            null
        }
    }

    private fun initSoundPool() {
        try {
            val pool = SoundPool.Builder()
                .setMaxStreams(8)
                .setAudioAttributes(mediaAudioAttrs)
                .build()
            pool.setOnLoadCompleteListener { _, sampleId, status ->
                if (status == 0) {
                    synchronized(loadedIds) {
                        loadedIds.add(sampleId)
                    }
                }
            }
            soundPool = pool
            sfxTap = pool.load(appContext, R.raw.sfx_tap, 1)
            sfxBack = pool.load(appContext, R.raw.sfx_back, 1)
            sfxToggle = pool.load(appContext, R.raw.sfx_toggle, 1)
            sfxPop = pool.load(appContext, R.raw.sfx_pop, 1)
            sfxBonk = pool.load(appContext, R.raw.sfx_bonk, 1)
            sfxError = pool.load(appContext, R.raw.sfx_error, 1)
            sfxSparkle = pool.load(appContext, R.raw.sfx_sparkle, 1)
            sfxCoin = pool.load(appContext, R.raw.sfx_coin, 1)
            sfxTick = pool.load(appContext, R.raw.sfx_tick, 1)
            sfxBlocked = pool.load(appContext, R.raw.sfx_blocked, 1)
            sfxConfirm = pool.load(appContext, R.raw.sfx_confirm, 1)
            sfxWin = pool.load(appContext, R.raw.sfx_win, 1)
            sfxMilestone = pool.load(appContext, R.raw.sfx_milestone, 1)
            sfxCrash = pool.load(appContext, R.raw.sfx_crash, 1)
        } catch (_: Throwable) {
            soundPool = null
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

    private fun effectiveBgmLevel(): Float = (volume * bgmVolume).coerceIn(0f, 0.7f)

    // --- Background Music & Piano Tiles Track Playback ---

    @Synchronized
    fun setBgmMode(mode: BgmMode) {
        currentBgmMode = mode
        syncBgmState()
    }

    @Synchronized
    fun setBgmPreferences(enabled: Boolean, musicVol: Float) {
        bgmEnabled = enabled
        bgmVolume = musicVol.coerceIn(0f, 1f)
        syncBgmState()
    }

    @Synchronized
    fun onAudioSettingsChanged() {
        syncBgmState()
        pianoPlayer?.let { mp ->
            val pv = if (shouldPlayAudio()) (volume * 0.9f).coerceIn(0f, 1f) else 0f
            runCatching { mp.setVolume(pv, pv) }
        }
    }

    @Synchronized
    fun onAppForegroundChanged(inForeground: Boolean) {
        appInForeground = inForeground
        if (!inForeground) {
            runCatching {
                if (bgmPlayer?.isPlaying == true) bgmPlayer?.pause()
                if (pianoPlayer?.isPlaying == true) pianoPlayer?.pause()
            }
        } else {
            syncBgmState()
            if (pianoTrackActive) {
                runCatching {
                    pianoPlayer?.let { mp ->
                        if (!mp.isPlaying && mp.duration > 0 && mp.currentPosition < mp.duration - 250) {
                            mp.start()
                        }
                    }
                }
            }
        }
    }

    @Synchronized
    private fun syncBgmState() {
        val wantMusic = appInForeground &&
            bgmEnabled &&
            !pianoTrackActive &&
            currentBgmMode != BgmMode.OFF &&
            shouldPlayAudio() &&
            effectiveBgmLevel() > 0.005f

        if (!wantMusic) {
            runCatching {
                if (bgmPlayer?.isPlaying == true) bgmPlayer?.pause()
            }
            return
        }

        val targetRes = when (currentBgmMode) {
            BgmMode.CHILL -> R.raw.bgm_chill
            BgmMode.ARCADE -> R.raw.bgm_arcade
            BgmMode.OFF -> 0
        }
        if (targetRes == 0) return

        val level = effectiveBgmLevel()
        try {
            if (bgmPlayer == null || activeBgmResId != targetRes) {
                bgmPlayer?.release()
                bgmPlayer = createRawMediaPlayer(targetRes, looping = true, gain = level)
                activeBgmResId = targetRes
            } else {
                bgmPlayer?.setVolume(level, level)
            }
            if (bgmPlayer?.isPlaying == false) {
                bgmPlayer?.start()
            }
        } catch (_: Throwable) {
            activeBgmResId = 0
            bgmPlayer = null
        }
    }

    @Synchronized
    fun playPianoTrack(trackResId: Int) {
        pianoTrackActive = true
        runCatching {
            if (bgmPlayer?.isPlaying == true) bgmPlayer?.pause()
        }
        stopPianoPlayerInternal()
        if (!shouldPlayAudio() || !appInForeground) return
        try {
            val gain = (volume * 0.90f).coerceIn(0f, 1f)
            val player = createRawMediaPlayer(trackResId, looping = false, gain = gain)
            player?.setOnCompletionListener {
                synchronized(this@SoundEngine) {
                    if (pianoPlayer === it) {
                        pianoTrackActive = false
                    }
                }
            }
            pianoPlayer = player
            player?.start()
        } catch (_: Throwable) {
            pianoTrackActive = false
            pianoPlayer = null
        }
    }

    @Synchronized
    fun stopPianoTrack() {
        pianoTrackActive = false
        stopPianoPlayerInternal()
        syncBgmState()
    }

    fun currentPianoPositionSec(): Float? {
        val player = pianoPlayer ?: return null
        return try {
            if (player.isPlaying) player.currentPosition / 1000f else null
        } catch (_: Throwable) {
            null
        }
    }

    private fun stopPianoPlayerInternal() {
        val player = pianoPlayer
        pianoPlayer = null
        if (player != null) {
            runCatching {
                if (player.isPlaying) player.stop()
            }
            runCatching { player.release() }
        }
    }

    private fun createRawMediaPlayer(resId: Int, looping: Boolean, gain: Float): MediaPlayer? {
        val afd = appContext.resources.openRawResourceFd(resId) ?: return null
        return MediaPlayer().apply {
            setAudioAttributes(mediaAudioAttrs)
            afd.use {
                setDataSource(it.fileDescriptor, it.startOffset, it.length)
            }
            isLooping = looping
            setVolume(gain, gain)
            prepare()
        }
    }

    // --- Low-Latency UI & Game SFX ---

    private fun playSample(sampleId: Int, gain: Float = 1.0f, rate: Float = 1.0f) {
        if (sampleId == 0) return
        val pool = soundPool ?: return
        val isReady = synchronized(loadedIds) { sampleId in loadedIds }
        if (!isReady) return
        val v = (volume * gain).coerceIn(0f, 1f)
        if (v <= 0.005f) return
        try {
            pool.play(sampleId, v, v, 1, 0, rate.coerceIn(0.5f, 2.0f))
        } catch (_: Throwable) {
            // Audio device unavailable in headless tests
        }
    }

    private fun markSpecialSoundFired(windowMs: Long = 160L) {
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

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(durationMs)
            }
        } catch (_: Throwable) {
        }
    }

    fun playTap(@Suppress("UNUSED_PARAMETER") packOverride: SoundPack = soundPack) {
        val now = System.currentTimeMillis()
        if (now < suppressTapUntilMs || now - lastTapMs < 45L) return
        lastTapMs = now
        vibrateTap(12L)
        if (!shouldPlayAudio()) return
        playSample(sfxTap, gain = 0.65f, rate = 1.0f)
    }

    fun playBack() {
        markSpecialSoundFired(80L)
        vibrateTap(10L)
        if (!shouldPlayAudio()) return
        playSample(sfxBack, gain = 0.6f, rate = 1.0f)
    }

    fun playToggle() {
        markSpecialSoundFired(80L)
        vibrateTap(12L)
        if (!shouldPlayAudio()) return
        playSample(sfxToggle, gain = 0.65f, rate = 1.0f)
    }

    fun playMemeBonk() {
        markSpecialSoundFired()
        vibrateTap(30L)
        if (!shouldPlayAudio()) return
        playSample(sfxBonk, gain = 0.9f, rate = 0.95f)
    }

    fun playMemePop() {
        markSpecialSoundFired()
        vibrateTap(20L)
        if (!shouldPlayAudio()) return
        playSample(sfxPop, gain = 0.85f, rate = 1.05f)
    }

    fun playVfxSparkle() {
        markSpecialSoundFired()
        vibrateTap(24L)
        if (!shouldPlayAudio()) return
        playSample(sfxSparkle, gain = 0.72f, rate = 1.1f)
    }

    fun playShopUnlockJingle() {
        markSpecialSoundFired(350L)
        vibrateTap(38L)
        if (!shouldPlayAudio()) return
        scope.launch {
            playSample(sfxCoin, gain = 0.8f, rate = 1.0f)
            delay(95L)
            playSample(sfxMilestone, gain = 0.9f, rate = 1.0f)
        }
    }

    fun playComboHit(combo: Int) {
        markSpecialSoundFired(90L)
        vibrateTap(12L + combo.coerceAtMost(8) * 2L)
        if (!shouldPlayAudio()) return
        val rate = (0.95f + (combo.coerceAtMost(10) * 0.055f)).coerceIn(0.8f, 1.55f)
        playSample(sfxSparkle, gain = 0.68f, rate = rate)
    }

    fun playCoinPickup() {
        markSpecialSoundFired(140L)
        vibrateTap(20L)
        if (!shouldPlayAudio()) return
        playSample(sfxCoin, gain = 0.82f, rate = 1.08f)
    }

    fun playRhythmNote(lane: Int, isCrit: Boolean = false) {
        markSpecialSoundFired(80L)
        vibrateTap(if (isCrit) 26L else 14L)
        if (!shouldPlayAudio()) return
        val rates = floatArrayOf(0.85f, 1.0f, 1.18f, 1.35f)
        val rate = rates[lane.coerceIn(0, 3)]
        // Keep tap confirmation subtle so the actual piano melody shines cleanly
        if (isCrit) {
            playSample(sfxSparkle, gain = 0.42f, rate = rate)
        } else {
            playSample(sfxTick, gain = 0.32f, rate = rate)
        }
    }

    fun playDashJump() {
        markSpecialSoundFired(100L)
        vibrateTap(16L)
        if (!shouldPlayAudio()) return
        playSample(sfxPop, gain = 0.78f, rate = 1.15f)
    }

    fun playDashCrash() {
        markSpecialSoundFired(260L)
        vibrateTap(45L)
        if (!shouldPlayAudio()) return
        playSample(sfxCrash, gain = 0.9f, rate = 0.95f)
    }

    fun playCountdownTick() {
        markSpecialSoundFired()
        vibrateTap(18L)
        if (!shouldPlayAudio()) return
        playSample(sfxTick, gain = 0.8f, rate = 1.0f)
    }

    fun playGateBlocked() {
        markSpecialSoundFired(380L)
        vibrateTap(50L)
        if (!shouldPlayAudio()) return
        playSample(sfxBlocked, gain = 0.95f, rate = 0.95f)
    }

    fun playLagStepTap(step: Int) {
        markSpecialSoundFired()
        vibrateTap(24L)
        if (!shouldPlayAudio()) return
        val rate = 0.82f + (step.coerceIn(1, 5) * 0.11f)
        playSample(sfxBonk, gain = 0.85f, rate = rate)
    }

    fun playWorkoutRep() {
        markSpecialSoundFired()
        vibrateTap(22L)
        if (!shouldPlayAudio()) return
        playSample(sfxConfirm, gain = 0.75f, rate = 1.18f)
    }

    fun playTimerDone() {
        markSpecialSoundFired(350L)
        vibrateTap(55L)
        if (!shouldPlayAudio()) return
        scope.launch {
            playSample(sfxSparkle, gain = 0.9f, rate = 1.0f)
            delay(180L)
            playSample(sfxWin, gain = 0.95f, rate = 1.0f)
        }
    }

    fun playQuestComplete() {
        markSpecialSoundFired(280L)
        vibrateTap(28L)
        if (!shouldPlayAudio()) return
        playSample(sfxConfirm, gain = 0.88f, rate = 1.0f)
    }

    fun playLevelUp(@Suppress("UNUSED_PARAMETER") packOverride: SoundPack = soundPack) {
        markSpecialSoundFired(420L)
        vibrateTap(42L)
        if (!shouldPlayAudio()) return
        playSample(sfxMilestone, gain = 0.95f, rate = 1.0f)
    }

    fun playHonestWin(@Suppress("UNUSED_PARAMETER") packOverride: SoundPack = soundPack) {
        markSpecialSoundFired(450L)
        vibrateTap(38L)
        if (!shouldPlayAudio()) return
        playSample(sfxWin, gain = 0.95f, rate = 1.0f)
    }

    fun previewSoundPack(@Suppress("UNUSED_PARAMETER") pack: SoundPack) {
        playHonestWin()
    }

    fun playMilestoneFanfare() {
        markSpecialSoundFired(550L)
        vibrateTap(52L)
        if (!shouldPlayAudio()) return
        scope.launch {
            playSample(sfxWin, gain = 0.92f, rate = 1.0f)
            delay(180L)
            playSample(sfxMilestone, gain = 0.98f, rate = 1.05f)
        }
    }

    fun playCaughtLyingBuzzerAndVoice(lineToRead: String, speakVoice: Boolean) {
        markSpecialSoundFired(600L)
        vibrateTap(70L)
        if (!shouldPlayAudio()) return
        scope.launch {
            playSample(sfxError, gain = 1.0f, rate = 0.92f)
            delay(500L)
            if (speakVoice && ttsReady) {
                tts?.setSpeechRate(0.95f)
                tts?.speak(lineToRead, TextToSpeech.QUEUE_FLUSH, null, "ember_insult")
            }
        }
    }

    @Synchronized
    fun release() {
        stopPianoPlayerInternal()
        runCatching {
            bgmPlayer?.stop()
        }
        runCatching {
            bgmPlayer?.release()
        }
        bgmPlayer = null
        activeBgmResId = 0
        try {
            soundPool?.release()
        } catch (_: Throwable) {
        }
        soundPool = null
        loadedIds.clear()
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}
