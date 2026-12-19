package com.example.model

enum class LiveStreamScene(val id: String, val labelAr: String, val emoji: String) {
    CAMERA("camera", "كاميرا مباشرة", "🎥"),
    CHROMA("chroma", "شاشة خضراء", "🟩"),
    BRB("brb", "فاصل سنعود", "☕"),
    EDITOR_CLIP("editor_clip", "فيديو المحرر", "🎬")
}

enum class LiveLayerType(val id: String, val labelAr: String, val emoji: String) {
    IMAGE("image", "صورة", "🖼️"),
    VIDEO("video", "فيديو", "🎬"),
    HLS_STREAM("hls", "رابط M3U8", "📡")
}

enum class LiveLayerMode(val id: String, val labelAr: String) {
    FULLSCREEN("fullscreen", "ملء الشاشة"),
    PIP_TOP_END("pip_top_end", "PIP أعلى يمين"),
    PIP_TOP_START("pip_top_start", "PIP أعلى يسار"),
    PIP_BOTTOM_END("pip_bottom_end", "PIP أسفل يمين"),
    PIP_BOTTOM_START("pip_bottom_start", "PIP أسفل يسار")
}

data class LiveMediaLayer(
    val id: String,
    val type: LiveLayerType,
    val title: String,
    val sourceUri: String,
    val visible: Boolean = true,
    val mode: LiveLayerMode = LiveLayerMode.FULLSCREEN,
    val scaleFraction: Float = 0.36f,
    val opacity: Float = 1.0f,
    val volume: Float = 0.85f,
    val isMuted: Boolean = false,
    val loop: Boolean = true,
    val zOrder: Int = 0
)

enum class LiveStreamQuality(
    val id: String,
    val label: String,
    val width: Int,
    val height: Int,
    val defaultBitrateKbps: Int
) {
    HD_720("720p", "720p HD", 1280, 720, 3500),
    FHD_1080("1080p", "1080p FHD", 1920, 1080, 6000),
    UHD_4K("2160p", "4K UHD", 3840, 2160, 16000)
}

enum class RtmpTargetStatus {
    IDLE,
    CONNECTING,
    LIVE,
    FAILED
}

data class RtmpTargetRuntimeState(
    val targetId: String,
    val name: String,
    val status: RtmpTargetStatus,
    val detail: String = ""
)

enum class WatermarkType(val id: String, val labelAr: String) {
    TEXT("text", "علامة نصية"),
    LOGO("logo", "شعار شفاف")
}

enum class WatermarkPosition(val id: String, val labelAr: String) {
    TOP_END("top_end", "أعلى يمين"),
    TOP_START("top_start", "أعلى يسار"),
    BOTTOM_END("bottom_end", "أسفل يمين"),
    BOTTOM_START("bottom_start", "أسفل يسار"),
    CENTER("center", "المنتصف");

    companion object {
        fun fromId(id: String): WatermarkPosition =
            entries.find { it.id == id } ?: TOP_END
    }
}

data class LiveWatermarkSettings(
    val enabled: Boolean = false,
    val type: WatermarkType = WatermarkType.TEXT,
    val text: String = "Cut And Live",
    val textColorHex: Long = 0xFFFFFFFF,
    val textSizeSp: Float = 14f,
    val showBackgroundPill: Boolean = true,
    val logoUriString: String? = null,
    val logoScaleFraction: Float = 0.18f,
    val opacity: Float = 0.78f,
    val position: WatermarkPosition = WatermarkPosition.TOP_END,
    val marginDp: Float = 12f
)

data class NativeLiveState(
    val isStreaming: Boolean = false,
    val isConnecting: Boolean = false,
    val isRecording: Boolean = false,
    val isMicMuted: Boolean = false,
    val micGain: Float = 1.0f,
    val micLevel: Float = 0f,
    val quality: LiveStreamQuality = LiveStreamQuality.FHD_1080,
    val fps: Int = 30,
    val bitrateKbps: Int = 4500,
    val activeScene: LiveStreamScene = LiveStreamScene.CAMERA,
    val mediaLayers: List<LiveMediaLayer> = emptyList(),
    val selectedLayerId: String? = null,
    val watermark: LiveWatermarkSettings = LiveWatermarkSettings(),
    val newsTicker: LiveNewsTickerSettings = LiveNewsTickerSettings(),
    val lowerThirdVisible: Boolean = false,
    val lowerThirdTitle: String = "بث مباشر الآن",
    val lowerThirdSubtitle: String = "Cut And Live Studio",
    val lowerThirdTime: String = "LIVE",
    val streamTimecode: String = "00:00:00",
    val elapsedSeconds: Long = 0L,
    val encodedFps: Double = 0.0,
    val sentBytes: Long = 0L,
    val droppedFrames: Int = 0,
    val lastRecordedPath: String? = null,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
    val targetStates: List<RtmpTargetRuntimeState> = emptyList()
)
