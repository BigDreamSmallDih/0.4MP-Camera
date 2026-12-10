package com.bigdream.mp04camera.camera

import android.media.MediaActionSound

/** The system's own camera sounds, so no audio files are bundled. */
class CameraSounds {

    private val sound = MediaActionSound().apply {
        load(MediaActionSound.SHUTTER_CLICK)
        load(MediaActionSound.START_VIDEO_RECORDING)
        load(MediaActionSound.STOP_VIDEO_RECORDING)
    }

    fun shutter() = sound.play(MediaActionSound.SHUTTER_CLICK)

    fun recordingStarted() = sound.play(MediaActionSound.START_VIDEO_RECORDING)

    fun recordingStopped() = sound.play(MediaActionSound.STOP_VIDEO_RECORDING)

    fun release() = sound.release()
}
