package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BrandingWatermark
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import coil.compose.AsyncImage
import com.example.R
import com.example.media.createChromaKeyAgslRenderEffect
import com.example.model.BuiltInSfxPreset
import com.example.model.ChromaKeySettings
import com.example.model.LiveMediaLayer
import com.example.model.LiveNewsTickerSettings
import com.example.model.LiveStreamQuality
import com.example.model.LiveStreamScene
import com.example.model.LiveWatermarkSettings
import com.example.model.NativeLiveState
import com.example.model.PrismSimulcastTarget
import com.example.model.RtmpTargetStatus
import com.example.model.VideoProject
import com.example.model.YouTubeAccountState
import com.example.model.YouTubeLiveStreamKey
import com.example.ui.components.ThemeCycleIconButton
import com.example.ui.components.YouTubeLiveStudioPanel
import com.example.ui.theme.LocalStudioColors
import com.example.ui.theme.StudioThemeMode
import java.io.File
import java.util.Locale
import java.util.concurrent.Executors
import kotlin.math.roundToInt

@Composable
fun LiveStudioScreen(
    liveState: NativeLiveState,
    targets: List<PrismSimulcastTarget>,
    activeProject: VideoProject,
    resolveFontFamily: (String) -> FontFamily,
    onStartMicMonitor: () -> Unit,
    onStopMicMonitor: () -> Unit,
    onToggleBroadcast: () -> Unit,
    onToggleRecording: () -> Unit,
    onCameraFrame: (Bitmap) -> Unit,
    onUpdateQuality: (LiveStreamQuality, Int, Int) -> Unit,
    onSelectScene: (LiveStreamScene) -> Unit,
    onToggleMicMute: () -> Unit,
    onSetMicGain: (Float) -> Unit,
    onUpdateLowerThird: (Boolean?, String?, String?, String?) -> Unit,
    onToggleTarget: (String) -> Unit,
    onUpsertTarget: (PrismSimulcastTarget) -> Unit,
    onRemoveTarget: (String) -> Unit,
    onAddImageLayer: (Uri) -> Unit = {},
    onAddVideoLayer: (Uri) -> Unit = {},
    onAddHlsLayer: (String, String) -> Unit = { _, _ -> },
    onSelectLayer: (String?) -> Unit = {},
    onToggleLayerVisibility: (String) -> Unit = {},
    onMoveLayerOrder: (String, Int) -> Unit = { _, _ -> },
    onUpdateLayer: (LiveMediaLayer) -> Unit = {},
    onRemoveLayer: (String) -> Unit = {},
    onUpdateWatermark: (LiveWatermarkSettings) -> Unit = {},
    onPickWatermarkLogo: (Uri) -> Unit = {},
    onClearWatermarkLogo: () -> Unit = {},
    themeMode: StudioThemeMode = StudioThemeMode.MIDNIGHT_STUDIO,
    onSelectThemeMode: (StudioThemeMode) -> Unit = {},
    youtubeState: YouTubeAccountState = YouTubeAccountState(),
    onYouTubeTokenReceived: (String) -> Unit = {},
    onYouTubeAuthError: (String) -> Unit = {},
    onRefreshYouTube: () -> Unit = {},
    onDisconnectYouTube: () -> Unit = {},
    onApplyYouTubeStreamKey: (YouTubeLiveStreamKey) -> Unit = {},
    onCreateYouTubeBroadcast: (String, String, String) -> Unit = { _, _, _ -> },
    onUpdateNewsTicker: (LiveNewsTickerSettings) -> Unit = {},
    onToggleNewsSource: (String) -> Unit = {},
    onRefreshLiveNews: () -> Unit = {},
    onAddCustomNewsSource: (String, String, String) -> Unit = { _, _, _ -> },
    onRemoveCustomNewsSource: (String) -> Unit = {},
    onPinBreakingHeadline: (String) -> Unit = {},
    onPrepareSfxPreview: (BuiltInSfxPreset, (Uri) -> Unit) -> Unit,
    onClearNotices: () -> Unit,
    isScreenRecording: Boolean = false,
    onOpenScreenRecorder: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val studioColors = LocalStudioColors.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var lensFacing by remember { mutableIntStateOf(CameraSelector.LENS_FACING_FRONT) }
    var torchEnabled by remember { mutableStateOf(false) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var showQualitySheet by remember { mutableStateOf(false) }
    var showRtmpEditorSheet by remember { mutableStateOf(false) }
    var showAddHlsDialog by remember { mutableStateOf(false) }
    var editingTarget by remember { mutableStateOf<PrismSimulcastTarget?>(null) }
    var activeControlTab by remember { mutableIntStateOf(0) } // 0=Layers, 1=RTMP, 2=Banner, 3=SFX, 4=Stats, 5=Watermark, 6=YouTube, 7=NewsTicker

    val imageLayerPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onAddImageLayer(uri)
    }

    val videoLayerPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onAddVideoLayer(uri)
    }

    val watermarkLogoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onPickWatermarkLogo(uri)
    }
    var pendingAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    val sfxPlayer = remember {
        ExoPlayer.Builder(context).build().apply { repeatMode = Player.REPEAT_MODE_OFF }
    }

    DisposableEffect(Unit) {
        onDispose {
            onStopMicMonitor()
            analysisExecutor.shutdown()
            sfxPlayer.release()
        }
    }

    LaunchedEffect(hasMicPermission) {
        if (hasMicPermission) onStartMicMonitor()
    }

    val permissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        hasCameraPermission = result[Manifest.permission.CAMERA] == true || hasCameraPermission
        hasMicPermission = result[Manifest.permission.RECORD_AUDIO] == true || hasMicPermission
        if (hasMicPermission) onStartMicMonitor()
        if (hasCameraPermission) {
            pendingAction?.invoke()
        }
        pendingAction = null
    }

    fun ensurePermissionsAndRun(action: () -> Unit) {
        val needed = buildList {
            if (!hasCameraPermission) add(Manifest.permission.CAMERA)
            if (!hasMicPermission) add(Manifest.permission.RECORD_AUDIO)
        }
        if (needed.isEmpty()) {
            action()
        } else {
            pendingAction = action
            permissionsLauncher.launch(needed.toTypedArray())
        }
    }

    val liveDotPulse by rememberInfiniteTransition(label = "liveDot").animateFloat(
        initialValue = 1f,
        targetValue = 0.28f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
        label = "liveDotAlpha"
    )

    if (showQualitySheet) {
        LiveStreamQualitySheet(
            currentQuality = liveState.quality,
            currentFps = liveState.fps,
            currentBitrateKbps = liveState.bitrateKbps,
            onApply = { q, fps, br ->
                onUpdateQuality(q, fps, br)
                showQualitySheet = false
            },
            onDismiss = { showQualitySheet = false }
        )
    }

    if (showRtmpEditorSheet) {
        RtmpDestinationEditorSheet(
            existingTarget = editingTarget,
            onSave = onUpsertTarget,
            onDelete = onRemoveTarget,
            onDismiss = {
                showRtmpEditorSheet = false
                editingTarget = null
            }
        )
    }

    if (showAddHlsDialog) {
        AddHlsStreamDialog(
            onAdd = onAddHlsLayer,
            onDismiss = { showAddHlsDialog = false }
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 780.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Studio Header Bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .alpha(if (liveState.isStreaming) liveDotPulse else 1f)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        liveState.isStreaming -> MaterialTheme.colorScheme.error
                                        liveState.isConnecting -> studioColors.broadcastAmber
                                        else -> studioColors.liveGreen
                                    }
                                )
                        )
                        Column {
                            Text(
                                text = when {
                                    liveState.isStreaming -> "مباشر على الهواء"
                                    liveState.isConnecting -> "جاري الاتصال بالخادم..."
                                    else -> "استوديو البث المباشر"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "بث مباشر من التطبيق بدون برامج خارجية",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(
                            onClick = onOpenScreenRecorder,
                            modifier = Modifier.testTag("live_open_screen_recorder_btn")
                        ) {
                            Icon(
                                imageVector = if (isScreenRecording) {
                                    Icons.Filled.FiberManualRecord
                                } else {
                                    Icons.Filled.Videocam
                                },
                                contentDescription = "مسجل الشاشة والصوت الداخلي",
                                tint = if (isScreenRecording) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    studioColors.prismCyan
                                }
                            )
                        }
                        ThemeCycleIconButton(
                            currentMode = themeMode,
                            onSelectMode = onSelectThemeMode
                        )
                        Surface(
                            onClick = { showQualitySheet = true },
                            enabled = !liveState.isStreaming && !liveState.isRecording,
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("live_quality_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Filled.Tune,
                                    contentDescription = "جودة البث",
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "${liveState.quality.id} • ${liveState.fps}fps",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }
                }
            }

            // 2. Live Broadcast Preview Stage
            item {
                val chromaActive = liveState.activeScene == LiveStreamScene.CHROMA
                val chromaRenderEffect = remember(chromaActive) {
                    if (chromaActive && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        createChromaKeyAgslRenderEffect(
                            ChromaKeySettings(enabled = true, similarity = 0.36f, smoothness = 0.14f),
                            transparentBackground = true
                        ).asComposeRenderEffect()
                    } else null
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 10f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(studioColors.stageBackground)
                        .border(
                            width = if (liveState.isStreaming) 2.dp else 1.dp,
                            color = if (liveState.isStreaming) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outlineVariant,
                            shape = RoundedCornerShape(16.dp)
                        )
                        .testTag("live_studio_stage")
                ) {
                    when (liveState.activeScene) {
                        LiveStreamScene.BRB -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.linearGradient(
                                            listOf(Color(0xFF1B102E), Color(0xFF0B192C), Color(0xFF1E293B))
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Coffee,
                                        contentDescription = null,
                                        tint = studioColors.broadcastAmber,
                                        modifier = Modifier.size(44.dp)
                                    )
                                    Text(
                                        text = "سأعود حالاً • BRB",
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    Text(
                                        text = liveState.lowerThirdTitle.ifBlank { "استراحة قصيرة" },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                        }

                        LiveStreamScene.EDITOR_CLIP -> {
                            val clip = activeProject.clips.firstOrNull()
                            if (clip != null) {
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
                            } else {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Text("لا يوجد مقطع في المحرر بعد", color = Color.White.copy(alpha = 0.7f))
                                }
                            }
                        }

                        LiveStreamScene.CAMERA, LiveStreamScene.CHROMA -> {
                            if (chromaActive) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.linearGradient(
                                                listOf(Color(0xFF0A2444), Color(0xFF141B2D), Color(0xFF093A4D))
                                            )
                                        )
                                )
                            }
                            if (hasCameraPermission) {
                                val previewView = remember { PreviewView(context) }
                                DisposableEffect(lensFacing, hasCameraPermission, liveState.isStreaming, liveState.isRecording) {
                                    val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
                                    val executor = ContextCompat.getMainExecutor(context)
                                    cameraProviderFuture.addListener({
                                        runCatching {
                                            val provider = cameraProviderFuture.get()
                                            val preview = Preview.Builder().build().also {
                                                it.surfaceProvider = previewView.surfaceProvider
                                            }
                                            val selector = CameraSelector.Builder()
                                                .requireLensFacing(lensFacing)
                                                .build()
                                            provider.unbindAll()
                                            val cam = if (liveState.isStreaming || liveState.isRecording) {
                                                val analysis = ImageAnalysis.Builder()
                                                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                                    .build()
                                                analysis.setAnalyzer(analysisExecutor) { proxy ->
                                                    try {
                                                        onCameraFrame(proxy.toBitmap())
                                                    } finally {
                                                        proxy.close()
                                                    }
                                                }
                                                provider.bindToLifecycle(lifecycleOwner, selector, preview, analysis)
                                            } else {
                                                provider.bindToLifecycle(lifecycleOwner, selector, preview)
                                            }
                                            boundCamera = cam
                                            cam.cameraControl.enableTorch(torchEnabled && lensFacing == CameraSelector.LENS_FACING_BACK)
                                        }
                                    }, executor)
                                    onDispose {
                                        runCatching { cameraProviderFuture.get().unbindAll() }
                                        boundCamera = null
                                    }
                                }

                                AndroidView(
                                    factory = { previewView },
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            if (chromaRenderEffect != null) {
                                                renderEffect = chromaRenderEffect
                                            }
                                        }
                                )
                            } else {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        Icons.Filled.Videocam,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(38.dp)
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = "فعّل الكاميرا والميكروفون لبدء البث المباشر من التطبيق",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.White
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    Button(
                                        onClick = { ensurePermissionsAndRun {} },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("live_grant_permissions_btn")
                                    ) {
                                        Text("منح الأذونات وتشغيل الكاميرا")
                                    }
                                }
                            }
                        }
                    }

                    // Active Media Layers (Images, Videos, HLS .m3u8 Streams)
                    LiveMediaLayerStageRenderer(
                        layers = liveState.mediaLayers,
                        modifier = Modifier.fillMaxSize()
                    )

                    // Live Text or Transparent PNG Logo Watermark
                    LiveWatermarkOverlayView(
                        settings = liveState.watermark,
                        fontFamily = resolveFontFamily("builtin_cairo"),
                        modifier = Modifier.fillMaxSize()
                    )

                    // Top Status Overlay Pills
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .fillMaxWidth()
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = when {
                                    liveState.isStreaming -> MaterialTheme.colorScheme.error
                                    liveState.isRecording -> studioColors.broadcastAmber
                                    else -> Color.Black.copy(alpha = 0.65f)
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(Color.White)
                                    )
                                    Text(
                                        text = when {
                                            liveState.isStreaming -> "LIVE • ${liveState.streamTimecode}"
                                            liveState.isRecording -> "REC • ${liveState.streamTimecode}"
                                            else -> "STANDBY"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                            if (chromaActive) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = studioColors.liveGreenContainer
                                ) {
                                    Text(
                                        text = "🟩 كروما",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = studioColors.liveGreen,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color.Black.copy(alpha = 0.65f)
                        ) {
                            Text(
                                text = String.format(Locale.US, "%.1f Mbps", liveState.bitrateKbps / 1000f),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    // Animated Broadcast Lower-Third Overlay (lifts smoothly above News Ticker when enabled)
                    if (liveState.lowerThirdVisible) {
                        val bottomOffset = if (liveState.newsTicker.enabled) {
                            (liveState.newsTicker.heightDp.coerceIn(28f, 48f) + 10f).dp
                        } else 12.dp
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = bottomOffset, start = 12.dp, end = 12.dp)
                        ) {
                            BroadcastTemplateBannerView(
                                mainText = liveState.lowerThirdTitle.ifBlank { "بث مباشر" },
                                secondaryText = liveState.lowerThirdSubtitle,
                                metaText = liveState.lowerThirdTime,
                                primaryBg = Color(0xFFF3F4F6),
                                primaryFg = Color(0xFF1E1E1E),
                                accentStart = Color(0xFFFF0A18),
                                accentEnd = Color(0xFFD90429),
                                accentFg = Color.White,
                                progress = 1f,
                                fontFamily = resolveFontFamily("builtin_cairo"),
                                bannerHeight = 40.dp,
                                compact = true
                            )
                        }
                    }

                    // TV-Broadcast Live News Ticker Bar
                    LiveNewsTickerOverlayView(
                        settings = liveState.newsTicker,
                        fontFamily = resolveFontFamily("builtin_cairo"),
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }
            }

            // Status / Error Notice
            if (!liveState.errorMessage.isNullOrBlank() || !liveState.statusMessage.isNullOrBlank()) {
                item {
                    val isErr = !liveState.errorMessage.isNullOrBlank()
                    Surface(
                        onClick = onClearNotices,
                        shape = RoundedCornerShape(10.dp),
                        color = if (isErr) MaterialTheme.colorScheme.error.copy(alpha = 0.14f)
                        else studioColors.liveGreenContainer,
                        border = BorderStroke(
                            1.dp,
                            if (isErr) MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
                            else studioColors.liveGreen.copy(alpha = 0.45f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = liveState.errorMessage ?: liveState.statusMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isErr) MaterialTheme.colorScheme.error else studioColors.liveGreen,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            // 3. Primary Broadcast Actions Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = {
                            if (liveState.isStreaming || liveState.isConnecting) {
                                onToggleBroadcast()
                            } else {
                                ensurePermissionsAndRun { onToggleBroadcast() }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (liveState.isStreaming) MaterialTheme.colorScheme.error
                            else Color(0xFFE11D48)
                        ),
                        modifier = Modifier
                            .weight(1.4f)
                            .height(52.dp)
                            .testTag("live_go_live_btn")
                    ) {
                        if (liveState.isConnecting) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Icon(
                                imageVector = if (liveState.isStreaming) Icons.Filled.Stop else Icons.Filled.LiveTv,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = when {
                                liveState.isConnecting -> "جاري الاتصال..."
                                liveState.isStreaming -> "إيقاف البث"
                                else -> "بدء البث المباشر"
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            if (liveState.isRecording) onToggleRecording()
                            else ensurePermissionsAndRun { onToggleRecording() }
                        },
                        border = BorderStroke(
                            1.dp,
                            if (liveState.isRecording) studioColors.broadcastAmber else MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("live_record_btn")
                    ) {
                        Icon(
                            imageVector = if (liveState.isRecording) Icons.Filled.Stop else Icons.Filled.FiberManualRecord,
                            contentDescription = null,
                            tint = if (liveState.isRecording) studioColors.broadcastAmber else MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (liveState.isRecording) "إيقاف" else "تسجيل",
                            maxLines = 1
                        )
                    }

                    IconButton(
                        onClick = {
                            lensFacing = if (lensFacing == CameraSelector.LENS_FACING_FRONT) {
                                CameraSelector.LENS_FACING_BACK
                            } else {
                                CameraSelector.LENS_FACING_FRONT
                            }
                        },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .testTag("live_switch_cam_btn")
                    ) {
                        Icon(Icons.Filled.Cameraswitch, contentDescription = "تبديل الكاميرا")
                    }

                    IconButton(
                        onClick = {
                            torchEnabled = !torchEnabled
                            boundCamera?.cameraControl?.enableTorch(
                                torchEnabled && lensFacing == CameraSelector.LENS_FACING_BACK
                            )
                        },
                        enabled = lensFacing == CameraSelector.LENS_FACING_BACK,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .testTag("live_torch_btn")
                    ) {
                        Icon(
                            imageVector = if (torchEnabled) Icons.Filled.FlashOn else Icons.Filled.FlashOff,
                            contentDescription = "الفلاش",
                            tint = if (torchEnabled) studioColors.broadcastAmber else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // 4. Live Microphone VU Meter & Gain Bar
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IconButton(
                                onClick = onToggleMicMute,
                                modifier = Modifier.testTag("live_mic_mute_btn")
                            ) {
                                Icon(
                                    imageVector = if (liveState.isMicMuted) Icons.Filled.MicOff else Icons.Filled.Mic,
                                    contentDescription = "كتم الميكروفون",
                                    tint = if (liveState.isMicMuted) MaterialTheme.colorScheme.error else studioColors.liveGreen
                                )
                            }

                            // 14-segment Live VU Meter
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(14.dp),
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val segments = 14
                                val activeCount = if (liveState.isMicMuted) 0 else (liveState.micLevel * segments).roundToInt()
                                for (i in 0 until segments) {
                                    val lit = i < activeCount
                                    val segColor = when {
                                        !lit -> MaterialTheme.colorScheme.surfaceVariant
                                        i >= 11 -> MaterialTheme.colorScheme.error
                                        i >= 8 -> studioColors.broadcastAmber
                                        else -> studioColors.liveGreen
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(10.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(segColor)
                                    )
                                }
                            }

                            Text(
                                text = if (liveState.isMicMuted) "مكتوم" else "${(liveState.micGain * 100).roundToInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (liveState.isMicMuted) MaterialTheme.colorScheme.error else studioColors.liveGreen
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("مستوى المايك:", style = MaterialTheme.typography.labelSmall)
                            Slider(
                                value = liveState.micGain,
                                onValueChange = onSetMicGain,
                                valueRange = 0f..2f,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 8.dp)
                                    .testTag("live_mic_gain_slider")
                            )
                        }
                    }
                }
            }

            // 5. Scene Switcher Chips
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("المشاهد الحية (Scenes)", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(LiveStreamScene.entries) { scene ->
                            val selected = liveState.activeScene == scene
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectScene(scene) },
                                label = { Text("${scene.emoji} ${scene.labelAr}") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("live_scene_${scene.id}")
                            )
                        }
                    }
                }
            }

            // 6. Control Panel Tabs
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val layerLabel = if (liveState.mediaLayers.isEmpty()) "الطبقات" else "الطبقات (${liveState.mediaLayers.size})"
                    val tabs = listOf(
                        Triple(0, layerLabel, Icons.Filled.Layers),
                        Triple(1, "وجهات RTMP", Icons.Filled.LiveTv),
                        Triple(2, "الشارة والنص", Icons.Filled.Subtitles),
                        Triple(3, "المؤثرات الصوتية", Icons.Filled.GraphicEq),
                        Triple(4, "إحصائيات البث", Icons.Filled.Speed),
                        Triple(5, "العلامة المائية", Icons.Filled.BrandingWatermark),
                        Triple(6, if (youtubeState.isLinked) "YouTube ✓" else "YouTube", Icons.Filled.PlayArrow),
                        Triple(7, if (liveState.newsTicker.enabled) "شريط الأخبار ●" else "شريط الأخبار", Icons.Filled.Newspaper)
                    )
                    items(tabs) { (idx, label, icon) ->
                        FilterChip(
                            selected = activeControlTab == idx,
                            onClick = { activeControlTab = idx },
                            leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text(label) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("live_tab_$idx")
                        )
                    }
                }
            }

            // 7. Active Tab Body
            item {
                when (activeControlTab) {
                    0 -> LiveLayersControlPanel(
                        layers = liveState.mediaLayers,
                        selectedLayerId = liveState.selectedLayerId,
                        onPickImageLayer = {
                            imageLayerPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onPickVideoLayer = {
                            videoLayerPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                            )
                        },
                        onOpenAddHlsDialog = { showAddHlsDialog = true },
                        onSelectLayer = { onSelectLayer(it) },
                        onToggleVisibility = onToggleLayerVisibility,
                        onMoveLayerOrder = onMoveLayerOrder,
                        onUpdateLayer = onUpdateLayer,
                        onRemoveLayer = onRemoveLayer
                    )

                    1 -> LiveRtmpTargetsPanel(
                        targets = targets,
                        runtimeStates = liveState.targetStates,
                        onToggleTarget = onToggleTarget,
                        onEditTarget = {
                            editingTarget = it
                            showRtmpEditorSheet = true
                        },
                        onAddTarget = {
                            editingTarget = null
                            showRtmpEditorSheet = true
                        }
                    )

                    2 -> LiveLowerThirdPanel(
                        liveState = liveState,
                        onUpdateLowerThird = onUpdateLowerThird
                    )

                    3 -> LiveSoundboardPanel(
                        onPlayPreset = { preset ->
                            onPrepareSfxPreview(preset) { uri ->
                                sfxPlayer.setMediaItem(MediaItem.fromUri(uri))
                                sfxPlayer.volume = 0.9f
                                sfxPlayer.prepare()
                                sfxPlayer.seekTo(0L)
                                sfxPlayer.play()
                            }
                        }
                    )

                    4 -> LiveTelemetryPanel(liveState = liveState)

                    5 -> LiveWatermarkControlPanel(
                        settings = liveState.watermark,
                        onUpdateSettings = onUpdateWatermark,
                        onPickLogo = {
                            watermarkLogoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onClearLogo = onClearWatermarkLogo
                    )

                    6 -> YouTubeLiveStudioPanel(
                        youtubeState = youtubeState,
                        onTokenReceived = onYouTubeTokenReceived,
                        onAuthError = onYouTubeAuthError,
                        onRefresh = onRefreshYouTube,
                        onDisconnect = onDisconnectYouTube,
                        onApplyStreamKey = onApplyYouTubeStreamKey,
                        onCreateBroadcast = onCreateYouTubeBroadcast
                    )

                    7 -> LiveNewsTickerControlPanel(
                        settings = liveState.newsTicker,
                        onUpdateSettings = onUpdateNewsTicker,
                        onToggleSource = onToggleNewsSource,
                        onRefreshHeadlines = onRefreshLiveNews,
                        onAddCustomSource = onAddCustomNewsSource,
                        onRemoveCustomSource = onRemoveCustomNewsSource,
                        onPinHeadline = onPinBreakingHeadline
                    )
                }
            }

            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}

