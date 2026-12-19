package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.BrandingWatermark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.model.LiveWatermarkSettings
import com.example.model.WatermarkPosition
import com.example.model.WatermarkType
import com.example.ui.theme.LocalStudioColors
import kotlin.math.roundToInt

private val WatermarkTextColorSwatches = listOf(
    0xFFFFFFFFL,
    0xFF00E5FFL,
    0xFFFFB020L,
    0xFFE11D48L,
    0xFF22E584L,
    0xFF111827L
)

/**
 * Renders the user's customized text or transparent PNG logo watermark over the live broadcast stage.
 */
@Composable
fun LiveWatermarkOverlayView(
    settings: LiveWatermarkSettings,
    fontFamily: FontFamily,
    modifier: Modifier = Modifier
) {
    if (!settings.enabled) return

    val hasText = settings.type == WatermarkType.TEXT && settings.text.isNotBlank()
    val hasLogo = settings.type == WatermarkType.LOGO && !settings.logoUriString.isNullOrBlank()
    if (!hasText && !hasLogo) return

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val stageWidth = maxWidth
        val alignment = when (settings.position) {
            WatermarkPosition.TOP_END -> Alignment.TopEnd
            WatermarkPosition.TOP_START -> Alignment.TopStart
            WatermarkPosition.BOTTOM_END -> Alignment.BottomEnd
            WatermarkPosition.BOTTOM_START -> Alignment.BottomStart
            WatermarkPosition.CENTER -> Alignment.Center
        }

        val itemModifier = Modifier
            .align(alignment)
            .padding(settings.marginDp.coerceIn(4f, 32f).dp)
            .alpha(settings.opacity.coerceIn(0.15f, 1f))
            .testTag("live_watermark_stage_overlay")

        when (settings.type) {
            WatermarkType.TEXT -> {
                val fgColor = Color(settings.textColorHex)
                val bgModifier = if (settings.showBackgroundPill) {
                    Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.Black.copy(alpha = 0.52f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                } else {
                    Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                }

                Box(modifier = itemModifier.then(bgModifier)) {
                    Text(
                        text = settings.text.trim(),
                        color = fgColor,
                        fontFamily = fontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = settings.textSizeSp.coerceIn(10f, 26f).sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(
                            shadow = if (!settings.showBackgroundPill) {
                                Shadow(
                                    color = Color.Black.copy(alpha = 0.85f),
                                    offset = Offset(1.5f, 1.5f),
                                    blurRadius = 4f
                                )
                            } else null
                        )
                    )
                }
            }

            WatermarkType.LOGO -> {
                val logoWidth = stageWidth * settings.logoScaleFraction.coerceIn(0.10f, 0.35f)
                AsyncImage(
                    model = settings.logoUriString,
                    contentDescription = "شعار العلامة المائية للبث",
                    contentScale = ContentScale.Fit,
                    modifier = itemModifier.width(logoWidth)
                )
            }
        }
    }
}

/**
 * Control panel for configuring live stream watermark text, transparent PNG logo, position,
 * opacity, size, color, background pill, and edge margin.
 */
