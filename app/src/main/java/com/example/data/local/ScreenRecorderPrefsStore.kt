package com.example.data.local

import android.content.Context
import com.example.model.ScreenRecordAudioMode
import com.example.model.ScreenRecordResolution
import com.example.model.ScreenRecordSettings

/**
 * Persists user preferences for the internal screen recorder (quality, FPS, bitrate,
 * internal/mic audio mode, gain levels, and countdown timer).
 */
class ScreenRecorderPrefsStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    fun load(): ScreenRecordSettings = ScreenRecordSettings(
        resolution = ScreenRecordResolution.fromId(prefs.getString(KEY_RESOLUTION, null)),
        fps = prefs.getInt(KEY_FPS, 60).let { if (it == 30) 30 else 60 },
        bitrateMbps = prefs.getInt(KEY_BITRATE_MBPS, 14).coerceIn(4, 32),
        audioMode = ScreenRecordAudioMode.fromId(prefs.getString(KEY_AUDIO_MODE, null)),
        internalGain = prefs.getFloat(KEY_INTERNAL_GAIN, 1.0f).coerceIn(0.2f, 2.0f),
        micGain = prefs.getFloat(KEY_MIC_GAIN, 1.0f).coerceIn(0.2f, 2.0f),
        countdownSeconds = prefs.getInt(KEY_COUNTDOWN, 3).coerceIn(0, 5)
    )

    fun save(settings: ScreenRecordSettings) {
        prefs.edit()
            .putString(KEY_RESOLUTION, settings.resolution.id)
            .putInt(KEY_FPS, settings.fps)
            .putInt(KEY_BITRATE_MBPS, settings.bitrateMbps)
            .putString(KEY_AUDIO_MODE, settings.audioMode.id)
            .putFloat(KEY_INTERNAL_GAIN, settings.internalGain)
            .putFloat(KEY_MIC_GAIN, settings.micGain)
            .putInt(KEY_COUNTDOWN, settings.countdownSeconds)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "cut_and_live_screen_recorder_prefs"
        private const val KEY_RESOLUTION = "sr_resolution"
        private const val KEY_FPS = "sr_fps"
        private const val KEY_BITRATE_MBPS = "sr_bitrate_mbps"
        private const val KEY_AUDIO_MODE = "sr_audio_mode"
        private const val KEY_INTERNAL_GAIN = "sr_internal_gain"
        private const val KEY_MIC_GAIN = "sr_mic_gain"
        private const val KEY_COUNTDOWN = "sr_countdown"
    }
}
