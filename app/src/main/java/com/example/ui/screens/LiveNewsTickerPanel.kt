package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.MarqueeSpacing
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RssFeed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.BuiltInNewsSources
import com.example.model.LiveNewsTickerSettings
import com.example.model.NewsHeadlineItem
import com.example.model.NewsSourcePreset
import com.example.model.NewsTickerThemeStyle
import com.example.ui.theme.LocalStudioColors
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * TV-broadcast style scrolling Breaking News Ticker rendered along the bottom edge
 * of the Live Studio stage preview.
 */
@Composable
fun LiveNewsTickerOverlayView(
    settings: LiveNewsTickerSettings,
    fontFamily: FontFamily,
    modifier: Modifier = Modifier
) {
    if (!settings.enabled) return

    val style = settings.style
    val badgeBg = Color(style.badgeBgHex)
    val badgeFg = Color(style.badgeFgHex)
    val barBg = Color(style.barBgHex)
    val barFg = Color(style.barFgHex)
    val accent = Color(style.accentHex)

    var clockText by remember { mutableStateOf(formatNowClock()) }
    LaunchedEffect(settings.showClock) {
        if (!settings.showClock) return@LaunchedEffect
        while (true) {
            clockText = formatNowClock()
            delay(15_000L)
        }
    }

    val pulseAlpha by rememberInfiniteTransition(label = "tickerPulse").animateFloat(
        initialValue = 1f,
        targetValue = 0.35f,
        animationSpec = infiniteRepeatable(tween(650), RepeatMode.Reverse),
        label = "tickerDotAlpha"
    )

    val marqueeText = remember(
        settings.customHeadlineText,
        settings.headlines,
        settings.showSourceTag
    ) {
        val parts = mutableListOf<String>()
        if (settings.customHeadlineText.isNotBlank()) {
            parts.add("★ ${settings.customHeadlineText.trim()}")
        }
        settings.headlines.forEach { item ->
            if (settings.showSourceTag && item.sourceBadge.isNotBlank()) {
                parts.add("[${item.sourceBadge}] ${item.title}")
            } else {
                parts.add(item.title)
            }
        }
        if (parts.isEmpty()) {
            "اضغط «تحديث الأخبار المباشرة» لجلب أحدث العناوين من المواقع الإخبارية المحددة أو اكتب خبراً عاجلاً يدوياً"
        } else {
            parts.joinToString("   ◆   ") + "   ◆   "
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("live_news_ticker_overlay")
    ) {
        // Thin accent top line for broadcast sharpness
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(accent)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(settings.heightDp.coerceIn(28f, 48f).dp)
                .background(barBg),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Breaking Badge (right side in RTL, left in LTR)
            Row(
                modifier = Modifier
                    .fillMaxHeight()
                    .background(badgeBg)
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .alpha(pulseAlpha)
                        .clip(CircleShape)
                        .background(badgeFg)
                )
                Text(
                    text = settings.badgeText.ifBlank { "عاجل" },
                    color = badgeFg,
                    fontFamily = fontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 11.sp,
                    maxLines = 1
                )
            }

            // Scrolling Marquee Headline Stream
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = marqueeText,
                    color = barFg,
                    fontFamily = fontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .basicMarquee(
                            iterations = Int.MAX_VALUE,
                            initialDelayMillis = 0,
                            repeatDelayMillis = 0,
                            spacing = MarqueeSpacing(28.dp),
                            velocity = settings.speedDpPerSec.coerceIn(25f, 120f).dp
                        )
                )
            }

            // Live Clock Chip
            if (settings.showClock) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .background(Color.Black.copy(alpha = 0.48f))
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = clockText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * Full control panel inside Live Studio for configuring the News Ticker style,
 * selecting real live news websites (Al Jazeera, BBC, Sky News Arabia, France 24,
 * Al Arabiya, CNN Arabic, RT Arabic, DW Arabic, AJ EN), adding custom RSS feeds,
 * refreshing headlines, and pinning manual breaking news.
 */
