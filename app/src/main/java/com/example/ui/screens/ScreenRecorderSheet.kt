package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.model.ScreenRecordAudioMode
import com.example.model.ScreenRecordResolution
import com.example.model.ScreenRecordSettings
import com.example.model.ScreenRecorderState
import com.example.model.ScreenRecordingItem
import com.example.recorder.ScreenRecordService
import com.example.ui.theme.LocalStudioColors
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ScreenRecorderBottomSheet(
    state: ScreenRecorderState,
    onDismiss: () -> Unit,
    onUpdateSettings: (ScreenRecordSettings) -> Unit,
    onOpenRecordingInEditor: (String) -> Unit,
    onSaveToGallery: (String) -> Unit,
    onDeleteRecording: (String) -> Unit,
    onClearNotices: () -> Unit
) {
    val context = LocalContext.current
    val studioColors = LocalStudioColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var localPermissionWarning by remember { mutableStateOf<String?>(null) }

    val mediaProjectionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val data = result.data
        if (result.resultCode == Activity.RESULT_OK && data != null) {
            localPermissionWarning = null
            onClearNotices()
            ScreenRecordService.startService(context, result.resultCode, data)
        } else {
            localPermissionWarning = "تم إلغاء إذن التقاط الشاشة. اضغط بدء التسجيل للمحاولة مجدداً."
        }
    }

    val launchCaptureIntent = {
        val manager = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        mediaProjectionLauncher.launch(manager.createScreenCaptureIntent())
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val needsAudio = state.settings.audioMode.requiresRecordAudioPermission
        val audioGranted = if (needsAudio) {
            grants[Manifest.permission.RECORD_AUDIO] == true ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

        if (!audioGranted) {
            localPermissionWarning = "مطلوب إذن الصوت لتسجيل صوت اللعبة/التطبيق أو الميكروفون، أو اختر وضع \"بدون صوت\"."
        } else {
            localPermissionWarning = null
            launchCaptureIntent()
        }
    }

    val startRecordingWithChecks = {
        val missing = buildList {
            if (state.settings.audioMode.requiresRecordAudioPermission &&
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECORD_AUDIO
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                add(Manifest.permission.RECORD_AUDIO)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        if (missing.isNotEmpty()) {
            permissionLauncher.launch(missing.toTypedArray())
        } else {
            localPermissionWarning = null
            launchCaptureIntent()
        }
    }

    val settings = state.settings
    val controlsEnabled = !state.isRecording && !state.isStarting

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = studioColors.sheetContainer,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 6.dp)
                    .width(40.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(MaterialTheme.colorScheme.outlineVariant)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (state.isRecording) {
                        MaterialTheme.colorScheme.error.copy(alpha = 0.16f)
                    } else {
                        studioColors.prismCyan.copy(alpha = 0.14f)
                    }
                ) {
                    Box(
                        modifier = Modifier.size(44.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (state.isRecording) Icons.Filled.FiberManualRecord else Icons.Filled.Videocam,
                            contentDescription = "مسجل الشاشة",
                            tint = if (state.isRecording) MaterialTheme.colorScheme.error else studioColors.prismCyan,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "مسجل الشاشة والصوت الداخلي",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "تسجيل الألعاب والتطبيقات بدقة عالية مع الصوت الداخلي",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("screen_rec_close_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "إغلاق مسجل الشاشة",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 580.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Active recording / countdown banner
                if (state.isRecording || state.isStarting || state.countdownRemaining > 0) {
                    item(key = "active_banner") {
                        ActiveRecordingBanner(
                            state = state,
                            onStop = { ScreenRecordService.stopService(context) }
                        )
                    }
                }

                // Inline notices / warnings
                val warningText = localPermissionWarning ?: state.errorMessage
                if (!warningText.isNullOrBlank()) {
                    item(key = "warning_banner") {
                        NoticeBanner(
                            message = warningText,
                            isError = true,
                            onDismiss = {
                                localPermissionWarning = null
                                onClearNotices()
                            }
                        )
                    }
                } else if (!state.statusMessage.isNullOrBlank()) {
                    item(key = "status_banner") {
                        NoticeBanner(
                            message = state.statusMessage,
                            isError = false,
                            onDismiss = onClearNotices
                        )
                    }
                }

                // Primary start / stop CTA
                item(key = "primary_cta") {
                    if (state.isRecording || state.isStarting) {
                        Button(
                            onClick = { ScreenRecordService.stopService(context) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("screen_rec_stop_btn"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = MaterialTheme.colorScheme.onError
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Stop,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "إيقاف وحفظ التسجيل",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        Button(
                            onClick = startRecordingWithChecks,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("screen_rec_start_btn"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = studioColors.coralRed,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Filled.FiberManualRecord,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "بدء تسجيل الشاشة",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Audio source mode selector
                item(key = "audio_section") {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        ),
                        border = BorderStroke(1.dp, studioColors.subtleDivider)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.GraphicEq,
                                    contentDescription = null,
                                    tint = studioColors.prismCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "مصدر الصوت",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            ScreenRecordAudioMode.entries.forEach { mode ->
                                AudioModeOptionRow(
                                    mode = mode,
                                    selected = settings.audioMode == mode,
                                    enabled = controlsEnabled,
                                    onClick = {
                                        onUpdateSettings(settings.copy(audioMode = mode))
                                    }
                                )
                            }

                            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
                                settings.audioMode.requiresInternalAudio
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = studioColors.broadcastAmberContainer
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Info,
                                            contentDescription = null,
                                            tint = studioColors.broadcastAmber,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = "التقاط الصوت الداخلي يتطلب Android 10 أو أحدث؛ سيتم استخدام الصوت المتاح فقط.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }

                            // Gain sliders
                            if (settings.audioMode.requiresInternalAudio) {
                                GainSliderRow(
                                    label = "مستوى الصوت الداخلي (اللعبة/التطبيق)",
                                    value = settings.internalGain,
                                    enabled = controlsEnabled,
                                    icon = Icons.Filled.VolumeUp,
                                    testTag = "screen_rec_internal_gain_slider",
                                    onValueChange = {
                                        onUpdateSettings(settings.copy(internalGain = it))
                                    }
                                )
                            }
                            if (settings.audioMode.requiresMic) {
                                GainSliderRow(
                                    label = "مستوى الميكروفون",
                                    value = settings.micGain,
                                    enabled = controlsEnabled,
                                    icon = Icons.Filled.Mic,
                                    testTag = "screen_rec_mic_gain_slider",
                                    onValueChange = {
                                        onUpdateSettings(settings.copy(micGain = it))
                                    }
                                )
                            }
                        }
                    }
                }

                // Video quality section
                item(key = "quality_section") {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        ),
                        border = BorderStroke(1.dp, studioColors.subtleDivider)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "جودة الفيديو والإعدادات",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            // Resolution chips
                            Text(
                                text = "الدقة",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                ScreenRecordResolution.entries.forEach { res ->
                                    FilterChip(
                                        selected = settings.resolution == res,
                                        enabled = controlsEnabled,
                                        onClick = {
                                            onUpdateSettings(
                                                settings.copy(
                                                    resolution = res,
                                                    bitrateMbps = res.defaultBitrateMbps
                                                )
                                            )
                                        },
                                        label = { Text(res.label) },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("screen_rec_res_${res.id}"),
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = studioColors.prismCyan.copy(alpha = 0.2f),
                                            selectedLabelColor = studioColors.prismCyan
                                        )
                                    )
                                }
                            }

                            // FPS chips
                            Text(
                                text = "معدل الإطارات (FPS)",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                listOf(30, 60).forEach { fps ->
                                    FilterChip(
                                        selected = settings.fps == fps,
                                        enabled = controlsEnabled,
                                        onClick = { onUpdateSettings(settings.copy(fps = fps)) },
                                        label = { Text("$fps FPS") },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("screen_rec_fps_$fps"),
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = studioColors.prismCyan.copy(alpha = 0.2f),
                                            selectedLabelColor = studioColors.prismCyan
                                        )
                                    )
                                }
                            }

                            // Bitrate slider
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "معدل البت (Bitrate)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "${settings.bitrateMbps} Mbps",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = studioColors.prismCyan,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                                Slider(
                                    value = settings.bitrateMbps.toFloat(),
                                    onValueChange = {
                                        onUpdateSettings(settings.copy(bitrateMbps = it.roundToInt().coerceIn(4, 32)))
                                    },
                                    enabled = controlsEnabled,
                                    valueRange = 4f..32f,
                                    steps = 27,
                                    modifier = Modifier.testTag("screen_rec_bitrate_slider"),
                                    colors = SliderDefaults.colors(
                                        thumbColor = studioColors.prismCyan,
                                        activeTrackColor = studioColors.prismCyan
                                    )
                                )
                            }

                            // Countdown chips
                            Text(
                                text = "العد التنازلي قبل البدء",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                listOf(0, 3, 5).forEach { seconds ->
                                    val label = if (seconds == 0) "فوري" else "$seconds ثوانٍ"
                                    FilterChip(
                                        selected = settings.countdownSeconds == seconds,
                                        enabled = controlsEnabled,
                                        onClick = {
                                            onUpdateSettings(settings.copy(countdownSeconds = seconds))
                                        },
                                        label = { Text(label) },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("screen_rec_countdown_$seconds"),
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = studioColors.broadcastAmberContainer,
                                            selectedLabelColor = studioColors.broadcastAmber
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                // Recorded videos header
                item(key = "library_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.VideoLibrary,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "التسجيلات المحفوظة (${state.recordings.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = "تحرير / حفظ / مشاركة",
                            style = MaterialTheme.typography.labelSmall,
                            color = studioColors.textMuted
                        )
                    }
                }

                if (state.recordings.isEmpty()) {
                    item(key = "empty_library") {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            border = BorderStroke(1.dp, studioColors.subtleDivider)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AudioFile,
                                    contentDescription = null,
                                    tint = studioColors.textMuted,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    text = "لا توجد تسجيلات شاشة بعد. اضغط \"بدء تسجيل الشاشة\" لبدء أول تسجيل بدقة عالية.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(
                        items = state.recordings,
                        key = { it.filePath }
                    ) { item ->
                        RecordingItemCard(
                            item = item,
                            onEdit = { onOpenRecordingInEditor(item.filePath) },
                            onSave = { onSaveToGallery(item.filePath) },
                            onShare = { shareRecording(context, item.filePath) },
                            onDelete = { onDeleteRecording(item.filePath) }
                        )
                    }
                }

                item(key = "bottom_spacer") {
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun ActiveRecordingBanner(
    state: ScreenRecorderState,
    onStop: () -> Unit
) {
    val studioColors = LocalStudioColors.current
    val pulseTransition = rememberInfiniteTransition(label = "rec_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(650),
            repeatMode = RepeatMode.Reverse
        ),
        label = "rec_pulse_alpha"
    )

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .alpha(pulseAlpha)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.error)
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (state.countdownRemaining > 0) {
                        "يبدأ التسجيل خلال ${state.countdownRemaining}..."
                    } else {
                        "جاري تسجيل الشاشة • ${state.timecode}"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontFamily = if (state.countdownRemaining == 0) FontFamily.Monospace else FontFamily.Default
                )
                val note = state.activeAudioNote ?: "يمكنك إيقاف التسجيل من الإشعارات في أي وقت"
                Text(
                    text = note,
                    style = MaterialTheme.typography.bodySmall,
                    color = studioColors.textMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            TextButton(
                onClick = onStop,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(
                    text = "إيقاف",
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun NoticeBanner(
    message: String,
    isError: Boolean,
    onDismiss: () -> Unit
) {
    val studioColors = LocalStudioColors.current
    val bgColor = if (isError) {
        MaterialTheme.colorScheme.error.copy(alpha = 0.12f)
    } else {
        studioColors.liveGreenContainer
    }
    val tint = if (isError) MaterialTheme.colorScheme.error else studioColors.liveGreen
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = bgColor,
        border = BorderStroke(1.dp, tint.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (isError) Icons.Filled.Info else Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "إغلاق التنبيه",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun AudioModeOptionRow(
    mode: ScreenRecordAudioMode,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val studioColors = LocalStudioColors.current
    val bg by animateColorAsState(
        targetValue = if (selected) {
            studioColors.prismCyan.copy(alpha = 0.14f)
        } else {
            MaterialTheme.colorScheme.surface.copy(alpha = 0.6f)
        },
        label = "audio_mode_bg"
    )
    val border = if (selected) studioColors.prismCyan else studioColors.subtleDivider
    val icon: ImageVector = when (mode) {
        ScreenRecordAudioMode.INTERNAL_ONLY -> Icons.Filled.VolumeUp
        ScreenRecordAudioMode.INTERNAL_AND_MIC -> Icons.Filled.GraphicEq
        ScreenRecordAudioMode.MIC_ONLY -> Icons.Filled.Mic
        ScreenRecordAudioMode.NONE -> Icons.Filled.VolumeOff
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = bg,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, border),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .testTag("screen_rec_audio_${mode.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) studioColors.prismCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = mode.labelAr,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = mode.descriptionAr,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = "محدد",
                    tint = studioColors.prismCyan,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun GainSliderRow(
    label: String,
    value: Float,
    enabled: Boolean,
    icon: ImageVector,
    testTag: String,
    onValueChange: (Float) -> Unit
) {
    val studioColors = LocalStudioColors.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "${(value * 100f).roundToInt()}%",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = studioColors.prismCyan,
                fontFamily = FontFamily.Monospace
            )
        }
        Slider(
            value = value,
            onValueChange = { onValueChange(((it * 20f).roundToInt() / 20f).coerceIn(0.2f, 2.0f)) },
            enabled = enabled,
            valueRange = 0.2f..2.0f,
            modifier = Modifier.testTag(testTag),
            colors = SliderDefaults.colors(
                thumbColor = studioColors.prismCyan,
                activeTrackColor = studioColors.prismCyan
            )
        )
    }
}

@Composable
private fun RecordingItemCard(
    item: ScreenRecordingItem,
    onEdit: () -> Unit,
    onSave: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    val studioColors = LocalStudioColors.current
    val sizeMb = String.format(Locale.US, "%.1f MB", item.sizeBytes / (1024.0 * 1024.0))
    val durationText = formatDurationMs(item.durationMs)
    val dateText = remember(item.createdAtMs) {
        SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.US).format(Date(item.createdAtMs))
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        ),
        border = BorderStroke(1.dp, studioColors.subtleDivider)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = studioColors.coralRed.copy(alpha = 0.14f)
                ) {
                    Box(
                        modifier = Modifier.size(40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Videocam,
                            contentDescription = null,
                            tint = studioColors.coralRed,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.fileName,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$durationText • $sizeMb • $dateText",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
            HorizontalDivider(color = studioColors.subtleDivider)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.testTag("screen_rec_edit_${item.fileName}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = "تحرير التسجيل في المحرر",
                        tint = studioColors.coralRed
                    )
                }
                IconButton(
                    onClick = onSave,
                    modifier = Modifier.testTag("screen_rec_save_${item.fileName}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.SaveAlt,
                        contentDescription = "حفظ في المعرض",
                        tint = studioColors.liveGreen
                    )
                }
                IconButton(
                    onClick = onShare,
                    modifier = Modifier.testTag("screen_rec_share_${item.fileName}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = "مشاركة التسجيل",
                        tint = studioColors.prismCyan
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("screen_rec_delete_${item.fileName}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = "حذف التسجيل",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

private fun formatDurationMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}

private fun shareRecording(context: Context, filePath: String) {
    val file = File(filePath)
    if (!file.exists()) return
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
    context.startActivity(Intent.createChooser(intent, "مشاركة تسجيل الشاشة"))
}
