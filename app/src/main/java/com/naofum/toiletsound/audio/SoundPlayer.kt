package com.naofum.toiletsound.audio

/**
 * Plays (and stops) the river sound.
 *
 * Implementations are expected to be used from the main thread only.
 */
interface SoundPlayer {

    /** Receives playback events that happen outside of an explicit [stop] call. */
    interface Listener {
        /** Playback was interrupted externally (audio focus lost, headphones unplugged, ...). */
        fun onInterrupted()

        /** Playback reached the end of the media before being stopped. */
        fun onCompleted()

        /** Playback failed. */
        fun onError()
    }

    fun setListener(listener: Listener?)

    /** Starts (or restarts) playback from the beginning at full volume. */
    fun play()

    /** Stops playback immediately and resets the position. */
    fun stop()

    /** Sets the output volume, where 1.0 is the normal volume of the sound. */
    fun setVolume(volume: Float)

    /** Releases all resources. The player cannot be used afterwards. */
    fun release()
}
