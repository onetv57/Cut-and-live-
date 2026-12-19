package com.example.ui.screens

import android.net.Uri
import androidx.annotation.OptIn
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.example.model.LiveLayerMode
import com.example.model.LiveLayerType
import com.example.model.LiveMediaLayer
import com.example.ui.theme.LocalStudioColors
import kotlin.math.roundToInt

/**
 * Renders all visible live studio media layers (Images, Videos, and HLS .m3u8 streams)
 * stacked in Z-order on top of the live broadcast preview stage.
 */
@Composable
fun LiveMediaLayerStageRenderer(
    layers: List<LiveMediaLayer>,
    modifier: Modifier = Modifier
) {
    val visibleLayers = remember(layers) {
        layers.filter { it.visible }.sortedBy { it.zOrder }
    }
    if (visibleLayers.isEmpty()) return

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val stageW = maxWidth
        visibleLayers.forEach { layer ->
            key(layer.id) {
                val align = when (layer.mode) {
                    LiveLayerMode.FULLSCREEN -> Alignment.Center
                    LiveLayerMode.PIP_TOP_END -> Alignment.TopEnd
                    LiveLayerMode.PIP_TOP_START -> Alignment.TopStart
                    LiveLayerMode.PIP_BOTTOM_END -> Alignment.BottomEnd
                    LiveLayerMode.PIP_BOTTOM_START -> Alignment.BottomStart
                }
                val isPip = layer.mode != LiveLayerMode.FULLSCREEN
                val layerModifier = if (isPip) {
                    Modifier
                        .align(align)
                        .padding(10.dp)
                        .width(stageW * layer.scaleFraction.coerceIn(0.20f, 0.72f))
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(10.dp))
                        .border(
                            width = 1.5.dp,
                            color = when (layer.type) {
                                LiveLayerType.HLS_STREAM -> Color(0xFFE11D48)
                                LiveLayerType.VIDEO -> MaterialTheme.colorScheme.secondary
                                LiveLayerType.IMAGE -> Color.White.copy(alpha = 0.75f)
                            },
                            shape = RoundedCornerShape(10.dp)
                        )
                        .alpha(layer.opacity.coerceIn(0.1f, 1f))
                } else {
                    Modifier
                        .fillMaxSize()
                        .alpha(layer.opacity.coerceIn(0.1f, 1f))
                }

                when (layer.type) {
                    LiveLayerType.IMAGE -> {
                        AsyncImage(
                            model = layer.sourceUri,
                            contentDescription = layer.title,
                            contentScale = if (isPip) ContentScale.Crop else ContentScale.Fit,
                            modifier = layerModifier
                        )
                    }

                    LiveLayerType.VIDEO, LiveLayerType.HLS_STREAM -> {
                        LiveVideoOrHlsLayerPlayer(
                            layer = layer,
                            modifier = layerModifier
                        )
                    }
                }
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun LiveVideoOrHlsLayerPlayer(
    layer: LiveMediaLayer,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isHls = layer.type == LiveLayerType.HLS_STREAM
    var isBuffering by remember(layer.id, layer.sourceUri) { mutableStateOf(true) }
    var streamError by remember(layer.id, layer.sourceUri) { mutableStateOf<String?>(null) }

    val exoPlayer = remember(layer.id, layer.sourceUri, isHls) {
        ExoPlayer.Builder(context).build().apply {
            repeatMode = if (isHls) Player.REPEAT_MODE_OFF else if (layer.loop) Player.REPEAT_MODE_ALL else Player.REPEAT_MODE_OFF
            volume = if (layer.isMuted) 0f else layer.volume
            playWhenReady = true

            val listener = object : Player.Listener {
                override fun onPlaybackStateChanged(playbackState: Int) {
                    isBuffering = playbackState == Player.STATE_BUFFERING
                    if (playbackState == Player.STATE_READY) {
                        streamError = null
                    }
                }

                override fun onPlayerError(error: PlaybackException) {
                    isBuffering = false
                    streamError = if (isHls) "تعذر تشغيل رابط M3U8" else "تعذر تشغيل الفيديو"
                }
            }
            addListener(listener)

            runCatching {
                val uri = Uri.parse(layer.sourceUri.trim())
                if (isHls) {
                    val dataSourceFactory = DefaultHttpDataSource.Factory()
                        .setAllowCrossProtocolRedirects(true)
                        .setConnectTimeoutMs(8_000)
                        .setReadTimeoutMs(12_000)
                    val mediaItem = MediaItem.Builder()
                        .setUri(uri)
                        .setMimeType(MimeTypes.APPLICATION_M3U8)
                        .build()
                    val hlsSource = HlsMediaSource.Factory(dataSourceFactory)
                        .setAllowChunklessPreparation(true)
                        .createMediaSource(mediaItem)
                    setMediaSource(hlsSource)
                } else {
                    setMediaItem(MediaItem.fromUri(uri))
                }
                prepare()
            }.onFailure {
                isBuffering = false
                streamError = "رابط غير صالح"
            }
        }
    }

    LaunchedEffect(layer.volume, layer.isMuted, layer.loop) {
        exoPlayer.volume = if (layer.isMuted) 0f else layer.volume
        if (!isHls) {
            exoPlayer.repeatMode = if (layer.loop) Player.REPEAT_MODE_ALL else Player.REPEAT_MODE_OFF
        }
    }

    DisposableEffect(exoPlayer) {
        onDispose { exoPlayer.release() }
    }

    Box(
        modifier = modifier.background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    player = exoPlayer
                }
            },
            update = { it.player = exoPlayer },
            modifier = Modifier.fillMaxSize()
        )

        if (isHls) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = Color(0xFFE11D48).copy(alpha = 0.88f),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
            ) {
                Text(
                    text = "● HLS",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }

        if (isBuffering) {
            CircularProgressIndicator(
                color = MaterialTheme.colorScheme.secondary,
                strokeWidth = 2.dp,
                modifier = Modifier.size(26.dp)
            )
        }

        streamError?.let { err ->
            Column(
                modifier = Modifier
                    .background(Color.Black.copy(alpha = 0.78f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    Icons.Filled.ErrorOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp)
                )
                Text(err, style = MaterialTheme.typography.labelSmall, color = Color.White, maxLines = 1)
            }
        }
    }
}

