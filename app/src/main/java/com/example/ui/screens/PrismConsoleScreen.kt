package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.BroadcastOnHome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Http
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.material3.minimumInteractiveComponentSize
import com.example.R
import com.example.model.ChromaKeyColorPreset
import com.example.model.ChromaKeySettings
import com.example.model.PrismConnectionStatus
import com.example.model.PrismDiscoveredHost
import com.example.model.PrismLiveState
import com.example.model.PrismProfile
import com.example.model.PrismSimulcastTarget
import com.example.model.StreamDeckButton
import com.example.model.VideoProject
import com.example.ui.theme.LocalStudioColors
import java.util.Locale

@Composable
fun PrismConsoleScreen(
    prismState: PrismLiveState,
    prismProfiles: List<PrismProfile>,
    discoveredHosts: List<PrismDiscoveredHost>,
    isScanningLan: Boolean,
    streamDeckButtons: List<StreamDeckButton>,
    activeProject: VideoProject,
    defaultHost: String,
    defaultPort: Int,
    isBridgeServerRunning: Boolean,
    bridgeVideoUrl: String,
    bridgeOverlayUrl: String,
    bridgeClipUrl: String,
    bridgeClients: Int,
    onScanLan: (Int) -> Unit,
    onConnect: (String, Int, String, String) -> Unit,
    onDisconnect: () -> Unit,
    onEnableSandbox: () -> Unit,
    onToggleSimulcastTarget: (String) -> Unit,
    onUpsertRtmpTarget: (PrismSimulcastTarget) -> Unit = {},
    onRemoveRtmpTarget: (String) -> Unit = {},
    onSyncRtmpTargets: () -> Unit = {},
    onToggleBeautyFilter: () -> Unit,
    onToggleChromaKey: () -> Unit,
    onUpdateChromaKey: (ChromaKeySettings) -> Unit,
    onSelectChromaKeySource: (String) -> Unit,
    onApplyChromaKeyToScene: () -> Unit,
    onSelectProgramScene: (String) -> Unit,
    onSelectPreviewScene: (String) -> Unit,
    onTriggerTransition: () -> Unit,
    onSelectTransition: (String) -> Unit,
    onSetTransitionDuration: (Int) -> Unit,
    onToggleReplayBuffer: () -> Unit,
    onSaveReplayBuffer: () -> Unit,
    onToggleStudioMode: () -> Unit,
    onToggleSceneItem: (Int, Boolean) -> Unit,
    onToggleInputMute: (String) -> Unit,
    onSetInputVolume: (String, Float) -> Unit,
    onToggleStream: () -> Unit,
    onToggleRecord: () -> Unit,
    onExecuteStreamDeck: (StreamDeckButton) -> Unit,
    onPushTextToPrism: (String, String) -> Unit,
    onPushActiveClipToPrism: (String) -> Unit,
    onStartBridgeServer: () -> Unit,
    onStopBridgeServer: () -> Unit,
    onCameraFrameJpeg: (ByteArray) -> Unit,
    onPushMobileCamToPrism: () -> Unit,
    modifier: Modifier = Modifier
) {
    val studioColors = LocalStudioColors.current
    var hostInput by remember(defaultHost) { mutableStateOf(defaultHost) }
    var portInput by remember(defaultPort) { mutableStateOf(defaultPort.toString()) }
    var passwordInput by remember { mutableStateOf("") }
    var bridgeTextInput by remember { mutableStateOf("🔴 بث PRISM مباشر • حلقة جديدة") }
    var mediaSourceName by remember { mutableStateOf("InShot_Clip_Player") }
    var textSourceName by remember { mutableStateOf("PRISM_Lower_Third") }
    var showRtmpEditorSheet by remember { mutableStateOf(false) }
    var editingRtmpTarget by remember { mutableStateOf<PrismSimulcastTarget?>(null) }

    val isActiveControl = prismState.status == PrismConnectionStatus.CONNECTED ||
        prismState.status == PrismConnectionStatus.SANDBOX_PREVIEW

    if (showRtmpEditorSheet) {
        RtmpDestinationEditorSheet(
            existingTarget = editingRtmpTarget,
            onSave = onUpsertRtmpTarget,
            onDelete = onRemoveRtmpTarget,
            onDismiss = {
                showRtmpEditorSheet = false
                editingRtmpTarget = null
            }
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
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                PrismStatusBanner(
                    prismState = prismState,
                    onDisconnect = onDisconnect
                )
            }

            // Always-available Wi-Fi Web Bridge for PRISM Live Studio PC (Web Source & Media Source)
            item {
                PrismWebBridgeCard(
                    isRunning = isBridgeServerRunning,
                    videoUrl = bridgeVideoUrl,
                    overlayUrl = bridgeOverlayUrl,
                    clipUrl = bridgeClipUrl,
                    clients = bridgeClients,
                    onStart = onStartBridgeServer,
                    onStop = onStopBridgeServer
                )
            }

            // Always-accessible Multi-Destination RTMP Configuration (YouTube, Twitch, Facebook, Custom)
            if (!isActiveControl) {
                item {
                    RtmpDestinationsCard(
                        targets = prismState.simulcastTargets,
                        onToggleTarget = onToggleSimulcastTarget,
                        onEditTarget = { target ->
                            editingRtmpTarget = target
                            showRtmpEditorSheet = true
                        },
                        onAddTarget = {
                            editingRtmpTarget = null
                            showRtmpEditorSheet = true
                        },
                        onSyncTargets = onSyncRtmpTargets
                    )
                }
            }

            if (!isActiveControl) {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surface,
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "إعداد الاتصال بـ PRISM Live Studio",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                FilledTonalButton(
                                    onClick = {
                                        onScanLan(portInput.toIntOrNull() ?: 4455)
                                    },
                                    enabled = !isScanningLan,
                                    modifier = Modifier.testTag("prism_scan_lan_btn")
                                ) {
                                    if (isScanningLan) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Icon(Icons.Filled.Radar, contentDescription = null, modifier = Modifier.size(18.dp))
                                    }
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (isScanningLan) "جاري البحث..." else "مسح الشبكة")
                                }
                            }

                            if (discoveredHosts.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "تم العثور على أجهزة PRISM Live في الشبكة:",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = studioColors.liveGreen
                                    )
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(discoveredHosts) { found ->
                                            Surface(
                                                onClick = {
                                                    hostInput = found.host
                                                    portInput = found.port.toString()
                                                },
                                                shape = RoundedCornerShape(10.dp),
                                                color = studioColors.liveGreenContainer,
                                                border = androidx.compose.foundation.BorderStroke(1.dp, studioColors.liveGreen)
                                            ) {
                                                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                                    Text(found.host, style = MaterialTheme.typography.labelLarge, color = Color.White)
                                                    Text(
                                                        "${found.port} • ${found.latencyMs}ms",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = studioColors.liveGreen
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = hostInput,
                                    onValueChange = { hostInput = it },
                                    label = { Text(stringResource(R.string.prism_host_label)) },
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(2f)
                                        .testTag("prism_host_input")
                                )
                                OutlinedTextField(
                                    value = portInput,
                                    onValueChange = { portInput = it.filter(Char::isDigit) },
                                    label = { Text(stringResource(R.string.prism_port_label)) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("prism_port_input")
                                )
                            }
                            OutlinedTextField(
                                value = passwordInput,
                                onValueChange = { passwordInput = it },
                                label = { Text(stringResource(R.string.prism_password_label)) },
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("prism_password_input")
                            )

                            if (prismState.errorMessage != null) {
                                Text(
                                    text = prismState.errorMessage,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }

                            Button(
                                onClick = {
                                    val port = portInput.toIntOrNull() ?: 4455
                                    onConnect(hostInput, port, passwordInput, "PRISM $hostInput")
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("prism_connect_btn")
                            ) {
                                Icon(Icons.Filled.Link, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondary)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.prism_connect),
                                    color = MaterialTheme.colorScheme.onSecondary,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            OutlinedButton(
                                onClick = onEnableSandbox,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("prism_sandbox_btn")
                            ) {
                                Icon(Icons.Filled.Sensors, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.prism_enable_sandbox))
                            }
                        }
                    }
                }

                if (prismProfiles.isNotEmpty()) {
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(prismProfiles, key = { it.id }) { profile ->
                                Surface(
                                    onClick = {
                                        hostInput = profile.host
                                        portInput = profile.port.toString()
                                        passwordInput = profile.password
                                        onConnect(profile.host, profile.port, profile.password, profile.name)
                                    },
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(profile.name, style = MaterialTheme.typography.labelLarge)
                                        Text(
                                            "${profile.host}:${profile.port}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // PRISM Multi-Platform Simulcast & Beauty Filter Bar
                item {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surface,
                        border = androidx.compose.foundation.BorderStroke(1.dp, studioColors.prismCyan.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "البث المتعدد PRISM Multi-Simulcast",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = studioColors.prismCyan
                                )
                                FilterChip(
                                    selected = prismState.beautyFilterEnabled,
                                    onClick = onToggleBeautyFilter,
                                    leadingIcon = {
                                        Icon(
                                            Icons.Filled.AutoAwesome,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    label = {
                                        Text(if (prismState.beautyFilterEnabled) "Beauty: مفعّل" else "Beauty: معطّل")
                                    },
                                    modifier = Modifier.testTag("prism_beauty_toggle_chip")
                                )
                            }

                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(prismState.simulcastTargets, key = { it.id }) { target ->
                                    val accent = Color(target.colorHex)
                                    FilterChip(
                                        selected = target.enabled,
                                        onClick = { onToggleSimulcastTarget(target.id) },
                                        label = {
                                            Text(if (target.isConfigured) "${target.name} ✓" else target.name)
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = accent.copy(alpha = 0.22f),
                                            selectedLabelColor = Color.White
                                        ),
                                        modifier = Modifier.testTag("prism_simulcast_${target.id}")
                                    )
                                }
                            }
                        }
                    }
                }

                // Multi-Destination RTMP Settings Card (URLs, Stream Keys, Bitrates & Sync)
                item {
                    RtmpDestinationsCard(
                        targets = prismState.simulcastTargets,
                        onToggleTarget = onToggleSimulcastTarget,
                        onEditTarget = { target ->
                            editingRtmpTarget = target
                            showRtmpEditorSheet = true
                        },
                        onAddTarget = {
                            editingRtmpTarget = null
                            showRtmpEditorSheet = true
                        },
                        onSyncTargets = onSyncRtmpTargets
                    )
                }

                // Live Broadcast Deck: Stream + Record + Replay Buffer + Telemetry
                item {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surface,
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = onToggleStream,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (prismState.isStreaming) MaterialTheme.colorScheme.primary
                                        else studioColors.surfaceElevated
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("prism_stream_toggle_btn")
                                ) {
                                    Icon(Icons.Filled.BroadcastOnHome, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (prismState.isStreaming) stringResource(R.string.prism_stream_stop)
                                        else stringResource(R.string.prism_stream_start),
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Button(
                                    onClick = onToggleRecord,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (prismState.isRecording) studioColors.broadcastAmber
                                        else studioColors.surfaceElevated
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("prism_record_toggle_btn")
                                ) {
                                    Icon(
                                        Icons.Filled.FiberManualRecord,
                                        contentDescription = null,
                                        tint = if (prismState.isRecording) Color.Black else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (prismState.isRecording) stringResource(R.string.prism_record_stop)
                                        else stringResource(R.string.prism_record_start),
                                        color = if (prismState.isRecording) Color.Black else Color.White
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onToggleReplayBuffer,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("prism_replay_toggle_btn")
                                ) {
                                    Icon(
                                        Icons.Filled.History,
                                        contentDescription = null,
                                        tint = if (prismState.isReplayBufferActive) studioColors.liveGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (prismState.isReplayBufferActive) "Replay: يعمل" else "Replay: متوقف")
                                }
                                Button(
                                    onClick = onSaveReplayBuffer,
                                    enabled = prismState.isReplayBufferActive,
                                    colors = ButtonDefaults.buttonColors(containerColor = studioColors.liveGreenContainer),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("prism_save_replay_btn")
                                ) {
                                    Icon(Icons.Filled.Replay, contentDescription = null, tint = studioColors.liveGreen, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("حفظ لقطة فورية", color = studioColors.liveGreen)
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                PrismTelemetryMetric("FPS", String.format(Locale.US, "%.0f", prismState.telemetry.activeFps))
                                PrismTelemetryMetric("CPU", String.format(Locale.US, "%.1f%%", prismState.telemetry.cpuUsage))
                                PrismTelemetryMetric("Dropped", "${prismState.telemetry.skippedFrames}")
                                PrismTelemetryMetric("LIVE", prismState.telemetry.streamTimecode)
                            }
                        }
                    }
                }

                // Stream Deck Macro Pad
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Filled.Bolt, contentDescription = null, tint = studioColors.broadcastAmber, modifier = Modifier.size(20.dp))
                            Text(
                                text = "لوحة الماكرو السريعة لـ PRISM",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        val rows = streamDeckButtons.chunked(3)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            rows.forEach { rowButtons ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    rowButtons.forEach { btn ->
                                        val accent = Color(btn.accentHex)
                                        Surface(
                                            onClick = { onExecuteStreamDeck(btn) },
                                            shape = MaterialTheme.shapes.medium,
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                            border = androidx.compose.foundation.BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(74.dp)
                                                .testTag("stream_deck_${btn.id}")
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(8.dp),
                                                verticalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(8.dp)
                                                        .clip(CircleShape)
                                                        .background(accent)
                                                )
                                                Column {
                                                    Text(
                                                        text = btn.label,
                                                        style = MaterialTheme.typography.labelLarge,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = btn.subtitle,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = accent,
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
                }

                // Customizable Transitions & Studio Mode Card
                item {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface,
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Switch(
                                        checked = prismState.isStudioMode,
                                        onCheckedChange = { onToggleStudioMode() },
                                        modifier = Modifier.testTag("prism_studio_mode_switch")
                                    )
                                    Text(stringResource(R.string.prism_studio_mode), style = MaterialTheme.typography.bodyMedium)
                                }
                                if (prismState.isStudioMode) {
                                    FilledTonalButton(
                                        onClick = onTriggerTransition,
                                        modifier = Modifier.testTag("prism_transition_btn")
                                    ) {
                                        Icon(Icons.Filled.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("انتقال")
                                    }
                                }
                            }

                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(prismState.availableTransitions) { tName ->
                                    FilterChip(
                                        selected = prismState.currentTransitionName == tName,
                                        onClick = { onSelectTransition(tName) },
                                        label = { Text(tName) }
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "المدة: ${prismState.currentTransitionDurationMs}ms",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Slider(
                                    value = prismState.currentTransitionDurationMs.toFloat(),
                                    onValueChange = { onSetTransitionDuration(it.toInt()) },
                                    valueRange = 100f..1500f,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(start = 10.dp)
                                )
                            }
                        }
                    }
                }

                // Scenes Switcher Grid
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.prism_scenes_section), style = MaterialTheme.typography.titleMedium)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(prismState.scenes, key = { it.sceneName }) { scene ->
                                val isProgram = prismState.currentProgramScene == scene.sceneName
                                val isPreview = prismState.isStudioMode && prismState.currentPreviewScene == scene.sceneName
                                val borderColor = when {
                                    isProgram -> MaterialTheme.colorScheme.primary
                                    isPreview -> studioColors.liveGreen
                                    else -> MaterialTheme.colorScheme.outline
                                }
                                Surface(
                                    onClick = {
                                        if (prismState.isStudioMode && !isProgram) {
                                            onSelectPreviewScene(scene.sceneName)
                                        } else {
                                            onSelectProgramScene(scene.sceneName)
                                        }
                                    },
                                    shape = MaterialTheme.shapes.medium,
                                    color = if (isProgram) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceVariant,
                                    border = androidx.compose.foundation.BorderStroke(if (isProgram || isPreview) 2.dp else 1.dp, borderColor),
                                    modifier = Modifier
                                        .width(154.dp)
                                        .testTag("prism_scene_${scene.sceneIndex}")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = when {
                                                isProgram -> "● PROGRAM"
                                                isPreview -> "● PREVIEW"
                                                else -> "SCENE"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = when {
                                                isProgram -> MaterialTheme.colorScheme.primary
                                                isPreview -> studioColors.liveGreen
                                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                        )
                                        Text(
                                            text = scene.sceneName,
                                            style = MaterialTheme.typography.titleMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Live Stream Scene Chroma Key (Green Screen) Layer Card
                item {
                    PrismChromaKeyCard(
                        prismState = prismState,
                        onToggleChromaKey = onToggleChromaKey,
                        onUpdateChromaKey = onUpdateChromaKey,
                        onSelectChromaKeySource = onSelectChromaKeySource,
                        onApplyToScene = onApplyChromaKeyToScene
                    )
                }

                // InShot -> PRISM Direct Bridge Card
                item {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.prism_bridge_section),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = stringResource(R.string.prism_bridge_hint),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = textSourceName,
                                    onValueChange = { textSourceName = it },
                                    label = { Text("مصدر Web Overlay") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = mediaSourceName,
                                    onValueChange = { mediaSourceName = it },
                                    label = { Text("مصدر Media PRISM") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = bridgeTextInput,
                                    onValueChange = { bridgeTextInput = it },
                                    label = { Text("شريط PRISM المباشر") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("bridge_text_input")
                                )
                                Button(
                                    onClick = { onPushTextToPrism(textSourceName, bridgeTextInput) },
                                    modifier = Modifier
                                        .height(52.dp)
                                        .testTag("bridge_send_text_btn")
                                ) {
                                    Icon(Icons.Filled.Send, contentDescription = "إرسال إلى PRISM")
                                }
                            }

                            Button(
                                onClick = { onPushActiveClipToPrism(mediaSourceName) },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("bridge_push_clip_btn")
                            ) {
                                Icon(
                                    Icons.Filled.BroadcastOnHome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "تشغيل مقطع '${activeProject.title}' في PRISM",
                                    color = MaterialTheme.colorScheme.onSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (!prismState.lastBridgeLog.isNullOrBlank()) {
                                Text(
                                    text = prismState.lastBridgeLog,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = studioColors.liveGreen
                                )
                            }
                        }
                    }
                }

                if (prismState.sceneItems.isNotEmpty()) {
                    item {
                        Text(
                            text = "${stringResource(R.string.prism_sources_section)} (${prismState.currentProgramScene})",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    items(prismState.sceneItems, key = { it.sceneItemId }) { item ->
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surface,
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.sourceName, style = MaterialTheme.typography.bodyLarge)
                                    Text(
                                        item.sourceKind,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = { onToggleSceneItem(item.sceneItemId, !item.isEnabled) },
                                    modifier = Modifier.testTag("prism_source_toggle_${item.sceneItemId}")
                                ) {
                                    Icon(
                                        imageVector = if (item.isEnabled) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                                        contentDescription = "تبديل إظهار المصدر",
                                        tint = if (item.isEnabled) MaterialTheme.colorScheme.secondary
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                if (prismState.audioInputs.isNotEmpty()) {
                    item {
                        Text(stringResource(R.string.prism_audio_section), style = MaterialTheme.typography.titleMedium)
                    }
                    items(prismState.audioInputs, key = { it.inputName }) { input ->
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surface,
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(input.inputName, style = MaterialTheme.typography.bodyLarge)
                                    IconButton(
                                        onClick = { onToggleInputMute(input.inputName) },
                                        modifier = Modifier.testTag("prism_mute_${input.inputName}")
                                    ) {
                                        Icon(
                                            imageVector = if (input.isMuted) Icons.Filled.VolumeOff else Icons.Filled.VolumeUp,
                                            contentDescription = "كتم الصوت",
                                            tint = if (input.isMuted) MaterialTheme.colorScheme.error else studioColors.liveGreen
                                        )
                                    }
                                }
                                Slider(
                                    value = if (input.isMuted) 0f else input.volumeMul,
                                    onValueChange = { onSetInputVolume(input.inputName, it) },
                                    valueRange = 0f..1f
                                )
                            }
                        }
                    }
                }
            }

            item {
                val ckPreset = ChromaKeyColorPreset.fromId(prismState.chromaKey.presetId)
                MobileCamPreviewCard(
                    isMjpegRunning = isBridgeServerRunning,
                    mjpegUrl = bridgeVideoUrl,
                    mjpegClients = bridgeClients,
                    chromaKeyEnabled = prismState.chromaKey.enabled,
                    chromaKeyLabel = ckPreset.labelAr,
                    onStartMjpegServer = onStartBridgeServer,
                    onStopMjpegServer = onStopBridgeServer,
                    onFrameJpeg = onCameraFrameJpeg,
                    onPushCamToPrism = onPushMobileCamToPrism
                )
            }
        }
    }
}

@Composable
private fun PrismChromaKeyCard(
    prismState: PrismLiveState,
    onToggleChromaKey: () -> Unit,
    onUpdateChromaKey: (ChromaKeySettings) -> Unit,
    onSelectChromaKeySource: (String) -> Unit,
    onApplyToScene: () -> Unit
) {
    val studioColors = LocalStudioColors.current
    val chroma = prismState.chromaKey
    val availableSources = remember(prismState.sceneItems) {
        (listOf("PRISM_Mobile_Cam", "PRISM Lens Facecam", "PRISM Beauty Camera") +
            prismState.sceneItems.map { it.sourceName }).distinct()
    }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (chroma.enabled) studioColors.liveGreen.copy(alpha = 0.75f)
            else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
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
                            text = "طبقة كروما مشاهد البث (Green Screen)",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = if (chroma.enabled) {
                                "مفعّلة على ${prismState.chromaKeySourceName}"
                            } else {
                                "عزل الخلفية الخضراء أو الزرقاء في مشهد PRISM"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (chroma.enabled) studioColors.liveGreen else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Switch(
                    checked = chroma.enabled,
                    onCheckedChange = { onToggleChromaKey() },
                    modifier = Modifier.testTag("prism_chroma_switch")
                )
            }

            Text(
                text = "مصدر المشهد المستهدف:",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(availableSources) { sourceName ->
                    FilterChip(
                        selected = prismState.chromaKeySourceName == sourceName,
                        onClick = { onSelectChromaKeySource(sourceName) },
                        label = { Text(sourceName) },
                        modifier = Modifier.testTag("prism_chroma_source_$sourceName")
                    )
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(ChromaKeyColorPreset.entries) { preset ->
                    val selected = chroma.presetId == preset.id
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color(preset.colorHex))
                                .border(
                                    width = if (selected) 3.dp else 1.5.dp,
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.outline,
                                    shape = CircleShape
                                )
                                .clickable {
                                    onUpdateChromaKey(
                                        chroma.copy(
                                            enabled = true,
                                            presetId = preset.id,
                                            keyColorHex = preset.colorHex
                                        )
                                    )
                                }
                                .testTag("prism_chroma_color_${preset.id}"),
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = preset.labelAr,
                                    tint = Color.Black,
                                    modifier = Modifier.size(16.dp)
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

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("التشابه:", style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(86.dp))
                Slider(
                    value = chroma.similarity,
                    onValueChange = { onUpdateChromaKey(chroma.copy(similarity = it)) },
                    valueRange = 0.08f..0.75f,
                    modifier = Modifier.weight(1f).testTag("prism_chroma_similarity_slider")
                )
                Text("${(chroma.similarity * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = studioColors.liveGreen)
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("النعومة:", style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(86.dp))
                Slider(
                    value = chroma.smoothness,
                    onValueChange = { onUpdateChromaKey(chroma.copy(smoothness = it)) },
                    valueRange = 0.02f..0.55f,
                    modifier = Modifier.weight(1f).testTag("prism_chroma_smoothness_slider")
                )
                Text("${(chroma.smoothness * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = studioColors.prismCyan)
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("تقليل الانعكاس:", style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(86.dp))
                Slider(
                    value = chroma.spillSuppression,
                    onValueChange = { onUpdateChromaKey(chroma.copy(spillSuppression = it)) },
                    valueRange = 0f..1f,
                    modifier = Modifier.weight(1f).testTag("prism_chroma_spill_slider")
                )
                Text("${(chroma.spillSuppression * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = studioColors.broadcastAmber)
            }

            Button(
                onClick = onApplyToScene,
                colors = ButtonDefaults.buttonColors(containerColor = studioColors.liveGreenContainer),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("prism_apply_chroma_btn")
            ) {
                Icon(Icons.Filled.AutoFixHigh, contentDescription = null, tint = studioColors.liveGreen, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "تطبيق الكروما على مشهد ${prismState.currentProgramScene.ifEmpty { "PRISM" }}",
                    color = studioColors.liveGreen,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun PrismWebBridgeCard(
    isRunning: Boolean,
    videoUrl: String,
    overlayUrl: String,
    clipUrl: String,
    clients: Int,
    onStart: () -> Unit,
    onStop: () -> Unit
) {
    val studioColors = LocalStudioColors.current
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (isRunning) studioColors.prismCyan.copy(alpha = 0.7f) else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                        imageVector = Icons.Filled.Http,
                        contentDescription = null,
                        tint = studioColors.prismCyan
                    )
                    Column {
                        Text(
                            text = "جسر الويب لـ PRISM Live Studio PC",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = if (isRunning) "يعمل الآن • $clients متصل" else "شغّله لاستقبال الشارات والكاميرا والمقاطع في PRISM",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isRunning) studioColors.liveGreen else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                FilledTonalButton(
                    onClick = if (isRunning) onStop else onStart,
                    modifier = Modifier.testTag("prism_bridge_server_toggle_btn")
                ) {
                    Text(if (isRunning) "إيقاف" else "تشغيل الجسر")
                }
            }

            if (isRunning) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "PRISM Web Overlay (الشارات): $overlayUrl",
                            style = MaterialTheme.typography.labelSmall,
                            color = studioColors.prismCyan
                        )
                        Text(
                            text = "PRISM Lens Cam (كاميرا): $videoUrl",
                            style = MaterialTheme.typography.labelSmall,
                            color = studioColors.liveGreen
                        )
                        Text(
                            text = "PRISM Media Clip (المونتاج): $clipUrl",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PrismStatusBanner(
    prismState: PrismLiveState,
    onDisconnect: () -> Unit
) {
    val studioColors = LocalStudioColors.current
    val (label, color) = when (prismState.status) {
        PrismConnectionStatus.CONNECTED -> stringResource(R.string.prism_status_connected) to studioColors.liveGreen
        PrismConnectionStatus.CONNECTING -> stringResource(R.string.prism_status_connecting) to MaterialTheme.colorScheme.secondary
        PrismConnectionStatus.SANDBOX_PREVIEW -> stringResource(R.string.prism_status_sandbox) to studioColors.broadcastAmber
        PrismConnectionStatus.ERROR -> "فشل الاتصال بـ PRISM Live Studio" to MaterialTheme.colorScheme.error
        PrismConnectionStatus.DISCONNECTED -> stringResource(R.string.prism_status_disconnected) to MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, color.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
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
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(color)
                )
                Column {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (prismState.status == PrismConnectionStatus.CONNECTED) {
                        Text(
                            text = "ws://${prismState.host}:${prismState.port}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }

            if (prismState.status == PrismConnectionStatus.CONNECTED ||
                prismState.status == PrismConnectionStatus.SANDBOX_PREVIEW
            ) {
                IconButton(
                    onClick = onDisconnect,
                    modifier = Modifier.testTag("prism_disconnect_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.LinkOff,
                        contentDescription = stringResource(R.string.prism_disconnect),
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
private fun PrismTelemetryMetric(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Bold
        )
    }
}