@Composable
private fun LiveRtmpTargetsPanel(
    targets: List<PrismSimulcastTarget>,
    runtimeStates: List<com.example.model.RtmpTargetRuntimeState>,
    onToggleTarget: (String) -> Unit,
    onEditTarget: (PrismSimulcastTarget) -> Unit,
    onAddTarget: () -> Unit
) {
    val studioColors = LocalStudioColors.current
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("وجهات البث المباشر (RTMP)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                OutlinedButton(
                    onClick = onAddTarget,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("live_add_rtmp_btn")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("إضافة وجهة")
                }
            }

            targets.forEach { target ->
                val runtime = runtimeStates.find { it.targetId == target.id }
                val badgeColor = when (runtime?.status) {
                    RtmpTargetStatus.LIVE -> studioColors.liveGreen
                    RtmpTargetStatus.CONNECTING -> studioColors.broadcastAmber
                    RtmpTargetStatus.FAILED -> MaterialTheme.colorScheme.error
                    else -> if (target.isConfigured) studioColors.liveGreen else studioColors.broadcastAmber
                }
                val badgeText = when (runtime?.status) {
                    RtmpTargetStatus.LIVE -> "LIVE"
                    RtmpTargetStatus.CONNECTING -> "جاري..."
                    RtmpTargetStatus.FAILED -> "فشل"
                    else -> if (target.isConfigured) "جاهز" else "أضف المفتاح"
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(Color(target.colorHex))
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(target.name, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = badgeColor.copy(alpha = 0.18f)
                                ) {
                                    Text(
                                        text = badgeText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = badgeColor,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            Text(
                                text = runtime?.detail?.takeIf { it.isNotBlank() } ?: target.hostLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { onEditTarget(target) }) {
                            Icon(Icons.Filled.Edit, contentDescription = "تعديل ${target.name}", modifier = Modifier.size(18.dp))
                        }
                        Switch(
                            checked = target.enabled,
                            onCheckedChange = { onToggleTarget(target.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveLowerThirdPanel(
    liveState: NativeLiveState,
    onUpdateLowerThird: (Boolean?, String?, String?, String?) -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("عرض شارة البث المتحركة", style = MaterialTheme.typography.labelLarge)
                Switch(
                    checked = liveState.lowerThirdVisible,
                    onCheckedChange = { onUpdateLowerThird(it, null, null, null) },
                    modifier = Modifier.testTag("live_lower_third_switch")
                )
            }
            OutlinedTextField(
                value = liveState.lowerThirdTitle,
                onValueChange = { onUpdateLowerThird(null, it, null, null) },
                label = { Text("العنوان الرئيسي") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = liveState.lowerThirdSubtitle,
                    onValueChange = { onUpdateLowerThird(null, null, it, null) },
                    label = { Text("السطر العلوي") },
                    singleLine = true,
                    modifier = Modifier.weight(1.4f)
                )
                OutlinedTextField(
                    value = liveState.lowerThirdTime,
                    onValueChange = { onUpdateLowerThird(null, null, null, it) },
                    label = { Text("الوسم") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun LiveSoundboardPanel(
    onPlayPreset: (BuiltInSfxPreset) -> Unit
) {
    val pads = remember {
        listOf(
            BuiltInSfxPreset.CROWD_APPLAUSE,
            BuiltInSfxPreset.CHEER_CROWD,
            BuiltInSfxPreset.WHOOSH,
            BuiltInSfxPreset.LIVE_ALERT,
            BuiltInSfxPreset.TV_STATIC,
            BuiltInSfxPreset.DIGITAL_GLITCH,
            BuiltInSfxPreset.VICTORY_FANFARE,
            BuiltInSfxPreset.DRUM_RIMSHOT
        )
    }
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("لوحة المؤثرات الفورية على الهواء", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            pads.chunked(2).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowItems.forEach { preset ->
                        Surface(
                            onClick = { onPlayPreset(preset) },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 52.dp)
                                .testTag("live_sfx_${preset.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(preset.emoji)
                                Text(
                                    text = preset.labelAr,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveTelemetryPanel(liveState: NativeLiveState) {
    val context = LocalContext.current
    val studioColors = LocalStudioColors.current
    val sentMb = liveState.sentBytes / (1024f * 1024f)

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TelemetryStatBox("FPS الفعلي", String.format(Locale.US, "%.1f", liveState.encodedFps), studioColors.liveGreen, Modifier.weight(1f))
                TelemetryStatBox("معدل البت", "${liveState.bitrateKbps} kbps", MaterialTheme.colorScheme.secondary, Modifier.weight(1f))
                TelemetryStatBox("البيانات", String.format(Locale.US, "%.2f MB", sentMb), studioColors.broadcastAmber, Modifier.weight(1f))
                TelemetryStatBox("إطارات مسقطة", "${liveState.droppedFrames}", if (liveState.droppedFrames > 5) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
            }

            liveState.lastRecordedPath?.let { path ->
                val file = File(path)
                if (file.exists()) {
                    OutlinedButton(
                        onClick = {
                            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "video/mp4"
                                putExtra(Intent.EXTRA_STREAM, uri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(intent, "مشاركة تسجيل البث"))
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("مشاركة آخر تسجيل (${String.format(Locale.US, "%.1f MB", file.length() / (1024f * 1024f))})")
                    }
                }
            }
        }
    }
}

@Composable
private fun TelemetryStatBox(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = valueColor, maxLines = 1)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LiveStreamQualitySheet(
    currentQuality: LiveStreamQuality,
    currentFps: Int,
    currentBitrateKbps: Int,
    onApply: (LiveStreamQuality, Int, Int) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var quality by remember { mutableStateOf(currentQuality) }
    var fps by remember { mutableIntStateOf(currentFps) }
    var bitrateKbps by remember { mutableIntStateOf(currentBitrateKbps) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("إعدادات جودة البث المباشر", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

            Text("الدقة", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LiveStreamQuality.entries.forEach { q ->
                    FilterChip(
                        selected = quality == q,
                        onClick = {
                            quality = q
                            bitrateKbps = q.defaultBitrateKbps
                        },
                        label = { Text(q.label) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }

            Text("معدل الإطارات", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(30, 60).forEach { candidate ->
                    FilterChip(
                        selected = fps == candidate,
                        onClick = { fps = candidate },
                        label = { Text("$candidate FPS") },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("معدل البت (Bitrate)", style = MaterialTheme.typography.labelLarge)
                Text(
                    text = String.format(Locale.US, "%d kbps (%.1f Mbps)", bitrateKbps, bitrateKbps / 1000f),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            Slider(
                value = bitrateKbps.toFloat(),
                onValueChange = { bitrateKbps = (it / 500f).roundToInt() * 500 },
                valueRange = 1500f..20000f,
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = { onApply(quality, fps, bitrateKbps) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text("حفظ إعدادات البث")
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}
