package com.example.model

data class YouTubeChannelProfile(
    val channelId: String,
    val title: String,
    val handle: String = "",
    val thumbnailUrl: String = "",
    val subscriberCount: Long = 0L,
    val videoCount: Long = 0L,
    val viewCount: Long = 0L,
    val lastSyncedAtMs: Long = System.currentTimeMillis()
)

data class YouTubeLiveBroadcastItem(
    val id: String,
    val title: String,
    val lifeCycleStatus: String,
    val privacyStatus: String,
    val scheduledStartTime: String = "",
    val boundStreamId: String = ""
)

data class YouTubeLiveStreamKey(
    val id: String,
    val title: String,
    val ingestionAddress: String,
    val streamKey: String,
    val streamStatus: String
)

data class YouTubeAccountState(
    val isLinked: Boolean = false,
    val isLoading: Boolean = false,
    val isCreatingBroadcast: Boolean = false,
    val hasActiveToken: Boolean = false,
    val channel: YouTubeChannelProfile? = null,
    val broadcasts: List<YouTubeLiveBroadcastItem> = emptyList(),
    val streamKeys: List<YouTubeLiveStreamKey> = emptyList(),
    val statusMessage: String? = null,
    val errorMessage: String? = null
) {
    companion object {
        const val SCOPE_READONLY = "https://www.googleapis.com/auth/youtube.readonly"
        const val SCOPE_MANAGE = "https://www.googleapis.com/auth/youtube"
    }
}
