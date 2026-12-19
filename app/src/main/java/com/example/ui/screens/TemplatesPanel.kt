package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BroadcastOnHome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.AspectRatioOption
import com.example.model.CanvasBackgroundStyle
import com.example.model.ClipTransitionType
import com.example.model.EditorTemplateCategory
import com.example.model.EditorTemplatePreset
import com.example.model.TextOverlayItem
import com.example.model.VideoFilterPreset
import com.example.ui.theme.LocalStudioColors

object EditorTemplateCatalog {
    val all: List<EditorTemplatePreset> = listOf(
        EditorTemplatePreset(
            id = "broadcast_radio_one",
            titleAr = "شريط راديو وان",
            subtitleAr = "أبيض + قرمزي متدرج",
            category = EditorTemplateCategory.BROADCAST,
            defaultMainText = "راديو وان",
            defaultSecondaryText = "الجمعة",
            defaultMetaText = "09:00 PM JO",
            primaryBgHex = 0xFFFFFFFF,
            primaryFgHex = 0xFF111318,
            accentStartHex = 0xFF9A000E,
            accentEndHex = 0xFF2E0005,
            accentFgHex = 0xFFFFFFFF,
            aspectRatio = AspectRatioOption.RATIO_16_9,
            filterPreset = VideoFilterPreset.CINEMA,
            backgroundStyle = CanvasBackgroundStyle.OBSIDIAN,
            transitionType = ClipTransitionType.WIPE_LEFT,
            fontFamilyId = "builtin_cairo"
        ),
        EditorTemplatePreset(
            id = "broadcast_breaking",
            titleAr = "نشرة عاجلة",
            subtitleAr = "كحلي + ذهبي إخباري",
            category = EditorTemplateCategory.BROADCAST,
            defaultMainText = "تغطية خاصة",
            defaultSecondaryText = "عاجل الآن",
            defaultMetaText = "LIVE NEWS",
            primaryBgHex = 0xFF111622,
            primaryFgHex = 0xFFFFFFFF,
            accentStartHex = 0xFFFFB020,
            accentEndHex = 0xFFC96A00,
            accentFgHex = 0xFF0B0E17,
            aspectRatio = AspectRatioOption.RATIO_16_9,
            filterPreset = VideoFilterPreset.CINEMA,
            backgroundStyle = CanvasBackgroundStyle.OBSIDIAN,
            transitionType = ClipTransitionType.WIPE_RIGHT,
            fontFamilyId = "builtin_changa"
        ),
        EditorTemplatePreset(
            id = "prism_neon_schedule",
            titleAr = "جدول بث PRISM",
            subtitleAr = "أزرق نيون + أبيض",
            category = EditorTemplateCategory.LIVE,
            defaultMainText = "بث مباشر",
            defaultSecondaryText = "الليلة",
            defaultMetaText = "10:00 PM",
            primaryBgHex = 0xFFF4FAFF,
            primaryFgHex = 0xFF081420,
            accentStartHex = 0xFF00B8D9,
            accentEndHex = 0xFF004E68,
            accentFgHex = 0xFFFFFFFF,
            aspectRatio = AspectRatioOption.RATIO_16_9,
            filterPreset = VideoFilterPreset.PRISM_NEON,
            backgroundStyle = CanvasBackgroundStyle.PRISM_CYAN,
            transitionType = ClipTransitionType.PRISM_FLASH,
            fontFamilyId = "builtin_cairo"
        ),
        EditorTemplatePreset(
            id = "gaming_esports",
            titleAr = "جولة البطولة",
            subtitleAr = "أسود + مرجاني رياضي",
            category = EditorTemplateCategory.LIVE,
            defaultMainText = "نهائي البطولة",
            defaultSecondaryText = "الخميس",
            defaultMetaText = "08:30 PM",
            primaryBgHex = 0xFF141824,
            primaryFgHex = 0xFFFFFFFF,
            accentStartHex = 0xFFFF3B6B,
            accentEndHex = 0xFF7B0E2E,
            accentFgHex = 0xFFFFFFFF,
            aspectRatio = AspectRatioOption.RATIO_16_9,
            filterPreset = VideoFilterPreset.PRISM_NEON,
            backgroundStyle = CanvasBackgroundStyle.CORAL_GLOW,
            transitionType = ClipTransitionType.ZOOM_IN,
            fontFamilyId = "builtin_changa"
        ),
        EditorTemplatePreset(
            id = "podcast_studio",
            titleAr = "بودكاست مباشر",
            subtitleAr = "عاجي + أخضر زمردي",
            category = EditorTemplateCategory.REELS,
            defaultMainText = "حلقة جديدة",
            defaultSecondaryText = "الأربعاء",
            defaultMetaText = "07:00 PM",
            primaryBgHex = 0xFFFDFDFB,
            primaryFgHex = 0xFF121815,
            accentStartHex = 0xFF0D8F59,
            accentEndHex = 0xFF053B24,
            accentFgHex = 0xFFFFFFFF,
            aspectRatio = AspectRatioOption.RATIO_9_16,
            filterPreset = VideoFilterPreset.WARM_VLOG,
            backgroundStyle = CanvasBackgroundStyle.BLUR_DARK,
            transitionType = ClipTransitionType.CROSS_DISSOLVE,
            fontFamilyId = "builtin_tajawal"
        ),
        EditorTemplatePreset(
            id = "sports_matchday",
            titleAr = "موعد المباراة",
            subtitleAr = "أبيض + أزرق ملكي",
            category = EditorTemplateCategory.REELS,
            defaultMainText = "قمة الجولة",
            defaultSecondaryText = "السبت",
            defaultMetaText = "09:45 PM",
            primaryBgHex = 0xFFFFFFFF,
            primaryFgHex = 0xFF0B142C,
            accentStartHex = 0xFF1452C4,
            accentEndHex = 0xFF061E54,
            accentFgHex = 0xFFFFFFFF,
            aspectRatio = AspectRatioOption.RATIO_9_16,
            filterPreset = VideoFilterPreset.ORIGINAL,
            backgroundStyle = CanvasBackgroundStyle.OBSIDIAN,
            transitionType = ClipTransitionType.WIPE_UP,
            fontFamilyId = "builtin_changa"
        )
    )

