package com.example.data.local

import android.content.Context
import com.example.model.LiveWatermarkSettings
import com.example.model.WatermarkPosition
import com.example.model.WatermarkType

/**
 * Persists custom live broadcast watermark settings (text or transparent PNG logo) on-device.
 */
class WatermarkPrefsStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    fun load(): LiveWatermarkSettings {
        val typeId = prefs.getString(KEY_TYPE, WatermarkType.TEXT.id)
        val type = WatermarkType.entries.find { it.id == typeId } ?: WatermarkType.TEXT
        val posId = prefs.getString(KEY_POSITION, WatermarkPosition.TOP_END.id) ?: WatermarkPosition.TOP_END.id
        return LiveWatermarkSettings(
            enabled = prefs.getBoolean(KEY_ENABLED, false),
            type = type,
            text = prefs.getString(KEY_TEXT, "Cut And Live") ?: "Cut And Live",
            textColorHex = prefs.getLong(KEY_TEXT_COLOR, 0xFFFFFFFF),
            textSizeSp = prefs.getFloat(KEY_TEXT_SIZE, 14f).coerceIn(10f, 26f),
            showBackgroundPill = prefs.getBoolean(KEY_SHOW_BG, true),
            logoUriString = prefs.getString(KEY_LOGO_URI, null),
            logoScaleFraction = prefs.getFloat(KEY_LOGO_SCALE, 0.18f).coerceIn(0.10f, 0.35f),
            opacity = prefs.getFloat(KEY_OPACITY, 0.78f).coerceIn(0.15f, 1.0f),
            position = WatermarkPosition.fromId(posId),
            marginDp = prefs.getFloat(KEY_MARGIN_DP, 12f).coerceIn(4f, 32f)
        )
    }

    fun save(settings: LiveWatermarkSettings) {
        prefs.edit()
            .putBoolean(KEY_ENABLED, settings.enabled)
            .putString(KEY_TYPE, settings.type.id)
            .putString(KEY_TEXT, settings.text)
            .putLong(KEY_TEXT_COLOR, settings.textColorHex)
            .putFloat(KEY_TEXT_SIZE, settings.textSizeSp)
            .putBoolean(KEY_SHOW_BG, settings.showBackgroundPill)
            .putString(KEY_LOGO_URI, settings.logoUriString)
            .putFloat(KEY_LOGO_SCALE, settings.logoScaleFraction)
            .putFloat(KEY_OPACITY, settings.opacity)
            .putString(KEY_POSITION, settings.position.id)
            .putFloat(KEY_MARGIN_DP, settings.marginDp)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "cut_and_live_watermark_prefs"
        private const val KEY_ENABLED = "wm_enabled"
        private const val KEY_TYPE = "wm_type"
        private const val KEY_TEXT = "wm_text"
        private const val KEY_TEXT_COLOR = "wm_text_color"
        private const val KEY_TEXT_SIZE = "wm_text_size"
        private const val KEY_SHOW_BG = "wm_show_bg"
        private const val KEY_LOGO_URI = "wm_logo_uri"
        private const val KEY_LOGO_SCALE = "wm_logo_scale"
        private const val KEY_OPACITY = "wm_opacity"
        private const val KEY_POSITION = "wm_position"
        private const val KEY_MARGIN_DP = "wm_margin_dp"
    }
}
