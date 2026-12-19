package com.example.ui.screens

import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.AutoAwesomeMotion
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.BroadcastOnHome
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FilterVintage
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.example.R
import com.example.media.ChromaKeyGlEffect
import com.example.media.createChromaKeyAgslRenderEffect
import com.example.model.AspectRatioOption
import com.example.model.BuiltInBgmPreset
import com.example.model.BuiltInSfxPreset
import com.example.model.CanvasBackgroundStyle
import com.example.model.ChromaKeyColorPreset
import com.example.model.ChromaKeySettings
import com.example.model.ClipTransitionType
import com.example.model.CustomFontItem
import com.example.model.EditorTemplatePreset
import com.example.model.EditorToolTab
import com.example.model.PipPosition
import com.example.model.PrismConnectionStatus
import com.example.model.PrismLiveState
import com.example.model.SoundEffectItem
import com.example.model.TextAnimationTrackTab
import com.example.model.TextOverlayItem
import com.example.model.TimelineClip
import com.example.model.VideoFilterPreset
import com.example.model.VideoProject
import com.example.ui.components.ThemeCycleIconButton
import com.example.ui.theme.LocalStudioColors
import com.example.ui.theme.StudioThemeMode
import kotlinx.coroutines.delay
import java.util.Locale

@OptIn(UnstableApi::class)
@Composable
fun EditorScreen(
    project: VideoProject,
    selectedClipId: String?,
    selectedOverlayId: String?,
    activeToolTab: EditorToolTab,
    playheadMs: Long,
    isPlaying: Boolean,
    showSafeZones: Boolean,
    canUndo: Boolean,
    canRedo: Boolean,
    prismState: PrismLiveState,
    onRenameProject: (String) -> Unit,
    onAppendMedia: (List<Uri>) -> Unit,
    onSelectClip: (String) -> Unit,
    onSelectToolTab: (EditorToolTab) -> Unit,
    onPlayheadChange: (Long) -> Unit,
    onTogglePlaying: (Boolean) -> Unit,
    onToggleSafeZones: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onSelectAspectRatio: (AspectRatioOption) -> Unit,
    onSelectLinkedScene: (String) -> Unit,
    onUpdateTrim: (Long, Long) -> Unit,
    onBeginTrimDrag: () -> Unit,
    onTrimClipById: (String, Long, Long) -> Unit,
    onMoveClip: (Int) -> Unit,
    onDuplicateClip: () -> Unit,
    onMergeWithNext: () -> Unit,
    onCycleTransition: (String) -> Unit,
    isMergingClips: Boolean,
    onSelectTransition: (ClipTransitionType) -> Unit,
    onSetClipTransition: (String, ClipTransitionType) -> Unit = { _, t -> onSelectTransition(t) },
    onSetClipTransitionDuration: (String, Long) -> Unit = { _, _ -> },
    onApplyTransitionToAll: (ClipTransitionType, Long) -> Unit = { _, _ -> },
    onPreviewTransition: (String) -> Unit = {},
    onSplitClip: () -> Unit,
    onDeleteClip: () -> Unit,
    onSelectFilter: (VideoFilterPreset) -> Unit,
    onAddOverlay: (String, String, Boolean, Boolean) -> Unit,
    onSelectOverlay: (String?) -> Unit,
    onUpdateOverlay: (TextOverlayItem) -> Unit,
    onRemoveOverlay: (String) -> Unit,
    onPushOverlayToPrism: (TextOverlayItem) -> Unit,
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
    onAddBuiltInSfx: (BuiltInSfxPreset, (SoundEffectItem) -> Unit) -> Unit,
    onAddCustomSfx: (Uri, (SoundEffectItem) -> Unit) -> Unit,
    onPrepareSfxPreview: (BuiltInSfxPreset, (Uri) -> Unit) -> Unit = { _, _ -> },
    onUpdateSfxVolume: (String, Float) -> Unit,
    onRemoveSfx: (String) -> Unit,
    onSelectBackground: (CanvasBackgroundStyle) -> Unit,
    onUpdateChromaKey: (ChromaKeySettings) -> Unit,
    onSendChromaToPrism: () -> Unit,
    onPushActiveClipToPrism: () -> Unit,
    onApplyTemplate: (EditorTemplatePreset, Boolean) -> Unit = { _, _ -> },
    themeMode: StudioThemeMode = StudioThemeMode.MIDNIGHT_STUDIO,
    onSelectThemeMode: (StudioThemeMode) -> Unit = {},
    onOpenExportSheet: () -> Unit,
    onOpenPrismConsole: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val studioColors = LocalStudioColors.current
    var showRenameDialog by remember { mutableStateOf(false) }
    var showQuickSfxSheet by remember { mutableStateOf(false) }
    var transitionSheetClipId by remember { mutableStateOf<String?>(null) }
    var activeAnimTab by remember { mutableStateOf(TextAnimationTrackTab.IN) }
    var animPreviewTrigger by remember { mutableIntStateOf(0) }

    val mediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 10)
    ) { uris ->
        if (uris.isNotEmpty()) onAppendMedia(uris)
    }

    val selectedClip = remember(project.clips, selectedClipId) {
        project.clips.find { it.id == selectedClipId } ?: project.clips.firstOrNull()
    }

    val activePlaybackState = remember(project.clips, playheadMs) {
        var acc = 0L
        var prevClip: TimelineClip? = null
        var result = ActivePlaybackSnapshot(
            clip = project.clips.firstOrNull(),
            prevClip = null,
            localClipPositionMs = 0L,
            clipElapsedMs = 0L,
            clipRemainingMs = 0L
        )
        for (idx in project.clips.indices) {
            val clip = project.clips[idx]
            val dur = clip.effectiveDurationMs
            if (playheadMs <= acc + dur || idx == project.clips.lastIndex) {
                val elapsed = (playheadMs - acc).coerceAtLeast(0L)
                val localOffset = (elapsed * clip.speed).toLong()
                val remaining = (acc + dur - playheadMs).coerceAtLeast(0L)
                result = ActivePlaybackSnapshot(
                    clip = clip,
                    prevClip = prevClip,
                    localClipPositionMs = (clip.trimStartMs + localOffset).coerceAtMost(clip.trimEndMs),
                    clipElapsedMs = elapsed,
                    clipRemainingMs = remaining
                )
                break
            }
            prevClip = clip
            acc += dur
        }
        result
    }
    val activeClipAtPlayhead = activePlaybackState.clip
    val localClipPositionMs = activePlaybackState.localClipPositionMs
    val clipRemainingMs = activePlaybackState.clipRemainingMs

    val exoPlayer = remember {
        ExoPlayer.Builder(context).build().apply { repeatMode = Player.REPEAT_MODE_ONE }
    }
    val bgmPlayer = remember {
        ExoPlayer.Builder(context).build().apply { repeatMode = Player.REPEAT_MODE_ALL }
    }
    val pipPlayer = remember {
        ExoPlayer.Builder(context).build().apply {
            repeatMode = Player.REPEAT_MODE_ALL
            volume = 0f
        }
    }
    val sfxPlayer = remember {
        ExoPlayer.Builder(context).build().apply {
            repeatMode = Player.REPEAT_MODE_OFF
        }
    }
    var triggeredSfxIds by remember { mutableStateOf(emptySet<String>()) }

    val previewSoundEffect: (SoundEffectItem) -> Unit = { sfx ->
        sfxPlayer.setMediaItem(MediaItem.fromUri(Uri.parse(sfx.uriString)))
        sfxPlayer.volume = if (project.masterMute) 0f else sfx.volume
        sfxPlayer.prepare()
        sfxPlayer.seekTo(0L)
        sfxPlayer.play()
    }

    val previewPresetSfx: (BuiltInSfxPreset) -> Unit = { preset ->
        onPrepareSfxPreview(preset) { uri ->
            sfxPlayer.setMediaItem(MediaItem.fromUri(uri))
            sfxPlayer.volume = if (project.masterMute) 0f else 0.85f
            sfxPlayer.prepare()
            sfxPlayer.seekTo(0L)
            sfxPlayer.play()
        }
    }

    val quickSfxImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) onAddCustomSfx(uri, previewSoundEffect)
    }

    DisposableEffect(Unit) {
        onDispose {
            exoPlayer.release()
            bgmPlayer.release()
            pipPlayer.release()
            sfxPlayer.release()
        }
    }

    LaunchedEffect(
        activeClipAtPlayhead?.id,
        activeClipAtPlayhead?.uriString,
        activeClipAtPlayhead?.isImage,
        project.chromaKey,
        project.backgroundStyle
    ) {
        if (activeClipAtPlayhead != null && !activeClipAtPlayhead.isImage) {
            val videoEffects = if (project.chromaKey.enabled && project.chromaKey.targetLayer == "MAIN") {
                listOf(
                    ChromaKeyGlEffect(
                        settings = project.chromaKey,
                        backgroundStyle = project.backgroundStyle,
                        transparentBackground = false
                    )
                )
            } else {
                emptyList()
            }
            exoPlayer.stop()
            exoPlayer.setVideoEffects(videoEffects)
            exoPlayer.setMediaItem(MediaItem.fromUri(Uri.parse(activeClipAtPlayhead.uriString)))
            exoPlayer.prepare()
            exoPlayer.seekTo(localClipPositionMs)
        } else {
            exoPlayer.pause()
        }
    }

    LaunchedEffect(project.bgmTrack?.uriString, project.bgmTrack?.trimStartMs, project.bgmTrack?.trimEndMs) {
        val bgm = project.bgmTrack
        if (bgm != null) {
            val item = MediaItem.Builder()
                .setUri(Uri.parse(bgm.uriString))
                .setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(bgm.trimStartMs)
                        .setEndPositionMs(bgm.trimEndMs.coerceAtLeast(bgm.trimStartMs + 500L))
                        .build()
                )
                .build()
            bgmPlayer.setMediaItem(item)
            bgmPlayer.prepare()
        } else {
            bgmPlayer.pause()
        }
    }

    LaunchedEffect(
        project.pipOverlay?.uriString,
        project.pipOverlay?.isImage,
        project.chromaKey,
        project.backgroundStyle
    ) {
        val pip = project.pipOverlay
        if (pip != null && !pip.isImage) {
            val pipEffects = if (project.chromaKey.enabled && project.chromaKey.targetLayer == "PIP") {
                listOf(
                    ChromaKeyGlEffect(
                        settings = project.chromaKey,
                        backgroundStyle = project.backgroundStyle,
                        transparentBackground = true
                    )
                )
            } else {
                emptyList()
            }
            pipPlayer.stop()
            pipPlayer.setVideoEffects(pipEffects)
            pipPlayer.setMediaItem(MediaItem.fromUri(Uri.parse(pip.uriString)))
            pipPlayer.prepare()
        } else {
            pipPlayer.pause()
        }
    }

    LaunchedEffect(activeClipAtPlayhead?.speed, project.masterMute, project.musicVolume, project.bgmTrack?.volume) {
        val speed = activeClipAtPlayhead?.speed ?: 1.0f
        exoPlayer.playbackParameters = PlaybackParameters(speed)
        exoPlayer.volume = if (project.masterMute) 0f else project.musicVolume
        bgmPlayer.volume = if (project.masterMute) 0f else (project.bgmTrack?.volume ?: 0f)
    }

    LaunchedEffect(isPlaying, activeClipAtPlayhead?.id, project.bgmTrack?.uriString, project.pipOverlay?.uriString) {
        if (activeClipAtPlayhead != null && !activeClipAtPlayhead.isImage) {
            if (isPlaying) exoPlayer.play() else exoPlayer.pause()
        }
        if (project.bgmTrack != null) {
            if (isPlaying) bgmPlayer.play() else bgmPlayer.pause()
        }
        if (project.pipOverlay != null && !project.pipOverlay.isImage) {
            if (isPlaying) pipPlayer.play() else pipPlayer.pause()
        }
        if (!isPlaying) {
            triggeredSfxIds = emptySet()
        }
    }

    LaunchedEffect(playheadMs, isPlaying, project.soundEffects, project.masterMute) {
        if (!isPlaying) return@LaunchedEffect
        if (playheadMs <= 150L) {
            triggeredSfxIds = emptySet()
        }
        val toTrigger = project.soundEffects.firstOrNull { sfx ->
            sfx.id !in triggeredSfxIds &&
                playheadMs >= sfx.startMs &&
                playheadMs <= sfx.startMs + 250L
        }
        if (toTrigger != null) {
            triggeredSfxIds = triggeredSfxIds + toTrigger.id
            previewSoundEffect(toTrigger)
        }
    }

    LaunchedEffect(isPlaying, project.totalDurationMs) {
        if (isPlaying && project.totalDurationMs > 0L) {
            while (true) {
                delay(100L)
                val next = playheadMs + 100L
                if (next >= project.totalDurationMs) {
                    onPlayheadChange(0L)
                    onTogglePlaying(false)
                    break
                } else {
                    onPlayheadChange(next)
                }
            }
        }
    }

    if (showRenameDialog) {
        var nameInput by remember { mutableStateOf(project.title) }
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text("تسمية المشروع") },
            text = {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    singleLine = true,
                    label = { Text("اسم المشروع") }
                )
            },
            confirmButton = {
                Button(onClick = {
                    onRenameProject(nameInput)
                    showRenameDialog = false
                }) { Text("حفظ") }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) { Text("إلغاء") }
            }
        )
    }

    transitionSheetClipId?.let { targetClipId ->
        val idx = project.clips.indexOfFirst { it.id == targetClipId }
        val targetClip = project.clips.getOrNull(idx)
        if (targetClip != null) {
            TransitionPickerBottomSheet(
                clip = targetClip,
                nextClipTitle = project.clips.getOrNull(idx + 1)?.title,
                onSelectTransition = { type -> onSetClipTransition(targetClip.id, type) },
                onChangeDurationMs = { dur -> onSetClipTransitionDuration(targetClip.id, dur) },
                onApplyToAll = onApplyTransitionToAll,
                onPreviewTransition = { onPreviewTransition(targetClip.id) },
                onDismiss = { transitionSheetClipId = null }
            )
        } else {
            transitionSheetClipId = null
        }
    }

    if (showQuickSfxSheet) {
        QuickSfxLibrarySheet(
            playheadMs = playheadMs,
            addedCount = project.soundEffects.size,
            onPreviewPreset = previewPresetSfx,
            onAddPreset = { preset -> onAddBuiltInSfx(preset, previewSoundEffect) },
            onImportCustomSfx = { quickSfxImportLauncher.launch("audio/*") },
            onDismiss = { showQuickSfxSheet = false }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { showRenameDialog = true }
                    .padding(vertical = 6.dp, horizontal = 4.dp)
            ) {
                Text(
                    text = project.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Spacer(Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Filled.Edit,
                    contentDescription = "تعديل الاسم",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ThemeCycleIconButton(
                    currentMode = themeMode,
                    onSelectMode = onSelectThemeMode
                )
                val prismOnline = prismState.status == PrismConnectionStatus.CONNECTED ||
                    prismState.status == PrismConnectionStatus.SANDBOX_PREVIEW
                Surface(
                    onClick = { if (prismOnline) onPushActiveClipToPrism() else onOpenPrismConsole() },
                    shape = CircleShape,
                    color = if (prismOnline) MaterialTheme.colorScheme.secondaryContainer
                    else MaterialTheme.colorScheme.surfaceVariant,
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.secondary.copy(alpha = 0.6f)
                    ),
                    modifier = Modifier.testTag("editor_push_prism_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.BroadcastOnHome,
                            contentDescription = stringResource(R.string.push_to_prism),
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (prismOnline) "بث لـ PRISM" else "ربط PRISM",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Button(
                    onClick = onOpenExportSheet,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier.testTag("editor_export_btn")
                ) {
                    Text(stringResource(R.string.export_video))
                }
            }
        }

        Column(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            PreviewCanvasStage(
                project = project,
                activeClip = activeClipAtPlayhead,
                prevClip = activePlaybackState.prevClip,
                clipElapsedMs = activePlaybackState.clipElapsedMs,
                clipRemainingMs = clipRemainingMs,
                playheadMs = playheadMs,
                isPlaying = isPlaying,
                selectedOverlayId = selectedOverlayId,
                activeAnimTab = activeAnimTab,
                animPreviewTrigger = animPreviewTrigger,
                showSafeZones = showSafeZones,
                availableFonts = availableFonts,
                resolveFontFamily = resolveFontFamily,
                exoPlayer = exoPlayer,
                pipPlayer = pipPlayer,
                onPickMedia = {
                    mediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                }
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilledTonalIconButton(
                        onClick = { onTogglePlaying(!isPlaying) },
                        modifier = Modifier.testTag("editor_play_pause_btn")
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (isPlaying) "إيقاف" else "تشغيل"
                        )
                    }
                    Text(
                        text = "${formatTimecode(playheadMs)} / ${formatTimecode(project.totalDurationMs)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(onClick = onUndo, enabled = canUndo, modifier = Modifier.testTag("editor_undo_btn")) {
                        Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "تراجع")
                    }
                    IconButton(onClick = onRedo, enabled = canRedo, modifier = Modifier.testTag("editor_redo_btn")) {
                        Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = "إعادة")
                    }
                    IconButton(onClick = onToggleSafeZones, modifier = Modifier.testTag("toggle_safe_zones_btn")) {
                        Icon(
                            imageVector = Icons.Filled.GridOn,
                            contentDescription = "خطوط أمان البث",
                            tint = if (showSafeZones) MaterialTheme.colorScheme.secondary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onSplitClip, modifier = Modifier.testTag("transport_split_btn")) {
                        Icon(
                            imageVector = Icons.Filled.ContentCut,
                            contentDescription = stringResource(R.string.tool_split),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            AdvancedTimelineView(
                project = project,
                selectedClipId = selectedClip?.id,
                playheadMs = playheadMs,
                isMergingClips = isMergingClips,
                onPlayheadChange = {
                    onPlayheadChange(it)
                    if (activeClipAtPlayhead != null && !activeClipAtPlayhead.isImage) {
                        exoPlayer.seekTo(it)
                    }
                },
                onSelectClip = onSelectClip,
                onBeginTrimDrag = onBeginTrimDrag,
                onTrimClipById = onTrimClipById,
                onSplitAtPlayhead = onSplitClip,
                onMergeWithNext = onMergeWithNext,
                onMoveClip = onMoveClip,
                onDuplicateClip = onDuplicateClip,
                onDeleteClip = onDeleteClip,
                onCycleTransition = onCycleTransition,
                onOpenTransitionPicker = { clipId ->
                    onSelectClip(clipId)
                    transitionSheetClipId = clipId
                },
                onSelectOverlay = { overlayId ->
                    onSelectOverlay(overlayId)
                    onSelectToolTab(EditorToolTab.TEXT)
                    animPreviewTrigger++
                },
                onOpenAudioTool = { onSelectToolTab(EditorToolTab.AUDIO) },
                onOpenQuickSfx = { showQuickSfxSheet = true },
                onOpenChromaTool = { onSelectToolTab(EditorToolTab.CHROMA) },
                onAddMediaClick = {
                    mediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                }
            )

            Spacer(Modifier.height(8.dp))

            EditorToolControlPanel(
                activeTab = activeToolTab,
                project = project,
                selectedClip = selectedClip,
                selectedOverlayId = selectedOverlayId,
                activeAnimTab = activeAnimTab,
                prismScenes = prismState.scenes,
                onSelectAspectRatio = onSelectAspectRatio,
                onSelectLinkedScene = onSelectLinkedScene,
                onUpdateTrim = onUpdateTrim,
                onMoveClip = onMoveClip,
                onSelectTransition = onSelectTransition,
                onOpenTransitionPicker = { clipId ->
                    onSelectClip(clipId)
                    transitionSheetClipId = clipId
                },
                onSplitClip = onSplitClip,
                onDeleteClip = onDeleteClip,
                onSelectFilter = onSelectFilter,
                onAddOverlay = onAddOverlay,
                onSelectOverlay = onSelectOverlay,
                onUpdateOverlay = onUpdateOverlay,
                onRemoveOverlay = onRemoveOverlay,
                onPushOverlayToPrism = onPushOverlayToPrism,
                onSelectAnimTab = { tab ->
                    activeAnimTab = tab
                    animPreviewTrigger++
                },
                onReplayAnimPreview = { animPreviewTrigger++ },
                availableFonts = availableFonts,
                resolveFontFamily = resolveFontFamily,
                onImportFontUri = onImportFontUri,
                onDeleteFont = onDeleteFont,
                onPickPipUri = onPickPipUri,
                onUpdatePip = onUpdatePip,
                onRemovePip = onRemovePip,
                onSetSpeed = onSetSpeed,
                onRotateClip = onRotateClip,
                onSetMusicVolume = onSetMusicVolume,
                onToggleMute = onToggleMute,
                onPickBgmUri = onPickBgmUri,
                onSelectBuiltInBgm = onSelectBuiltInBgm,
                onUpdateBgmTrim = onUpdateBgmTrim,
                onSetBgmVolume = onSetBgmVolume,
                onSetBgmFades = onSetBgmFades,
                onRemoveBgm = onRemoveBgm,
                onAddBuiltInSfx = { preset -> onAddBuiltInSfx(preset, previewSoundEffect) },
                onAddCustomSfx = { uri -> onAddCustomSfx(uri, previewSoundEffect) },
                onUpdateSfxVolume = onUpdateSfxVolume,
                onRemoveSfx = onRemoveSfx,
                onPreviewSfx = previewSoundEffect,
                onPreviewPresetSfx = previewPresetSfx,
                onSelectBackground = onSelectBackground,
                onUpdateChromaKey = onUpdateChromaKey,
                onSendChromaToPrism = onSendChromaToPrism,
                onApplyTemplate = { preset, fullLook ->
                    onApplyTemplate(preset, fullLook)
                    activeAnimTab = TextAnimationTrackTab.IN
                    animPreviewTrigger++
                }
            )
        }

        InShotToolBar(
            activeTab = activeToolTab,
            onSelectTab = onSelectToolTab,
            studioAccent = studioColors.prismCyan
        )
    }
}

private data class ActivePlaybackSnapshot(
    val clip: TimelineClip?,
    val prevClip: TimelineClip?,
    val localClipPositionMs: Long,
    val clipElapsedMs: Long,
    val clipRemainingMs: Long
)

private data class ActiveTransitionPreview(
    val type: ClipTransitionType,
    val amount: Float,
    val isIncoming: Boolean
)

@OptIn(UnstableApi::class)
@Composable
private fun PreviewCanvasStage(
    project: VideoProject,
    activeClip: TimelineClip?,
    prevClip: TimelineClip?,
    clipElapsedMs: Long,
    clipRemainingMs: Long,
    playheadMs: Long,
    isPlaying: Boolean,
    selectedOverlayId: String?,
    activeAnimTab: TextAnimationTrackTab,
    animPreviewTrigger: Int,
    showSafeZones: Boolean,
    availableFonts: List<CustomFontItem>,
    resolveFontFamily: (String) -> FontFamily,
    exoPlayer: ExoPlayer,
    pipPlayer: ExoPlayer,
    onPickMedia: () -> Unit
) {
    val studioColors = LocalStudioColors.current
    val bgBrush = when (project.backgroundStyle) {
        CanvasBackgroundStyle.OBSIDIAN -> Brush.verticalGradient(listOf(Color(0xFF090B12), Color(0xFF131826)))
        CanvasBackgroundStyle.CORAL_GLOW -> Brush.linearGradient(listOf(Color(0xFF2B0D18), Color(0xFF131826), Color(0xFF3E1224)))
        CanvasBackgroundStyle.PRISM_CYAN -> Brush.linearGradient(listOf(Color(0xFF072433), Color(0xFF111927), Color(0xFF09364A)))
        CanvasBackgroundStyle.BLUR_DARK -> Brush.radialGradient(listOf(Color(0xFF283048), Color(0xFF0B0E17)))
    }

    val colorMatrix = remember(project.filterPreset) {
        val sat = 1f + (project.filterPreset.saturationDelta / 100f)
        val con = 1f + project.filterPreset.contrastDelta
        ColorMatrix().apply {
            setToSaturation(sat.coerceIn(0f, 2f))
            if (con != 1f) {
                val scale = con
                val translate = (-0.5f * scale + 0.5f) * 255f
                timesAssign(
                    ColorMatrix(
                        floatArrayOf(
                            scale, 0f, 0f, 0f, translate,
                            0f, scale, 0f, 0f, translate,
                            0f, 0f, scale, 0f, translate,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                )
            }
        }
    }

    val visibleOverlays = remember(project.overlays, playheadMs, animPreviewTrigger, selectedOverlayId) {
        val atPlayhead = project.overlays.filter { playheadMs in it.startMs..it.endMs }
        if (atPlayhead.isNotEmpty() || isPlaying) atPlayhead
        else listOfNotNull(project.overlays.find { it.id == selectedOverlayId } ?: project.overlays.firstOrNull())
    }

    val activeTransition = remember(activeClip, prevClip, clipElapsedMs, clipRemainingMs) {
        val clip = activeClip
        if (clip == null) {
            ActiveTransitionPreview(ClipTransitionType.NONE, 0f, false)
        } else {
            val clipDur = clip.effectiveDurationMs.coerceAtLeast(500L)
            val inType = prevClip?.let { ClipTransitionType.fromId(it.transitionId) } ?: ClipTransitionType.NONE
            val inDur = (prevClip?.transitionDurationMs ?: 600L).coerceAtMost(clipDur / 2L).coerceAtLeast(150L)
            val outType = ClipTransitionType.fromId(clip.transitionId)
            val outDur = clip.transitionDurationMs.coerceAtMost(clipDur / 2L).coerceAtLeast(150L)

            when {
                inType != ClipTransitionType.NONE && clipElapsedMs < inDur -> {
                    val raw = (1f - (clipElapsedMs.toFloat() / inDur.toFloat())).coerceIn(0f, 1f)
                    ActiveTransitionPreview(inType, raw * raw * (3f - 2f * raw), isIncoming = true)
                }
                outType != ClipTransitionType.NONE && clipRemainingMs < outDur -> {
                    val raw = (1f - (clipRemainingMs.toFloat() / outDur.toFloat())).coerceIn(0f, 1f)
                    ActiveTransitionPreview(outType, raw * raw * (3f - 2f * raw), isIncoming = false)
                }
                else -> ActiveTransitionPreview(ClipTransitionType.NONE, 0f, false)
            }
        }
    }

    val mediaTransitionScale = remember(activeTransition) {
        val t = activeTransition.amount
        when (activeTransition.type) {
            ClipTransitionType.CROSS_DISSOLVE -> 1f + t * 0.06f
            ClipTransitionType.ZOOM_IN -> if (activeTransition.isIncoming) 0.62f + 0.38f * (1f - t) else 1f + t * 0.65f
            ClipTransitionType.ZOOM_OUT -> if (activeTransition.isIncoming) 1f + t * 0.65f else (1f - t * 0.45f).coerceAtLeast(0.55f)
            else -> 1f
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp)
            .padding(horizontal = 14.dp)
            .clip(MaterialTheme.shapes.medium)
            .background(studioColors.stageBackground)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium),
        contentAlignment = Alignment.Center
    ) {
        val aspect = project.aspectRatio.widthRatio / project.aspectRatio.heightRatio
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxHeight()
                .padding(vertical = 8.dp)
                .aspectRatio(aspect, matchHeightConstraintsFirst = true)
                .clip(RoundedCornerShape(10.dp))
                .background(bgBrush),
            contentAlignment = Alignment.Center
        ) {
            val stageWidth = maxWidth

            if (activeClip == null) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .clickable(onClick = onPickMedia)
                        .padding(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.MovieCreation,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(34.dp)
                    )
                    Text(
                        text = stringResource(R.string.no_clips_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else if (!activeClip.isImage) {
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            useController = false
                            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                            player = exoPlayer
                        }
                    },
                    update = { it.player = exoPlayer },
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            rotationZ = activeClip.rotationDegrees
                            scaleX = mediaTransitionScale
                            scaleY = mediaTransitionScale
                        }
                )
            } else {
                val mainChromaRenderEffect = remember(project.chromaKey) {
                    if (project.chromaKey.enabled &&
                        project.chromaKey.targetLayer == "MAIN" &&
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                    ) {
                        createChromaKeyAgslRenderEffect(project.chromaKey, transparentBackground = true)
                            .asComposeRenderEffect()
                    } else null
                }
                val mod = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        rotationZ = activeClip.rotationDegrees
                        scaleX = mediaTransitionScale
                        scaleY = mediaTransitionScale
                        if (mainChromaRenderEffect != null) {
                            renderEffect = mainChromaRenderEffect
                        }
                    }
                when (activeClip.drawableResName) {
                    "img_sample_gaming" -> Image(
                        painter = painterResource(R.drawable.img_sample_gaming),
                        contentDescription = activeClip.title,
                        contentScale = ContentScale.Crop,
                        colorFilter = ColorFilter.colorMatrix(colorMatrix),
                        modifier = mod
                    )
                    "img_sample_vlog" -> Image(
                        painter = painterResource(R.drawable.img_sample_vlog),
                        contentDescription = activeClip.title,
                        contentScale = ContentScale.Crop,
                        colorFilter = ColorFilter.colorMatrix(colorMatrix),
                        modifier = mod
                    )
                    else -> AsyncImage(
                        model = activeClip.uriString,
                        contentDescription = activeClip.title,
                        contentScale = ContentScale.Crop,
                        colorFilter = ColorFilter.colorMatrix(colorMatrix),
                        modifier = mod
                    )
                }
            }

            if (project.filterPreset != VideoFilterPreset.ORIGINAL) {
                Box(modifier = Modifier.fillMaxSize().background(project.filterPreset.tintColor))
            }

            if (activeTransition.type != ClipTransitionType.NONE && activeTransition.amount > 0.005f) {
                val t = activeTransition.amount
                val incoming = activeTransition.isIncoming
                when (activeTransition.type) {
                    ClipTransitionType.FADE_BLACK -> {
                        Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = t)))
                    }
                    ClipTransitionType.CROSS_DISSOLVE -> {
                        Box(modifier = Modifier.fillMaxSize().background(Color(0xFF0A0F1A).copy(alpha = t * 0.88f)))
                    }
                    ClipTransitionType.ZOOM_IN -> {
                        Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = t * 0.78f)))
                    }
                    ClipTransitionType.ZOOM_OUT -> {
                        Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = t * 0.82f)))
                    }
                    ClipTransitionType.PRISM_FLASH -> {
                        val flashColor = androidx.compose.ui.graphics.lerp(
                            Color(0xFF00E5FF),
                            Color.White,
                            t
                        )
                        Box(modifier = Modifier.fillMaxSize().background(flashColor.copy(alpha = t * 0.95f)))
                    }
                    ClipTransitionType.WIPE_LEFT -> {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val w = size.width
                            val h = size.height
                            val edgeX = if (incoming) w * t else w * (1f - t)
                            if (incoming) {
                                drawRect(Color.Black, Offset.Zero, androidx.compose.ui.geometry.Size(edgeX, h))
                            } else {
                                drawRect(Color.Black, Offset(edgeX, 0f), androidx.compose.ui.geometry.Size(w - edgeX, h))
                            }
                            drawLine(Color(0xFF00E5FF), Offset(edgeX, 0f), Offset(edgeX, h), strokeWidth = 6f)
                        }
                    }
                    ClipTransitionType.WIPE_RIGHT -> {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val w = size.width
                            val h = size.height
                            val edgeX = if (incoming) w * (1f - t) else w * t
                            if (incoming) {
                                drawRect(Color.Black, Offset(edgeX, 0f), androidx.compose.ui.geometry.Size(w - edgeX, h))
                            } else {
                                drawRect(Color.Black, Offset.Zero, androidx.compose.ui.geometry.Size(edgeX, h))
                            }
                            drawLine(Color(0xFF00E5FF), Offset(edgeX, 0f), Offset(edgeX, h), strokeWidth = 6f)
                        }
                    }
                    ClipTransitionType.WIPE_UP -> {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val w = size.width
                            val h = size.height
                            val edgeY = if (incoming) h * (1f - t) else h * t
                            if (incoming) {
                                drawRect(Color.Black, Offset(0f, edgeY), androidx.compose.ui.geometry.Size(w, h - edgeY))
                            } else {
                                drawRect(Color.Black, Offset.Zero, androidx.compose.ui.geometry.Size(w, edgeY))
                            }
                            drawLine(Color(0xFFFF3B6B), Offset(0f, edgeY), Offset(w, edgeY), strokeWidth = 6f)
                        }
                    }
                    ClipTransitionType.NONE -> Unit
                }
            }

            val pip = project.pipOverlay
            if (pip != null) {
                val pipAlign = when (PipPosition.fromId(pip.positionId)) {
                    PipPosition.TOP_START -> Alignment.TopStart
                    PipPosition.TOP_END -> Alignment.TopEnd
                    PipPosition.BOTTOM_START -> Alignment.BottomStart
                    PipPosition.BOTTOM_END -> Alignment.BottomEnd
                }
                val pipShape = if (pip.isCircular) CircleShape else RoundedCornerShape(10.dp)
                val pipSize = stageWidth * pip.scaleFraction
                val pipChromaActive = project.chromaKey.enabled && project.chromaKey.targetLayer == "PIP"
                val pipRenderEffect = remember(project.chromaKey, pipChromaActive) {
                    if (pipChromaActive && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        createChromaKeyAgslRenderEffect(project.chromaKey, transparentBackground = true)
                            .asComposeRenderEffect()
                    } else null
                }
                Box(
                    modifier = Modifier
                        .align(pipAlign)
                        .padding(8.dp)
                        .size(width = pipSize, height = if (pip.isCircular) pipSize else pipSize * 0.72f)
                        .clip(pipShape)
                        .border(
                            2.dp,
                            if (pipChromaActive) LocalStudioColors.current.liveGreen else MaterialTheme.colorScheme.secondary,
                            pipShape
                        )
                        .background(if (pipChromaActive) Color.Transparent else Color.Black)
                ) {
                    if (pip.isImage) {
                        AsyncImage(
                            model = pip.uriString,
                            contentDescription = pip.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    if (pipRenderEffect != null) renderEffect = pipRenderEffect
                                }
                        )
                    } else {
                        AndroidView(
                            factory = { ctx ->
                                PlayerView(ctx).apply {
                                    useController = false
                                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                                    player = pipPlayer
                                }
                            },
                            update = { it.player = pipPlayer },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }

            if (showSafeZones) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val lineColor = Color(0x5500E5FF)
                    drawLine(lineColor, Offset(size.width / 3f, 0f), Offset(size.width / 3f, size.height), 1.5f)
                    drawLine(lineColor, Offset(2f * size.width / 3f, 0f), Offset(2f * size.width / 3f, size.height), 1.5f)
                    drawLine(lineColor, Offset(0f, size.height / 3f), Offset(size.width, size.height / 3f), 1.5f)
                    drawLine(lineColor, Offset(0f, 2f * size.height / 3f), Offset(size.width, 2f * size.height / 3f), 1.5f)
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 10.dp, start = 10.dp, end = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                visibleOverlays.forEach { overlay ->
                    val resolvedFont = remember(overlay.fontFamilyId, availableFonts) {
                        resolveFontFamily(overlay.fontFamilyId)
                    }
                    AnimatedOverlayItemView(
                        overlay = overlay,
                        playheadMs = playheadMs,
                        isPlaying = isPlaying,
                        previewTrigger = animPreviewTrigger,
                        previewTab = activeAnimTab,
                        isSelectedForPreview = overlay.id == (selectedOverlayId ?: project.overlays.firstOrNull()?.id),
                        fontFamily = resolvedFont
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Color.Black.copy(alpha = 0.65f))
                .padding(horizontal = 7.dp, vertical = 3.dp)
        ) {
            Text(
                text = project.aspectRatio.id,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary
            )
        }

        if (activeTransition.type != ClipTransitionType.NONE && activeTransition.amount > 0.02f) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 8.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.92f))
                    .border(1.dp, MaterialTheme.colorScheme.secondary, RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
                    .testTag("preview_transition_active_badge")
            ) {
                Text(
                    text = "✦ ${activeTransition.type.labelAr}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }

        if (project.chromaKey.enabled) {
            val preset = ChromaKeyColorPreset.fromId(project.chromaKey.presetId)
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(LocalStudioColors.current.liveGreenContainer)
                    .border(1.dp, LocalStudioColors.current.liveGreen, RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
                    .testTag("preview_chroma_active_badge")
            ) {
                Text(
                    text = "🟩 كروما (${preset.labelAr})",
                    style = MaterialTheme.typography.labelSmall,
                    color = LocalStudioColors.current.liveGreen
                )
            }
        }
    }
}

