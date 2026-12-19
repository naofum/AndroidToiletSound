package com.naofum.toiletsound.ui

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.naofum.toiletsound.audio.SoundPlayer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModelTest {

    private val mainDispatcher = StandardTestDispatcher()
    private lateinit var player: FakeSoundPlayer

    @Before
    fun setUp() {
        Dispatchers.setMain(mainDispatcher)
        player = FakeSoundPlayer()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun TestScope.createViewModel(): MainViewModel =
        MainViewModel(player) { testScheduler.currentTime }

    @Test
    fun initialState_isIdle() = runTest {
        val viewModel = createViewModel()

        assertEquals(PlaybackStatus.IDLE, viewModel.uiState.value.status)
        assertFalse(viewModel.uiState.value.isPlaying)
        assertEquals(MainUiState(), viewModel.uiState.value)
        assertEquals(0, player.playCalls)
    }

    @Test
    fun play_startsPlaybackAndCountsDown() = runTest {
        val viewModel = createViewModel()

        viewModel.play()

        assertEquals(PlaybackStatus.PLAYING, viewModel.uiState.value.status)
        assertTrue(viewModel.uiState.value.isPlaying)
        assertEquals(1, player.playCalls)
        assertEquals(PLAYBACK_DURATION_MILLIS, viewModel.uiState.value.remainingMillis)
        assertEquals(30, viewModel.uiState.value.remainingSeconds)

        runCurrent()
        advanceTimeBy(10_000L)
        runCurrent()

        val state = viewModel.uiState.value
        assertEquals(PlaybackStatus.PLAYING, state.status)
        assertEquals(10_000L, state.elapsedMillis)
        assertEquals(20_000L, state.remainingMillis)
        assertEquals(20, state.remainingSeconds)
        assertEquals(2f / 3f, state.remainingFraction, 0.0001f)
        assertEquals(1f, player.lastVolume)
        assertTrue(player.volumeHistory.isEmpty())
        assertEquals(0, player.stopCalls)
    }

    @Test
    fun play_isIgnoredWhileAlreadyPlaying() = runTest {
        val viewModel = createViewModel()

        viewModel.play()
        runCurrent()
        advanceTimeBy(1_000L)
        runCurrent()

        viewModel.play()

        assertEquals(1, player.playCalls)
        advanceTimeBy(1_000L)
        runCurrent()
        // The timer of the first session keeps running undisturbed.
        assertEquals(2_000L, viewModel.uiState.value.elapsedMillis)
    }

    @Test
    fun playback_fadesOutDuringFinalSecondsAndStopsAtThirtySeconds() = runTest {
        val viewModel = createViewModel()

        viewModel.play()
        runCurrent()
        advanceTimeBy(28_000L)
        runCurrent()
        assertEquals(28_000L, viewModel.uiState.value.elapsedMillis)
        assertTrue(player.volumeHistory.isEmpty())
        assertEquals(1f, player.lastVolume)

        // 28.5s elapsed -> 1.5s remaining: the fade-out has not started yet.
        advanceTimeBy(500L)
        runCurrent()
        assertTrue(player.volumeHistory.isEmpty())
        assertEquals(0, player.stopCalls)

        // 28.75s elapsed -> 1.25s remaining: volume = 1250 / 1500.
        advanceTimeBy(250L)
        runCurrent()
        assertEquals(1_250f / 1_500f, player.lastVolume, 0.0001f)
        assertEquals(2, viewModel.uiState.value.remainingSeconds)

        // 29.75s elapsed -> 0.25s remaining: volume = 250 / 1500.
        advanceTimeBy(1_000L)
        runCurrent()
        assertEquals(250f / 1_500f, player.lastVolume, 0.0001f)
        assertEquals(PlaybackStatus.PLAYING, viewModel.uiState.value.status)
        assertEquals(1, viewModel.uiState.value.remainingSeconds)

        // 30s elapsed: the sound stops by itself.
        advanceTimeBy(250L)
        runCurrent()
        assertEquals(1, player.stopCalls)
        assertEquals(PlaybackStatus.IDLE, viewModel.uiState.value.status)
        assertEquals(0L, viewModel.uiState.value.elapsedMillis)

        // Nothing else happens after the session has finished.
        advanceTimeBy(5_000L)
        runCurrent()
        assertEquals(1, player.stopCalls)
        assertEquals(1, player.playCalls)
        assertEquals(PlaybackStatus.IDLE, viewModel.uiState.value.status)
    }

    @Test
    fun stop_duringPlayback_stopsPlayerImmediatelyAndCancelsTimer() = runTest {
        val viewModel = createViewModel()

        viewModel.play()
        runCurrent()
        advanceTimeBy(5_000L)
        runCurrent()

        viewModel.stop()

        assertEquals(1, player.stopCalls)
        assertEquals(PlaybackStatus.IDLE, viewModel.uiState.value.status)
        assertEquals(0L, viewModel.uiState.value.elapsedMillis)

        advanceTimeBy(40_000L)
        runCurrent()

        assertEquals(1, player.stopCalls)
        assertEquals(1, player.playCalls)
        assertEquals(PlaybackStatus.IDLE, viewModel.uiState.value.status)
    }

    @Test
    fun stop_whenIdle_doesNothing() = runTest {
        val viewModel = createViewModel()

        viewModel.stop()

        assertEquals(0, player.stopCalls)
        assertEquals(PlaybackStatus.IDLE, viewModel.uiState.value.status)
    }

    @Test
    fun play_afterStop_startsANewFullSession() = runTest {
        val viewModel = createViewModel()

        viewModel.play()
        runCurrent()
        advanceTimeBy(5_000L)
        runCurrent()
        viewModel.stop()

        viewModel.play()
        assertEquals(2, player.playCalls)
        assertEquals(PlaybackStatus.PLAYING, viewModel.uiState.value.status)
        assertEquals(0L, viewModel.uiState.value.elapsedMillis)

        runCurrent()
        advanceTimeBy(3_000L)
        runCurrent()
        assertEquals(3_000L, viewModel.uiState.value.elapsedMillis)
        assertEquals(27, viewModel.uiState.value.remainingSeconds)

        // The replayed session also ends after 30 seconds.
        advanceTimeBy(27_000L)
        runCurrent()
        assertEquals(2, player.stopCalls)
        assertEquals(PlaybackStatus.IDLE, viewModel.uiState.value.status)
    }

    @Test
    fun onAppBackgrounded_stopsPlayback() = runTest {
        val viewModel = createViewModel()

        viewModel.play()
        runCurrent()
        advanceTimeBy(2_000L)
        runCurrent()

        viewModel.onAppBackgrounded()

        assertEquals(1, player.stopCalls)
        assertEquals(PlaybackStatus.IDLE, viewModel.uiState.value.status)

        advanceTimeBy(30_000L)
        runCurrent()
        assertEquals(1, player.stopCalls)
        assertEquals(PlaybackStatus.IDLE, viewModel.uiState.value.status)
    }

    @Test
    fun onAppBackgrounded_whenIdle_doesNothing() = runTest {
        val viewModel = createViewModel()

        viewModel.onAppBackgrounded()

        assertEquals(0, player.stopCalls)
        assertEquals(PlaybackStatus.IDLE, viewModel.uiState.value.status)
    }

    @Test
    fun playerInterruption_finishesSession() = runTest {
        val viewModel = createViewModel()

        viewModel.play()
        runCurrent()
        advanceTimeBy(2_000L)
        runCurrent()

        player.playbackListener?.onInterrupted()

        assertEquals(1, player.stopCalls)
        assertEquals(PlaybackStatus.IDLE, viewModel.uiState.value.status)

        advanceTimeBy(30_000L)
        runCurrent()
        assertEquals(PlaybackStatus.IDLE, viewModel.uiState.value.status)
        assertEquals(1, player.stopCalls)
    }

    @Test
    fun playerCompletion_finishesSession() = runTest {
        val viewModel = createViewModel()

        viewModel.play()
        runCurrent()
        advanceTimeBy(1_000L)
        runCurrent()

        player.playbackListener?.onCompleted()

        assertEquals(1, player.stopCalls)
        assertEquals(PlaybackStatus.IDLE, viewModel.uiState.value.status)

        advanceTimeBy(30_000L)
        runCurrent()
        assertEquals(1, player.stopCalls)
    }

    @Test
    fun playerError_showsErrorStateAndStopsTimer() = runTest {
        val viewModel = createViewModel()

        viewModel.play()
        runCurrent()
        advanceTimeBy(2_000L)
        runCurrent()

        player.playbackListener?.onError()

        assertEquals(PlaybackStatus.ERROR, viewModel.uiState.value.status)
        assertFalse(viewModel.uiState.value.isPlaying)
        assertEquals(1, player.stopCalls)

        advanceTimeBy(30_000L)
        runCurrent()
        assertEquals(PlaybackStatus.ERROR, viewModel.uiState.value.status)
        assertEquals(1, player.stopCalls)
    }

    @Test
    fun play_afterError_recovers() = runTest {
        val viewModel = createViewModel()

        viewModel.play()
        runCurrent()
        player.playbackListener?.onError()
        assertEquals(PlaybackStatus.ERROR, viewModel.uiState.value.status)

        viewModel.play()

        assertEquals(2, player.playCalls)
        assertEquals(PlaybackStatus.PLAYING, viewModel.uiState.value.status)
        runCurrent()
        advanceTimeBy(1_000L)
        runCurrent()
        assertEquals(1_000L, viewModel.uiState.value.elapsedMillis)
        assertEquals(PlaybackStatus.PLAYING, viewModel.uiState.value.status)
    }

    @Test
    fun play_whenPlayerThrows_entersErrorState() = runTest {
        val viewModel = createViewModel()
        player.playError = IllegalStateException("playback failed")

        viewModel.play()

        assertEquals(PlaybackStatus.ERROR, viewModel.uiState.value.status)
        assertEquals(1, player.stopCalls)

        advanceTimeBy(5_000L)
        runCurrent()
        assertEquals(PlaybackStatus.ERROR, viewModel.uiState.value.status)
    }

    @Test
    fun listenerEvents_areIgnoredWhileIdle() = runTest {
        val viewModel = createViewModel()

        player.playbackListener?.onInterrupted()
        player.playbackListener?.onCompleted()
        player.playbackListener?.onError()

        assertEquals(PlaybackStatus.IDLE, viewModel.uiState.value.status)
        assertEquals(0, player.stopCalls)
    }

    @Test
    fun cleared_releasesPlayerAndStopsTicking() = runTest {
        val store = ViewModelStore()
        val factory = viewModelFactory {
            initializer { MainViewModel(player) { testScheduler.currentTime } }
        }
        val viewModel = ViewModelProvider(store, factory)[MainViewModel::class.java]

        viewModel.play()
        runCurrent()
        advanceTimeBy(1_000L)
        runCurrent()
        assertEquals(1_000L, viewModel.uiState.value.elapsedMillis)

        store.clear()

        assertEquals(1, player.releaseCalls)
        assertNull(player.playbackListener)

        // The timer was cancelled with the ViewModel.
        advanceTimeBy(30_000L)
        runCurrent()
        assertEquals(1_000L, viewModel.uiState.value.elapsedMillis)
        assertEquals(PlaybackStatus.PLAYING, viewModel.uiState.value.status)
        assertEquals(0, player.stopCalls)
    }

    private class FakeSoundPlayer : SoundPlayer {
        var playbackListener: SoundPlayer.Listener? = null
            private set
        var playCalls = 0
        var stopCalls = 0
        var releaseCalls = 0
        var playError: RuntimeException? = null
        var lastVolume = 1f
            private set
        val volumeHistory = mutableListOf<Float>()

        override fun setListener(listener: SoundPlayer.Listener?) {
            playbackListener = listener
        }

        override fun play() {
            playError?.let { throw it }
            playCalls++
        }

        override fun stop() {
            stopCalls++
        }

        override fun setVolume(volume: Float) {
            lastVolume = volume
            volumeHistory += volume
        }

        override fun release() {
            releaseCalls++
        }
    }
}