@Composable
fun LiveLayersControlPanel(
    layers: List<LiveMediaLayer>,
    selectedLayerId: String?,
    onPickImageLayer: () -> Unit,
    onPickVideoLayer: () -> Unit,
    onOpenAddHlsDialog: () -> Unit,
    onSelectLayer: (String) -> Unit,
    onToggleVisibility: (String) -> Unit,
    onMoveLayerOrder: (String, Int) -> Unit,
    onUpdateLayer: (LiveMediaLayer) -> Unit,
    onRemoveLayer: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val studioColors = LocalStudioColors.current
    val sortedDesc = remember(layers) { layers.sortedByDescending { it.zOrder } }
    val selectedLayer = remember(layers, selectedLayerId) {
        layers.find { it.id == selectedLayerId }
    }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("live_layers_panel")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Filled.Layers, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                Text("طبقات البث (صور • فيديو • M3U8)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }

            // Quick-add buttons row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onPickImageLayer,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("live_add_image_layer_btn")
                ) {
                    Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("صورة", maxLines = 1)
                }

                OutlinedButton(
                    onClick = onPickVideoLayer,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("live_add_video_layer_btn")
                ) {
                    Icon(Icons.Filled.VideoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("فيديو", maxLines = 1)
                }

                Button(
                    onClick = onOpenAddHlsDialog,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1.15f)
                        .heightIn(min = 48.dp)
                        .testTag("live_add_hls_layer_btn")
                ) {
                    Icon(Icons.Filled.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("رابط M3U8", maxLines = 1)
                }
            }

            if (sortedDesc.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "أضف صورة (شعار أو خلفية)، فيديو محلي، أو رابط بث مباشر M3U8 لعرضه فوراً فوق أو مكان الكاميرا.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    sortedDesc.forEach { layer ->
                        val isSelected = layer.id == selectedLayerId
                        val accent = when (layer.type) {
                            LiveLayerType.HLS_STREAM -> Color(0xFFE11D48)
                            LiveLayerType.VIDEO -> MaterialTheme.colorScheme.secondary
                            LiveLayerType.IMAGE -> studioColors.broadcastAmber
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) accent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) accent else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectLayer(layer.id) }
                                .testTag("live_layer_row_${layer.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 10.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(layer.type.emoji, modifier = Modifier.padding(end = 6.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = layer.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${layer.type.labelAr} • ${layer.mode.labelAr}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = accent
                                    )
                                }
                                IconButton(onClick = { onMoveLayerOrder(layer.id, +1) }) {
                                    Icon(Icons.Filled.ArrowUpward, contentDescription = "رفع الطبقة للأمام", modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onMoveLayerOrder(layer.id, -1) }) {
                                    Icon(Icons.Filled.ArrowDownward, contentDescription = "خفض الطبقة للخلف", modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onToggleVisibility(layer.id) }) {
                                    Icon(
                                        imageVector = if (layer.visible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                                        contentDescription = if (layer.visible) "إخفاء الطبقة" else "إظهار الطبقة",
                                        tint = if (layer.visible) studioColors.liveGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(onClick = { onRemoveLayer(layer.id) }) {
                                    Icon(
                                        Icons.Filled.Delete,
                                        contentDescription = "حذف الطبقة",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Selected Layer Inspector
            if (selectedLayer != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "إعدادات: ${selectedLayer.title}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(LiveLayerMode.entries) { mode ->
                                FilterChip(
                                    selected = selectedLayer.mode == mode,
                                    onClick = { onUpdateLayer(selectedLayer.copy(mode = mode)) },
                                    label = { Text(mode.labelAr, style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.secondary
                                    ),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }

                        if (selectedLayer.mode != LiveLayerMode.FULLSCREEN) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("الحجم:", style = MaterialTheme.typography.labelSmall)
                                Slider(
                                    value = selectedLayer.scaleFraction,
                                    onValueChange = { onUpdateLayer(selectedLayer.copy(scaleFraction = it)) },
                                    valueRange = 0.20f..0.72f,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 8.dp)
                                )
                                Text("${(selectedLayer.scaleFraction * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall)
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("الشفافية:", style = MaterialTheme.typography.labelSmall)
                            Slider(
                                value = selectedLayer.opacity,
                                onValueChange = { onUpdateLayer(selectedLayer.copy(opacity = it)) },
                                valueRange = 0.1f..1f,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 8.dp)
                            )
                            Text("${(selectedLayer.opacity * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall)
                        }

                        if (selectedLayer.type == LiveLayerType.VIDEO || selectedLayer.type == LiveLayerType.HLS_STREAM) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { onUpdateLayer(selectedLayer.copy(isMuted = !selectedLayer.isMuted)) }
                                ) {
                                    Icon(
                                        imageVector = if (selectedLayer.isMuted) Icons.Filled.VolumeOff else Icons.Filled.VolumeUp,
                                        contentDescription = "كتم صوت الطبقة",
                                        tint = if (selectedLayer.isMuted) MaterialTheme.colorScheme.error else studioColors.liveGreen
                                    )
                                }
                                Slider(
                                    value = if (selectedLayer.isMuted) 0f else selectedLayer.volume,
                                    onValueChange = { onUpdateLayer(selectedLayer.copy(volume = it, isMuted = false)) },
                                    valueRange = 0f..1f,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 6.dp)
                                )
                                Text(
                                    text = if (selectedLayer.isMuted) "0%" else "${(selectedLayer.volume * 100).roundToInt()}%",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }

                        if (selectedLayer.type == LiveLayerType.VIDEO) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("تكرار الفيديو تلقائياً (Loop)", style = MaterialTheme.typography.labelSmall)
                                Switch(
                                    checked = selectedLayer.loop,
                                    onCheckedChange = { onUpdateLayer(selectedLayer.copy(loop = it)) }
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
fun AddHlsStreamDialog(
    onAdd: (title: String, url: String) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf("بث HLS مباشر") }
    var url by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إضافة رابط بث M3U8 (HLS)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "أدخل رابط بث مباشر أو قائمة تشغيل بصيغة .m3u8 عبر http:// أو https://",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("اسم الطبقة") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = {
                        url = it
                        errorMsg = null
                    },
                    label = { Text("رابط M3U8") },
                    placeholder = { Text("https://example.com/live/stream.m3u8") },
                    singleLine = true,
                    isError = errorMsg != null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("hls_url_input")
                )
                errorMsg?.let {
                    Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanUrl = url.trim()
                    val lower = cleanUrl.lowercase()
                    if (!lower.startsWith("https://") && !lower.startsWith("http://")) {
                        errorMsg = "يجب أن يبدأ الرابط بـ http:// أو https://"
                    } else if (cleanUrl.length < 12) {
                        errorMsg = "يرجى إدخال رابط بث صحيح"
                    } else {
                        onAdd(title.trim().ifBlank { "بث M3U8" }, cleanUrl)
                        onDismiss()
                    }
                },
                modifier = Modifier.testTag("hls_add_confirm_btn")
            ) {
                Text("إضافة للبث")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}
