package com.example.model

import androidx.compose.ui.graphics.Color
import com.squareup.moshi.JsonClass

enum class AspectRatioOption(
    val id: String,
    val label: String,
    val widthRatio: Float,
    val heightRatio: Float,
    val targetWidth: Int,
    val targetHeight: Int
) {
    RATIO_16_9("16:9", "16:9 يوتيوب / PRISM", 16f, 9f, 1920, 1080),
    RATIO_9_16("9:16", "9:16 تيك توك / ريلز", 9f, 16f, 1080, 1920),
    RATIO_1_1("1:1", "1:1 إنستغرام", 1f, 1f, 1080, 1080),
    RATIO_4_5("4:5", "4:5 بورتريه", 4f, 5f, 1080, 1350);

    companion object {
        fun fromId(id: String): AspectRatioOption =
            entries.find { it.id == id } ?: RATIO_16_9
    }
}

enum class VideoFilterPreset(
    val id: String,
    val labelAr: String,
    val tintColor: Color,
    val contrastDelta: Float,
    val saturationDelta: Float,
    val hueShift: Float
) {
    ORIGINAL("original", "أصلي", Color.Transparent, 0f, 0f, 0f),
    CINEMA("cinema", "سينما", Color(0x22003855), 0.18f, 10f, -4f),
    PRISM_NEON("prism_neon", "نيون PRISM", Color(0x2600E5FF), 0.25f, 32f, 8f),
    WARM_VLOG("warm_vlog", "دافئ", Color(0x26FF7A33), 0.08f, 22f, -10f),
    VINTAGE("vintage", "كلاسيك", Color(0x28D4A359), -0.06f, -24f, 6f),
    NOIR("noir", "أبيض وأسود", Color(0x18000000), 0.35f, -100f, 0f);

    companion object {
        fun fromId(id: String): VideoFilterPreset =
            entries.find { it.id == id } ?: ORIGINAL
    }
}

enum class CanvasBackgroundStyle(val id: String, val labelAr: String) {
    OBSIDIAN("obsidian", "أسود استوديو"),
    CORAL_GLOW("coral_glow", "توهج مرجاني"),
    PRISM_CYAN("prism_cyan", "أزرق PRISM"),
    BLUR_DARK("blur_dark", "ضبابي داكن");

    companion object {
        fun fromId(id: String): CanvasBackgroundStyle =
            entries.find { it.id == id } ?: OBSIDIAN
    }
}

enum class ClipTransitionType(val id: String, val labelAr: String) {
    NONE("none", "بدون"),
    FADE_BLACK("fade_black", "تلاشي داكن"),
    CROSS_DISSOLVE("cross_dissolve", "مزج ناعم"),
    WIPE_LEFT("wipe_left", "مسح يسار"),
    WIPE_RIGHT("wipe_right", "مسح يمين"),
    WIPE_UP("wipe_up", "مسح أعلى"),
    ZOOM_IN("zoom_in", "تكبير سينمائي"),
    ZOOM_OUT("zoom_out", "تصغير سينمائي"),
    PRISM_FLASH("prism_flash", "ومضة PRISM");

    companion object {
        fun fromId(id: String): ClipTransitionType =
            entries.find { it.id == id } ?: NONE
    }
}

enum class PipPosition(val id: String, val labelAr: String) {
    TOP_END("top_end", "أعلى اليمين"),
    TOP_START("top_start", "أعلى اليسار"),
    BOTTOM_END("bottom_end", "أسفل اليمين"),
    BOTTOM_START("bottom_start", "أسفل اليسار");

    companion object {
        fun fromId(id: String): PipPosition =
            entries.find { it.id == id } ?: TOP_END
    }
}

enum class EditorToolTab(val id: String) {
    CANVAS("canvas"),
    TEMPLATES("templates"),
    TRIM("trim"),
    FILTER("filter"),
    TEXT("text"),
    PIP("pip"),
    SPEED("speed"),
    AUDIO("audio"),
    BACKGROUND("background"),
    CHROMA("chroma")
}

enum class TextAnimationTrackTab(val labelAr: String) {
    IN("دخول"),
    OUT("خروج"),
    LOOP("تدوير")
}

enum class TextAnimationCategory(val labelAr: String) {
    BASIC("الأساسي"),
    KINETIC("خطاب وحيد")
}

