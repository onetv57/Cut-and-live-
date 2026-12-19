package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalStudioColors
import com.example.ui.theme.StudioThemeMode

@Composable
fun ThemeModeSelectorCard(
    currentMode: StudioThemeMode,
    onSelectMode: (StudioThemeMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val studioColors = LocalStudioColors.current

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("theme_selector_card")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.secondaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = themeIconFor(currentMode),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "مظهر الاستوديو الليلي",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = currentMode.labelAr,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    text = if (currentMode.isDark) "مريح للعين ليلاً" else "مناسب للإضاءة القوية",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (currentMode.isDark) studioColors.liveGreen else studioColors.broadcastAmber
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StudioThemeMode.entries.forEach { mode ->
                    val selected = currentMode == mode
                    val bgColor by animateColorAsState(
                        targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant,
                        label = "themeChipBg"
                    )
                    val borderColor by animateColorAsState(
                        targetValue = if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outlineVariant,
                        label = "themeChipBorder"
                    )
                    val previewDotColor = when (mode) {
                        StudioThemeMode.MIDNIGHT_STUDIO -> Color(0xFF101521)
                        StudioThemeMode.OLED_NIGHT -> Color(0xFF000000)
                        StudioThemeMode.DAY_LIGHT -> Color(0xFFF5F7FB)
                    }

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(bgColor)
                            .border(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = borderColor,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { onSelectMode(mode) }
                            .padding(horizontal = 8.dp, vertical = 8.dp)
                            .testTag("theme_mode_${mode.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(previewDotColor)
                                .border(
                                    1.dp,
                                    if (mode == StudioThemeMode.DAY_LIGHT) Color(0xFF94A3B8) else Color(0xFF3E4C6B),
                                    CircleShape
                                )
                        )
                        Text(
                            text = mode.shortLabelAr,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ThemeCycleIconButton(
    currentMode: StudioThemeMode,
    onSelectMode: (StudioThemeMode) -> Unit,
    modifier: Modifier = Modifier
) {
    IconButton(
        onClick = { onSelectMode(currentMode.next()) },
        modifier = modifier
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f))
            .testTag("theme_cycle_btn")
    ) {
        Icon(
            imageVector = themeIconFor(currentMode),
            contentDescription = "تبديل مظهر الاستوديو (${currentMode.labelAr})",
            tint = if (currentMode.isDark) MaterialTheme.colorScheme.secondary
            else MaterialTheme.colorScheme.tertiary,
            modifier = Modifier.size(20.dp)
        )
    }
}

private fun themeIconFor(mode: StudioThemeMode) = when (mode) {
    StudioThemeMode.MIDNIGHT_STUDIO -> Icons.Filled.DarkMode
    StudioThemeMode.OLED_NIGHT -> Icons.Filled.Bedtime
    StudioThemeMode.DAY_LIGHT -> Icons.Filled.LightMode
}
