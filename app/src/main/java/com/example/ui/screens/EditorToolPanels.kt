package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.BroadcastOnHome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FontDownload
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AspectRatioOption
import com.example.model.BgmAudioTrack
import com.example.model.BuiltInBgmPreset
import com.example.model.BuiltInSfxPreset
import com.example.model.CanvasBackgroundStyle
import com.example.model.ChromaKeyColorPreset
import com.example.model.ChromaKeySettings
import com.example.model.ClipTransitionType
import com.example.model.CustomFontItem
import com.example.model.EditorTemplatePreset
import com.example.model.EditorToolTab
import com.example.model.PipOverlayClip
import com.example.model.PipPosition
import com.example.model.PrismScene
import com.example.model.SoundEffectItem
import com.example.model.TextAnimationTrackTab
import com.example.model.TextInOutAnimation
import com.example.model.TextLoopAnimation
import com.example.model.TextOverlayItem
import com.example.model.TimelineClip
import com.example.model.VideoFilterPreset
import com.example.model.VideoProject
import com.example.ui.theme.LocalStudioColors
import java.util.Locale

@Composable
fun EditorToolControlPanel(
    activeTab: EditorToolTab,
    project: VideoProject,
    selectedClip: TimelineClip?,
    selectedOverlayId: String?,
    activeAnimTab: TextAnimationTrackTab,
    prismScenes: List<PrismScene>,
    onSelectAspectRatio: (AspectRatioOption) -> Unit,
    onSelectLinkedScene: (String) -> Unit,
    onUpdateTrim: (Long, Long) -> Unit,
    onMoveClip: (Int) -> Unit,
    onSelectTransition: (ClipTransitionType) -> Unit,
    onOpenTransitionPicker: (String) -> Unit = {},
    onSplitClip: () -> Unit,
    onDeleteClip: () -> Unit,
    onSelectFilter: (VideoFilterPreset) -> Unit,
    onAddOverlay: (String, String, Boolean, Boolean) -> Unit,
    onSelectOverlay: (String?) -> Unit,
    onUpdateOverlay: (TextOverlayItem) -> Unit,
    onRemoveOverlay: (String) -> Unit,
    onPushOverlayToPrism: (TextOverlayItem) -> Unit,
    onSelectAnimTab: (TextAnimationTrackTab) -> Unit,
    onReplayAnimPreview: () -> Unit,
    availableFonts: List<CustomFontItem>,
    resolveFontFamily: (String) -> FontFamily,
    onImportFontUri: (Uri) -> Unit,
    onDeleteFont: (String) -> Unit,
    onPickPipUri: (Uri) -> Unit,
    onUpdatePip: (PipPosition?, Float?, Boolean?) -> Unit,
    onRemovePip: () -> Unit,
    onSetSpeed: (Float) -> Unit,
    onRotateClip: () -> Unit,
    onSetMusicVolume: (Float) -> Unit,
    onToggleMute: () -> Unit,
    onPickBgmUri: (Uri) -> Unit,
    onSelectBuiltInBgm: (BuiltInBgmPreset) -> Unit,
    onUpdateBgmTrim: (Long, Long) -> Unit,
    onSetBgmVolume: (Float) -> Unit,
    onSetBgmFades: (Boolean?, Boolean?) -> Unit,
    onRemoveBgm: () -> Unit,
    onAddBuiltInSfx: (BuiltInSfxPreset) -> Unit,
    onAddCustomSfx: (Uri) -> Unit,
    onUpdateSfxVolume: (String, Float) -> Unit,
    onRemoveSfx: (String) -> Unit,
    onPreviewSfx: (SoundEffectItem) -> Unit,
    onPreviewPresetSfx: (BuiltInSfxPreset) -> Unit = {},
    onSelectBackground: (CanvasBackgroundStyle) -> Unit,
    onUpdateChromaKey: (ChromaKeySettings) -> Unit,
    onSendChromaToPrism: () -> Unit,
    onApplyTemplate: (EditorTemplatePreset, Boolean) -> Unit = { _, _ -> }
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        when (activeTab) {
            EditorToolTab.CANVAS -> CanvasToolPanel(
                project = project,
                prismScenes = prismScenes,
                onSelectAspectRatio = onSelectAspectRatio,
                onSelectLinkedScene = onSelectLinkedScene
            )

            EditorToolTab.TEMPLATES -> TemplatesToolPanel(
                overlays = project.overlays,
                selectedOverlayId = selectedOverlayId,
                resolveFontFamily = resolveFontFamily,
                onApplyTemplate = onApplyTemplate,
                onUpdateOverlay = onUpdateOverlay,
                onPushOverlayToPrism = onPushOverlayToPrism,
                onReplayAnimPreview = onReplayAnimPreview
            )

            EditorToolTab.TRIM -> TrimToolPanel(
                selectedClip = selectedClip,
                canMove = project.clips.size > 1,
                onUpdateTrim = onUpdateTrim,
                onMoveClip = onMoveClip,
                onSelectTransition = onSelectTransition,
                onOpenTransitionPicker = onOpenTransitionPicker,
                onSplitClip = onSplitClip,
                onDeleteClip = onDeleteClip
            )

            EditorToolTab.FILTER -> FilterToolPanel(
                selectedPreset = project.filterPreset,
                onSelectFilter = onSelectFilter
            )

            EditorToolTab.TEXT -> TextOverlayToolPanel(
                overlays = project.overlays,
                selectedOverlayId = selectedOverlayId,
                activeAnimTab = activeAnimTab,
                availableFonts = availableFonts,
                resolveFontFamily = resolveFontFamily,
                onImportFontUri = onImportFontUri,
                onDeleteFont = onDeleteFont,
                onAddOverlay = onAddOverlay,
                onSelectOverlay = onSelectOverlay,
                onUpdateOverlay = onUpdateOverlay,
                onRemoveOverlay = onRemoveOverlay,
                onPushOverlayToPrism = onPushOverlayToPrism,
                onSelectAnimTab = onSelectAnimTab,
                onReplayAnimPreview = onReplayAnimPreview
            )

            EditorToolTab.PIP -> PipToolPanel(
                pip = project.pipOverlay,
                onPickPipUri = onPickPipUri,
                onUpdatePip = onUpdatePip,
                onRemovePip = onRemovePip
            )

            EditorToolTab.SPEED -> SpeedToolPanel(
                selectedClip = selectedClip,
                onSetSpeed = onSetSpeed,
                onRotateClip = onRotateClip
            )

            EditorToolTab.AUDIO -> AudioToolPanel(
                musicVolume = project.musicVolume,
                isMuted = project.masterMute,
                bgmTrack = project.bgmTrack,
                soundEffects = project.soundEffects,
                onSetMusicVolume = onSetMusicVolume,
                onToggleMute = onToggleMute,
                onPickBgmUri = onPickBgmUri,
                onSelectBuiltInBgm = onSelectBuiltInBgm,
                onUpdateBgmTrim = onUpdateBgmTrim,
                onSetBgmVolume = onSetBgmVolume,
                onSetBgmFades = onSetBgmFades,
                onRemoveBgm = onRemoveBgm,
                onAddBuiltInSfx = onAddBuiltInSfx,
                onAddCustomSfx = onAddCustomSfx,
                onUpdateSfxVolume = onUpdateSfxVolume,
                onRemoveSfx = onRemoveSfx,
                onPreviewSfx = onPreviewSfx,
                onPreviewPresetSfx = onPreviewPresetSfx
            )

            EditorToolTab.BACKGROUND -> BackgroundToolPanel(
                selectedStyle = project.backgroundStyle,
                onSelectBackground = onSelectBackground
            )

            EditorToolTab.CHROMA -> ChromaKeyToolPanel(
                chromaKey = project.chromaKey,
                hasPip = project.pipOverlay != null,
                onUpdateChromaKey = onUpdateChromaKey,
                onSendChromaToPrism = onSendChromaToPrism
            )
        }
    }
}