    fun findById(id: String?): EditorTemplatePreset? = all.find { it.id == id }
}

/**
 * Renders the animated split-banner broadcast lower-third (inspired by the Radio One template):
 * - Left crimson/accent gradient block: staggered Secondary (day) + bold Meta (time/timezone)
 * - Right crisp white/primary block: Main title wiping & settling cleanly with Arabic ligatures intact
 */
@Composable
fun BroadcastTemplateBannerView(
    mainText: String,
    secondaryText: String,
    metaText: String,
    primaryBg: Color,
    primaryFg: Color,
    accentStart: Color,
    accentEnd: Color,
    accentFg: Color,
    progress: Float,
    fontFamily: FontFamily = FontFamily.Default,
    bannerHeight: Dp = 44.dp,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val p = progress.coerceIn(0f, 1f)
    val barReveal = easeOutCubic((p / 0.42f).coerceIn(0f, 1f))
    val titleReveal = easeOutCubic(((p - 0.18f) / 0.44f).coerceIn(0f, 1f))
    val dayReveal = easeOutCubic(((p - 0.38f) / 0.36f).coerceIn(0f, 1f))
    val timeReveal = easeOutCubic(((p - 0.56f) / 0.40f).coerceIn(0f, 1f))

    val titleSize = if (compact) 11.sp else 15.sp
    val daySize = if (compact) 7.sp else 9.sp
    val timeSize = if (compact) 9.sp else 12.sp
    val horizontalPad = if (compact) 6.dp else 10.dp

    // Force LTR inside the banner geometry so the accent/time block always anchors left
    // and the show title anchors right, matching the reference animation.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier = modifier
                .fillMaxWidth(if (compact) 0.94f else 0.90f)
                .height(bannerHeight)
                .clipToBounds()
                .graphicsLayer {
                    scaleX = (0.04f + 0.96f * barReveal).coerceIn(0.04f, 1f)
                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f)
                    alpha = (0.2f + 0.8f * barReveal).coerceIn(0f, 1f)
                }
                .clip(RoundedCornerShape(if (compact) 3.dp else 4.dp))
        ) {
            Row(modifier = Modifier.fillMaxSize()) {
                // Left accent gradient block: Day + Time
                Box(
                    modifier = Modifier
                        .weight(0.38f)
                        .fillMaxHeight()
                        .background(Brush.horizontalGradient(listOf(accentStart, accentEnd)))
                        .padding(horizontal = horizontalPad, vertical = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        if (secondaryText.isNotBlank()) {
                            Text(
                                text = secondaryText,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = fontFamily,
                                    fontSize = daySize,
                                    lineHeight = daySize * 1.15f
                                ),
                                color = accentFg.copy(alpha = 0.95f),
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.graphicsLayer {
                                    alpha = dayReveal
                                    translationY = (1f - dayReveal) * -8f
                                }
                            )
                        }
                        if (metaText.isNotBlank()) {
                            Text(
                                text = metaText,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = fontFamily,
                                    fontSize = timeSize,
                                    lineHeight = timeSize * 1.1f
                                ),
                                color = accentFg,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.graphicsLayer {
                                    alpha = timeReveal
                                    translationY = (1f - timeReveal) * 10f
                                }
                            )
                        }
                    }
                }

                // Right crisp main title block
                Box(
                    modifier = Modifier
                        .weight(0.62f)
                        .fillMaxHeight()
                        .background(primaryBg)
                        .padding(horizontal = horizontalPad),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = mainText,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = fontFamily,
                            fontSize = titleSize
                        ),
                        color = primaryFg,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.graphicsLayer {
                            alpha = titleReveal
                            translationX = (1f - titleReveal) * -18f
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun TemplatesToolPanel(
    overlays: List<TextOverlayItem>,
    selectedOverlayId: String?,
    resolveFontFamily: (String) -> FontFamily,
    onApplyTemplate: (EditorTemplatePreset, Boolean) -> Unit,
    onUpdateOverlay: (TextOverlayItem) -> Unit,
    onPushOverlayToPrism: (TextOverlayItem) -> Unit,
    onReplayAnimPreview: () -> Unit,
    modifier: Modifier = Modifier
) {
    val studioColors = LocalStudioColors.current
    var selectedCategory by remember { mutableStateOf(EditorTemplateCategory.ALL) }

    val filteredTemplates = remember(selectedCategory) {
        if (selectedCategory == EditorTemplateCategory.ALL) EditorTemplateCatalog.all
        else EditorTemplateCatalog.all.filter { it.category == selectedCategory }
    }

    val activeTemplateOverlay = remember(overlays, selectedOverlayId) {
        val selected = overlays.find { it.id == selectedOverlayId }
        if (selected?.templateId != null) selected
        else overlays.lastOrNull { it.templateId != null }
    }

    val previewLoop = rememberInfiniteTransition(label = "template_card_loop")
    val previewPhase by previewLoop.animateFloat(
        initialValue = 0f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "template_phase"
    )
    // Hold at full reveal (1f) during the second half so users can read the banner clearly
    val cardProgress = previewPhase.coerceIn(0f, 1f)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = studioColors.prismCyan,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(R.string.templates_section_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            if (activeTemplateOverlay != null) {
                OutlinedButton(
                    onClick = onReplayAnimPreview,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("templates_replay_btn")
                ) {
                    Icon(Icons.Filled.Replay, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("إعادة العرض")
                }
            }
        }

        // Category chips
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(EditorTemplateCategory.entries, key = { it.id }) { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = cat },
                    label = { Text(cat.labelAr) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = studioColors.prismCyan.copy(alpha = 0.22f),
                        selectedLabelColor = studioColors.prismCyan
                    ),
                    modifier = Modifier.testTag("template_cat_${cat.id}")
                )
            }
        }

        // Live Animated Template Cards Gallery
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(filteredTemplates, key = { it.id }) { preset ->
                val isSelected = activeTemplateOverlay?.templateId == preset.id
                Surface(
                    onClick = { onApplyTemplate(preset, false) },
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF0A0D16),
                    border = BorderStroke(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) studioColors.prismCyan else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .width(204.dp)
                        .testTag("template_card_${preset.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(58.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF05070C)),
                            contentAlignment = Alignment.Center
                        ) {
                            BroadcastTemplateBannerView(
                                mainText = preset.defaultMainText,
                                secondaryText = preset.defaultSecondaryText,
                                metaText = preset.defaultMetaText,
                                primaryBg = Color(preset.primaryBgHex),
                                primaryFg = Color(preset.primaryFgHex),
                                accentStart = Color(preset.accentStartHex),
                                accentEnd = Color(preset.accentEndHex),
                                accentFg = Color(preset.accentFgHex),
                                progress = cardProgress,
                                fontFamily = resolveFontFamily(preset.fontFamilyId),
                                bannerHeight = 32.dp,
                                compact = true
                            )
                            if (isSelected) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp)
                                        .size(18.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(studioColors.prismCyan),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = "مفعّل",
                                        tint = Color.Black,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = preset.titleAr,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = preset.subtitleAr,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = preset.aspectRatio.id,
                                style = MaterialTheme.typography.labelSmall,
                                color = studioColors.prismCyan
                            )
                        }
                    }
                }
            }
        }

        // Inline Live Editor for the active Broadcast Template Banner
        if (activeTemplateOverlay != null) {
            val activePreset = EditorTemplateCatalog.findById(activeTemplateOverlay.templateId)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                border = BorderStroke(1.dp, studioColors.prismCyan.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = activeTemplateOverlay.text,
                        onValueChange = { onUpdateOverlay(activeTemplateOverlay.copy(text = it)) },
                        label = { Text(stringResource(R.string.templates_main_title_label)) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("template_main_text_input")
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = activeTemplateOverlay.secondaryText,
                            onValueChange = { onUpdateOverlay(activeTemplateOverlay.copy(secondaryText = it)) },
                            label = { Text(stringResource(R.string.templates_secondary_label)) },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("template_secondary_text_input")
                        )
                        OutlinedTextField(
                            value = activeTemplateOverlay.metaText,
                            onValueChange = { onUpdateOverlay(activeTemplateOverlay.copy(metaText = it)) },
                            label = { Text(stringResource(R.string.templates_meta_label)) },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("template_meta_text_input")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (activePreset != null) {
                            Button(
                                onClick = { onApplyTemplate(activePreset, true) },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("template_apply_full_btn")
                            ) {
                                Text(
                                    text = stringResource(R.string.templates_apply_full),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = { onPushOverlayToPrism(activeTemplateOverlay) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("template_push_prism_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.BroadcastOnHome,
                                contentDescription = stringResource(R.string.send_overlay_prism),
                                tint = studioColors.prismCyan,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("PRISM")
                        }
                    }
                }
            }
        }
    }
}

private fun easeOutCubic(t: Float): Float {
    val inv = 1f - t.coerceIn(0f, 1f)
    return 1f - inv * inv * inv
}
