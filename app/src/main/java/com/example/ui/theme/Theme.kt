package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

enum class StudioThemeMode(
    val id: String,
    val labelAr: String,
    val shortLabelAr: String,
    val isDark: Boolean
) {
    MIDNIGHT_STUDIO("midnight", "الوضع الليلي المحسّن", "ليلي", true),
    OLED_NIGHT("oled", "أسود عميق OLED", "OLED", true),
    DAY_LIGHT("light", "الوضع النهاري", "نهاري", false);

    fun next(): StudioThemeMode = when (this) {
        MIDNIGHT_STUDIO -> OLED_NIGHT
        OLED_NIGHT -> DAY_LIGHT
        DAY_LIGHT -> MIDNIGHT_STUDIO
    }

    companion object {
        fun fromId(id: String?): StudioThemeMode =
            entries.find { it.id == id } ?: MIDNIGHT_STUDIO
    }
}

@Immutable
data class StudioExtendedColors(
    val themeMode: StudioThemeMode = StudioThemeMode.MIDNIGHT_STUDIO,
    val isDark: Boolean = true,
    val liveGreen: Color = LiveGreen,
    val liveGreenContainer: Color = LiveGreenContainer,
    val broadcastAmber: Color = BroadcastAmber,
    val broadcastAmberContainer: Color = BroadcastAmberContainer,
    val surfaceElevated: Color = StudioSurfaceElevated,
    val prismCyan: Color = PrismCyan,
    val coralRed: Color = CoralPrimary,
    val youtubeRed: Color = YouTubeRed,
    val youtubeRedContainer: Color = YouTubeRedContainer,
    val timelineTrackBg: Color = StudioSurfaceVariant,
    val timelineCanvasBg: Color = StudioTimelineBg,
    val stageBackground: Color = StudioStageBg,
    val sheetContainer: Color = StudioSheetBg,
    val textMuted: Color = TextMuted,
    val subtleDivider: Color = StudioOutlineVariant
)

val LocalStudioColors = staticCompositionLocalOf { StudioExtendedColors() }

private val MidnightStudioColorScheme = darkColorScheme(
    primary = CoralPrimary,
    onPrimary = OnCoral,
    primaryContainer = CoralContainer,
    onPrimaryContainer = TextPrimary,
    secondary = PrismCyan,
    onSecondary = OnPrismCyan,
    secondaryContainer = PrismCyanContainer,
    onSecondaryContainer = TextPrimary,
    tertiary = BroadcastAmber,
    onTertiary = Color(0xFF281800),
    tertiaryContainer = BroadcastAmberContainer,
    onTertiaryContainer = TextPrimary,
    background = StudioObsidian,
    onBackground = TextPrimary,
    surface = StudioSurface,
    onSurface = TextPrimary,
    surfaceVariant = StudioSurfaceVariant,
    onSurfaceVariant = TextSecondary,
    outline = StudioOutline,
    outlineVariant = StudioOutlineVariant,
    error = Color(0xFFFF5A6B),
    onError = Color.White,
    surfaceContainerLowest = Color(0xFF06080E),
    surfaceContainerLow = Color(0xFF0D111B),
    surfaceContainer = StudioSurface,
    surfaceContainerHigh = StudioSurfaceVariant,
    surfaceContainerHighest = StudioSurfaceElevated
)

private val OledNightColorScheme = darkColorScheme(
    primary = CoralPrimary,
    onPrimary = OnCoral,
    primaryContainer = Color(0xFF3E0A1C),
    onPrimaryContainer = OledTextPrimary,
    secondary = PrismCyan,
    onSecondary = OnPrismCyan,
    secondaryContainer = Color(0xFF032936),
    onSecondaryContainer = OledTextPrimary,
    tertiary = BroadcastAmber,
    onTertiary = Color(0xFF221500),
    tertiaryContainer = Color(0xFF332100),
    onTertiaryContainer = OledTextPrimary,
    background = OledBlack,
    onBackground = OledTextPrimary,
    surface = OledSurface,
    onSurface = OledTextPrimary,
    surfaceVariant = OledSurfaceVariant,
    onSurfaceVariant = OledTextSecondary,
    outline = OledOutline,
    outlineVariant = OledOutlineVariant,
    error = Color(0xFFFF5C6C),
    onError = Color.White,
    surfaceContainerLowest = OledBlack,
    surfaceContainerLow = Color(0xFF05070B),
    surfaceContainer = OledSurface,
    surfaceContainerHigh = OledSurfaceVariant,
    surfaceContainerHighest = OledSurfaceElevated
)

