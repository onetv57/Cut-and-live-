package com.example.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.model.YouTubeAccountState
import com.example.model.YouTubeLiveStreamKey
import com.example.ui.theme.LocalStudioColors
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import java.util.Locale

private tailrec fun Context?.findHostActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findHostActivity()
    else -> null
}

/**
 * Provides a launcher lambda that executes the official Google Identity AuthorizationClient
 * OAuth 2.0 flow to obtain a live YouTube access token for the current user.
 */
@Composable
fun rememberYouTubeAuthLauncher(
    onTokenReceived: (String) -> Unit,
    onError: (String) -> Unit
): () -> Unit {
    val context = LocalContext.current

    val resolutionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        val activity = context.findHostActivity() ?: return@rememberLauncherForActivityResult
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            runCatching {
                val authResult = Identity.getAuthorizationClient(activity)
                    .getAuthorizationResultFromIntent(result.data)
                val token = authResult.accessToken
                if (!token.isNullOrBlank()) {
                    onTokenReceived(token)
                } else {
                    onError("لم يتم استلام رمز وصول YouTube من Google")
                }
            }.onFailure { err ->
                onError(err.localizedMessage ?: "تعذر إتمام ربط حساب YouTube")
            }
        }
    }

    return remember(context, resolutionLauncher) {
        {
            val activity = context.findHostActivity()
            if (activity == null) {
                onError("تعذر فتح نافذة صلاحيات YouTube")
            } else {
                val request = AuthorizationRequest.builder()
                    .setRequestedScopes(
                        listOf(
                            Scope(YouTubeAccountState.SCOPE_READONLY),
                            Scope(YouTubeAccountState.SCOPE_MANAGE)
                        )
                    )
                    .build()

                Identity.getAuthorizationClient(activity)
                    .authorize(request)
                    .addOnSuccessListener { authResult ->
                        if (authResult.hasResolution()) {
                            val pending = authResult.pendingIntent
                            if (pending != null) {
                                runCatching {
                                    resolutionLauncher.launch(
                                        IntentSenderRequest.Builder(pending.intentSender).build()
                                    )
                                }.onFailure { err ->
                                    onError(err.localizedMessage ?: "تعذر عرض شاشة صلاحيات YouTube")
                                }
                            } else {
                                onError("تعذر فتح شاشة الموافقة لحساب YouTube")
                            }
                        } else {
                            val token = authResult.accessToken
                            if (!token.isNullOrBlank()) {
                                onTokenReceived(token)
                            } else {
                                onError("تمت الموافقة دون استلام رمز وصول صالح")
                            }
                        }
                    }
                    .addOnFailureListener { err ->
                        onError(err.localizedMessage ?: "فشل التحقق من حساب YouTube عبر Google")
                    }
            }
        }
    }
}

