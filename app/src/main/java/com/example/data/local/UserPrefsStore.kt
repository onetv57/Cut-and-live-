package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import com.example.ui.theme.StudioThemeMode

private val Context.studioDataStore by preferencesDataStore(name = "shotcast_prefs")

data class StudioPreferences(
    val lastPrismHost: String = "192.168.1.100",
    val lastPrismPort: Int = 4455,
    val showSafeZones: Boolean = true,
    val preferredExportResolution: Int = 1080,
    val preferredExportFps: Int = 60,
    val preferredExportBitrateMbps: Int = 18,
    val preferredExportUseHevc: Boolean = false,
    val themeMode: StudioThemeMode = StudioThemeMode.MIDNIGHT_STUDIO
)

class UserPrefsStore(private val context: Context) {
    private object Keys {
        val LAST_PRISM_HOST = stringPreferencesKey("last_prism_host")
        val LAST_PRISM_PORT = intPreferencesKey("last_prism_port")
        val SHOW_SAFE_ZONES = booleanPreferencesKey("show_safe_zones")
        val EXPORT_RESOLUTION = intPreferencesKey("export_resolution")
        val EXPORT_FPS = intPreferencesKey("export_fps")
        val EXPORT_BITRATE_MBPS = intPreferencesKey("export_bitrate_mbps")
        val EXPORT_USE_HEVC = booleanPreferencesKey("export_use_hevc")
        val THEME_MODE = stringPreferencesKey("studio_theme_mode")
    }

    val preferences: Flow<StudioPreferences> = context.studioDataStore.data.map { prefs ->
        StudioPreferences(
            lastPrismHost = prefs[Keys.LAST_PRISM_HOST] ?: "192.168.1.100",
            lastPrismPort = prefs[Keys.LAST_PRISM_PORT] ?: 4455,
            showSafeZones = prefs[Keys.SHOW_SAFE_ZONES] ?: true,
            preferredExportResolution = prefs[Keys.EXPORT_RESOLUTION] ?: 1080,
            preferredExportFps = prefs[Keys.EXPORT_FPS] ?: 60,
            preferredExportBitrateMbps = (prefs[Keys.EXPORT_BITRATE_MBPS] ?: 18).coerceIn(2, 80),
            preferredExportUseHevc = prefs[Keys.EXPORT_USE_HEVC] ?: false,
            themeMode = StudioThemeMode.fromId(prefs[Keys.THEME_MODE])
        )
    }

    suspend fun savePrismEndpoint(host: String, port: Int) {
        context.studioDataStore.edit { prefs ->
            prefs[Keys.LAST_PRISM_HOST] = host
            prefs[Keys.LAST_PRISM_PORT] = port
        }
    }

    suspend fun setSafeZones(enabled: Boolean) {
        context.studioDataStore.edit { prefs ->
            prefs[Keys.SHOW_SAFE_ZONES] = enabled
        }
    }

    suspend fun setThemeMode(mode: StudioThemeMode) {
        context.studioDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.id
        }
    }

    suspend fun saveExportSettings(
        resolutionHeight: Int,
        fps: Int,
        bitrateMbps: Int = 18,
        useHevc: Boolean = false
    ) {
        context.studioDataStore.edit { prefs ->
            prefs[Keys.EXPORT_RESOLUTION] = resolutionHeight
            prefs[Keys.EXPORT_FPS] = fps
            prefs[Keys.EXPORT_BITRATE_MBPS] = bitrateMbps.coerceIn(2, 80)
            prefs[Keys.EXPORT_USE_HEVC] = useHevc
        }
    }
}