enum class TextInOutAnimation(
    val id: String,
    val labelAr: String,
    val category: TextAnimationCategory
) {
    NONE("none", "بدون", TextAnimationCategory.BASIC),
    FADE("fade", "تلاشي", TextAnimationCategory.BASIC),
    SCALE_UP("scale_up", "تكبير", TextAnimationCategory.BASIC),
    SCALE_DOWN("scale_down", "تصغير", TextAnimationCategory.BASIC),
    SLIDE_RIGHT("slide_right", "انزلاق يمين", TextAnimationCategory.BASIC),
    SLIDE_LEFT("slide_left", "انزلاق يسار", TextAnimationCategory.BASIC),
    SLIDE_DOWN("slide_down", "انزلاق أسفل", TextAnimationCategory.BASIC),
    SLIDE_UP("slide_up", "انزلاق أعلى", TextAnimationCategory.BASIC),
    TYPEWRITER("typewriter", "آلة كاتبة", TextAnimationCategory.KINETIC),
    LETTER_POP("letter_pop", "قفز متتالي", TextAnimationCategory.KINETIC),
    LETTER_DROP("letter_drop", "سقوط متدرج", TextAnimationCategory.KINETIC),
    LETTER_BOUNCE("letter_bounce", "ارتداد مرن", TextAnimationCategory.KINETIC),
    WORD_SLIDE_UP("word_slide_up", "صعود متدرج", TextAnimationCategory.KINETIC),
    GLOW_SWEEP("glow_sweep", "ومضة سطوع", TextAnimationCategory.KINETIC),
    GLITCH_FLICKER("glitch_flicker", "وميض رقمي", TextAnimationCategory.KINETIC),
    ELASTIC_EXPAND("elastic_expand", "تمدد سينمائي", TextAnimationCategory.KINETIC);

    companion object {
        fun fromId(id: String): TextInOutAnimation =
            entries.find { it.id == id } ?: NONE
    }
}

enum class TextLoopAnimation(
    val id: String,
    val labelAr: String
) {
    NONE("none", "بدون"),
    PULSE("pulse", "نبض"),
    HEARTBEAT("heartbeat", "ضربة قلب"),
    FLOAT("float", "طفو ناعم"),
    SWING("swing", "تأرجح"),
    JITTER("jitter", "اهتزاز"),
    BOUNCE("bounce", "قفز"),
    SPIN("spin", "دوران 360°"),
    NEON_BLINK("neon_blink", "وميض نيون");

    companion object {
        fun fromId(id: String): TextLoopAnimation =
            entries.find { it.id == id } ?: NONE
    }
}

@JsonClass(generateAdapter = true)
data class TimelineClip(
    val id: String,
    val title: String,
    val uriString: String,
    val isImage: Boolean = false,
    val drawableResName: String? = null,
    val originalDurationMs: Long = 8_000L,
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = 8_000L,
    val speed: Float = 1.0f,
    val volume: Float = 1.0f,
    val rotationDegrees: Float = 0f,
    val transitionId: String = ClipTransitionType.NONE.id,
    val transitionDurationMs: Long = 600L
) {
    val effectiveDurationMs: Long
        get() = ((trimEndMs - trimStartMs).coerceAtLeast(500L) / speed.coerceAtLeast(0.25f)).toLong()
}

@JsonClass(generateAdapter = true)
data class TextOverlayItem(
    val id: String,
    val text: String,
    val styleId: String = "lower_third",
    val isSticker: Boolean = false,
    val animated: Boolean = false,
    val colorHex: Long = 0xFFFFFFFF,
    val bgColorHex: Long = 0xCCFF3B5C,
    val startMs: Long = 0L,
    val endMs: Long = 5_000L,
    val yPositionFraction: Float = 0.78f,
    val inAnimationId: String = TextInOutAnimation.FADE.id,
    val outAnimationId: String = TextInOutAnimation.FADE.id,
    val loopAnimationId: String = TextLoopAnimation.NONE.id,
    val animInDurationMs: Long = 600L,
    val animOutDurationMs: Long = 500L,
    val loopCycleMs: Long = 1000L,
    val fontFamilyId: String = "builtin_cairo",
    val fontSizeSp: Float = 14f,
    val templateId: String? = null,
    val secondaryText: String = "",
    val metaText: String = "",
    val accentColorHex: Long = 0xFF8A000C,
    val accentSecondaryHex: Long = 0xFF2B0004
)

