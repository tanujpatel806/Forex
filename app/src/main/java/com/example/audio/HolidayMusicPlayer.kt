package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.util.Log
import com.example.R

/**
 * Plays the bundled holiday background music (`res/raw/holiday_bg_music.mp3`)
 * in a seamless loop via Android MediaPlayer on USAGE_MEDIA with audio focus management.
 */
class HolidayMusicPlayer(context: Context) {
    companion object {
        private const val TAG = "HolidayMusicPlayer"
        private const val FULL_VOLUME = 1.0f
        private const val DUCK_VOLUME = 0.25f
    }

    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    private var mediaPlayer: MediaPlayer? = null
    private var audioFocusRequest: AudioFocusRequest? = null

    @Volatile
    private var isWantPlaying = false
    private var isPrepared = false
    private var isPreparing = false

    fun start() {
        isWantPlaying = true
        val existing = mediaPlayer
        if (existing != null) {
            if (isPreparing) return
            if (isPrepared) {
                try {
                    requestAudioFocus()
                    existing.setVolume(FULL_VOLUME, FULL_VOLUME)
                    if (!existing.isPlaying) {
                        existing.start()
                    }
                    return
                } catch (e: Exception) {
                    Log.w(TAG, "Restarting MediaPlayer after state error: ${e.message}")
                    releasePlayerOnly()
                }
            }
        }

        initializeAndPlayBundledTrack()
    }

    fun pause() {
        isWantPlaying = false
        try {
            val player = mediaPlayer
            if (player != null && isPrepared && player.isPlaying) {
                player.pause()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Pause ignored: ${e.message}")
        }
        abandonAudioFocus()
    }

    fun release() {
        isWantPlaying = false
        releasePlayerOnly()
        abandonAudioFocus()
    }

    private fun initializeAndPlayBundledTrack() {
        releasePlayerOnly()
        try {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()

            val player = MediaPlayer().apply {
                setAudioAttributes(attrs)
                appContext.resources.openRawResourceFd(R.raw.holiday_bg_music).use { afd ->
                    setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                }
                isLooping = true
                setVolume(FULL_VOLUME, FULL_VOLUME)
                setOnPreparedListener { mp ->
                    isPreparing = false
                    isPrepared = true
                    if (isWantPlaying) {
                        requestAudioFocus()
                        mp.setVolume(FULL_VOLUME, FULL_VOLUME)
                        mp.start()
                    }
                }
                setOnErrorListener { _, what, extra ->
                    Log.w(TAG, "MediaPlayer error what=$what extra=$extra")
                    isPreparing = false
                    isPrepared = false
                    true
                }
            }
            mediaPlayer = player
            isPreparing = true
            player.prepareAsync()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize bundled holiday background music", e)
            releasePlayerOnly()
        }
    }

    private fun releasePlayerOnly() {
        isPreparing = false
        isPrepared = false
        val player = mediaPlayer
        mediaPlayer = null
        if (player != null) {
            try {
                if (player.isPlaying) player.stop()
            } catch (_: Exception) {
            }
            try {
                player.reset()
                player.release()
            } catch (_: Exception) {
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun requestAudioFocus() {
        val am = audioManager ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = audioFocusRequest ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setOnAudioFocusChangeListener { change ->
                        when (change) {
                            AudioManager.AUDIOFOCUS_LOSS,
                            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                                try {
                                    mediaPlayer?.takeIf { isPrepared && it.isPlaying }?.pause()
                                } catch (_: Exception) {
                                }
                            }
                            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                                try {
                                    mediaPlayer?.takeIf { isPrepared }?.setVolume(DUCK_VOLUME, DUCK_VOLUME)
                                } catch (_: Exception) {
                                }
                            }
                            AudioManager.AUDIOFOCUS_GAIN -> {
                                if (isWantPlaying) {
                                    try {
                                        mediaPlayer?.takeIf { isPrepared }?.let { mp ->
                                            mp.setVolume(FULL_VOLUME, FULL_VOLUME)
                                            if (!mp.isPlaying) mp.start()
                                        }
                                    } catch (_: Exception) {
                                    }
                                }
                            }
                        }
                    }
                    .build()
                    .also { audioFocusRequest = it }
                am.requestAudioFocus(req)
            } else {
                am.requestAudioFocus(null, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN)
            }
        } catch (_: Exception) {
        }
    }

    @Suppress("DEPRECATION")
    private fun abandonAudioFocus() {
        val am = audioManager ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                audioFocusRequest?.let { am.abandonAudioFocusRequest(it) }
            } else {
                am.abandonAudioFocus(null)
            }
        } catch (_: Exception) {
        }
    }
}
