package com.bigdream.mp04camera.camera

import android.content.Context
import com.bigdream.mp04camera.audio.AudioMode

internal inline fun <reified E : Enum<E>> enumOrDefault(name: String?, default: E): E =
    enumValues<E>().firstOrNull { it.name == name } ?: default

/** Remembers the last used settings between launches. */
class SettingsStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences("capture_settings", Context.MODE_PRIVATE)

    fun load(): CaptureSettings {
        val defaults = CaptureSettings()
        return CaptureSettings(
            resolution = enumOrDefault(prefs.getString(RESOLUTION, null), defaults.resolution),
            quality = enumOrDefault(prefs.getString(QUALITY, null), defaults.quality),
            audio = enumOrDefault(prefs.getString(AUDIO, null), defaults.audio),
            kartel = prefs.getBoolean(KARTEL, defaults.kartel),
            colorStyle = enumOrDefault(prefs.getString(COLOR, null), defaults.colorStyle),
            dateStamp = prefs.getBoolean(STAMP, defaults.dateStamp),
            timerSeconds = prefs.getInt(TIMER, defaults.timerSeconds),
            sounds = prefs.getBoolean(SOUNDS, defaults.sounds),
        )
    }

    fun save(settings: CaptureSettings) {
        prefs.edit()
            .putString(RESOLUTION, settings.resolution.name)
            .putString(QUALITY, settings.quality.name)
            .putString(AUDIO, settings.audio.name)
            .putBoolean(KARTEL, settings.kartel)
            .putString(COLOR, settings.colorStyle.name)
            .putBoolean(STAMP, settings.dateStamp)
            .putInt(TIMER, settings.timerSeconds)
            .putBoolean(SOUNDS, settings.sounds)
            .apply()
    }

    private companion object {
        const val RESOLUTION = "resolution"
        const val QUALITY = "quality"
        const val AUDIO = "audio"
        const val KARTEL = "kartel"
        const val COLOR = "color"
        const val STAMP = "stamp"
        const val TIMER = "timer"
        const val SOUNDS = "sounds"
    }
}
