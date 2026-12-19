package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FontDownload
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.CustomFontItem
import com.example.model.TextOverlayItem
import com.example.ui.theme.LocalStudioColors

@Composable
fun FontPickerSection(
    overlay: TextOverlayItem,
    availableFonts: List<CustomFontItem>,
    resolveFontFamily: (String) -> FontFamily,
    onImportFontUri: (Uri) -> Unit,
    onDeleteFont: (String) -> Unit,
    onUpdateOverlay: (TextOverlayItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val studioColors = LocalStudioColors.current
    val fontPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportFontUri(uri)
        }
    }

    val builtInFonts = remember(availableFonts) { availableFonts.filter { it.isBuiltIn } }
    val importedFonts = remember(availableFonts) { availableFonts.filter { !it.isBuiltIn } }
    val selectedFontFamily = remember(overlay.fontFamilyId, availableFonts) {
        resolveFontFamily(overlay.fontFamilyId)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header row: title + real OpenDocument .ttf/.otf import button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Filled.FontDownload,
                    contentDescription = null,
                    tint = studioColors.prismCyan,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "مكتبة الخطوط واستيراد TTF / OTF",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Button(
                onClick = {
                    // Use */* so all Android file managers expose .ttf and .otf files reliably
                    fontPickerLauncher.launch(arrayOf("*/*"))
                },
                colors = ButtonDefaults.buttonColors(containerColor = studioColors.prismCyan),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("import_font_btn")
            ) {
                Icon(
                    imageVector = Icons.Filled.UploadFile,
                    contentDescription = stringResource(R.string.import_font),
                    tint = Color.Black,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.import_font),
                    color = Color.Black,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Live preview + Font size slider
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = studioColors.timelineCanvasBg,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = overlay.text.ifBlank { "معاينة الخط • Cut And Live" },
                    fontFamily = selectedFontFamily,
                    fontSize = overlay.fontSizeSp.coerceIn(11f, 28f).sp,
                    color = Color(overlay.colorHex),
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "حجم الخط:",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Slider(
                        value = overlay.fontSizeSp.coerceIn(10f, 30f),
                        onValueChange = { onUpdateOverlay(overlay.copy(fontSizeSp = it)) },
                        valueRange = 10f..30f,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp)
                            .testTag("overlay_font_size_slider")
                    )
                    Text(
                        text = "${overlay.fontSizeSp.toInt()}sp",
                        style = MaterialTheme.typography.labelSmall,
                        color = studioColors.prismCyan
                    )
                }
            }
        }

        // User Imported Fonts Section
        Text(
            text = "${stringResource(R.string.imported_fonts_title)} (${importedFonts.size})",
            style = MaterialTheme.typography.labelMedium,
            color = studioColors.liveGreen
        )

        if (importedFonts.isEmpty()) {
            Surface(
                onClick = { fontPickerLauncher.launch(arrayOf("*/*")) },
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFF1A2133),
                border = BorderStroke(1.dp, studioColors.prismCyan.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("empty_import_font_card")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        tint = studioColors.prismCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.no_imported_fonts_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(importedFonts, key = { it.id }) { font ->
                    val isSelected = overlay.fontFamilyId == font.id
                    val fontFamily = remember(font.id, availableFonts) { resolveFontFamily(font.id) }
                    FontPreviewChip(
                        item = font,
                        fontFamily = fontFamily,
                        isSelected = isSelected,
                        onSelect = { onUpdateOverlay(overlay.copy(fontFamilyId = font.id)) },
                        onDelete = { onDeleteFont(font.id) }
                    )
                }
            }
        }

        // Built-in Bundled Arabic & Studio Fonts
        Text(
            text = stringResource(R.string.builtin_fonts_title),
            style = MaterialTheme.typography.labelMedium,
            color = Color(0xFF9AA4BD)
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(builtInFonts, key = { it.id }) { font ->
                val isSelected = overlay.fontFamilyId == font.id
                val fontFamily = remember(font.id) { resolveFontFamily(font.id) }
                FontPreviewChip(
                    item = font,
                    fontFamily = fontFamily,
                    isSelected = isSelected,
                    onSelect = { onUpdateOverlay(overlay.copy(fontFamilyId = font.id)) },
                    onDelete = null
                )
            }
        }
    }
}

@Composable
private fun FontPreviewChip(
    item: CustomFontItem,
    fontFamily: FontFamily,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onDelete: (() -> Unit)?
) {
    val studioColors = LocalStudioColors.current
    Surface(
        onClick = onSelect,
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) Color(0xFF213C49) else Color(0xFF1E2434),
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) studioColors.prismCyan else Color(0xFF343B4F)
        ),
        modifier = Modifier
            .heightIn(min = 56.dp)
            .testTag("font_chip_${item.id}")
    ) {
        Row(
            modifier = Modifier.padding(
                start = 12.dp,
                end = if (onDelete != null) 2.dp else 12.dp,
                top = 6.dp,
                bottom = 6.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = item.displayName,
                        fontFamily = fontFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) Color.White else Color(0xFFD5DCEB),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = "الخط المحدد",
                            tint = studioColors.prismCyan,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(
                            if (item.isBuiltIn) Color(0xFF2B3245) else studioColors.liveGreenContainer
                        )
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = item.formatLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = if (item.isBuiltIn) Color(0xFF9AA4BD) else studioColors.liveGreen
                    )
                }
            }
            if (onDelete != null) {
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_font_${item.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = "حذف الخط",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
