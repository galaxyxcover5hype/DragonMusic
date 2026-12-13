package com.drgnmusc.dragonmusic

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import kotlin.math.roundToInt

/** Applies Android's system audio effects to the active Media3 audio session. */
object AudioEffects {
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private val bandGains = FloatArray(5)
    private var bassAmount = 0f
    private var volumeBoostGainMb = 1000

    @Synchronized
    fun attach(audioSessionId: Int) {
        release()
        if (audioSessionId <= 0) return
        runCatching { Equalizer(0, audioSessionId).also { it.enabled = true } }
            .onSuccess { equalizer = it }
        runCatching { BassBoost(0, audioSessionId).also { it.enabled = true } }
            .onSuccess { bassBoost = it }
        runCatching {
            LoudnessEnhancer(audioSessionId).also {
                it.setTargetGain(volumeBoostGainMb)
                it.enabled = true
            }
        }.onSuccess { loudnessEnhancer = it }

        bandGains.forEachIndexed { band, gain -> setBandGain(band, gain) }
        setBass(bassAmount)
        setVolumeBoost(volumeBoostGainMb)
    }

    @Synchronized
    fun setBandGain(band: Int, gainDb: Float) {
        if (band in bandGains.indices) bandGains[band] = gainDb
        val effect = equalizer ?: return
        runCatching {
            if (effect.numberOfBands > 0) {
                val actualBand = (band * (effect.numberOfBands - 1) / 4f).roundToInt()
                val range = effect.bandLevelRange
                val level = (gainDb * 100f).toInt().coerceIn(range[0].toInt(), range[1].toInt())
                effect.setBandLevel(actualBand.toShort(), level.toShort())
            }
        }
    }

    @Synchronized
    fun setBass(amount: Float) {
        bassAmount = amount
        bassBoost?.let { effect -> runCatching { effect.setStrength((amount * 10f).toInt().coerceIn(0, 1000).toShort()) } }
    }

    @Synchronized
    fun setVolumeBoost(gainMb: Int) {
        volumeBoostGainMb = gainMb
        loudnessEnhancer?.let { effect ->
            runCatching {
                effect.setTargetGain(gainMb)
                effect.enabled = true
            }
        }
    }

    @Synchronized
    fun release() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { loudnessEnhancer?.release() }
        equalizer = null
        bassBoost = null
        loudnessEnhancer = null
    }
}

@OptIn(UnstableApi::class)
class PlaybackService : MediaSessionService() {

    private var mediaSession: MediaSession? = null
    private var player: ExoPlayer? = null
    private var audioListener: Player.Listener? = null

    override fun onCreate() {
        super.onCreate()

        setMediaNotificationProvider(DefaultMediaNotificationProvider(this))

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        val player = ExoPlayer.Builder(this)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .build()
        val audioPrefs = getSharedPreferences("meth_prefs", MODE_PRIVATE)
        repeat(5) { band -> AudioEffects.setBandGain(band, audioPrefs.getFloat("equalizer_band_$band", 0f)) }
        AudioEffects.setBass(audioPrefs.getFloat("bass_boost", 0f))
        val volumeBoost = audioPrefs.getFloat("volume_boost", 150f)
        val gainMb = ((volumeBoost - 100f) * 10f).toInt().coerceIn(0, 3000)
        AudioEffects.setVolumeBoost(gainMb)

        val listener = object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                AudioEffects.attach(audioSessionId)
            }
        }
        audioListener = listener
        player.addListener(listener)
        this.player = player
        if (player.audioSessionId > 0) AudioEffects.attach(player.audioSessionId)

        mediaSession = MediaSession.Builder(this, player).build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onDestroy() {
        AudioEffects.release()
        audioListener?.let { player?.removeListener(it) }
        audioListener = null
        mediaSession?.run {
            player.release()
            release()
            mediaSession = null
        }
        player = null
        super.onDestroy()
    }
}
