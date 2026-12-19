package com.example.model

enum class ScreenRecordResolution(
    val id: String,
    val label: String,
    val shortSidePx: Int,
    val defaultBitrateMbps: Int
) {
    HD_720("720p", "720p HD", 720, 8),
    FHD_1080("1080p", "1080p FHD", 1080, 14),
    QHD_1440("1440p", "1440p 2K", 1440, 22);

    companion object {
        fun fromId(id: String?): ScreenRecordResolution =
            entries.find { it.id == id } ?: FHD_1080
    }
}

enum class ScreenRecordAudioMode(
    val id: String,
    val labelAr: String,
    val descriptionAr: String
) {
    INTERNAL_ONLY(
        id = "internal",
        labelAr = "صوت اللعبة/التطبيق فقط",
        descriptionAr = "يلتقط الصوت الداخلي عالي الجودة بدون ضوضاء المايك (Android 10+)"
    ),
    INTERNAL_AND_MIC(
        id = "both",
        labelAr = "صوت داخلي + الميكروفون",
        descriptionAr = "يدمج صوت اللعبة أو التطبيق مع تعليقك الصوتي"
    ),
    MIC_ONLY(
        id = "mic",
        labelAr = "الميكروفون فقط",
        descriptionAr = "يسجل الصوت الخارجي من الميكروفون"
    ),
    NONE(
        id = "none",
        labelAr = "بدون صوت",
        descriptionAr = "تسجيل فيديو الشاشة صامتاً"
    );

    val requiresInternalAudio: Boolean
        get() = this == INTERNAL_ONLY || this == INTERNAL_AND_MIC

    val requiresMic: Boolean
        get() = this == MIC_ONLY || this == INTERNAL_AND_MIC

    val requiresRecordAudioPermission: Boolean
        get() = this != NONE

    companion object {
        fun fromId(id: String?): ScreenRecordAudioMode =
            entries.find { it.id == id } ?: INTERNAL_ONLY
    }
}

data class ScreenRecordSettings(
    val resolution: ScreenRecordResolution = ScreenRecordResolution.FHD_1080,
    val fps: Int = 60,
    val bitrateMbps: Int = 14,
    val audioMode: ScreenRecordAudioMode = ScreenRecordAudioMode.INTERNAL_ONLY,
    val internalGain: Float = 1.0f,
    val micGain: Float = 1.0f,
    val countdownSeconds: Int = 3
)

data class ScreenRecordingItem(
    val filePath: String,
    val fileName: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val createdAtMs: Long
)

data class ScreenRecorderState(
    val isRecording: Boolean = false,
    val isStarting: Boolean = false,
    val countdownRemaining: Int = 0,
    val elapsedSeconds: Long = 0L,
    val timecode: String = "00:00:00",
    val settings: ScreenRecordSettings = ScreenRecordSettings(),
    val activeAudioNote: String? = null,
    val lastRecordedPath: String? = null,
    val recordings: List<ScreenRecordingItem> = emptyList(),
    val statusMessage: String? = null,
    val errorMessage: String? = null
)
