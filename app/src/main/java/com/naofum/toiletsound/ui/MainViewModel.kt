package com.naofum.toiletsound.ui

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.naofum.toiletsound.audio.SoundPlayer
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class PlaybackStatus { IDLE, PLAYING, ERROR }

data class MainUiState(
    val status: PlaybackStatus = PlaybackStatus.IDLE,
    val elapsedMillis: Long = 0L,
) {
    val isPlaying: Boolean get() = status == PlaybackStatus.PLAYING

    val remainingMillis: Long
        get() = (PLAYBACK_DURATION_MILLIS - elapsedMillis).coerceIn(0L, PLAYBACK_DURATION_MILLIS)

    /** 1.0 at the start of playback, decreasing to 0.0 at the end. */
    val remainingFraction: Float get() = remainingMillis.toFloat() / PLAYBACK_DURATION_MILLIS

    /** Remaining whole seconds, rounded up so that "30" is shown during the first second. */
    val remainingSeconds: Int get() = ((remainingMillis + MILLIS_PER_SECOND - 1L) / MILLIS_PER_SECOND).toInt()
}

/** Total playback time, matching the "30 seconds" stated in the UI of the original app. */
const val PLAYBACK_DURATION_MILLIS = 30_000L

/** Length of the fade-out applied to the end of playback. */
const val FADE_OUT_DURATION_MILLIS = 1_500L

private const val TICK_MILLIS = 50L
private const val MILLIS_PER_SECOND = 1_000L

/**
 * Owns the playback session of the main screen.
 *
 * A session always lasts [PLAYBACK_DURATION_MILLIS]. During the last [FADE_OUT_DURATION_MILLIS]
 * the volume is lowered linearly, and the sound is stopped as soon as the 30 seconds are over.
 */
class MainViewModel(
    private val soundPlayer: SoundPlayer,
    private val elapsedRealtime: () -> Long = { SystemClock.elapsedRealtime() },
) : ViewModel() {

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private var playbackJob: Job? = null
    private var isSessionActive = false
    private var sessionStartMillis = 0L

    private val playerListener = object : SoundPlayer.Listener {
        override fun onInterrupted() = finishSessionIfActive()

        override fun onCompleted() = finishSessionIfActive()

        override fun onError() = failSessionIfActive()
    }

    init {
        soundPlayer.setListener(playerListener)
    }

    /** Starts a new playback session. Ignored while a session is already running. */
    fun play() {
        if (isSessionActive) return

        isSessionActive = true
        sessionStartMillis = elapsedRealtime()
        _uiState.value = MainUiState(status = PlaybackStatus.PLAYING)

        try {
            soundPlayer.play()
        } catch (e: RuntimeException) {
            failSession()
            return
        }

        // The player may report a failure/interruption synchronously from play().
        if (!isSessionActive) return

        playbackJob?.cancel()
        playbackJob = viewModelScope.launch {
            while (isActive) {
                delay(TICK_MILLIS)
                tick()
            }
        }
    }

    /** Stops playback immediately. */
    fun stop() = finishSessionIfActive()

    /**
     * Called when the app leaves the foreground. Like the original app, playback never
     * continues in the background.
     */
    fun onAppBackgrounded() = finishSessionIfActive()

    private fun tick() {
        if (!isSessionActive) return

        val elapsed = (elapsedRealtime() - sessionStartMillis).coerceAtLeast(0L)
        if (elapsed >= PLAYBACK_DURATION_MILLIS) {
            finishSession()
            return
        }

        val remaining = PLAYBACK_DURATION_MILLIS - elapsed
        if (remaining < FADE_OUT_DURATION_MILLIS) {
            soundPlayer.setVolume(remaining.toFloat() / FADE_OUT_DURATION_MILLIS)
        }
        _uiState.value = MainUiState(status = PlaybackStatus.PLAYING, elapsedMillis = elapsed)
    }

    private fun finishSessionIfActive() {
        if (isSessionActive) finishSession()
    }

    private fun finishSession() {
        isSessionActive = false
        playbackJob?.cancel()
        playbackJob = null
        soundPlayer.stop()
        _uiState.value = MainUiState()
    }

    private fun failSessionIfActive() {
        if (isSessionActive) failSession()
    }

    private fun failSession() {
        isSessionActive = false
        playbackJob?.cancel()
        playbackJob = null
        runCatching { soundPlayer.stop() }
        _uiState.value = MainUiState(status = PlaybackStatus.ERROR)
    }

    override fun onCleared() {
        isSessionActive = false
        playbackJob?.cancel()
        playbackJob = null
        soundPlayer.setListener(null)
        soundPlayer.release()
    }
}
