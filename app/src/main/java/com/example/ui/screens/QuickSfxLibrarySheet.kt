package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.BuiltInSfxPreset
import com.example.model.SfxCategory
import com.example.ui.theme.LocalStudioColors
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickSfxLibrarySheet(
    playheadMs: Long,
    addedCount: Int,
    onPreviewPreset: (BuiltInSfxPreset) -> Unit,
    onAddPreset: (BuiltInSfxPreset) -> Unit,
    onImportCustomSfx: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val studioColors = LocalStudioColors.current
    var selectedCategory by remember { mutableStateOf(SfxCategory.ALL) }
    var recentlyAddedIds by remember { mutableStateOf(emptySet<String>()) }

    val filteredPresets = remember(selectedCategory) {
        if (selectedCategory == SfxCategory.ALL) {
            BuiltInSfxPreset.entries
        } else {
            BuiltInSfxPreset.entries.filter { it.category == selectedCategory }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF121622),
        contentColor = Color.White,
        modifier = Modifier.testTag("quick_sfx_library_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.secondaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.GraphicEq,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "مكتبة التأثيرات الصوتية",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = "الإضافة عند: ${formatSfxDropTime(playheadMs)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = onImportCustomSfx,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("quick_sfx_import_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.AudioFile,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("استيراد", style = MaterialTheme.typography.labelMedium)
                }
            }

            // Category Filter Row
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 2.dp)
            ) {
                items(SfxCategory.entries) { category ->
                    val isSelected = selectedCategory == category
                    val accent = categoryAccentColor(category, studioColors.liveGreen, studioColors.broadcastAmber)
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedCategory = category },
                        label = { Text(category.labelAr, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = accent.copy(alpha = 0.22f),
                            selectedLabelColor = accent
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("quick_sfx_cat_${category.id}")
                    )
                }
            }

            // 2-column SFX Grid
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 240.dp, max = 380.dp)
                    .testTag("quick_sfx_grid")
            ) {
                items(filteredPresets, key = { it.id }) { preset ->
                    val accent = categoryAccentColor(
                        preset.category,
                        studioColors.liveGreen,
                        studioColors.broadcastAmber
                    )
                    val wasAdded = preset.id in recentlyAddedIds

                    Surface(
                        onClick = {
                            onAddPreset(preset)
                            recentlyAddedIds = recentlyAddedIds + preset.id
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = if (wasAdded) accent.copy(alpha = 0.14f) else Color(0xFF1A2030),
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (wasAdded) accent.copy(alpha = 0.75f) else Color.White.copy(alpha = 0.10f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 78.dp)
                            .testTag("quick_sfx_card_${preset.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 4.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = preset.emoji,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = preset.labelAr,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = String.format(Locale.US, "%.1fث • %s", preset.durationMs / 1000f, preset.category.labelAr),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = accent.copy(alpha = 0.9f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = { onPreviewPreset(preset) },
                                    modifier = Modifier.testTag("quick_sfx_preview_${preset.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.PlayArrow,
                                        contentDescription = "معاينة ${preset.labelAr}",
                                        tint = studioColors.liveGreen,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        onAddPreset(preset)
                                        recentlyAddedIds = recentlyAddedIds + preset.id
                                    },
                                    modifier = Modifier.testTag("quick_sfx_add_${preset.id}")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(if (wasAdded) accent else accent.copy(alpha = 0.22f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (wasAdded) Icons.Filled.Check else Icons.Filled.Add,
                                            contentDescription = "إضافة ${preset.labelAr}",
                                            tint = if (wasAdded) Color(0xFF0A0D16) else accent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Footer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (addedCount == 0) {
                        "اضغط لإضافة المؤثر مباشرة دون إغلاق المكتبة"
                    } else {
                        "المؤثرات على التايملاين: $addedCount"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("quick_sfx_done_btn")
                ) {
                    Text("تم")
                }
            }
        }
    }
}

@Composable
fun QuickSfxPickerSection(
    onPreviewPreset: (BuiltInSfxPreset) -> Unit,
    onAddPreset: (BuiltInSfxPreset) -> Unit,
    modifier: Modifier = Modifier
) {
    val studioColors = LocalStudioColors.current
    var selectedCategory by remember { mutableStateOf(SfxCategory.ALL) }

    val filteredPresets = remember(selectedCategory) {
        if (selectedCategory == SfxCategory.ALL) {
            BuiltInSfxPreset.entries
        } else {
            BuiltInSfxPreset.entries.filter { it.category == selectedCategory }
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(SfxCategory.entries) { category ->
                val isSelected = selectedCategory == category
                val accent = categoryAccentColor(
                    category,
                    studioColors.liveGreen,
                    studioColors.broadcastAmber
                )
                FilterChip(
                    selected = isSelected,
                    onClick = { selectedCategory = category },
                    label = { Text(category.labelAr, maxLines = 1) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = accent.copy(alpha = 0.22f),
                        selectedLabelColor = accent
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("panel_sfx_cat_${category.id}")
                )
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(filteredPresets, key = { it.id }) { preset ->
                val accent = categoryAccentColor(
                    preset.category,
                    studioColors.liveGreen,
                    studioColors.broadcastAmber
                )
                Surface(
                    onClick = { onAddPreset(preset) },
                    shape = RoundedCornerShape(12.dp),
                    color = accent.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .heightIn(min = 52.dp)
                        .testTag("sfx_preset_${preset.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(start = 10.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(preset.emoji)
                        Column {
                            Text(
                                text = preset.labelAr,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                maxLines = 1
                            )
                            Text(
                                text = String.format(Locale.US, "%.1fث", preset.durationMs / 1000f),
                                style = MaterialTheme.typography.labelSmall,
                                color = accent.copy(alpha = 0.9f),
                                maxLines = 1
                            )
                        }
                        IconButton(
                            onClick = { onPreviewPreset(preset) },
                            modifier = Modifier.testTag("sfx_preset_preview_${preset.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = "معاينة ${preset.labelAr}",
                                tint = studioColors.liveGreen,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun categoryAccentColor(
    category: SfxCategory,
    liveGreen: Color,
    broadcastAmber: Color
): Color = when (category) {
    SfxCategory.ALL -> MaterialTheme.colorScheme.secondary
    SfxCategory.TRANSITIONS -> MaterialTheme.colorScheme.secondary
    SfxCategory.REACTIONS -> liveGreen
    SfxCategory.GLITCH_NOISE -> MaterialTheme.colorScheme.primary
    SfxCategory.ALERTS -> broadcastAmber
}

private fun formatSfxDropTime(ms: Long): String {
    val safe = ms.coerceAtLeast(0L)
    val totalSeconds = safe / 1000L
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    val tenths = (safe % 1000L) / 100L
    return String.format(Locale.US, "%02d:%02d.%d", minutes, seconds, tenths)
}
