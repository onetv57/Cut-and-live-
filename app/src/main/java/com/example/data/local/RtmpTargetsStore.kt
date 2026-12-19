package com.example.data.local

import android.content.Context
import com.example.model.PrismSimulcastTarget
import com.example.model.RtmpPlatformPreset
import org.json.JSONArray
import org.json.JSONObject

/**
 * Private on-device persistence for multi-destination RTMP streaming configurations.
 * Stream keys stay strictly in app-private storage and are never logged.
 */
class RtmpTargetsStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    fun loadTargets(): List<PrismSimulcastTarget> {
        val raw = prefs.getString(KEY_TARGETS_JSON, null)
        if (raw.isNullOrBlank()) return defaultTargets()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id")
                    if (id.isBlank()) continue
                    add(
                        PrismSimulcastTarget(
                            id = id,
                            name = obj.optString("name", id),
                            enabled = obj.optBoolean("enabled", false),
                            colorHex = obj.optLong("colorHex", RtmpPlatformPreset.CUSTOM.colorHex),
                            serverUrl = obj.optString("serverUrl", ""),
                            streamKey = obj.optString("streamKey", ""),
                            bitrateKbps = obj.optInt("bitrateKbps", 4500).coerceIn(1000, 15000),
                            resolution = obj.optString("resolution", "1080p"),
                            fps = obj.optInt("fps", 60).let { if (it == 30) 30 else 60 },
                            presetId = obj.optString("presetId", id),
                            isCustom = obj.optBoolean("isCustom", false)
                        )
                    )
                }
            }.ifEmpty { defaultTargets() }
        }.getOrElse { defaultTargets() }
    }

    fun saveTargets(targets: List<PrismSimulcastTarget>) {
        val arr = JSONArray()
        targets.forEach { target ->
            arr.put(
                JSONObject()
                    .put("id", target.id)
                    .put("name", target.name)
                    .put("enabled", target.enabled)
                    .put("colorHex", target.colorHex)
                    .put("serverUrl", target.serverUrl.trim())
                    .put("streamKey", target.streamKey.trim())
                    .put("bitrateKbps", target.bitrateKbps.coerceIn(1000, 15000))
                    .put("resolution", target.resolution)
                    .put("fps", target.fps)
                    .put("presetId", target.presetId)
                    .put("isCustom", target.isCustom)
            )
        }
        prefs.edit().putString(KEY_TARGETS_JSON, arr.toString()).apply()
    }

    companion object {
        private const val PREFS_NAME = "cut_and_live_rtmp_targets"
        private const val KEY_TARGETS_JSON = "targets_json_v1"

        fun defaultTargets(): List<PrismSimulcastTarget> = listOf(
            PrismSimulcastTarget(
                id = RtmpPlatformPreset.YOUTUBE.id,
                name = RtmpPlatformPreset.YOUTUBE.displayName,
                enabled = true,
                colorHex = RtmpPlatformPreset.YOUTUBE.colorHex,
                serverUrl = RtmpPlatformPreset.YOUTUBE.defaultServerUrl,
                bitrateKbps = RtmpPlatformPreset.YOUTUBE.recommendedBitrateKbps,
                resolution = "1080p",
                fps = 60,
                presetId = RtmpPlatformPreset.YOUTUBE.id
            ),
            PrismSimulcastTarget(
                id = RtmpPlatformPreset.TWITCH.id,
                name = RtmpPlatformPreset.TWITCH.displayName,
                enabled = true,
                colorHex = RtmpPlatformPreset.TWITCH.colorHex,
                serverUrl = RtmpPlatformPreset.TWITCH.defaultServerUrl,
                bitrateKbps = RtmpPlatformPreset.TWITCH.recommendedBitrateKbps,
                resolution = "1080p",
                fps = 60,
                presetId = RtmpPlatformPreset.TWITCH.id
            ),
            PrismSimulcastTarget(
                id = RtmpPlatformPreset.FACEBOOK.id,
                name = RtmpPlatformPreset.FACEBOOK.displayName,
                enabled = false,
                colorHex = RtmpPlatformPreset.FACEBOOK.colorHex,
                serverUrl = RtmpPlatformPreset.FACEBOOK.defaultServerUrl,
                bitrateKbps = RtmpPlatformPreset.FACEBOOK.recommendedBitrateKbps,
                resolution = "1080p",
                fps = 30,
                presetId = RtmpPlatformPreset.FACEBOOK.id
            ),
            PrismSimulcastTarget(
                id = RtmpPlatformPreset.TIKTOK.id,
                name = RtmpPlatformPreset.TIKTOK.displayName,
                enabled = false,
                colorHex = RtmpPlatformPreset.TIKTOK.colorHex,
                serverUrl = RtmpPlatformPreset.TIKTOK.defaultServerUrl,
                bitrateKbps = RtmpPlatformPreset.TIKTOK.recommendedBitrateKbps,
                resolution = "1080p",
                fps = 60,
                presetId = RtmpPlatformPreset.TIKTOK.id
            ),
            PrismSimulcastTarget(
                id = RtmpPlatformPreset.KICK.id,
                name = RtmpPlatformPreset.KICK.displayName,
                enabled = false,
                colorHex = RtmpPlatformPreset.KICK.colorHex,
                serverUrl = RtmpPlatformPreset.KICK.defaultServerUrl,
                bitrateKbps = RtmpPlatformPreset.KICK.recommendedBitrateKbps,
                resolution = "1080p",
                fps = 60,
                presetId = RtmpPlatformPreset.KICK.id
            )
        )
    }
}