enum class EditorTemplateCategory(val id: String, val labelAr: String) {
    ALL("all", "الكل"),
    BROADCAST("broadcast", "بث وراديو"),
    LIVE("live", "مباشر PRISM"),
    REELS("reels", "ريلز وبودكاست")
}

data class EditorTemplatePreset(
    val id: String,
    val titleAr: String,
    val subtitleAr: String,
    val category: EditorTemplateCategory,
    val defaultMainText: String,
    val defaultSecondaryText: String,
    val defaultMetaText: String,
    val primaryBgHex: Long,
    val primaryFgHex: Long,
    val accentStartHex: Long,
    val accentEndHex: Long,
    val accentFgHex: Long = 0xFFFFFFFF,
    val aspectRatio: AspectRatioOption = AspectRatioOption.RATIO_16_9,
    val filterPreset: VideoFilterPreset = VideoFilterPreset.CINEMA,
    val backgroundStyle: CanvasBackgroundStyle = CanvasBackgroundStyle.OBSIDIAN,
    val transitionType: ClipTransitionType = ClipTransitionType.WIPE_LEFT,
    val fontFamilyId: String = "builtin_cairo"
)

data class CustomFontItem(
    val id: String,
    val displayName: String,
    val formatLabel: String,
    val filePath: String? = null,
    val isBuiltIn: Boolean = false,
    val addedAtMs: Long = 0L
)

@JsonClass(generateAdapter = true)
data class PipOverlayClip(
    val uriString: String,
    val title: String,
    val isImage: Boolean = false,
    val positionId: String = PipPosition.TOP_END.id,
    val scaleFraction: Float = 0.30f,
    val isCircular: Boolean = false,
    val startMs: Long = 0L,
    val durationMs: Long = 8_000L
)

enum class SfxCategory(val id: String, val labelAr: String) {
    ALL("all", "الكل"),
    TRANSITIONS("transitions", "انتقالات صوتية"),
    REACTIONS("reactions", "تصفيق وتفاعل"),
    GLITCH_NOISE("glitch_noise", "تشويش وجليتش"),
    ALERTS("alerts", "تنبيهات وبث")
}

enum class BuiltInSfxPreset(
    val id: String,
    val labelAr: String,
    val emoji: String,
    val durationMs: Long,
    val category: SfxCategory
) {
    WHOOSH("sfx_whoosh", "انتقال Whoosh", "💨", 650L, SfxCategory.TRANSITIONS),
    FAST_SWIPE("sfx_fast_swipe", "مسح سريع Swipe", "⚡", 380L, SfxCategory.TRANSITIONS),
    RISER("sfx_riser", "صعود تشويقي Riser", "📈", 1200L, SfxCategory.TRANSITIONS),
    BASS_DROP("sfx_bass", "ضربة Bass Drop", "🔊", 1000L, SfxCategory.TRANSITIONS),
    CINEMATIC_BOOM("sfx_boom", "انفجار سينمائي", "💥", 1350L, SfxCategory.TRANSITIONS),

    CROWD_APPLAUSE("sfx_applause", "تصفيق الجمهور", "👏", 1400L, SfxCategory.REACTIONS),
    CHEER_CROWD("sfx_cheer", "هتاف وتشجيع", "🎉", 1500L, SfxCategory.REACTIONS),
    POP("sfx_pop", "فقاعة Pop", "🫧", 260L, SfxCategory.REACTIONS),
    DRUM_RIMSHOT("sfx_rimshot", "إيقاع Ba-Dum", "🥁", 950L, SfxCategory.REACTIONS),

    TV_STATIC("sfx_tv_static", "تشويش تلفاز", "📺", 750L, SfxCategory.GLITCH_NOISE),
    DIGITAL_GLITCH("sfx_glitch", "جليتش رقمي", "🔌", 520L, SfxCategory.GLITCH_NOISE),
    VINYL_SCRATCH("sfx_scratch", "خدش أسطوانة", "💿", 480L, SfxCategory.GLITCH_NOISE),
    RADIO_INTERFERENCE("sfx_radio_noise", "تشويش راديو", "📻", 900L, SfxCategory.GLITCH_NOISE),

    CAMERA_SHUTTER("sfx_camera", "لقطة كاميرا", "📸", 300L, SfxCategory.ALERTS),
    BELL_CHIME("sfx_bell", "جرس التنبيه", "🔔", 900L, SfxCategory.ALERTS),
    LIVE_ALERT("sfx_live_alert", "تنبيه بث PRISM", "🚨", 850L, SfxCategory.ALERTS),
    VICTORY_FANFARE("sfx_victory", "نغمة فوز", "🏆", 1100L, SfxCategory.ALERTS),
    CENSOR_BEEP("sfx_beep", "صفارة Beep", "🔇", 550L, SfxCategory.ALERTS);

    companion object {
        fun fromId(id: String): BuiltInSfxPreset? = entries.find { it.id == id }
    }
}

