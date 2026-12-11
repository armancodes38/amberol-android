package io.github.armancodes38.amberol.playback

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes as PlatformAudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.AudioPlaybackConfiguration
import android.os.Handler
import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionParameters
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import kotlin.math.pow

class AmberolPlaybackService : MediaSessionService() {

    private var mediaSession: MediaSession? = null
    private lateinit var player: ExoPlayer
    private lateinit var audioManager: AudioManager
    private lateinit var focusRequest: AudioFocusRequest
    private val mainHandler = Handler(Looper.getMainLooper())

    // Tracks whether Amberol was paused automatically due to another app / phone call
    private var pausedByFocusLoss = false
    private var isDucked = false
    private var internalPauseOrPlay = false

    private val resumeAfterOtherAppRunnable = Runnable {
        if (!pausedByFocusLoss) return@Runnable
        // Do not auto-resume during an active phone / VoIP call
        if (audioManager.mode != AudioManager.MODE_NORMAL) return@Runnable
        if (!hasOtherActiveMediaPlayback()) {
            pausedByFocusLoss = false
            isDucked = false
            requestFocusAndApplyVolume()
            internalPauseOrPlay = true
            player.play()
            internalPauseOrPlay = false
        }
    }

    private val focusChangeListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        when (focusChange) {
            AudioManager.AUDIOFOCUS_LOSS,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT,
            -> {
                mainHandler.removeCallbacks(resumeAfterOtherAppRunnable)
                if (player.isPlaying) {
                    pausedByFocusLoss = true
                    isDucked = false
                    internalPauseOrPlay = true
                    player.pause()
                    internalPauseOrPlay = false
                }
            }

            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                if (player.isPlaying) {
                    isDucked = true
                    applySavedAppVolume(duckMultiplier = 0.25f)
                }
            }

            AudioManager.AUDIOFOCUS_GAIN -> {
                mainHandler.removeCallbacks(resumeAfterOtherAppRunnable)
                isDucked = false
                applySavedAppVolume(duckMultiplier = 1.0f)
                if (pausedByFocusLoss) {
                    pausedByFocusLoss = false
                    internalPauseOrPlay = true
                    player.play()
                    internalPauseOrPlay = false
                }
            }
        }
    }

    private val playbackCallback = object : AudioManager.AudioPlaybackCallback() {
        override fun onPlaybackConfigChanged(configs: MutableList<AudioPlaybackConfiguration>) {
            if (!pausedByFocusLoss) return
            mainHandler.removeCallbacks(resumeAfterOtherAppRunnable)
            if (!hasOtherActiveMediaPlayback(configs) && audioManager.mode == AudioManager.MODE_NORMAL) {
                // Brief 700ms debounce so swiping between Reels/Shorts doesn't flicker playback
                mainHandler.postDelayed(resumeAfterOtherAppRunnable, 700L)
            }
        }
    }

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager

        val platformAttrs = PlatformAudioAttributes.Builder()
            .setUsage(PlatformAudioAttributes.USAGE_MEDIA)
            .setContentType(PlatformAudioAttributes.CONTENT_TYPE_MUSIC)
            .build()

        focusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(platformAttrs)
            .setAcceptsDelayedFocusGain(true)
            .setWillPauseWhenDucked(false)
            .setOnAudioFocusChangeListener(focusChangeListener, mainHandler)
            .build()

        // Force standard 16-bit software-mixed PCM so both in-app volume & OEM mixers work cleanly
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .setSpatializationBehavior(C.SPATIALIZATION_BEHAVIOR_NEVER)
            .build()

        val renderersFactory = object : DefaultRenderersFactory(this) {
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean,
            ): AudioSink {
                return DefaultAudioSink.Builder(context)
                    .setEnableFloatOutput(false)
                    .setEnableAudioTrackPlaybackParams(false)
                    .build()
            }
        }

        // We manage AudioFocus ourselves (below) so we can BOTH pause for calls/YouTube/Instagram
        // AND automatically resume playback when the user leaves the other app!
        player = ExoPlayer.Builder(this, renderersFactory)
            .setAudioAttributes(audioAttributes, false)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()

        player.trackSelectionParameters = player.trackSelectionParameters
            .buildUpon()
            .setAudioOffloadPreferences(
                TrackSelectionParameters.AudioOffloadPreferences.Builder()
                    .setAudioOffloadMode(
                        TrackSelectionParameters.AudioOffloadPreferences.AUDIO_OFFLOAD_MODE_DISABLED,
                    )
                    .build(),
            )
            .build()

        applySavedAppVolume(1.0f)

        player.addListener(object : Player.Listener {
            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                if (internalPauseOrPlay) return
                if (playWhenReady) {
                    // User explicitly started/resumed playback
                    pausedByFocusLoss = false
                    isDucked = false
                    mainHandler.removeCallbacks(resumeAfterOtherAppRunnable)
                    requestFocusAndApplyVolume()
                } else {
                    // User manually paused (or headphones unplugged) -> do not auto-resume later
                    pausedByFocusLoss = false
                    mainHandler.removeCallbacks(resumeAfterOtherAppRunnable)
                }
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                applySavedAppVolume(if (isDucked) 0.25f else 1.0f)
            }
        })

        audioManager.registerAudioPlaybackCallback(playbackCallback, mainHandler)
        mediaSession = MediaSession.Builder(this, player).build()
    }

    private fun requestFocusAndApplyVolume() {
        audioManager.requestAudioFocus(focusRequest)
        applySavedAppVolume(if (isDucked) 0.25f else 1.0f)
    }

    private fun applySavedAppVolume(duckMultiplier: Float) {
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val saved = prefs.getFloat(KEY_APP_VOLUME, 1.0f).coerceIn(0f, 1f)
        player.volume = (perceptualGain(saved) * duckMultiplier).coerceIn(0f, 1f)
    }

    private fun hasOtherActiveMediaPlayback(
        configs: List<AudioPlaybackConfiguration> = audioManager.activePlaybackConfigurations,
    ): Boolean {
        return configs.any { cfg ->
            val usage = cfg.audioAttributes.usage
            usage == PlatformAudioAttributes.USAGE_MEDIA ||
                usage == PlatformAudioAttributes.USAGE_GAME ||
                usage == PlatformAudioAttributes.USAGE_VOICE_COMMUNICATION
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val p = mediaSession?.player
        if (p == null || !p.playWhenReady || p.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        mainHandler.removeCallbacksAndMessages(null)
        runCatching { audioManager.unregisterAudioPlaybackCallback(playbackCallback) }
        runCatching { audioManager.abandonAudioFocusRequest(focusRequest) }
        mediaSession?.run {
            player.release()
            release()
            mediaSession = null
        }
        super.onDestroy()
    }

    companion object {
        const val PREFS_NAME = "amberol_prefs"
        const val KEY_APP_VOLUME = "app_volume_fraction"

        /** Perceptual volume curve so 10-20% is genuinely quiet behind games on all Android devices. */
        fun perceptualGain(fraction: Float): Float {
            val f = fraction.coerceIn(0f, 1f)
            return if (f <= 0.001f) 0f else f.pow(1.8f)
        }
    }
}