private val StudioLightColorScheme = lightColorScheme(
    primary = CoralPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDCE2),
    onPrimaryContainer = Color(0xFF420013),
    secondary = Color(0xFF007796),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD0F3FD),
    onSecondaryContainer = Color(0xFF002029),
    tertiary = Color(0xFFAD6D00),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFEBC2),
    onTertiaryContainer = Color(0xFF2E1B00),
    background = LightBg,
    onBackground = LightText,
    surface = LightSurface,
    onSurface = LightText,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = Color(0xFFF8FAFD),
    surfaceContainer = LightSurface,
    surfaceContainerHigh = LightSurfaceVariant,
    surfaceContainerHighest = LightSurfaceElevated
)

val ShotCastShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ShotCastTheme(
    themeMode: StudioThemeMode = StudioThemeMode.MIDNIGHT_STUDIO,
    content: @Composable () -> Unit
) {
    val colorScheme = when (themeMode) {
        StudioThemeMode.MIDNIGHT_STUDIO -> MidnightStudioColorScheme
        StudioThemeMode.OLED_NIGHT -> OledNightColorScheme
        StudioThemeMode.DAY_LIGHT -> StudioLightColorScheme
    }

    val extendedColors = when (themeMode) {
        StudioThemeMode.MIDNIGHT_STUDIO -> StudioExtendedColors(
            themeMode = themeMode,
            isDark = true
        )
        StudioThemeMode.OLED_NIGHT -> StudioExtendedColors(
            themeMode = themeMode,
            isDark = true,
            surfaceElevated = OledSurfaceElevated,
            timelineTrackBg = OledSurfaceVariant,
            timelineCanvasBg = OledTimelineBg,
            stageBackground = OledStageBg,
            sheetContainer = OledSheetBg,
            textMuted = OledTextMuted,
            subtleDivider = OledOutlineVariant,
            liveGreenContainer = Color(0xFF062617),
            broadcastAmberContainer = Color(0xFF2D1E00),
            youtubeRedContainer = Color(0xFF2E070D)
        )
        StudioThemeMode.DAY_LIGHT -> StudioExtendedColors(
            themeMode = themeMode,
            isDark = false,
            liveGreen = Color(0xFF0F8E54),
            liveGreenContainer = Color(0xFFD7F7E7),
            broadcastAmber = Color(0xFFAD6D00),
            broadcastAmberContainer = Color(0xFFFFEBC2),
            surfaceElevated = LightSurfaceElevated,
            prismCyan = Color(0xFF007796),
            coralRed = Color(0xFFD92E5A),
            youtubeRed = Color(0xFFD91426),
            youtubeRedContainer = Color(0xFFFFDFE2),
            timelineTrackBg = LightSurfaceVariant,
            timelineCanvasBg = Color(0xFF151924), // Keep video timeline canvas high-contrast for filmstrips
            stageBackground = Color(0xFF0B0E16),  // Keep video monitor dark for accurate color grading
            sheetContainer = LightSurface,
            textMuted = Color(0xFF6B7694),
            subtleDivider = LightOutlineVariant
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !themeMode.isDark
            insetsController.isAppearanceLightNavigationBars = !themeMode.isDark
        }
    }

    CompositionLocalProvider(LocalStudioColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ShotCastTypography,
            shapes = ShotCastShapes,
            content = content
        )
    }
}