@Composable
private fun InShotToolBar(
    activeTab: EditorToolTab,
    onSelectTab: (EditorToolTab) -> Unit,
    studioAccent: Color
) {
    data class ToolItem(val tab: EditorToolTab, val titleRes: Int, val icon: ImageVector)

    val tools = listOf(
        ToolItem(EditorToolTab.CANVAS, R.string.tool_canvas, Icons.Filled.AspectRatio),
        ToolItem(EditorToolTab.TEMPLATES, R.string.tool_templates, Icons.Filled.DashboardCustomize),
        ToolItem(EditorToolTab.TRIM, R.string.tool_trim, Icons.Filled.ContentCut),
        ToolItem(EditorToolTab.FILTER, R.string.tool_filter, Icons.Filled.FilterVintage),
        ToolItem(EditorToolTab.CHROMA, R.string.tool_chroma, Icons.Filled.AutoFixHigh),
        ToolItem(EditorToolTab.TEXT, R.string.tool_text, Icons.Filled.TextFields),
        ToolItem(EditorToolTab.PIP, R.string.tool_pip, Icons.Filled.PictureInPictureAlt),
        ToolItem(EditorToolTab.SPEED, R.string.tool_speed, Icons.Filled.Speed),
        ToolItem(EditorToolTab.AUDIO, R.string.tool_audio, Icons.Filled.MusicNote),
        ToolItem(EditorToolTab.BACKGROUND, R.string.tool_bg, Icons.Filled.Wallpaper)
    )

    Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 4.dp, modifier = Modifier.fillMaxWidth()) {
        LazyRow(contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(tools) { item ->
                val selected = activeTab == item.tab
                val activeColor = if (item.tab == EditorToolTab.TEXT || item.tab == EditorToolTab.TEMPLATES) studioAccent else MaterialTheme.colorScheme.primary
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .size(width = 66.dp, height = 54.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) activeColor.copy(alpha = 0.16f) else Color.Transparent)
                        .clickable { onSelectTab(item.tab) }
                        .testTag("editor_tool_${item.tab.id}")
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = stringResource(item.titleRes),
                        tint = if (selected) activeColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = stringResource(item.titleRes),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) activeColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

private fun formatTimecode(ms: Long): String {
    val safe = ms.coerceAtLeast(0L)
    val totalSeconds = safe / 1000L
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    val tenths = (safe % 1000L) / 100L
    return String.format(Locale.US, "%02d:%02d.%d", minutes, seconds, tenths)
}
