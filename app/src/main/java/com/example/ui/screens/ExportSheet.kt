package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BroadcastOnHome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.R
import com.example.media.VideoExportEngine
import com.example.model.ExportUiState
import com.example.model.VideoProject
import com.example.ui.theme.LocalStudioColors
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportBottomSheet(
    project: VideoProject,
    exportState: ExportUiState,
    defaultResolution: Int,
    defaultFps: Int,
    defaultBitrateMbps: Int = VideoExportEngine.recommendedBitrateMbps(defaultResolution, defaultFps),
    defaultUseHevc: Boolean = false,
    onDismiss: () -> Unit,
    onStartExport: (Int, Int, Int, Boolean) -> Unit,
    onCancelExport: () -> Unit,
    onPushExportToPrism: (String) -> Unit
) {
    val context = LocalContext.current
    val studioColors = LocalStudioColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var resolutionHeight by remember { mutableIntStateOf(defaultResolution.let { if (it in listOf(720, 1080, 2160)) it else 1080 }) }
    var targetFps by remember { mutableIntStateOf(if (defaultFps == 30) 30 else 60) }
    var bitrateMbps by remember { mutableIntStateOf(defaultBitrateMbps.coerceIn(2, 80)) }
    var useHevc by remember { mutableStateOf(defaultUseHevc) }

    val supports4k60 = remember { VideoExportEngine.is4k60SupportedOnDevice() }
    val recommendedBitrate = remember(resolutionHeight, targetFps) {
        VideoExportEngine.recommendedBitrateMbps(resolutionHeight, targetFps)
    }

    val targetDims = remember(project.aspectRatio, resolutionHeight) {
        val ratio = project.aspectRatio.widthRatio / project.aspectRatio.heightRatio
        val h = resolutionHeight
        val w = ((h * ratio).roundToInt() / 2) * 2
        "${w}×${h}"
    }

    val estimatedSizeMb = remember(bitrateMbps, project.totalDurationMs, useHevc) {
        val seconds = (project.totalDurationMs / 1000f).coerceAtLeast(1f)
        val totalMbps = bitrateMbps.toFloat() + 0.192f // audio AAC ~192 kbps
        (totalMbps * seconds) / 8f
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.export_settings_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(project.title, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                        Text(
                            text = "${project.aspectRatio.id} ($targetDims) • ${project.clips.size} مقاطع • ${project.filterPreset.labelAr}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = String.format(Locale.US, "%.1fث", project.totalDurationMs / 1000f),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            when (exportState) {
                is ExportUiState.Idle -> {
                    // Resolution
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.HighQuality,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(stringResource(R.string.export_resolution), style = MaterialTheme.typography.labelLarge)
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(
                                listOf(
                                    720 to "720p HD",
                                    1080 to "1080p FHD",
                                    2160 to "4K UHD"
                                )
                            ) { (res, label) ->
                                val selected = resolutionHeight == res
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        resolutionHeight = res
                                        bitrateMbps = VideoExportEngine.recommendedBitrateMbps(res, targetFps)
                                        if (res >= 2160) useHevc = true
                                    },
                                    label = {
                                        Text(
                                            text = if (res == 2160) "$label ★" else label,
                                            fontWeight = if (res == 2160) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = if (res == 2160) {
                                            studioColors.broadcastAmber.copy(alpha = 0.24f)
                                        } else {
                                            MaterialTheme.colorScheme.primaryContainer
                                        },
                                        selectedLabelColor = if (res == 2160) {
                                            studioColors.broadcastAmber
                                        } else {
                                            MaterialTheme.colorScheme.primary
                                        }
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("export_res_${res}")
                                )
                            }
                        }

                        if (resolutionHeight >= 2160) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (supports4k60) studioColors.liveGreenContainer else studioColors.broadcastAmber.copy(alpha = 0.14f),
                                border = BorderStroke(
                                    1.dp,
                                    if (supports4k60) studioColors.liveGreen.copy(alpha = 0.5f) else studioColors.broadcastAmber.copy(alpha = 0.5f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (supports4k60) {
                                        "يدعم جهازك التصدير بدقة 4K بسرعة 60fps عتادياً ($targetDims)"
                                    } else {
                                        "سيتم استخدام التوافق التلقائي (Fallback) إذا لم يدعم معالج الجهاز ترميز 4K 60fps الكامل"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (supports4k60) studioColors.liveGreen else studioColors.broadcastAmber,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    // FPS & Codec
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(stringResource(R.string.export_fps), style = MaterialTheme.typography.labelLarge)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(30 to "30 FPS", 60 to "60 FPS").forEach { (fps, label) ->
                                    FilterChip(
                                        selected = targetFps == fps,
                                        onClick = {
                                            targetFps = fps
                                            bitrateMbps = VideoExportEngine.recommendedBitrateMbps(resolutionHeight, fps)
                                        },
                                        label = { Text(label) },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("export_fps_${fps}")
                                    )
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("الترميز (Codec)", style = MaterialTheme.typography.labelLarge)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = !useHevc,
                                    onClick = { useHevc = false },
                                    label = { Text("H.264") },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("export_codec_h264")
                                )
                                FilterChip(
                                    selected = useHevc,
                                    onClick = { useHevc = true },
                                    label = { Text("H.265") },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("export_codec_hevc")
                                )
                            }
                        }
                    }

                    // Custom Video Bitrate Settings
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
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
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Speed,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "معدل البت المخصص (Bitrate)",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = "$bitrateMbps Mbps",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            Slider(
                                value = bitrateMbps.toFloat(),
                                onValueChange = { bitrateMbps = it.roundToInt().coerceIn(2, 80) },
                                valueRange = 2f..80f,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("export_bitrate_slider")
                            )

                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                contentPadding = PaddingValues(horizontal = 2.dp)
                            ) {
                                items(
                                    listOf(
                                        recommendedBitrate to "موصى ($recommendedBitrate)",
                                        12 to "12M",
                                        25 to "25M",
                                        40 to "40M",
                                        55 to "55M",
                                        75 to "75M"
                                    )
                                ) { (mbps, label) ->
                                    FilterChip(
                                        selected = bitrateMbps == mbps,
                                        onClick = { bitrateMbps = mbps },
                                        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("export_bitrate_preset_$mbps")
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val qualityTier = when {
                                    bitrateMbps >= 50 -> "جودة سينمائية 4K"
                                    bitrateMbps >= 25 -> "جودة بث فائقة"
                                    bitrateMbps >= 12 -> "جودة عالية متوازنة"
                                    else -> "حجم ملف اقتصادي"
                                }
                                Text(
                                    text = qualityTier,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = String.format(Locale.US, "الحجم التقديري: ~%.1f MB", estimatedSizeMb),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = studioColors.broadcastAmber
                                )
                            }
                        }
                    }

                    Button(
                        onClick = { onStartExport(resolutionHeight, targetFps, bitrateMbps, useHevc) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("start_export_btn")
                    ) {
                        Icon(Icons.Filled.MovieCreation, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        val resTag = if (resolutionHeight >= 2160) "4K" else "${resolutionHeight}p"
                        Text("بدء التصدير ($resTag • ${targetFps}fps • ${bitrateMbps}M)")
                    }
                }

                is ExportUiState.Exporting -> {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(stringResource(R.string.exporting_progress), style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "${exportState.progressPercent}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        LinearProgressIndicator(
                            progress = { exportState.progressPercent / 100f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                        )
                        Text(
                            text = "${if (resolutionHeight >= 2160) "4K UHD" else "${resolutionHeight}p"} • ${targetFps} FPS • $bitrateMbps Mbps • ${if (useHevc) "H.265" else "H.264"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = onCancelExport,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) {
                            Text("إلغاء التصدير")
                        }
                    }
                }

                is ExportUiState.Completed -> {
                    val sizeMb = exportState.fileSizeBytes / (1024f * 1024f)
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = studioColors.liveGreenContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = studioColors.liveGreen,
                                modifier = Modifier.size(28.dp)
                            )
                            Column {
                                Text(
                                    text = stringResource(R.string.export_complete),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = studioColors.liveGreen
                                )
                                Text(
                                    text = String.format(Locale.US, "MP4 جاهز • %.2f MB • %d Mbps", sizeMb, bitrateMbps),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val file = File(exportState.outputPath)
                                if (file.exists()) {
                                    val uri = FileProvider.getUriForFile(
                                        context,
                                        "${context.packageName}.fileprovider",
                                        file
                                    )
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "video/mp4"
                                        putExtra(Intent.EXTRA_STREAM, uri)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(Intent.createChooser(intent, "مشاركة الفيديو"))
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("share_export_btn")
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.share_video))
                        }

                        Button(
                            onClick = { onPushExportToPrism(exportState.outputPath) },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("push_export_to_prism_btn")
                        ) {
                            Icon(
                                Icons.Filled.BroadcastOnHome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.send_export_to_prism),
                                color = MaterialTheme.colorScheme.onSecondary
                            )
                        }
                    }
                }

                is ExportUiState.Failed -> {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                            Text(exportState.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                        }
                    }
                    Button(
                        onClick = { onStartExport(resolutionHeight, targetFps, bitrateMbps, useHevc) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Text("إعادة المحاولة")
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}
