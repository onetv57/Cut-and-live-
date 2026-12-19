package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesomeMotion
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.ClipTransitionType
import com.example.model.TimelineClip
import com.example.ui.theme.LocalStudioColors
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransitionPickerBottomSheet(
    clip: TimelineClip,
    nextClipTitle: String?,
    onSelectTransition: (ClipTransitionType) -> Unit,
    onChangeDurationMs: (Long) -> Unit,
    onApplyToAll: (ClipTransitionType, Long) -> Unit,
    onPreviewTransition: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val studioColors = LocalStudioColors.current
    val selectedType = ClipTransitionType.fromId(clip.transitionId)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = studioColors.sheetContainer
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesomeMotion,
                    contentDescription = null,
                    tint = studioColors.prismCyan
                )
                Column {
                    Text(
                        text = "انتقالات الفيديو بين المقاطع",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (nextClipTitle != null) {
                            "${clip.title}  ⟵  $nextClipTitle"
                        } else {
                            clip.title
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(250.dp)
            ) {
                items(ClipTransitionType.entries, key = { it.id }) { type ->
                    val isSelected = selectedType == type
                    Surface(
                        onClick = { onSelectTransition(type) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) studioColors.prismCyan.copy(alpha = 0.16f)
                        else MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) studioColors.prismCyan else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .heightIn(min = 74.dp)
                            .testTag("sheet_transition_${type.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            TransitionPreviewGlyph(type = type, accent = studioColors.prismCyan)
                            Text(
                                text = type.labelAr,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Duration slider
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "مدة الانتقال:",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White
                )
                Slider(
                    value = clip.transitionDurationMs.coerceIn(200L, 1500L).toFloat(),
                    onValueChange = { raw ->
                        val snapped = ((raw / 50f).toInt() * 50L).coerceIn(200L, 1500L)
                        onChangeDurationMs(snapped)
                    },
                    valueRange = 200f..1500f,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 10.dp)
                        .testTag("sheet_transition_duration_slider")
                )
                Text(
                    text = String.format(Locale.US, "%.1fs", clip.transitionDurationMs / 1000f),
                    style = MaterialTheme.typography.labelSmall,
                    color = studioColors.prismCyan
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        onApplyToAll(selectedType, clip.transitionDurationMs)
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("transition_apply_all_btn")
                ) {
                    Icon(Icons.Filled.DoneAll, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("تطبيق على الكل", maxLines = 1)
                }

                Button(
                    onClick = {
                        onPreviewTransition()
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("transition_preview_btn")
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("معاينة الآن", maxLines = 1)
                }
            }
        }
    }
}

@Composable
fun TransitionPreviewGlyph(
    type: ClipTransitionType,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(width = 48.dp, height = 28.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xFF0E121C))
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            when (type) {
                ClipTransitionType.NONE -> {
                    drawRect(Color(0xFF3A435C), Offset.Zero, Size(w * 0.48f, h))
                    drawRect(Color(0xFF283044), Offset(w * 0.52f, 0f), Size(w * 0.48f, h))
                }
                ClipTransitionType.FADE_BLACK -> {
                    drawRect(
                        brush = Brush.horizontalGradient(listOf(Color(0xFF5D6A8A), Color.Black, Color(0xFF5D6A8A)))
                    )
                }
                ClipTransitionType.CROSS_DISSOLVE -> {
                    drawRect(
                        brush = Brush.horizontalGradient(listOf(Color(0xFFFF3B6B), accent))
                    )
                }
                ClipTransitionType.WIPE_LEFT -> {
                    drawRect(Color(0xFF2C354D), Offset.Zero, Size(w, h))
                    drawRect(accent.copy(alpha = 0.85f), Offset(0f, 0f), Size(w * 0.52f, h))
                    drawLine(Color.White, Offset(w * 0.52f, 0f), Offset(w * 0.52f, h), strokeWidth = 3f)
                }
                ClipTransitionType.WIPE_RIGHT -> {
                    drawRect(Color(0xFF2C354D), Offset.Zero, Size(w, h))
                    drawRect(accent.copy(alpha = 0.85f), Offset(w * 0.48f, 0f), Size(w * 0.52f, h))
                    drawLine(Color.White, Offset(w * 0.48f, 0f), Offset(w * 0.48f, h), strokeWidth = 3f)
                }
                ClipTransitionType.WIPE_UP -> {
                    drawRect(Color(0xFF2C354D), Offset.Zero, Size(w, h))
                    drawRect(Color(0xFFFF3B6B).copy(alpha = 0.85f), Offset(0f, h * 0.48f), Size(w, h * 0.52f))
                    drawLine(Color.White, Offset(0f, h * 0.48f), Offset(w, h * 0.48f), strokeWidth = 3f)
                }
                ClipTransitionType.ZOOM_IN -> {
                    drawRect(Color(0xFF2C354D), Offset.Zero, Size(w, h))
                    drawRect(accent.copy(alpha = 0.7f), Offset(w * 0.18f, h * 0.18f), Size(w * 0.64f, h * 0.64f))
                    drawRect(Color.White, Offset(w * 0.34f, h * 0.32f), Size(w * 0.32f, h * 0.36f))
                }
                ClipTransitionType.ZOOM_OUT -> {
                    drawRect(accent.copy(alpha = 0.65f), Offset.Zero, Size(w, h))
                    drawRect(Color(0xFF141824), Offset(w * 0.24f, h * 0.22f), Size(w * 0.52f, h * 0.56f))
                }
                ClipTransitionType.PRISM_FLASH -> {
                    drawRect(
                        brush = Brush.horizontalGradient(listOf(accent, Color.White, accent))
                    )
                }
            }
        }
    }
}
