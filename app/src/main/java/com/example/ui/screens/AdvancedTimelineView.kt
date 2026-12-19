package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesomeMotion
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.ChromaKeyColorPreset
import com.example.model.ClipTransitionType
import com.example.model.SoundEffectItem
import com.example.model.TimelineClip
import com.example.model.VideoProject
import com.example.ui.theme.LocalStudioColors
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun AdvancedTimelineView(
    project: VideoProject,
    selectedClipId: String?,
    playheadMs: Long,
    isMergingClips: Boolean,
    onPlayheadChange: (Long) -> Unit,
    onSelectClip: (String) -> Unit,
    onBeginTrimDrag: () -> Unit,
    onTrimClipById: (String, Long, Long) -> Unit,
    onSplitAtPlayhead: () -> Unit,
    onMergeWithNext: () -> Unit,
    onMoveClip: (Int) -> Unit,
    onDuplicateClip: () -> Unit,
    onDeleteClip: () -> Unit,
    onCycleTransition: (String) -> Unit,
    onOpenTransitionPicker: (String) -> Unit = onCycleTransition,
    onSelectOverlay: (String) -> Unit,
    onOpenAudioTool: () -> Unit,
    onOpenQuickSfx: () -> Unit = onOpenAudioTool,
    onOpenChromaTool: () -> Unit = {},
    onAddMediaClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val studioColors = LocalStudioColors.current
    val density = LocalDensity.current
    var dpPerSecond by remember { mutableFloatStateOf(42f) }
    val pxPerSecond = with(density) { dpPerSecond.dp.toPx() }
    val pxPerMs = pxPerSecond / 1000f
    val dpPerMs = dpPerSecond / 1000f

    val totalDurationMs = project.totalDurationMs.coerceAtLeast(3_000L)
    val trackScrollState = rememberScrollState()
    val connectorWidthDp = 28.dp

    // Compute exact clip start/end x positions in dp so playhead & overlays line up
    val clipPlacements = remember(project.clips, dpPerMs) {
        var xDp = 0f
        var timeAcc = 0L
        project.clips.mapIndexed { idx, clip ->
            val widthDp = (clip.effectiveDurationMs * dpPerMs).coerceAtLeast(64f)
            val placement = Triple(clip, xDp, widthDp)
            xDp += widthDp + if (idx < project.clips.lastIndex) 28f else 0f
            timeAcc += clip.effectiveDurationMs
            placement
        }
    }
    val totalTrackWidthDp = ((clipPlacements.lastOrNull()?.let { it.second + it.third } ?: 260f) + 96f)
        .coerceAtLeast(320f)

    // Map global playheadMs onto timeline visual X (accounting for inter-clip connector gaps)
    val playheadOffsetDp = remember(project.clips, playheadMs, dpPerMs) {
        if (project.clips.isEmpty()) {
            (playheadMs * dpPerMs)
        } else {
            var timeAcc = 0L
            var xDp = 0f
            var resolvedX = 0f
            var found = false
            for ((idx, clip) in project.clips.withIndex()) {
                val dur = clip.effectiveDurationMs.coerceAtLeast(1L)
                val clipWidthDp = (dur * dpPerMs).coerceAtLeast(64f)
                if (playheadMs <= timeAcc + dur || idx == project.clips.lastIndex) {
                    val fraction = ((playheadMs - timeAcc).toFloat() / dur.toFloat()).coerceIn(0f, 1f)
                    resolvedX = xDp + clipWidthDp * fraction
                    found = true
                    break
                }
                timeAcc += dur
                xDp += clipWidthDp + 28f
            }
            if (found) resolvedX else xDp
        }
    }

    val selectedIndex = project.clips.indexOfFirst { it.id == selectedClipId }
    val canMerge = project.clips.size >= 2 && !isMergingClips
    val canMove = project.clips.size >= 2 && selectedIndex >= 0
    val hasClips = project.clips.isNotEmpty()

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = studioColors.timelineTrackBg,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .testTag("advanced_timeline_container")
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // 1. Timeline Header: Precision Timecode + Zoom In/Out + Add/Merge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = formatTimelineMs(playheadMs),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = "/ ${formatTimelineMs(project.totalDurationMs)} • ${project.clips.size} مقاطع",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (isMergingClips) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                            Text(
                                text = "دمج...",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { dpPerSecond = (dpPerSecond - 12f).coerceAtLeast(24f) },
                        modifier = Modifier.testTag("timeline_zoom_out_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ZoomOut,
                            contentDescription = "تصغير الخط الزمني",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Text(
                        text = String.format(Locale.US, "%.1fx", dpPerSecond / 42f),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    IconButton(
                        onClick = { dpPerSecond = (dpPerSecond + 12f).coerceAtMost(90f) },
                        modifier = Modifier.testTag("timeline_zoom_in_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ZoomIn,
                            contentDescription = "تكبير الخط الزمني",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // 2. Multi-Track Scrollable Timeline Canvas (forced LTR for accurate left->right time math)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(studioColors.timelineCanvasBg)
                        .horizontalScroll(trackScrollState)
                        .padding(vertical = 8.dp, horizontal = 14.dp)
                ) {
                    Column(
                        modifier = Modifier.width(totalTrackWidthDp.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // A) Interactive Time Ruler (Tap or drag to scrub playhead)
                        TimeRulerBar(
                            totalDurationMs = totalDurationMs,
                            dpPerMs = dpPerMs,
                            widthDp = totalTrackWidthDp,
                            onSeekRatio = { ratio ->
                                onPlayheadChange((ratio * project.totalDurationMs.coerceAtLeast(1L)).toLong())
                            }
                        )

                        // B) Track 1: Video Clips with Direct Trim Handles + Inter-Clip Transitions
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .height(68.dp)
                                .fillMaxWidth()
                        ) {
                            project.clips.forEachIndexed { idx, clip ->
                                val isSelected = clip.id == selectedClipId
                                val clipWidthDp = (clip.effectiveDurationMs * dpPerMs).coerceAtLeast(64f)

                                DraggableTimelineClipBlock(
                                    clip = clip,
                                    widthDp = clipWidthDp,
                                    isSelected = isSelected,
                                    pxPerMs = pxPerMs,
                                    onSelect = { onSelectClip(clip.id) },
                                    onBeginTrimDrag = onBeginTrimDrag,
                                    onTrimChanged = { newStart, newEnd ->
                                        onTrimClipById(clip.id, newStart, newEnd)
                                    }
                                )

                                if (idx < project.clips.lastIndex) {
                                    val trans = ClipTransitionType.fromId(clip.transitionId)
                                    val hasTransition = trans != ClipTransitionType.NONE
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .width(connectorWidthDp)
                                            .height(52.dp)
                                            .clickable { onOpenTransitionPicker(clip.id) }
                                            .testTag("timeline_transition_${clip.id}"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(22.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (hasTransition) MaterialTheme.colorScheme.secondaryContainer
                                                        else MaterialTheme.colorScheme.surfaceVariant
                                                    )
                                                    .border(
                                                        1.dp,
                                                        if (hasTransition) MaterialTheme.colorScheme.secondary
                                                        else MaterialTheme.colorScheme.outline,
                                                        CircleShape
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.AutoAwesomeMotion,
                                                    contentDescription = "تخصيص الانتقال: ${trans.labelAr}",
                                                    tint = if (hasTransition) MaterialTheme.colorScheme.secondary
                                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                            }
                                            if (hasTransition) {
                                                Text(
                                                    text = String.format(Locale.US, "%.1fs", clip.transitionDurationMs / 1000f),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.secondary,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(Modifier.width(8.dp))
                            Surface(
                                onClick = onAddMediaClick,
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)),
                                modifier = Modifier
                                    .size(width = 58.dp, height = 60.dp)
                                    .testTag("timeline_add_clip_btn")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Add,
                                        contentDescription = stringResource(R.string.add_media),
                                        tint = Color.White
                                    )
                                }
                            }
                        }

                        // C) Track 2: PIP, Chroma Key Effect Layer & Text / Sticker Overlays
                        if (project.overlays.isNotEmpty() || project.pipOverlay != null || project.chromaKey.enabled) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(horizontal = 6.dp)
                                ) {
                                    if (project.chromaKey.enabled) {
                                        val preset = ChromaKeyColorPreset.fromId(project.chromaKey.presetId)
                                        Box(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(studioColors.liveGreenContainer)
                                                .border(1.dp, studioColors.liveGreen.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                                                .clickable { onOpenChromaTool() }
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                                .testTag("timeline_chroma_layer_chip")
                                        ) {
                                            Text(
                                                text = "🟩 كروما: ${preset.labelAr}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = studioColors.liveGreen,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                    project.pipOverlay?.let { pip ->
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(MaterialTheme.colorScheme.primaryContainer)
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Text("PIP ${pip.title}", style = MaterialTheme.typography.labelSmall, color = Color.White, maxLines = 1)
                                        }
                                    }
                                    project.overlays.forEach { overlay ->
                                        Box(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(MaterialTheme.colorScheme.secondaryContainer)
                                                .clickable { onSelectOverlay(overlay.id) }
                                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = "${if (overlay.isSticker) "★" else "T"} ${overlay.text}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.secondary,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // D) Track 3: Music & SFX Layer
                        AudioTimelineTrackBar(
                            volume = if (project.masterMute) 0f else (project.bgmTrack?.volume ?: project.musicVolume),
                            isMuted = project.masterMute,
                            bgmLabel = project.bgmTrack?.title,
                            sfxItems = project.soundEffects,
                            totalDurationMs = totalDurationMs,
                            dpPerMs = dpPerMs,
                            onClick = onOpenAudioTool
                        )
                    }

                    // E) Playhead Needle Overlay spanning all tracks
                    val needlePx = with(density) { playheadOffsetDp.dp.toPx() }
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(needlePx.roundToInt() - 6, 0) }
                            .width(12.dp)
                            .matchParentSize(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(Color.White)
                                    .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
                            )
                            Box(
                                modifier = Modifier
                                    .width(2.dp)
                                    .fillMaxHeight()
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                        }
                    }
                }
            }

            // 3. Tactile Quick-Action Bar for Trim / Split / Merge / Reorder / Duplicate / Delete
            LazyRow(
                contentPadding = PaddingValues(horizontal = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                item {
                    TimelineQuickActionChip(
                        label = "تجزئة هنا",
                        icon = Icons.Filled.ContentCut,
                        enabled = hasClips,
                        accentColor = MaterialTheme.colorScheme.primary,
                        tag = "timeline_quick_split_btn",
                        onClick = onSplitAtPlayhead
                    )
                }
                item {
                    TimelineQuickActionChip(
                        label = "دمج مع التالي",
                        icon = Icons.Filled.Link,
                        enabled = canMerge,
                        accentColor = MaterialTheme.colorScheme.secondary,
                        tag = "timeline_quick_merge_btn",
                        onClick = onMergeWithNext
                    )
                }
                item {
                    TimelineQuickActionChip(
                        label = "إضافة فيديو",
                        icon = Icons.Filled.Add,
                        enabled = true,
                        accentColor = studioColors.liveGreen,
                        tag = "timeline_quick_add_btn",
                        onClick = onAddMediaClick
                    )
                }
                item {
                    TimelineQuickActionChip(
                        label = "مؤثر صوتي",
                        icon = Icons.Filled.GraphicEq,
                        enabled = true,
                        accentColor = MaterialTheme.colorScheme.secondary,
                        tag = "timeline_quick_sfx_btn",
                        onClick = onOpenQuickSfx
                    )
                }
                item {
                    TimelineQuickActionChip(
                        label = "تكرار",
                        icon = Icons.Filled.ContentCopy,
                        enabled = selectedIndex >= 0,
                        accentColor = MaterialTheme.colorScheme.tertiary,
                        tag = "timeline_quick_duplicate_btn",
                        onClick = onDuplicateClip
                    )
                }
                item {
                    TimelineQuickActionChip(
                        label = "تقديم",
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        enabled = canMove && selectedIndex > 0,
                        accentColor = MaterialTheme.colorScheme.onSurface,
                        tag = "timeline_quick_move_back_btn",
                        onClick = { onMoveClip(-1) }
                    )
                }
                item {
                    TimelineQuickActionChip(
                        label = "تأخير",
                        icon = Icons.AutoMirrored.Filled.ArrowForward,
                        enabled = canMove && selectedIndex < project.clips.lastIndex,
                        accentColor = MaterialTheme.colorScheme.onSurface,
                        tag = "timeline_quick_move_fwd_btn",
                        onClick = { onMoveClip(1) }
                    )
                }
                item {
                    TimelineQuickActionChip(
                        label = "حذف",
                        icon = Icons.Filled.Delete,
                        enabled = selectedIndex >= 0,
                        accentColor = MaterialTheme.colorScheme.error,
                        tag = "timeline_quick_delete_btn",
                        onClick = onDeleteClip
                    )
                }
            }
        }
    }
}

@Composable
private fun TimeRulerBar(
    totalDurationMs: Long,
    dpPerMs: Float,
    widthDp: Float,
    onSeekRatio: (Float) -> Unit
) {
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val tickColor = MaterialTheme.colorScheme.outline

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(22.dp)
            .pointerInput(totalDurationMs, widthDp) {
                detectTapGestures { offset ->
                    val ratio = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onSeekRatio(ratio)
                }
            }
            .pointerInput(totalDurationMs, widthDp) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val ratio = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onSeekRatio(ratio)
                }
            }
            .testTag("timeline_ruler_bar")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stepMs = 1_000L
            var t = 0L
            while (t <= totalDurationMs) {
                val x = (t * dpPerMs).dp.toPx()
                if (x > size.width) break
                val isMajor = t % 2_000L == 0L
                drawLine(
                    color = if (isMajor) labelColor else tickColor,
                    start = Offset(x, size.height - if (isMajor) 12.dp.toPx() else 6.dp.toPx()),
                    end = Offset(x, size.height),
                    strokeWidth = if (isMajor) 1.5.dp.toPx() else 1.dp.toPx()
                )
                t += stepMs
            }
        }
        Row(modifier = Modifier.fillMaxWidth()) {
            val secCount = ((totalDurationMs / 2_000L).toInt()).coerceAtLeast(1)
            for (s in 0..secCount) {
                val targetX = (s * 2_000L * dpPerMs)
                if (targetX < widthDp - 24f) {
                    Text(
                        text = "${s * 2}s",
                        style = MaterialTheme.typography.labelSmall,
                        color = labelColor,
                        modifier = Modifier.width((2_000L * dpPerMs).dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun DraggableTimelineClipBlock(
    clip: TimelineClip,
    widthDp: Float,
    isSelected: Boolean,
    pxPerMs: Float,
    onSelect: () -> Unit,
    onBeginTrimDrag: () -> Unit,
    onTrimChanged: (Long, Long) -> Unit
) {
    val latestClip by rememberUpdatedState(clip)
    val latestPxPerMs by rememberUpdatedState(pxPerMs)
    val handleWidthDp = 16.dp

    Box(
        modifier = Modifier
            .width(widthDp.dp)
            .height(62.dp)
            .clip(RoundedCornerShape(10.dp))
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onSelect)
            .testTag("timeline_clip_${clip.id}")
    ) {
        when (clip.drawableResName) {
            "img_sample_gaming" -> Image(
                painter = painterResource(R.drawable.img_sample_gaming),
                contentDescription = clip.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            "img_sample_vlog" -> Image(
                painter = painterResource(R.drawable.img_sample_vlog),
                contentDescription = clip.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            else -> AsyncImage(
                model = clip.uriString,
                contentDescription = clip.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = 0.25f), Color.Black.copy(alpha = 0.65f))
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = if (isSelected) 18.dp else 6.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = clip.title,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = String.format(Locale.US, "%.1fs • %sx", clip.effectiveDurationMs / 1000f, clip.speed),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary,
                maxLines = 1
            )
        }

        if (isSelected) {
            // Left Trim Handle (adjusts trimStartMs)
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .minimumInteractiveComponentSize()
                    .width(handleWidthDp)
                    .fillMaxHeight()
                    .background(MaterialTheme.colorScheme.primary)
                    .pointerInput(clip.id) {
                        var startAtDrag = 0L
                        var endAtDrag = 0L
                        var accumPx = 0f
                        detectHorizontalDragGestures(
                            onDragStart = {
                                startAtDrag = latestClip.trimStartMs
                                endAtDrag = latestClip.trimEndMs
                                accumPx = 0f
                                onBeginTrimDrag()
                            },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                accumPx += dragAmount
                                val deltaMs = ((accumPx / latestPxPerMs.coerceAtLeast(0.01f)) * latestClip.speed).toLong()
                                val newStart = (startAtDrag + deltaMs)
                                    .coerceIn(0L, (endAtDrag - 500L).coerceAtLeast(0L))
                                onTrimChanged(newStart, endAtDrag)
                            }
                        )
                    }
                    .testTag("timeline_trim_start_${clip.id}"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(22.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                )
            }

            // Right Trim Handle (adjusts trimEndMs)
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .minimumInteractiveComponentSize()
                    .width(handleWidthDp)
                    .fillMaxHeight()
                    .background(MaterialTheme.colorScheme.primary)
                    .pointerInput(clip.id) {
                        var startAtDrag = 0L
                        var endAtDrag = 0L
                        var accumPx = 0f
                        detectHorizontalDragGestures(
                            onDragStart = {
                                startAtDrag = latestClip.trimStartMs
                                endAtDrag = latestClip.trimEndMs
                                accumPx = 0f
                                onBeginTrimDrag()
                            },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                accumPx += dragAmount
                                val deltaMs = ((accumPx / latestPxPerMs.coerceAtLeast(0.01f)) * latestClip.speed).toLong()
                                val newEnd = (endAtDrag + deltaMs)
                                    .coerceIn(startAtDrag + 500L, latestClip.originalDurationMs.coerceAtLeast(startAtDrag + 500L))
                                onTrimChanged(startAtDrag, newEnd)
                            }
                        )
                    }
                    .testTag("timeline_trim_end_${clip.id}"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(22.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                )
            }
        }
    }
}

@Composable
private fun AudioTimelineTrackBar(
    volume: Float,
    isMuted: Boolean,
    bgmLabel: String?,
    sfxItems: List<SoundEffectItem>,
    totalDurationMs: Long,
    dpPerMs: Float,
    onClick: () -> Unit
) {
    val barColor = if (isMuted) MaterialTheme.colorScheme.error.copy(alpha = 0.4f)
    else MaterialTheme.colorScheme.tertiary

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .height(40.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.72f))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp)
            .testTag("timeline_audio_layer"),
        contentAlignment = Alignment.CenterStart
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val barCount = 52
            val step = size.width / barCount
            val heights = listOf(0.35f, 0.7f, 0.5f, 0.9f, 0.6f, 0.4f, 0.8f, 0.95f, 0.45f, 0.72f)
            for (i in 0 until barCount) {
                val hRatio = heights[i % heights.size] * (0.2f + 0.8f * volume)
                val barH = size.height * hRatio
                val x = i * step + step * 0.25f
                val top = (size.height - barH) / 2f
                drawLine(color = barColor, start = Offset(x, top), end = Offset(x, top + barH), strokeWidth = (step * 0.45f).coerceAtLeast(2f))
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.Black.copy(alpha = 0.75f))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = if (!bgmLabel.isNullOrBlank()) "🎵 $bgmLabel" else "+ موسيقى ومؤثرات",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.tertiary,
                    maxLines = 1
                )
            }
            sfxItems.forEach { sfx ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.9f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = String.format(Locale.US, "%s • %.1fs", sfx.title.take(10), sfx.startMs / 1000f),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun TimelineQuickActionChip(
    label: String,
    icon: ImageVector,
    enabled: Boolean,
    accentColor: Color,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(10.dp),
        color = if (enabled) accentColor.copy(alpha = 0.14f)
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(
            width = 1.dp,
            color = if (enabled) accentColor.copy(alpha = 0.5f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        ),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (enabled) accentColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (enabled) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                maxLines = 1
            )
        }
    }
}

private fun formatTimelineMs(ms: Long): String {
    val safe = ms.coerceAtLeast(0L)
    val totalSeconds = safe / 1000L
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    val tenths = (safe % 1000L) / 100L
    return String.format(Locale.US, "%02d:%02d.%d", minutes, seconds, tenths)
}