enum class BuiltInBgmPreset(
    val id: String,
    val labelAr: String,
    val durationMs: Long
) {
    LOFI_CHILL("bgm_lofi", "نبض Lo-Fi هادئ", 8_000L),
    GAMING_SYNTH("bgm_gaming", "حماس الألعاب Synth", 8_000L),
    VLOG_GROOVE("bgm_vlog", "إيقاع Vlog عصري", 8_000L)
}

@JsonClass(generateAdapter = true)
data class SoundEffectItem(
    val id: String,
    val title: String,
    val uriString: String,
    val presetId: String? = null,
    val startMs: Long = 0L,
    val durationMs: Long = 800L,
    val volume: Float = 0.85f
)

@JsonClass(generateAdapter = true)
data class BgmAudioTrack(
    val uriString: String,
    val title: String,
    val originalDurationMs: Long = 30_000L,
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = 30_000L,
    val volume: Float = 0.70f,
    val fadeInEnabled: Boolean = true,
    val fadeOutEnabled: Boolean = true
)

enum class ChromaKeyColorPreset(
    val id: String,
    val labelAr: String,
    val colorHex: Long,
    val r: Float,
    val g: Float,
    val b: Float
) {
    GREEN("green", "أخضر قياسي", 0xFF00D84A, 0.0f, 0.85f, 0.29f),
    NEON_GREEN("neon_green", "أخضر فاقع", 0xFF00FF00, 0.0f, 1.0f, 0.0f),
    BLUE("blue", "أزرق استوديو", 0xFF0055FF, 0.0f, 0.33f, 1.0f),
    CYAN("cyan", "سماوي PRISM", 0xFF00E5FF, 0.0f, 0.90f, 1.0f),
    MAGENTA("magenta", "أرجواني", 0xFFFF00AA, 1.0f, 0.0f, 0.67f);

    companion object {
        fun fromId(id: String): ChromaKeyColorPreset =
            entries.find { it.id == id } ?: GREEN
    }
}

@JsonClass(generateAdapter = true)
data class ChromaKeySettings(
    val enabled: Boolean = false,
    val targetLayer: String = "MAIN",
    val presetId: String = ChromaKeyColorPreset.GREEN.id,
    val keyColorHex: Long = ChromaKeyColorPreset.GREEN.colorHex,
    val similarity: Float = 0.36f,
    val smoothness: Float = 0.14f,
    val spillSuppression: Float = 0.35f
)

data class VideoProject(
    val id: Long = 0L,
    val title: String,
    val aspectRatio: AspectRatioOption = AspectRatioOption.RATIO_16_9,
    val filterPreset: VideoFilterPreset = VideoFilterPreset.ORIGINAL,
    val backgroundStyle: CanvasBackgroundStyle = CanvasBackgroundStyle.OBSIDIAN,
    val musicVolume: Float = 0.65f,
    val masterMute: Boolean = false,
    val clips: List<TimelineClip> = emptyList(),
    val overlays: List<TextOverlayItem> = emptyList(),
    val pipOverlay: PipOverlayClip? = null,
    val bgmTrack: BgmAudioTrack? = null,
    val soundEffects: List<SoundEffectItem> = emptyList(),
    val chromaKey: ChromaKeySettings = ChromaKeySettings(),
    val linkedPrismScene: String = "PRISM Main Live",
    val updatedAtMs: Long = System.currentTimeMillis()
) {
    val totalDurationMs: Long
        get() = clips.sumOf { it.effectiveDurationMs }.coerceAtLeast(0L)
}

sealed interface ExportUiState {
    data object Idle : ExportUiState
    data class Exporting(val progressPercent: Int, val outputPath: String) : ExportUiState
    data class Completed(val outputPath: String, val fileSizeBytes: Long) : ExportUiState
    data class Failed(val message: String) : ExportUiState
}
