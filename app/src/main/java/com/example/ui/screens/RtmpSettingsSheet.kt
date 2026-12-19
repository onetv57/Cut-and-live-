package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.PrismSimulcastTarget
import com.example.model.RtmpPlatformPreset
import com.example.ui.theme.LocalStudioColors
import java.util.Locale
import java.util.UUID

@Composable
fun RtmpDestinationsCard(
    targets: List<PrismSimulcastTarget>,
    onToggleTarget: (String) -> Unit,
    onEditTarget: (PrismSimulcastTarget) -> Unit,
    onAddTarget: () -> Unit,
    onSyncTargets: () -> Unit,
    modifier: Modifier = Modifier
) {
    val studioColors = LocalStudioColors.current
    val enabledTargets = remember(targets) { targets.filter { it.enabled } }
    val totalBitrateKbps = remember(enabledTargets) { enabledTargets.sumOf { it.bitrateKbps } }
    val totalMbps = totalBitrateKbps / 1000f
    val highBandwidth = totalBitrateKbps > 15_000

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, studioColors.prismCyan.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("rtmp_destinations_card")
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
                        imageVector = Icons.Filled.Public,
                        contentDescription = null,
                        tint = studioColors.prismCyan,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.rtmp_settings_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = String.format(
                                Locale.US,
                                "%d نشط • %.1f Mbps إجمالي",
                                enabledTargets.size,
                                totalMbps
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (highBandwidth) studioColors.broadcastAmber else studioColors.prismCyan
                        )
                    }
                }

                FilledTonalButton(
                    onClick = onAddTarget,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("rtmp_add_destination_btn")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.rtmp_add_destination))
                }
            }

            if (highBandwidth) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = studioColors.broadcastAmber.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, studioColors.broadcastAmber.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.WarningAmber,
                            contentDescription = null,
                            tint = studioColors.broadcastAmber,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.rtmp_bandwidth_warning),
                            style = MaterialTheme.typography.labelSmall,
                            color = studioColors.broadcastAmber
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                targets.forEach { target ->
                    RtmpDestinationRow(
                        target = target,
                        onToggle = { onToggleTarget(target.id) },
                        onEdit = { onEditTarget(target) }
                    )
                }
            }

            Button(
                onClick = onSyncTargets,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("rtmp_sync_targets_btn")
            ) {
                Icon(
                    imageVector = Icons.Filled.Sync,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.rtmp_sync_to_prism),
                    color = MaterialTheme.colorScheme.onSecondary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun RtmpDestinationRow(
    target: PrismSimulcastTarget,
    onToggle: () -> Unit,
    onEdit: () -> Unit
) {
    val studioColors = LocalStudioColors.current
    val accent = Color(target.colorHex)
    val statusColor = if (target.isConfigured) studioColors.liveGreen else studioColors.broadcastAmber

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (target.enabled) MaterialTheme.colorScheme.surfaceVariant
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(
            width = if (target.enabled) 1.5.dp else 1.dp,
            color = if (target.enabled) accent.copy(alpha = 0.65f)
            else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEdit)
            .testTag("rtmp_row_${target.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(accent)
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = target.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = statusColor.copy(alpha = 0.16f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = if (target.isConfigured) Icons.Filled.CheckCircle else Icons.Filled.Key,
                                contentDescription = null,
                                tint = statusColor,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = if (target.isConfigured) {
                                    "${stringResource(R.string.rtmp_key_configured)} ${target.maskedStreamKey}"
                                } else {
                                    stringResource(R.string.rtmp_key_missing)
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = statusColor,
                                maxLines = 1
                            )
                        }
                    }
                }
                Text(
                    text = String.format(
                        Locale.US,
                        "%s • %s %dfps • %d kbps",
                        target.hostLabel,
                        target.resolution,
                        target.fps,
                        target.bitrateKbps
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(
                onClick = onEdit,
                modifier = Modifier.testTag("rtmp_edit_${target.id}")
            ) {
                Icon(
                    imageVector = Icons.Filled.Edit,
                    contentDescription = "تعديل ${target.name}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }

            Switch(
                checked = target.enabled,
                onCheckedChange = { onToggle() },
                modifier = Modifier.testTag("rtmp_switch_${target.id}")
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RtmpDestinationEditorSheet(
    existingTarget: PrismSimulcastTarget?,
    onSave: (PrismSimulcastTarget) -> Unit,
    onDelete: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val studioColors = LocalStudioColors.current

    var selectedPreset by remember(existingTarget) {
        mutableStateOf(
            existingTarget?.let { RtmpPlatformPreset.fromId(it.presetId) }
                ?: RtmpPlatformPreset.CUSTOM
        )
    }
    var name by remember(existingTarget) {
        mutableStateOf(existingTarget?.name ?: "")
    }
    var serverUrl by remember(existingTarget) {
        mutableStateOf(existingTarget?.serverUrl ?: RtmpPlatformPreset.CUSTOM.defaultServerUrl)
    }
    var streamKey by remember(existingTarget) {
        mutableStateOf(existingTarget?.streamKey ?: "")
    }
    var showKey by remember { mutableStateOf(false) }
    var bitrateKbps by remember(existingTarget) {
        mutableIntStateOf(existingTarget?.bitrateKbps ?: 4500)
    }
    var resolution by remember(existingTarget) {
        mutableStateOf(existingTarget?.resolution ?: "1080p")
    }
    var fps by remember(existingTarget) {
        mutableIntStateOf(existingTarget?.fps ?: 60)
    }
    var enabled by remember(existingTarget) {
        mutableStateOf(existingTarget?.enabled ?: true)
    }

    val urlValid = remember(serverUrl) {
        val clean = serverUrl.trim().lowercase()
        val afterScheme = when {
            clean.startsWith("rtmps://") -> clean.removePrefix("rtmps://")
            clean.startsWith("rtmp://") -> clean.removePrefix("rtmp://")
            else -> ""
        }
        afterScheme.substringBefore('/').isNotBlank()
    }
    val canSave = name.isNotBlank() && urlValid

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = studioColors.sheetContainer
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (existingTarget == null) "إضافة وجهة بث RTMP جديدة"
                else "إعدادات البث: ${existingTarget.name}",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = "اختر منصة جاهزة (تملأ رابط الخادم ومعدل البت المقترح):",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(RtmpPlatformPreset.entries, key = { it.id }) { preset ->
                    val presetColor = Color(preset.colorHex)
                    val isSelected = selectedPreset == preset
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            selectedPreset = preset
                            if (existingTarget == null || preset != RtmpPlatformPreset.CUSTOM) {
                                name = if (preset == RtmpPlatformPreset.CUSTOM) name else preset.displayName
                                serverUrl = preset.defaultServerUrl
                                bitrateKbps = preset.recommendedBitrateKbps
                            }
                        },
                        label = { Text(preset.displayName) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = presetColor.copy(alpha = 0.24f),
                            selectedLabelColor = Color.White
                        ),
                        modifier = Modifier.testTag("rtmp_preset_${preset.id}")
                    )
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("اسم الوجهة") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("rtmp_name_input")
            )

            OutlinedTextField(
                value = serverUrl,
                onValueChange = { serverUrl = it },
                label = { Text(stringResource(R.string.rtmp_server_url_label)) },
                supportingText = {
                    if (!urlValid && serverUrl.isNotBlank()) {
                        Text(
                            text = stringResource(R.string.rtmp_invalid_url),
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                },
                isError = serverUrl.isNotBlank() && !urlValid,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("rtmp_server_url_input")
            )

            OutlinedTextField(
                value = streamKey,
                onValueChange = { streamKey = it },
                label = { Text(stringResource(R.string.rtmp_stream_key_label)) },
                singleLine = true,
                visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(
                        onClick = { showKey = !showKey },
                        modifier = Modifier.testTag("rtmp_toggle_key_visibility")
                    ) {
                        Icon(
                            imageVector = if (showKey) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                            contentDescription = if (showKey) "إخفاء مفتاح البث" else "إظهار مفتاح البث"
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("rtmp_stream_key_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("الدقة:", style = MaterialTheme.typography.labelMedium, color = Color.White)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("720p", "1080p", "1440p").forEach { res ->
                        FilterChip(
                            selected = resolution == res,
                            onClick = { resolution = res },
                            label = { Text(res) }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("معدل الإطارات:", style = MaterialTheme.typography.labelMedium, color = Color.White)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(30, 60).forEach { targetFps ->
                        FilterChip(
                            selected = fps == targetFps,
                            onClick = { fps = targetFps },
                            label = { Text("${targetFps}fps") }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("معدل البت:", style = MaterialTheme.typography.labelMedium, color = Color.White)
                Slider(
                    value = bitrateKbps.toFloat(),
                    onValueChange = { raw ->
                        bitrateKbps = ((raw / 250f).toInt() * 250).coerceIn(1500, 10000)
                    },
                    valueRange = 1500f..10000f,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 10.dp)
                        .testTag("rtmp_bitrate_slider")
                )
                Text(
                    text = "$bitrateKbps kbps",
                    style = MaterialTheme.typography.labelSmall,
                    color = studioColors.prismCyan
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "تفعيل في البث المتزامن",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White
                )
                Switch(
                    checked = enabled,
                    onCheckedChange = { enabled = it },
                    modifier = Modifier.testTag("rtmp_editor_enabled_switch")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (existingTarget != null) {
                    OutlinedButton(
                        onClick = {
                            onDelete(existingTarget.id)
                            onDismiss()
                        },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("rtmp_delete_btn")
                    ) {
                        Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.rtmp_delete_destination))
                    }
                }
                Button(
                    onClick = {
                        val saved = PrismSimulcastTarget(
                            id = existingTarget?.id ?: "custom_${UUID.randomUUID().toString().take(8)}",
                            name = name.trim(),
                            enabled = enabled,
                            colorHex = selectedPreset.colorHex,
                            serverUrl = serverUrl.trim(),
                            streamKey = streamKey.trim(),
                            bitrateKbps = bitrateKbps,
                            resolution = resolution,
                            fps = fps,
                            presetId = selectedPreset.id,
                            isCustom = existingTarget?.isCustom ?: (selectedPreset == RtmpPlatformPreset.CUSTOM)
                        )
                        onSave(saved)
                        onDismiss()
                    },
                    enabled = canSave,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("rtmp_save_btn")
                ) {
                    Text(
                        text = stringResource(R.string.rtmp_save_destination),
                        color = MaterialTheme.colorScheme.onSecondary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