@Composable
fun LiveNewsTickerControlPanel(
    settings: LiveNewsTickerSettings,
    onUpdateSettings: (LiveNewsTickerSettings) -> Unit,
    onToggleSource: (String) -> Unit,
    onRefreshHeadlines: () -> Unit,
    onAddCustomSource: (name: String, rssUrl: String, badge: String) -> Unit,
    onRemoveCustomSource: (String) -> Unit,
    onPinHeadline: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val studioColors = LocalStudioColors.current
    var showAddRssDialog by remember { mutableStateOf(false) }

    val allSources = remember(settings.customSources) {
        BuiltInNewsSources.all + settings.customSources
    }

    if (showAddRssDialog) {
        AddCustomNewsSourceDialog(
            onAdd = { name, rss, badge ->
                onAddCustomSource(name, rss, badge)
                showAddRssDialog = false
            },
            onDismiss = { showAddRssDialog = false }
        )
    }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("live_news_ticker_panel")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header & Master Toggle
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
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(settings.style.badgeBgHex).copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Newspaper,
                            contentDescription = null,
                            tint = Color(settings.style.accentHex),
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "تفعيل الشريط الإخباري المباشر",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${settings.selectedSourceIds.size} مواقع محددة • ${settings.headlines.size} خبر محمّل",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Switch(
                    checked = settings.enabled,
                    onCheckedChange = { onUpdateSettings(settings.copy(enabled = it)) },
                    modifier = Modifier.testTag("live_news_ticker_toggle")
                )
            }

            // Style Preset Row
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("تصميم الشريط الإخباري", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(NewsTickerThemeStyle.entries) { style ->
                        val selected = settings.style == style
                        Surface(
                            onClick = { onUpdateSettings(settings.copy(style = style)) },
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) Color(style.accentHex) else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .heightIn(min = 52.dp)
                                .testTag("live_news_style_${style.id}")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                // Mini TV ticker swatch preview
                                Row(
                                    modifier = Modifier
                                        .width(86.dp)
                                        .height(14.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(Color(style.barBgHex)),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(26.dp)
                                            .fillMaxHeight()
                                            .background(Color(style.badgeBgHex))
                                    )
                                    Box(
                                        modifier = Modifier
                                            .padding(horizontal = 4.dp)
                                            .weight(1f)
                                            .height(4.dp)
                                            .clip(CircleShape)
                                            .background(Color(style.barFgHex).copy(alpha = 0.7f))
                                    )
                                }
                                Text(
                                    text = style.labelAr,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) Color(style.accentHex) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // Refresh Live News Action + Add Custom RSS
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onRefreshHeadlines,
                    enabled = !settings.isFetching && settings.selectedSourceIds.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(settings.style.badgeBgHex),
                        contentColor = Color(settings.style.badgeFgHex)
                    ),
                    modifier = Modifier
                        .weight(1.3f)
                        .heightIn(min = 48.dp)
                        .testTag("live_news_refresh_btn")
                ) {
                    if (settings.isFetching) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = Color(settings.style.badgeFgHex),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (settings.isFetching) "جاري الجلب..." else "تحديث الأخبار المباشرة",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }

                OutlinedButton(
                    onClick = { showAddRssDialog = true },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("live_news_add_rss_btn")
                ) {
                    Icon(Icons.Filled.RssFeed, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("RSS مخصص", maxLines = 1)
                }
            }

            if (!settings.statusMessage.isNullOrBlank()) {
                Text(
                    text = settings.statusMessage,
                    style = MaterialTheme.typography.labelSmall,
                    color = studioColors.liveGreen
                )
            }
            if (!settings.errorMessage.isNullOrBlank()) {
                Text(
                    text = settings.errorMessage,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            // Live News Sources Grid / List ("مواقع نقل الأخبار الحالية")
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "مواقع نقل الأخبار المباشرة (اختر المصادر)",
                    style = MaterialTheme.typography.labelLarge
                )
                allSources.forEach { source ->
                    val isSelected = source.id in settings.selectedSourceIds
                    NewsSourceRowCard(
                        source = source,
                        isSelected = isSelected,
                        onToggle = { onToggleSource(source.id) },
                        onOpenWebsite = {
                            runCatching {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(source.websiteUrl))
                                context.startActivity(intent)
                            }
                        },
                        onDeleteCustom = if (source.isCustom) {
                            { onRemoveCustomSource(source.id) }
                        } else null
                    )
                }
            }

            // Manual Breaking Headline & Badge Text
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = settings.badgeText,
                    onValueChange = { onUpdateSettings(settings.copy(badgeText = it.take(16))) },
                    label = { Text("شارة الشريط") },
                    placeholder = { Text("عاجل") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(0.9f)
                        .testTag("live_news_badge_input")
                )
                OutlinedTextField(
                    value = settings.customHeadlineText,
                    onValueChange = { onUpdateSettings(settings.copy(customHeadlineText = it)) },
                    label = { Text("خبر عاجل يدوي (اختياري)") },
                    placeholder = { Text("اكتب خبراً يظهر أول الشريط") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1.7f)
                        .testTag("live_news_custom_headline_input")
                )
            }

            // Switches: Clock & Source Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("إظهار الساعة", style = MaterialTheme.typography.labelMedium)
                    Switch(
                        checked = settings.showClock,
                        onCheckedChange = { onUpdateSettings(settings.copy(showClock = it)) }
                    )
                }
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("اسم المصدر", style = MaterialTheme.typography.labelMedium)
                    Switch(
                        checked = settings.showSourceTag,
                        onCheckedChange = { onUpdateSettings(settings.copy(showSourceTag = it)) }
                    )
                }
            }

            // Speed & Height Sliders
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("سرعة التمرير", style = MaterialTheme.typography.labelLarge)
                Text(
                    text = "${settings.speedDpPerSec.roundToInt()} dp/s",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            Slider(
                value = settings.speedDpPerSec.coerceIn(25f, 120f),
                onValueChange = { onUpdateSettings(settings.copy(speedDpPerSec = it)) },
                valueRange = 25f..120f,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("live_news_speed_slider")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("ارتفاع الشريط", style = MaterialTheme.typography.labelLarge)
                Text(
                    text = "${settings.heightDp.roundToInt()} dp",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            Slider(
                value = settings.heightDp.coerceIn(28f, 48f),
                onValueChange = { onUpdateSettings(settings.copy(heightDp = it)) },
                valueRange = 28f..48f,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("live_news_height_slider")
            )

            // Live Fetched Headlines Preview List
            if (settings.headlines.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "أحدث العناوين المحمّلة (${settings.headlines.size})",
                        style = MaterialTheme.typography.labelLarge
                    )
                    settings.headlines.take(6).forEach { headline ->
                        NewsHeadlinePreviewRow(
                            item = headline,
                            onPin = { onPinHeadline(headline.title) },
                            onOpen = {
                                if (headline.linkUrl.isNotBlank()) {
                                    runCatching {
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(headline.linkUrl))
                                        context.startActivity(intent)
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NewsSourceRowCard(
    source: NewsSourcePreset,
    isSelected: Boolean,
    onToggle: () -> Unit,
    onOpenWebsite: () -> Unit,
    onDeleteCustom: (() -> Unit)?
) {
    val accent = Color(source.accentHex)
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (isSelected) accent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(
            width = 1.dp,
            color = if (isSelected) accent.copy(alpha = 0.7f) else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .testTag("live_news_source_${source.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = source.nameAr,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = source.categoryAr,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
            IconButton(onClick = onOpenWebsite) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                    contentDescription = "فتح موقع ${source.nameAr}",
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(18.dp)
                )
            }
            if (onDeleteCustom != null) {
                IconButton(onClick = onDeleteCustom) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = "حذف ${source.nameAr}",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Switch(
                checked = isSelected,
                onCheckedChange = { onToggle() }
            )
        }
    }
}

@Composable
private fun NewsHeadlinePreviewRow(
    item: NewsHeadlineItem,
    onPin: () -> Unit,
    onOpen: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.sourceName,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            IconButton(onClick = onPin) {
                Icon(
                    imageVector = Icons.Filled.PushPin,
                    contentDescription = "تثبيت كخبر عاجل",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun AddCustomNewsSourceDialog(
    onAdd: (name: String, rssUrl: String, badge: String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var rssUrl by remember { mutableStateOf("") }
    var badge by remember { mutableStateOf("") }
    val validUrl = rssUrl.trim().let { it.startsWith("https://") || it.startsWith("http://") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إضافة موقع إخباري (RSS)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("اسم الموقع / القناة") },
                    placeholder = { Text("مثال: الشرق للأخبار") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = rssUrl,
                    onValueChange = { rssUrl = it },
                    label = { Text("رابط RSS / Atom") },
                    placeholder = { Text("https://example.com/rss.xml") },
                    singleLine = true,
                    isError = rssUrl.isNotBlank() && !validUrl,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = badge,
                    onValueChange = { badge = it.take(12) },
                    label = { Text("وسم قصير في الشريط (اختياري)") },
                    placeholder = { Text("الشرق") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onAdd(name.trim(), rssUrl.trim(), badge.trim()) },
                enabled = name.isNotBlank() && validUrl
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("إضافة وجلب الأخبار")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

private fun formatNowClock(): String =
    SimpleDateFormat("HH:mm", Locale.US).format(Date())
