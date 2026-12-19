package com.example.data.local

import android.content.Context
import com.example.model.YouTubeChannelProfile

/**
 * Persists non-sensitive linked YouTube channel metadata locally on-device.
 * OAuth access tokens remain strictly in-memory during the active session.
 */
class YouTubeAccountStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    fun loadChannel(): YouTubeChannelProfile? {
        val channelId = prefs.getString(KEY_CHANNEL_ID, null)?.takeIf { it.isNotBlank() } ?: return null
        val title = prefs.getString(KEY_TITLE, null)?.takeIf { it.isNotBlank() } ?: return null
        return YouTubeChannelProfile(
            channelId = channelId,
            title = title,
            handle = prefs.getString(KEY_HANDLE, "") ?: "",
            thumbnailUrl = prefs.getString(KEY_THUMB_URL, "") ?: "",
            subscriberCount = prefs.getLong(KEY_SUBS, 0L),
            videoCount = prefs.getLong(KEY_VIDEOS, 0L),
            viewCount = prefs.getLong(KEY_VIEWS, 0L),
            lastSyncedAtMs = prefs.getLong(KEY_SYNCED_AT, System.currentTimeMillis())
        )
    }

    fun saveChannel(profile: YouTubeChannelProfile) {
        prefs.edit()
            .putString(KEY_CHANNEL_ID, profile.channelId)
            .putString(KEY_TITLE, profile.title)
            .putString(KEY_HANDLE, profile.handle)
            .putString(KEY_THUMB_URL, profile.thumbnailUrl)
            .putLong(KEY_SUBS, profile.subscriberCount)
            .putLong(KEY_VIDEOS, profile.videoCount)
            .putLong(KEY_VIEWS, profile.viewCount)
            .putLong(KEY_SYNCED_AT, profile.lastSyncedAtMs)
            .apply()
    }

    fun clear() {
        prefs.edit().clear().apply()
    }

    companion object {
        private const val PREFS_NAME = "cut_and_live_youtube_prefs"
        private const val KEY_CHANNEL_ID = "yt_channel_id"
        private const val KEY_TITLE = "yt_title"
        private const val KEY_HANDLE = "yt_handle"
        private const val KEY_THUMB_URL = "yt_thumb_url"
        private const val KEY_SUBS = "yt_subs"
        private const val KEY_VIDEOS = "yt_videos"
        private const val KEY_VIEWS = "yt_views"
        private const val KEY_SYNCED_AT = "yt_synced_at"
    }
}
