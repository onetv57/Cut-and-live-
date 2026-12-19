package com.example.data.local

import android.content.Context
import com.example.model.LiveNewsTickerSettings
import com.example.model.NewsSourcePreset
import com.example.model.NewsTickerThemeStyle
import org.json.JSONArray
import org.json.JSONObject

/**
 * Persists Live Studio News Ticker configuration, selected live news sources,
 * and user-added custom RSS feeds.
 */
class NewsTickerPrefsStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    fun load(): LiveNewsTickerSettings {
        val selectedRaw = prefs.getString(KEY_SELECTED_IDS, null)
        val selectedIds = if (selectedRaw.isNullOrBlank()) {
            listOf("aljazeera_ar", "bbc_ar", "skynews_ar")
        } else {
            selectedRaw.split(",").map { it.trim() }.filter { it.isNotBlank() }
        }

        val customSources = parseCustomSources(prefs.getString(KEY_CUSTOM_SOURCES, null))

        return LiveNewsTickerSettings(
            enabled = prefs.getBoolean(KEY_ENABLED, false),
            style = NewsTickerThemeStyle.fromId(prefs.getString(KEY_STYLE_ID, null)),
            badgeText = prefs.getString(KEY_BADGE_TEXT, "عاجل") ?: "عاجل",
            showClock = prefs.getBoolean(KEY_SHOW_CLOCK, true),
            showSourceTag = prefs.getBoolean(KEY_SHOW_SOURCE_TAG, true),
            speedDpPerSec = prefs.getFloat(KEY_SPEED, 56f).coerceIn(25f, 120f),
            heightDp = prefs.getFloat(KEY_HEIGHT, 34f).coerceIn(28f, 48f),
            selectedSourceIds = selectedIds,
            customSources = customSources,
            customHeadlineText = prefs.getString(KEY_CUSTOM_HEADLINE, "") ?: ""
        )
    }

    fun save(settings: LiveNewsTickerSettings) {
        prefs.edit()
            .putBoolean(KEY_ENABLED, settings.enabled)
            .putString(KEY_STYLE_ID, settings.style.id)
            .putString(KEY_BADGE_TEXT, settings.badgeText)
            .putBoolean(KEY_SHOW_CLOCK, settings.showClock)
            .putBoolean(KEY_SHOW_SOURCE_TAG, settings.showSourceTag)
            .putFloat(KEY_SPEED, settings.speedDpPerSec)
            .putFloat(KEY_HEIGHT, settings.heightDp)
            .putString(KEY_SELECTED_IDS, settings.selectedSourceIds.joinToString(","))
            .putString(KEY_CUSTOM_SOURCES, serializeCustomSources(settings.customSources))
            .putString(KEY_CUSTOM_HEADLINE, settings.customHeadlineText)
            .apply()
    }

    private fun serializeCustomSources(sources: List<NewsSourcePreset>): String {
        val arr = JSONArray()
        sources.forEach { src ->
            arr.put(
                JSONObject().apply {
                    put("id", src.id)
                    put("nameAr", src.nameAr)
                    put("rssUrl", src.rssUrl)
                    put("websiteUrl", src.websiteUrl)
                    put("badgeLabel", src.badgeLabel)
                    put("accentHex", src.accentHex)
                    put("categoryAr", src.categoryAr)
                }
            )
        }
        return arr.toString()
    }

    private fun parseCustomSources(raw: String?): List<NewsSourcePreset> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val id = obj.optString("id")
                    val rssUrl = obj.optString("rssUrl")
                    if (id.isNotBlank() && rssUrl.isNotBlank()) {
                        add(
                            NewsSourcePreset(
                                id = id,
                                nameAr = obj.optString("nameAr", "مصدر مخصص"),
                                rssUrl = rssUrl,
                                websiteUrl = obj.optString("websiteUrl", rssUrl),
                                badgeLabel = obj.optString("badgeLabel", "خبر"),
                                accentHex = obj.optLong("accentHex", 0xFF22D9F0),
                                categoryAr = obj.optString("categoryAr", "RSS مخصص"),
                                isCustom = true
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    companion object {
        private const val PREFS_NAME = "cut_and_live_news_ticker_prefs"
        private const val KEY_ENABLED = "nt_enabled"
        private const val KEY_STYLE_ID = "nt_style"
        private const val KEY_BADGE_TEXT = "nt_badge_text"
        private const val KEY_SHOW_CLOCK = "nt_show_clock"
        private const val KEY_SHOW_SOURCE_TAG = "nt_show_source_tag"
        private const val KEY_SPEED = "nt_speed"
        private const val KEY_HEIGHT = "nt_height"
        private const val KEY_SELECTED_IDS = "nt_selected_ids"
        private const val KEY_CUSTOM_SOURCES = "nt_custom_sources"
        private const val KEY_CUSTOM_HEADLINE = "nt_custom_headline"
    }
}
