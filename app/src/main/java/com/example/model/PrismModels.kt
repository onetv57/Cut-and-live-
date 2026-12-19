package com.example.model

enum class PrismConnectionStatus {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    SANDBOX_PREVIEW,
    ERROR
}

data class PrismScene(
    val sceneName: String,
    val sceneIndex: Int
)

data class PrismSceneItem(
    val sceneItemId: Int,
    val sourceName: String,
    val sourceKind: String,
    val isEnabled: Boolean
)

data class PrismAudioInput(
    val inputName: String,
    val inputKind: String,
    val isMuted: Boolean,
    val volumeMul: Float = 1.0f
)

enum class RtmpPlatformPreset(
    val id: String,
    val displayName: String,
    val defaultServerUrl: String,
    val colorHex: Long,
    val recommendedBitrateKbps: Int
) {
    YOUTUBE("yt", "YouTube", "rtmp://a.rtmp.youtube.com/live2", 0xFFFF3B5C, 6000),
    TWITCH("twitch", "Twitch", "rtmp://live.twitch.tv/app", 0xFF9146FF, 4500),
    FACEBOOK("facebook", "Facebook Live", "rtmps://live-api-s.facebook.com:443/rtmp/", 0xFF1877F2, 4000),
    TIKTOK("tiktok", "TikTok Live", "rtmp://push.tiktok.com/live/", 0xFF00E5FF, 3500),
    KICK("kick", "Kick", "rtmps://fa723fc1b171.global-contribute.live-video.net/app/", 0xFF53FC18, 6000),
    CUSTOM("custom", "مخصص (RTMP)", "rtmp://", 0xFFFFB020, 4500);

    companion object {
        fun fromId(id: String): RtmpPlatformPreset =
            entries.find { it.id == id } ?: CUSTOM
    }
}

data class PrismSimulcastTarget(
    val id: String,
    val name: String,
    val enabled: Boolean,
    val colorHex: Long,
    val serverUrl: String = "",
    val streamKey: String = "",
    val bitrateKbps: Int = 4500,
    val resolution: String = "1080p",
    val fps: Int = 60,
    val presetId: String = id,
    val isCustom: Boolean = false
) {
    val hasValidUrl: Boolean
        get() {
            val clean = serverUrl.trim().lowercase()
            val afterScheme = when {
                clean.startsWith("rtmps://") -> clean.removePrefix("rtmps://")
                clean.startsWith("rtmp://") -> clean.removePrefix("rtmp://")
                else -> return false
            }
            return afterScheme.substringBefore('/').isNotBlank()
        }

    val isConfigured: Boolean
        get() = hasValidUrl && streamKey.isNotBlank()

    val hostLabel: String
        get() {
            val trimmed = serverUrl.trim()
            val noScheme = trimmed.removePrefix("rtmps://").removePrefix("rtmp://")
                .removePrefix("RTMPS://").removePrefix("RTMP://")
            return noScheme.substringBefore('/').ifBlank { "غير محدد" }
        }

    val maskedStreamKey: String
        get() = when {
            streamKey.isBlank() -> ""
            streamKey.length <= 4 -> "••••"
            else -> "••••${streamKey.takeLast(4)}"
        }
}

data class PrismTelemetry(
    val activeFps: Double = 0.0,
    val cpuUsage: Double = 0.0,
    val memoryUsageMb: Double = 0.0,
    val skippedFrames: Int = 0,
    val totalFrames: Int = 0,
    val streamTimecode: String = "00:00:00",
    val recordTimecode: String = "00:00:00"
)

data class PrismDiscoveredHost(
    val host: String,
    val port: Int = 4455,
    val latencyMs: Long = 0L
)

enum class StreamDeckActionType {
    SWITCH_SCENE,
    TOGGLE_MUTE,
    SAVE_REPLAY,
    TRIGGER_TRANSITION,
    PUSH_LOWER_THIRD,
    TOGGLE_STREAM
}

data class StreamDeckButton(
    val id: String,
    val label: String,
    val subtitle: String,
    val actionType: StreamDeckActionType,
    val targetName: String = "",
    val accentHex: Long = 0xFF00E5FF
)

data class PrismLiveState(
    val status: PrismConnectionStatus = PrismConnectionStatus.DISCONNECTED,
    val host: String = "192.168.1.100",
    val port: Int = 4455,
    val errorMessage: String? = null,
    val currentProgramScene: String = "",
    val currentPreviewScene: String = "",
    val isStudioMode: Boolean = false,
    val isStreaming: Boolean = false,
    val isRecording: Boolean = false,
    val isReplayBufferActive: Boolean = false,
    val beautyFilterEnabled: Boolean = true,
    val chromaKey: ChromaKeySettings = ChromaKeySettings(),
    val chromaKeySourceName: String = "PRISM_Mobile_Cam",
    val currentTransitionName: String = "Fade",
    val currentTransitionDurationMs: Int = 300,
    val availableTransitions: List<String> = listOf("Cut", "Fade", "Prism Slide", "Swipe", "Stinger"),
    val simulcastTargets: List<PrismSimulcastTarget> = emptyList(),
    val scenes: List<PrismScene> = emptyList(),
    val sceneItems: List<PrismSceneItem> = emptyList(),
    val audioInputs: List<PrismAudioInput> = emptyList(),
    val telemetry: PrismTelemetry = PrismTelemetry(),
    val lastBridgeLog: String? = null
)

data class PrismProfile(
    val id: Long = 0L,
    val name: String,
    val host: String,
    val port: Int = 4455,
    val password: String = "",
    val defaultMediaSource: String = "InShot_Clip_Player",
    val defaultTextSource: String = "PRISM_Lower_Third",
    val lastConnectedMs: Long = System.currentTimeMillis()
)