@Composable
private fun CanvasToolPanel(
    project: VideoProject,
    prismScenes: List<PrismScene>,
    onSelectAspectRatio: (AspectRatioOption) -> Unit,
    onSelectLinkedScene: (String) -> Unit
) {
    Column(
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "أبعاد اللوحة وإطار البث",
            style = MaterialTheme.typography.labelLarge
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(AspectRatioOption.entries) { option ->
                val selected = project.aspectRatio == option
                FilterChip(
                    selected = selected,
                    onClick = { onSelectAspectRatio(option) },
                    label = { Text(option.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = Color.White
                    ),
                    modifier = Modifier.testTag("aspect_chip_${option.id}")
                )
            }
        }
        if (prismScenes.isNotEmpty()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "مشهد PRISM المرتبط:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(prismScenes) { scene ->
                        FilterChip(
                            selected = project.linkedPrismScene == scene.sceneName,
                            onClick = { onSelectLinkedScene(scene.sceneName) },
                            label = { Text(scene.sceneName) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TrimToolPanel(
    selectedClip: TimelineClip?,
    canMove: Boolean,
    onUpdateTrim: (Long, Long) -> Unit,
    onMoveClip: (Int) -> Unit,
    onSelectTransition: (ClipTransitionType) -> Unit,
    onOpenTransitionPicker: (String) -> Unit,
    onSplitClip: () -> Unit,
    onDeleteClip: () -> Unit
) {
    Column(
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (selectedClip == null) {
            Text(
                text = "اختر مقطعاً من الخط الزمني لقصه أو ترتيبه أو إضافة انتقال",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            return
        }
        val maxDuration = selectedClip.originalDurationMs.coerceAtLeast(1000L).toFloat()
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "قص وترتيب: ${selectedClip.title}",
                style = MaterialTheme.typography.labelLarge
            )
            Text(
                text = String.format(
                    Locale.US,
                    "%.1fs → %.1fs",
                    selectedClip.trimStartMs / 1000f,
                    selectedClip.trimEndMs / 1000f
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary
            )
        }
        RangeSlider(
            value = selectedClip.trimStartMs.toFloat()..selectedClip.trimEndMs.toFloat(),
            onValueChange = { range ->
                onUpdateTrim(range.start.toLong(), range.endInclusive.toLong())
            },
            valueRange = 0f..maxDuration
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val activeTrans = ClipTransitionType.fromId(selectedClip.transitionId)
            Text(
                text = if (activeTrans == ClipTransitionType.NONE) "انتقال النهاية:"
                else String.format(Locale.US, "انتقال: %s (%.1fs)", activeTrans.labelAr, selectedClip.transitionDurationMs / 1000f),
                style = MaterialTheme.typography.labelMedium,
                color = if (activeTrans == ClipTransitionType.NONE) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.secondary
            )
            OutlinedButton(
                onClick = { onOpenTransitionPicker(selectedClip.id) },
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("trim_open_transition_picker_btn")
            ) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("تخصيص الانتقال")
            }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(ClipTransitionType.entries, key = { it.id }) { trans ->
                FilterChip(
                    selected = selectedClip.transitionId == trans.id,
                    onClick = { onSelectTransition(trans) },
                    label = { Text(trans.labelAr) },
                    modifier = Modifier.testTag("trim_transition_chip_${trans.id}")
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (canMove) {
                OutlinedButton(
                    onClick = { onMoveClip(-1) },
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier.testTag("move_clip_prev_btn")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "تقديم المقطع", modifier = Modifier.size(18.dp))
                }
                OutlinedButton(
                    onClick = { onMoveClip(1) },
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier.testTag("move_clip_next_btn")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "تأخير المقطع", modifier = Modifier.size(18.dp))
                }
            }
            OutlinedButton(
                onClick = onSplitClip,
                modifier = Modifier
                    .weight(1f)
                    .testTag("panel_split_btn")
            ) {
                Icon(Icons.Filled.ContentCut, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.tool_split))
            }
            OutlinedButton(
                onClick = onDeleteClip,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier
                    .weight(1f)
                    .testTag("panel_delete_clip_btn")
            ) {
                Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.delete_project))
            }
        }
    }
}

@Composable
private fun FilterToolPanel(
    selectedPreset: VideoFilterPreset,
    onSelectFilter: (VideoFilterPreset) -> Unit
) {
    Column(
        modifier = Modifier.padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "فلاتر الألوان (LUTs)",
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = 14.dp)
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(VideoFilterPreset.entries) { preset ->
                val isSelected = selectedPreset == preset
                val previewTint = if (preset.tintColor == Color.Transparent) {
                    MaterialTheme.colorScheme.surfaceVariant
                } else {
                    preset.tintColor.copy(alpha = 0.7f)
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelectFilter(preset) }
                        .padding(4.dp)
                        .testTag("filter_preset_${preset.id}")
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(previewTint)
                            .border(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                shape = RoundedCornerShape(12.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(preset.labelAr.take(2), style = MaterialTheme.typography.labelLarge, color = Color.White)
                    }
                    Text(
                        text = preset.labelAr,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun TextOverlayToolPanel(
    overlays: List<TextOverlayItem>,
    selectedOverlayId: String?,
    activeAnimTab: TextAnimationTrackTab,
    availableFonts: List<CustomFontItem>,
    resolveFontFamily: (String) -> FontFamily,
    onImportFontUri: (Uri) -> Unit,
    onDeleteFont: (String) -> Unit,
    onAddOverlay: (String, String, Boolean, Boolean) -> Unit,
    onSelectOverlay: (String?) -> Unit,
    onUpdateOverlay: (TextOverlayItem) -> Unit,
    onRemoveOverlay: (String) -> Unit,
    onPushOverlayToPrism: (TextOverlayItem) -> Unit,
    onSelectAnimTab: (TextAnimationTrackTab) -> Unit,
    onReplayAnimPreview: () -> Unit
) {
    var draftText by remember { mutableStateOf("") }
    var selectedStyle by remember { mutableStateOf("live_badge") }
    // 0 = Compose & Stickers, 1 = Animation, 2 = Fonts & Import
    var activeSubMode by remember { mutableStateOf(if (overlays.isNotEmpty()) 1 else 0) }

    val selectedOverlay = remember(overlays, selectedOverlayId) {
        overlays.find { it.id == selectedOverlayId } ?: overlays.firstOrNull()
    }

    val styles = listOf(
        "live_badge" to "شارة 🔴 LIVE",
        "neon_title" to "عنوان نيون PRISM",
        "lower_third" to "شريط سفلي",
        "minimal" to "نص بسيط"
    )

    val quickStickers = listOf(
        Triple("🔴 بث PRISM مباشر", "live_badge", true),
        Triple("🔔 اشترك في القناة", "sticker_amber", true),
        Triple("⚡ تنبيه دعم جديد", "neon_title", true),
        Triple("🔥 GG لقطة أسطورية", "live_badge", true),
        Triple("✨ تابع البث يومياً", "lower_third", true)
    )

    Column(
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Sub-mode switcher: Edit Text/Stickers | Text Animations | Fonts & Import
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            item {
                FilterChip(
                    selected = activeSubMode == 0,
                    onClick = { activeSubMode = 0 },
                    label = { Text("كتابة وملصقات") },
                    modifier = Modifier.testTag("text_submode_compose")
                )
            }
            item {
                FilterChip(
                    selected = activeSubMode == 1,
                    onClick = {
                        if (overlays.isEmpty()) {
                            onAddOverlay("Cut And Live ✨", "live_badge", false, false)
                        }
                        activeSubMode = 1
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text("حركة النص") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.secondary
                    ),
                    modifier = Modifier.testTag("text_submode_animation")
                )
            }
            item {
                FilterChip(
                    selected = activeSubMode == 2,
                    onClick = {
                        if (overlays.isEmpty()) {
                            onAddOverlay("Cut And Live ✨", "live_badge", false, false)
                        }
                        activeSubMode = 2
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.FontDownload,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text(stringResource(R.string.fonts_tab)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = Color.White
                    ),
                    modifier = Modifier.testTag("text_submode_fonts")
                )
            }
        }

        if (overlays.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(overlays, key = { it.id }) { overlay ->
                    val isSelected = selectedOverlay?.id == overlay.id
                    val animSummary = buildString {
                        val inLabel = TextInOutAnimation.fromId(overlay.inAnimationId).labelAr
                        val loopLabel = TextLoopAnimation.fromId(overlay.loopAnimationId)
                        append(inLabel)
                        if (loopLabel != TextLoopAnimation.NONE) {
                            append(" • ${loopLabel.labelAr}")
                        }
                    }
                    Surface(
                        onClick = {
                            onSelectOverlay(overlay.id)
                            onReplayAnimPreview()
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.secondaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant,
                        border = androidx.compose.foundation.BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.secondary
                            else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.testTag("overlay_chip_${overlay.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(overlay.text, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                                Text(
                                    text = animSummary,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                    maxLines = 1
                                )
                            }
                            IconButton(
                                onClick = { onPushOverlayToPrism(overlay) },
                                modifier = Modifier.testTag("push_overlay_prism_${overlay.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.BroadcastOnHome,
                                    contentDescription = stringResource(R.string.send_overlay_prism),
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(onClick = { onRemoveOverlay(overlay.id) }) {
                                Icon(
                                    imageVector = Icons.Filled.Delete,
                                    contentDescription = "حذف النص",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (activeSubMode == 2 && selectedOverlay != null) {
            FontPickerSection(
                overlay = selectedOverlay,
                availableFonts = availableFonts,
                resolveFontFamily = resolveFontFamily,
                onImportFontUri = onImportFontUri,
                onDeleteFont = onDeleteFont,
                onUpdateOverlay = onUpdateOverlay
            )
        } else if (activeSubMode == 1 && selectedOverlay != null) {
            TextAnimationPickerSection(
                overlay = selectedOverlay,
                activeTab = activeAnimTab,
                onSelectTab = onSelectAnimTab,
                onUpdateOverlay = onUpdateOverlay,
                onReplayPreview = onReplayAnimPreview
            )
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = draftText,
                    onValueChange = { draftText = it },
                    placeholder = { Text(stringResource(R.string.overlay_text_hint)) },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("overlay_text_input")
                )
                Button(
                    onClick = {
                        if (draftText.isNotBlank()) {
                            onAddOverlay(draftText, selectedStyle, false, false)
                            draftText = ""
                            activeSubMode = 1
                        }
                    },
                    modifier = Modifier.testTag("add_overlay_btn")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.add_text_overlay))
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(styles) { (id, label) ->
                    FilterChip(
                        selected = selectedStyle == id,
                        onClick = { selectedStyle = id },
                        label = { Text(label) }
                    )
                }
            }

            Text("ملصقات وشارات بث PRISM المتحركة:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(quickStickers) { (text, style, anim) ->
                    Surface(
                        onClick = {
                            onAddOverlay(text, style, true, anim)
                            activeSubMode = 1
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("quick_sticker_${text.take(4)}")
                    ) {
                        Text(
                            text = text,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PipToolPanel(
    pip: PipOverlayClip?,
    onPickPipUri: (Uri) -> Unit,
    onUpdatePip: (PipPosition?, Float?, Boolean?) -> Unit,
    onRemovePip: () -> Unit
) {
    val pipPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onPickPipUri(uri)
    }

    Column(
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("طبقة صورة داخل صورة (PIP / Facecam)", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(
                    onClick = {
                        pipPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                    },
                    modifier = Modifier.testTag("pick_pip_btn")
                ) {
                    Icon(Icons.Filled.PictureInPictureAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (pip == null) "إضافة PIP" else "تغيير")
                }
                if (pip != null) {
                    IconButton(onClick = onRemovePip, modifier = Modifier.testTag("remove_pip_btn")) {
                        Icon(Icons.Filled.Delete, contentDescription = "حذف PIP", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        if (pip != null) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(PipPosition.entries) { pos ->
                    FilterChip(
                        selected = pip.positionId == pos.id,
                        onClick = { onUpdatePip(pos, null, null) },
                        label = { Text(pos.labelAr) }
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("حجم الإطار:", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = pip.scaleFraction,
                    onValueChange = { onUpdatePip(null, it, null) },
                    valueRange = 0.20f..0.46f,
                    modifier = Modifier.weight(1f).padding(horizontal = 10.dp)
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("دائري", style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.width(4.dp))
                    Switch(
                        checked = pip.isCircular,
                        onCheckedChange = { onUpdatePip(null, null, it) }
                    )
                }
            }
        } else {
            Text(
                text = "أضف فيديو كاميرا أو لقطة ردة فعل فوق الفيديو الأساسي مع تحكم بالموضع والشكل الدائري.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SpeedToolPanel(
    selectedClip: TimelineClip?,
    onSetSpeed: (Float) -> Unit,
    onRotateClip: () -> Unit
) {
    val speeds = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
    Column(
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("سرعة التشغيل والتدوير", style = MaterialTheme.typography.labelLarge)
            OutlinedButton(onClick = onRotateClip, modifier = Modifier.testTag("rotate_clip_btn")) {
                Icon(Icons.Filled.RotateRight, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("تدوير 90°")
            }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(speeds) { speed ->
                val active = selectedClip?.speed == speed
                FilterChip(
                    selected = active,
                    onClick = { onSetSpeed(speed) },
                    label = { Text("${speed}x") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = Color.White
                    )
                )
            }
        }
    }
}

@Composable
private fun AudioToolPanel(
    musicVolume: Float,
    isMuted: Boolean,
    bgmTrack: BgmAudioTrack?,
    soundEffects: List<SoundEffectItem>,
    onSetMusicVolume: (Float) -> Unit,
    onToggleMute: () -> Unit,
    onPickBgmUri: (Uri) -> Unit,
    onSelectBuiltInBgm: (BuiltInBgmPreset) -> Unit,
    onUpdateBgmTrim: (Long, Long) -> Unit,
    onSetBgmVolume: (Float) -> Unit,
    onSetBgmFades: (Boolean?, Boolean?) -> Unit,
    onRemoveBgm: () -> Unit,
    onAddBuiltInSfx: (BuiltInSfxPreset) -> Unit,
    onAddCustomSfx: (Uri) -> Unit,
    onUpdateSfxVolume: (String, Float) -> Unit,
    onRemoveSfx: (String) -> Unit,
    onPreviewSfx: (SoundEffectItem) -> Unit,
    onPreviewPresetSfx: (BuiltInSfxPreset) -> Unit = {}
) {
    val studioColors = LocalStudioColors.current
    var activeAudioTab by remember { mutableStateOf(0) } // 0 = Music & Mix, 1 = Sound Effects

    val bgmPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) onPickBgmUri(uri)
    }

    val sfxPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) onAddCustomSfx(uri)
    }

    Column(
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Layer header + Video Track Balance
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = activeAudioTab == 0,
                    onClick = { activeAudioTab = 0 },
                    leadingIcon = { Icon(Icons.Filled.LibraryMusic, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("الموسيقى والمزج") },
                    modifier = Modifier.testTag("audio_tab_music")
                )
                FilterChip(
                    selected = activeAudioTab == 1,
                    onClick = { activeAudioTab = 1 },
                    leadingIcon = { Icon(Icons.Filled.GraphicEq, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = {
                        Text(if (soundEffects.isEmpty()) "المؤثرات الصوتية" else "المؤثرات (${soundEffects.size})")
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.secondary
                    ),
                    modifier = Modifier.testTag("audio_tab_sfx")
                )
            }

            IconButton(onClick = onToggleMute, modifier = Modifier.testTag("master_mute_btn")) {
                Icon(
                    imageVector = if (isMuted) Icons.Filled.VolumeOff else Icons.Filled.VolumeUp,
                    contentDescription = "كتم جميع المسارات",
                    tint = if (isMuted) MaterialTheme.colorScheme.error else studioColors.liveGreen
                )
            }
        }

        // Video Original Audio Level (Always visible for quick balancing against Music/SFX)
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "صوت الفيديو",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Slider(
                    value = if (isMuted) 0f else musicVolume,
                    onValueChange = onSetMusicVolume,
                    valueRange = 0f..1f,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp)
                        .testTag("video_audio_volume_slider")
                )
                Text(
                    text = if (isMuted) "0%" else "${(musicVolume * 100).toInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = studioColors.liveGreen
                )
            }
        }

        if (activeAudioTab == 0) {
            // Music Layer Section
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("طبقة الموسيقى (Background Music)", style = MaterialTheme.typography.labelLarge)
                OutlinedButton(
                    onClick = { bgmPicker.launch("audio/*") },
                    modifier = Modifier.testTag("pick_bgm_btn")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (bgmTrack == null) "من الجهاز" else "تغيير")
                }
            }

            // Built-in Royalty-free Loops
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(BuiltInBgmPreset.entries) { preset ->
                    val isCurrent = bgmTrack?.title == preset.labelAr
                    FilterChip(
                        selected = isCurrent,
                        onClick = { onSelectBuiltInBgm(preset) },
                        label = { Text("🎵 ${preset.labelAr}") },
                        modifier = Modifier.testTag("builtin_bgm_${preset.id}")
                    )
                }
            }

            if (bgmTrack != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        studioColors.broadcastAmber.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "🎵 ${bgmTrack.title}",
                                style = MaterialTheme.typography.labelLarge,
                                color = studioColors.broadcastAmber,
                                maxLines = 1,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = onRemoveBgm, modifier = Modifier.testTag("remove_bgm_btn")) {
                                Icon(Icons.Filled.Delete, contentDescription = "حذف الموسيقى", tint = MaterialTheme.colorScheme.error)
                            }
                        }

                        val maxAudio = bgmTrack.originalDurationMs.coerceAtLeast(1000L).toFloat()
                        RangeSlider(
                            value = bgmTrack.trimStartMs.toFloat()..bgmTrack.trimEndMs.toFloat(),
                            onValueChange = { onUpdateBgmTrim(it.start.toLong(), it.endInclusive.toLong()) },
                            valueRange = 0f..maxAudio
                        )

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("مستوى الموسيقى:", style = MaterialTheme.typography.labelMedium)
                            Slider(
                                value = if (isMuted) 0f else bgmTrack.volume,
                                onValueChange = onSetBgmVolume,
                                valueRange = 0f..1f,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 8.dp)
                                    .testTag("bgm_volume_slider")
                            )
                            Text(
                                text = if (isMuted) "0%" else "${(bgmTrack.volume * 100).toInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = studioColors.broadcastAmber
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = bgmTrack.fadeInEnabled,
                                onClick = { onSetBgmFades(!bgmTrack.fadeInEnabled, null) },
                                label = { Text("تلاشي دخول") }
                            )
                            FilterChip(
                                selected = bgmTrack.fadeOutEnabled,
                                onClick = { onSetBgmFades(null, !bgmTrack.fadeOutEnabled) },
                                label = { Text("تلاشي خروج") }
                            )
                        }
                    }
                }
            }
        } else {
            // Sound Effects (SFX) Layer Section
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("أضف مؤثراً عند موضع التشغيل:", style = MaterialTheme.typography.labelLarge)
                OutlinedButton(
                    onClick = { sfxPicker.launch("audio/*") },
                    modifier = Modifier.testTag("pick_custom_sfx_btn")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("استيراد مؤثر")
                }
            }

            QuickSfxPickerSection(
                onPreviewPreset = onPreviewPresetSfx,
                onAddPreset = onAddBuiltInSfx
            )

            if (soundEffects.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    soundEffects.forEach { sfx ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(sfx.title, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                                        Text(
                                            text = String.format(Locale.US, "عند %.1fث • %.1fث", sfx.startMs / 1000f, sfx.durationMs / 1000f),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                    Row {
                                        IconButton(
                                            onClick = { onPreviewSfx(sfx) },
                                            modifier = Modifier.testTag("preview_sfx_${sfx.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.PlayArrow,
                                                contentDescription = "تشغيل المؤثر",
                                                tint = studioColors.liveGreen
                                            )
                                        }
                                        IconButton(
                                            onClick = { onRemoveSfx(sfx.id) },
                                            modifier = Modifier.testTag("remove_sfx_${sfx.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Delete,
                                                contentDescription = "حذف المؤثر",
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("مستوى المؤثر:", style = MaterialTheme.typography.labelSmall)
                                    Slider(
                                        value = if (isMuted) 0f else sfx.volume,
                                        onValueChange = { onUpdateSfxVolume(sfx.id, it) },
                                        valueRange = 0f..1f,
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(horizontal = 8.dp)
                                    )
                                    Text(
                                        text = if (isMuted) "0%" else "${(sfx.volume * 100).toInt()}%",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                Text(
                    text = "اضغط على أي مؤثر صوتي لإضافته فوراً في طبقة الصوت عند موضع التشغيل والتحكم بمستواه.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun BackgroundToolPanel(
    selectedStyle: CanvasBackgroundStyle,
    onSelectBackground: (CanvasBackgroundStyle) -> Unit
) {
    Column(
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("خلفية الإطار (Canvas)", style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(CanvasBackgroundStyle.entries) { style ->
                FilterChip(
                    selected = selectedStyle == style,
                    onClick = { onSelectBackground(style) },
                    label = { Text(style.labelAr) }
                )
            }
        }
    }
}

@Composable
private fun ChromaKeyToolPanel(
    chromaKey: ChromaKeySettings,
    hasPip: Boolean,
    onUpdateChromaKey: (ChromaKeySettings) -> Unit,
    onSendChromaToPrism: () -> Unit
) {
    val studioColors = LocalStudioColors.current

    Column(
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoFixHigh,
                    contentDescription = null,
                    tint = studioColors.liveGreen
                )
                Column {
                    Text(
                        text = "طبقة كروما (الشاشة الخضراء)",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Text(
                        text = if (chromaKey.enabled) "مفعّلة • تعزل اللون وتظهر الخلفية في التصدير" else "أزل الخلفية الخضراء أو الزرقاء من الفيديو",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (chromaKey.enabled) studioColors.liveGreen else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Switch(
                checked = chromaKey.enabled,
                onCheckedChange = { enabled ->
                    onUpdateChromaKey(chromaKey.copy(enabled = enabled))
                },
                modifier = Modifier.testTag("editor_chroma_switch")
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("الطبقة المستهدفة:", style = MaterialTheme.typography.labelMedium)
            FilterChip(
                selected = chromaKey.targetLayer == "MAIN",
                onClick = { onUpdateChromaKey(chromaKey.copy(targetLayer = "MAIN")) },
                label = { Text("الفيديو الأساسي") },
                modifier = Modifier.testTag("chroma_target_main")
            )
            FilterChip(
                selected = chromaKey.targetLayer == "PIP",
                enabled = hasPip,
                onClick = { onUpdateChromaKey(chromaKey.copy(targetLayer = "PIP")) },
                label = { Text("طبقة PIP") },
                modifier = Modifier.testTag("chroma_target_pip")
            )
        }

        Text("لون العزل (Key Color):", style = MaterialTheme.typography.labelMedium)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(ChromaKeyColorPreset.entries) { preset ->
                val selected = chromaKey.presetId == preset.id
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color(preset.colorHex))
                            .border(
                                width = if (selected) 3.dp else 1.5.dp,
                                color = if (selected) Color.White else MaterialTheme.colorScheme.outline,
                                shape = CircleShape
                            )
                            .clickable {
                                onUpdateChromaKey(
                                    chromaKey.copy(
                                        enabled = true,
                                        presetId = preset.id,
                                        keyColorHex = preset.colorHex
                                    )
                                )
                            }
                            .testTag("chroma_color_${preset.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (selected) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = preset.labelAr,
                                tint = Color.Black,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Text(
                        text = preset.labelAr,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("التشابه (Similarity):", style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(126.dp))
                Slider(
                    value = chromaKey.similarity,
                    onValueChange = { onUpdateChromaKey(chromaKey.copy(similarity = it)) },
                    valueRange = 0.08f..0.75f,
                    modifier = Modifier.weight(1f).testTag("editor_chroma_similarity_slider")
                )
                Text("${(chromaKey.similarity * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = studioColors.liveGreen)
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("نعومة الحواف:", style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(126.dp))
                Slider(
                    value = chromaKey.smoothness,
                    onValueChange = { onUpdateChromaKey(chromaKey.copy(smoothness = it)) },
                    valueRange = 0.02f..0.55f,
                    modifier = Modifier.weight(1f).testTag("editor_chroma_smoothness_slider")
                )
                Text("${(chromaKey.smoothness * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = studioColors.prismCyan)
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("تقليل الانعكاس:", style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(126.dp))
                Slider(
                    value = chromaKey.spillSuppression,
                    onValueChange = { onUpdateChromaKey(chromaKey.copy(spillSuppression = it)) },
                    valueRange = 0f..1f,
                    modifier = Modifier.weight(1f).testTag("editor_chroma_spill_slider")
                )
                Text("${(chromaKey.spillSuppression * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = studioColors.broadcastAmber)
            }
        }

        OutlinedButton(
            onClick = onSendChromaToPrism,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("send_editor_chroma_to_prism_btn")
        ) {
            Icon(Icons.Filled.BroadcastOnHome, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("تطبيق نفس إعداد الكروما على بث PRISM Live")
        }
    }
}