@Composable
fun YouTubeAccountCard(
    youtubeState: YouTubeAccountState,
    onTokenReceived: (String) -> Unit,
    onAuthError: (String) -> Unit,
    onRefresh: () -> Unit,
    onDisconnect: () -> Unit,
    onOpenLiveStudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    val studioColors = LocalStudioColors.current
    val launchYouTubeAuth = rememberYouTubeAuthLauncher(
        onTokenReceived = onTokenReceived,
        onError = onAuthError
    )
    val channel = youtubeState.channel

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (youtubeState.isLinked) studioColors.youtubeRed.copy(alpha = 0.6f)
            else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("youtube_account_card")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (!youtubeState.isLinked || channel == null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(studioColors.youtubeRedContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = "YouTube",
                            tint = studioColors.youtubeRed,
                            modifier = Modifier.size(26.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ربط حساب YouTube",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "اربط قناتك لجلب مفتاح البث RTMP وإدارة البثوث المباشرة تلقائياً",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Button(
                        onClick = launchYouTubeAuth,
                        enabled = !youtubeState.isLoading,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = studioColors.youtubeRed,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("youtube_connect_btn")
                    ) {
                        if (youtubeState.isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text("ربط القناة", fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (channel.thumbnailUrl.isNotBlank()) {
                        AsyncImage(
                            model = channel.thumbnailUrl,
                            contentDescription = channel.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(studioColors.youtubeRedContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = null,
                                tint = studioColors.youtubeRed
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = channel.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = "قناة مرتبطة",
                                tint = studioColors.liveGreen,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        Text(
                            text = buildString {
                                if (channel.handle.isNotBlank()) append("${channel.handle} • ")
                                append("${formatCompactCount(channel.subscriberCount)} مشترك")
                                append(" • ${formatCompactCount(channel.videoCount)} فيديو")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    IconButton(
                        onClick = {
                            if (youtubeState.hasActiveToken) onRefresh() else launchYouTubeAuth()
                        },
                        enabled = !youtubeState.isLoading,
                        modifier = Modifier.testTag("youtube_refresh_btn")
                    ) {
                        if (youtubeState.isLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "تحديث بيانات YouTube",
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }

                    IconButton(
                        onClick = onDisconnect,
                        modifier = Modifier.testTag("youtube_disconnect_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LinkOff,
                            contentDescription = "فصل قناة YouTube",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = onOpenLiveStudio,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("youtube_open_live_btn")
                    ) {
                        Icon(Icons.Filled.LiveTv, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("إدارة البث المباشر", maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = launchYouTubeAuth,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("youtube_sync_streams_btn")
                    ) {
                        Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("مزامنة المفاتيح", maxLines = 1)
                    }
                }
            }

            if (!youtubeState.errorMessage.isNullOrBlank()) {
                Text(
                    text = youtubeState.errorMessage,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
fun YouTubeLiveStudioPanel(
    youtubeState: YouTubeAccountState,
    onTokenReceived: (String) -> Unit,
    onAuthError: (String) -> Unit,
    onRefresh: () -> Unit,
    onDisconnect: () -> Unit,
    onApplyStreamKey: (YouTubeLiveStreamKey) -> Unit,
    onCreateBroadcast: (String, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val studioColors = LocalStudioColors.current
    val launchYouTubeAuth = rememberYouTubeAuthLauncher(
        onTokenReceived = onTokenReceived,
        onError = onAuthError
    )
    var showCreateDialog by remember { mutableStateOf(false) }

    if (showCreateDialog) {
        CreateYouTubeBroadcastDialog(
            isBusy = youtubeState.isCreatingBroadcast,
            onCreate = { title, desc, privacy ->
                onCreateBroadcast(title, desc, privacy)
                showCreateDialog = false
            },
            onDismiss = { showCreateDialog = false }
        )
    }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (youtubeState.isLinked) studioColors.youtubeRed.copy(alpha = 0.55f)
            else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("live_youtube_panel")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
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
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(studioColors.youtubeRedContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = null,
                            tint = studioColors.youtubeRed,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = youtubeState.channel?.title ?: "حساب YouTube Live",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (youtubeState.isLinked) {
                                "${formatCompactCount(youtubeState.channel?.subscriberCount ?: 0L)} مشترك • ${youtubeState.streamKeys.size} مفتاح بث"
                            } else {
                                "اربط حسابك لجلب مفتاح RTMP تلقائياً"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (youtubeState.isLinked) {
                    Row {
                        IconButton(onClick = {
                            if (youtubeState.hasActiveToken) onRefresh() else launchYouTubeAuth()
                        }) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "تحديث",
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                        IconButton(onClick = onDisconnect) {
                            Icon(
                                imageVector = Icons.Filled.LinkOff,
                                contentDescription = "فصل الحساب",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    Button(
                        onClick = launchYouTubeAuth,
                        enabled = !youtubeState.isLoading,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = studioColors.youtubeRed,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("live_yt_connect_btn")
                    ) {
                        if (youtubeState.isLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
                        } else {
                            Text("ربط يوتيوب")
                        }
                    }
                }
            }

            if (youtubeState.isLinked) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            if (youtubeState.hasActiveToken) showCreateDialog = true
                            else launchYouTubeAuth()
                        },
                        enabled = !youtubeState.isCreatingBroadcast,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = studioColors.youtubeRed,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("live_yt_create_broadcast_btn")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("إنشاء بث مباشر", maxLines = 1)
                    }

                    if (!youtubeState.hasActiveToken) {
                        OutlinedButton(
                            onClick = launchYouTubeAuth,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("live_yt_reauth_btn")
                        ) {
                            Text("تجديد الجلسة", maxLines = 1)
                        }
                    }
                }

                // Stream Keys fetched from YouTube Data API v3
                if (youtubeState.streamKeys.isNotEmpty()) {
                    Text(
                        text = "مفاتيح البث RTMP المسترجعة من قناتك",
                        style = MaterialTheme.typography.labelLarge
                    )
                    youtubeState.streamKeys.forEach { sk ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Key,
                                        contentDescription = null,
                                        tint = studioColors.broadcastAmber,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column {
                                        Text(
                                            text = sk.title,
                                            style = MaterialTheme.typography.labelLarge,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = sk.ingestionAddress,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                FilledTonalButton(
                                    onClick = { onApplyStreamKey(sk) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("live_yt_apply_key_${sk.id}")
                                ) {
                                    Text("تطبيق", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }

                // Upcoming / Active Broadcasts
                if (youtubeState.broadcasts.isNotEmpty()) {
                    Text(
                        text = "البثوث المباشرة الأخيرة والمجدولة",
                        style = MaterialTheme.typography.labelLarge
                    )
                    youtubeState.broadcasts.take(4).forEach { b ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = b.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${privacyLabelAr(b.privacyStatus)} • ${statusLabelAr(b.lifeCycleStatus)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (!youtubeState.statusMessage.isNullOrBlank()) {
                Text(
                    text = youtubeState.statusMessage,
                    style = MaterialTheme.typography.labelSmall,
                    color = studioColors.liveGreen
                )
            }
            if (!youtubeState.errorMessage.isNullOrBlank()) {
                Text(
                    text = youtubeState.errorMessage,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun CreateYouTubeBroadcastDialog(
    isBusy: Boolean,
    onCreate: (String, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf("بث مباشر من Cut And Live") }
    var description by remember { mutableStateOf("تم البث مباشرة عبر تطبيق Cut And Live") }
    var privacy by remember { mutableStateOf("unlisted") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إنشاء بث مباشر على YouTube") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("عنوان البث") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("الوصف (اختياري)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("الخصوصية", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("unlisted" to "غير مدرج", "public" to "عام", "private" to "خاص").forEach { (id, label) ->
                        FilterChip(
                            selected = privacy == id,
                            onClick = { privacy = id },
                            label = { Text(label) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(title, description, privacy) },
                enabled = !isBusy && title.isNotBlank()
            ) {
                Text("إنشاء البث")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

private fun formatCompactCount(count: Long): String = when {
    count >= 1_000_000L -> String.format(Locale.US, "%.1fM", count / 1_000_000f)
    count >= 1_000L -> String.format(Locale.US, "%.1fK", count / 1_000f)
    else -> count.toString()
}

private fun privacyLabelAr(privacy: String): String = when (privacy.lowercase(Locale.US)) {
    "public" -> "عام"
    "private" -> "خاص"
    else -> "غير مدرج"
}

private fun statusLabelAr(status: String): String = when (status.lowercase(Locale.US)) {
    "live" -> "مباشر الآن"
    "ready" -> "جاهز"
    "created" -> "تم الإنشاء"
    "complete" -> "مكتمل"
    "testing" -> "اختبار"
    else -> status
}