@Composable
fun LiveWatermarkControlPanel(
    settings: LiveWatermarkSettings,
    onUpdateSettings: (LiveWatermarkSettings) -> Unit,
    onPickLogo: () -> Unit,
    onClearLogo: () -> Unit,
    modifier: Modifier = Modifier
) {
    val studioColors = LocalStudioColors.current

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header & Master Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.BrandingWatermark,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "تفعيل العلامة المائية",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "نص مخصص أو شعار PNG شفاف يُحفظ تلقائياً",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Switch(
                    checked = settings.enabled,
                    onCheckedChange = { onUpdateSettings(settings.copy(enabled = it)) },
                    modifier = Modifier.testTag("live_watermark_toggle")
                )
            }

            // Watermark Type Switcher
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WatermarkType.entries.forEach { type ->
                    val selected = settings.type == type
                    FilterChip(
                        selected = selected,
                        onClick = { onUpdateSettings(settings.copy(type = type)) },
                        leadingIcon = {
                            Icon(
                                imageVector = if (type == WatermarkType.TEXT) Icons.Filled.TextFields else Icons.Filled.Image,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text(type.labelAr) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("live_watermark_type_${type.id}")
                    )
                }
            }

            // Mode-specific Controls
            when (settings.type) {
                WatermarkType.TEXT -> {
                    OutlinedTextField(
                        value = settings.text,
                        onValueChange = { onUpdateSettings(settings.copy(text = it)) },
                        label = { Text("نص العلامة المائية") },
                        placeholder = { Text("مثال: @اسم_القناة أو Cut And Live") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("live_watermark_text_input")
                    )

                    // Text Color Swatches
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("لون النص", style = MaterialTheme.typography.labelLarge)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            WatermarkTextColorSwatches.forEach { hex ->
                                val isSelected = settings.textColorHex == hex
                                val swatchColor = Color(hex)
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(swatchColor)
                                        .border(
                                            width = if (isSelected) 2.5.dp else 1.dp,
                                            color = if (isSelected) MaterialTheme.colorScheme.secondary
                                            else MaterialTheme.colorScheme.outlineVariant,
                                            shape = CircleShape
                                        )
                                        .clickable { onUpdateSettings(settings.copy(textColorHex = hex)) }
                                        .testTag("live_watermark_color_${hex.toString(16)}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = "اللون المحدد",
                                            tint = if (hex == 0xFFFFFFFFL || hex == 0xFFFFB020L || hex == 0xFF00E5FFL || hex == 0xFF22E584L) {
                                                Color(0xFF0B0E17)
                                            } else Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Text Size Slider
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("حجم النص", style = MaterialTheme.typography.labelLarge)
                            Text(
                                text = "${settings.textSizeSp.roundToInt()} sp",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        Slider(
                            value = settings.textSizeSp.coerceIn(10f, 26f),
                            onValueChange = { onUpdateSettings(settings.copy(textSizeSp = it)) },
                            valueRange = 10f..26f,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("live_watermark_text_size_slider")
                        )
                    }

                    // Background Pill Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("خلفية داكنة شفافة للنص", style = MaterialTheme.typography.labelLarge)
                            Text(
                                text = "تحسّن وضوح النص فوق المشاهد الساطعة",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.showBackgroundPill,
                            onCheckedChange = { onUpdateSettings(settings.copy(showBackgroundPill = it)) },
                            modifier = Modifier.testTag("live_watermark_pill_switch")
                        )
                    }
                }

                WatermarkType.LOGO -> {
                    OutlinedButton(
                        onClick = onPickLogo,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("live_watermark_pick_logo_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AddPhotoAlternate,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (settings.logoUriString.isNullOrBlank()) {
                                "اختيار شعار شفاف (PNG / WebP)"
                            } else {
                                "تغيير الشعار الحالي"
                            }
                        )
                    }

                    if (!settings.logoUriString.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color(0xFF1F2937))
                                            .border(1.dp, studioColors.liveGreen.copy(alpha = 0.45f), RoundedCornerShape(8.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        AsyncImage(
                                            model = settings.logoUriString,
                                            contentDescription = "معاينة الشعار المحدد",
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(4.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = "الشعار محفوظ وجاهز",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = studioColors.liveGreen
                                        )
                                        Text(
                                            text = "يحافظ على شفافية PNG على شاشة البث",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = onClearLogo,
                                    modifier = Modifier.testTag("live_watermark_clear_logo_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Delete,
                                        contentDescription = "حذف الشعار",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "اختر صورة PNG أو WebP بخلفية شفافة لعرض شعار قناتك فوق البث المباشر.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    // Logo Scale Slider
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("حجم الشعار", style = MaterialTheme.typography.labelLarge)
                            Text(
                                text = "${(settings.logoScaleFraction * 100).roundToInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        Slider(
                            value = settings.logoScaleFraction.coerceIn(0.10f, 0.35f),
                            onValueChange = { onUpdateSettings(settings.copy(logoScaleFraction = it)) },
                            valueRange = 0.10f..0.35f,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("live_watermark_logo_scale_slider")
                        )
                    }
                }
            }

            // Shared: Position Chips
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("موضع العلامة المائية", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(WatermarkPosition.entries) { pos ->
                        FilterChip(
                            selected = settings.position == pos,
                            onClick = { onUpdateSettings(settings.copy(position = pos)) },
                            label = { Text(pos.labelAr) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.secondary
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("live_watermark_pos_${pos.id}")
                        )
                    }
                }
            }

            // Shared: Opacity Slider
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("الشفافية (Opacity)", style = MaterialTheme.typography.labelLarge)
                    Text(
                        text = "${(settings.opacity * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                Slider(
                    value = settings.opacity.coerceIn(0.15f, 1.0f),
                    onValueChange = { onUpdateSettings(settings.copy(opacity = it)) },
                    valueRange = 0.15f..1.0f,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("live_watermark_opacity_slider")
                )
            }

            // Shared: Edge Margin Slider
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("الهامش عن الحافة", style = MaterialTheme.typography.labelLarge)
                    Text(
                        text = "${settings.marginDp.roundToInt()} dp",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                Slider(
                    value = settings.marginDp.coerceIn(4f, 32f),
                    onValueChange = { onUpdateSettings(settings.copy(marginDp = it)) },
                    valueRange = 4f..32f,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("live_watermark_margin_slider")
                )
            }
        }
    }
}
