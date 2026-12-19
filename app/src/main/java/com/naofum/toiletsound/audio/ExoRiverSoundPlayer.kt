package com.naofum.toiletsound.audio

import android.content.ContentResolver
import android.content.Context
import androidx.annotation.RawRes
import androidx.core.net.toUri
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.naofum.toiletsound.R

/**
 * [SoundPlayer] backed by Media3 ExoPlayer.
 *
 * Audio focus is handled by ExoPlayer: if another app takes over audio playback or headphones are
 * unplugged, playback is suppressed and the listener is notified through [SoundPlayer.Listener.onInterrupted].
 */
class ExoRiverSoundPlayer(
    context: Context,
    @RawRes soundResId: Int = R.raw.river,
) : SoundPlayer {

    private val appContext = context.applicationContext
    private var listener: SoundPlayer.Listener? = null
    private var hasStartedPlayback = false
    private var released = false

    /**
     * Points directly at the bundled raw resource. ExoPlayer resolves `android.resource://`
     * URIs with a numeric resource id through its default data source.
     */
    private val mediaUri = "${ContentResolver.SCHEME_ANDROID_RESOURCE}://${appContext.packageName}/$soundResId".toUri()

    private val player: ExoPlayer = ExoPlayer.Builder(appContext).build().apply {
        setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                .build(),
            /* handleAudioFocus = */ true,
        )
        setHandleAudioBecomingNoisy(true)
        repeatMode = Player.REPEAT_MODE_OFF
        volume = MAX_VOLUME

        addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (isPlaying) {
                    hasStartedPlayback = true
                } else if (hasStartedPlayback &&
                    playbackState != Player.STATE_ENDED &&
                    playbackState != Player.STATE_IDLE
                ) {
                    // ExoPlayer pauses itself when audio focus is lost or audio becomes noisy.
                    hasStartedPlayback = false
                    listener?.onInterrupted()
                }
            }

            override fun onPlaybackSuppressionReasonChanged(playbackSuppressionReason: Int) {
                if (playbackSuppressionReason != Player.PLAYBACK_SUPPRESSION_REASON_NONE) {
                    hasStartedPlayback = false
                    listener?.onInterrupted()
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED && hasStartedPlayback) {
                    hasStartedPlayback = false
                    listener?.onCompleted()
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                hasStartedPlayback = false
                listener?.onError()
            }
        })
    }

    override fun setListener(listener: SoundPlayer.Listener?) {
        this.listener = listener
    }

    override fun play() {
        if (released) return
        hasStartedPlayback = false
        player.volume = MAX_VOLUME

        if (player.mediaItemCount == 0) {
            player.setMediaItem(MediaItem.fromUri(mediaUri))
        }
        if (player.playbackState == Player.STATE_IDLE ||
            player.playbackState == Player.STATE_ENDED ||
            player.playerError != null
        ) {
            player.prepare()
        }
        player.play()
    }

    override fun stop() {
        if (released) return
        hasStartedPlayback = false
        player.stop()
        player.volume = MAX_VOLUME
    }

    override fun setVolume(volume: Float) {
        if (released) return
        player.volume = volume.coerceIn(0f, MAX_VOLUME)
    }

    override fun release() {
        if (released) return
        released = true
        hasStartedPlayback = false
        listener = null
        player.release()
    }

    private companion object {
        const val MAX_VOLUME = 1f
    }
}
