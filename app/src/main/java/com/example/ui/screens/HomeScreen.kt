package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BroadcastOnHome
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.VideoCall
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.foundation.layout.heightIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.PrismConnectionStatus
import com.example.model.PrismLiveState
import com.example.model.PrismProfile
import com.example.model.VideoProject
import com.example.model.YouTubeAccountState
import com.example.ui.components.GoogleAccountCard
import com.example.ui.components.ThemeModeSelectorCard
import com.example.ui.components.YouTubeAccountCard
import com.example.ui.theme.LocalStudioColors
import com.example.ui.theme.StudioThemeMode
import com.google.firebase.auth.FirebaseUser
import java.util.Locale

@Composable
fun HomeScreen(
    projects: List<VideoProject>,
    prismState: PrismLiveState,
    prismProfiles: List<PrismProfile>,
    currentUser: FirebaseUser?,
    syncedCloudProjectsCount: Int,
    isSyncingCloud: Boolean,
    themeMode: StudioThemeMode = StudioThemeMode.MIDNIGHT_STUDIO,
    onSelectThemeMode: (StudioThemeMode) -> Unit = {},
    youtubeState: YouTubeAccountState = YouTubeAccountState(),
    onYouTubeTokenReceived: (String) -> Unit = {},
    onYouTubeAuthError: (String) -> Unit = {},
    onRefreshYouTube: () -> Unit = {},
    onDisconnectYouTube: () -> Unit = {},
    onAuthSuccess: () -> Unit,
    onAuthMessage: (String) -> Unit,
    onSyncCloudNow: () -> Unit,
    onCreateProjectFromUris: (List<android.net.Uri>, String) -> Unit,
    onCreateDemoProject: () -> Unit,
    onOpenProject: (VideoProject) -> Unit,
    onDeleteProject: (Long) -> Unit,
    onOpenPrismConsole: () -> Unit,
    onOpenLiveStudio: () -> Unit = {},
    onOpenExport4K: () -> Unit = {},
    onOpenScreenRecorder: () -> Unit = {},
    isScreenRecording: Boolean = false,
    isLiveStreaming: Boolean = false,
    configuredRtmpCount: Int = 0,
    onQuickConnectProfile: (PrismProfile) -> Unit,
    modifier: Modifier = Modifier
) {
    val studioColors = LocalStudioColors.current

    val videoAndImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 12)
    ) { uris ->
        if (uris.isNotEmpty()) {
            onCreateProjectFromUris(uris, "مونتاج فيديو جديد")
        }
    }

    val photoReelPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 15)
    ) { uris ->
        if (uris.isNotEmpty()) {
            onCreateProjectFromUris(uris, "ألبوم صور متحرك")
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item {
                GoogleAccountCard(
                    currentUser = currentUser,
                    syncedCloudProjectsCount = syncedCloudProjectsCount,
                    isSyncing = isSyncingCloud,
                    onAuthSuccess = onAuthSuccess,
                    onAuthMessage = onAuthMessage,
                    onSyncNow = onSyncCloudNow
                )
            }

            item {
                YouTubeAccountCard(
                    youtubeState = youtubeState,
                    onTokenReceived = onYouTubeTokenReceived,
                    onAuthError = onYouTubeAuthError,
                    onRefresh = onRefreshYouTube,
                    onDisconnect = onDisconnectYouTube,
                    onOpenLiveStudio = onOpenLiveStudio
                )
            }

            item {
                ThemeModeSelectorCard(
                    currentMode = themeMode,
                    onSelectMode = onSelectThemeMode
                )
            }

            item {
                AnimatedVisibility(
                    visible = currentUser != null,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    LiveStudioAnd4kHomeCard(
                        isLiveStreaming = isLiveStreaming,
                        configuredRtmpCount = configuredRtmpCount,
                        onOpenLiveStudio = onOpenLiveStudio,
                        onOpenExport4K = onOpenExport4K
                    )
                }
                if (currentUser == null) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_live_4k_locked_hint")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = null,
                                tint = studioColors.broadcastAmber,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "أنشئ حساباً عبر Google أعلاه لإظهار استوديو البث المباشر وتصدير 4K 60fps هنا",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item {
                ScreenRecorderHomeCard(
                    isRecording = isScreenRecording,
                    onClick = onOpenScreenRecorder
                )
            }

            item {
                StudioHeroCard(
                    prismState = prismState,
                    onOpenPrismConsole = onOpenPrismConsole
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StudioQuickActionCard(
                        title = stringResource(R.string.new_video_project),
                        subtitle = "فيديو + مونتاج",
                        icon = Icons.Filled.MovieCreation,
                        accentColor = MaterialTheme.colorScheme.primary,
                        isPrimary = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("new_video_project_btn"),
                        onClick = {
                            videoAndImagePicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                            )
                        }
                    )
                    StudioQuickActionCard(
                        title = stringResource(R.string.new_photo_reel),
                        subtitle = "ريلز من الصور",
                        icon = Icons.Filled.PhotoLibrary,
                        accentColor = studioColors.broadcastAmber,
                        isPrimary = false,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("new_photo_reel_btn"),
                        onClick = {
                            photoReelPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    )
                    StudioQuickActionCard(
                        title = stringResource(R.string.connect_prism_now),
                        subtitle = "بث وتأثيرات PRISM",
                        icon = Icons.Filled.BroadcastOnHome,
                        accentColor = MaterialTheme.colorScheme.secondary,
                        isPrimary = false,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_prism_btn"),
                        onClick = onOpenPrismConsole
                    )
                }
            }

            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = studioColors.surfaceElevated,
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "مشروع استوديو جاهز للتجربة",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "ابدأ فوراً بلقطات مدمجة وشريط بث PRISM جاهز للتصدير",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        FilledTonalButton(
                            onClick = onCreateDemoProject,
                            modifier = Modifier.testTag("create_demo_project_btn")
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("تجربة فورية")
                        }
                    }
                }
            }

            if (prismProfiles.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = stringResource(R.string.prism_quick_profiles),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(prismProfiles, key = { it.id }) { profile ->
                                Surface(
                                    onClick = { onQuickConnectProfile(profile) },
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    border = androidx.compose.foundation.BorderStroke(
                                        1.dp,
                                        MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)
                                    ),
                                    modifier = Modifier.testTag("prism_profile_chip_${profile.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Sensors,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Column {
                                            Text(profile.name, style = MaterialTheme.typography.labelLarge)
                                            Text(
                                                "${profile.host}:${profile.port}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.recent_projects),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${projects.size} مشروع",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (projects.isEmpty()) {
                item {
                    EmptyProjectsCard(
                        onPickMedia = {
                            videoAndImagePicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                            )
                        },
                        onCreateDemo = onCreateDemoProject
                    )
                }
            } else {
                items(projects, key = { it.id }) { project ->
                    ProjectDraftCard(
                        project = project,
                        onOpen = { onOpenProject(project) },
                        onDelete = { onDeleteProject(project.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun StudioHeroCard(
    prismState: PrismLiveState,
    onOpenPrismConsole: () -> Unit
) {
    val studioColors = LocalStudioColors.current
    val (statusLabel, statusColor) = when (prismState.status) {
        PrismConnectionStatus.CONNECTED -> "PRISM متصل مباشر" to studioColors.liveGreen
        PrismConnectionStatus.SANDBOX_PREVIEW -> "معاينة PRISM تجريبية" to studioColors.broadcastAmber
        PrismConnectionStatus.CONNECTING -> "جاري ربط PRISM..." to MaterialTheme.colorScheme.secondary
        PrismConnectionStatus.ERROR -> "خطأ اتصال PRISM" to MaterialTheme.colorScheme.error
        PrismConnectionStatus.DISCONNECTED -> "PRISM غير متصل" to MaterialTheme.colorScheme.onSurfaceVariant
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(176.dp)
            .clip(MaterialTheme.shapes.large)
            .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.large)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_studio_hero),
            contentDescription = stringResource(R.string.app_name),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.background.copy(alpha = 0.92f),
                            MaterialTheme.colorScheme.background.copy(alpha = 0.65f),
                            MaterialTheme.colorScheme.background.copy(alpha = 0.35f)
                        )
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(18.dp),
            verticalArrangement = Arrangement.SpaceBetween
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
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.VideoCall,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                Surface(
                    onClick = onOpenPrismConsole,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, statusColor.copy(alpha = 0.7f)),
                    modifier = Modifier.testTag("hero_prism_status_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(statusColor)
                        )
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.studio_tagline),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "حرّر الفيديو بسرعة InShot وأرسل المشاهد وكاميرا الجوال والنصوص مباشرة إلى PRISM Live Studio",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun StudioQuickActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    isPrimary: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor = if (isPrimary) {
        Brush.linearGradient(
            listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primary.copy(alpha = 0.8f))
        )
    } else {
        Brush.linearGradient(
            listOf(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.surface)
        )
    }

    Box(
        modifier = modifier
            .height(118.dp)
            .clip(MaterialTheme.shapes.medium)
            .background(containerColor)
            .border(
                width = 1.dp,
                color = if (isPrimary) Color.Transparent else accentColor.copy(alpha = 0.4f),
                shape = MaterialTheme.shapes.medium
            )
            .clickable(onClick = onClick)
            .padding(12.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isPrimary) Color.White.copy(alpha = 0.22f) else accentColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = if (isPrimary) Color.White else accentColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isPrimary) Color.White else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isPrimary) Color.White.copy(alpha = 0.85f)
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ProjectDraftCard(
    project: VideoProject,
    onOpen: () -> Unit,
    onDelete: () -> Unit
) {
    val firstClip = project.clips.firstOrNull()
    val totalSec = (project.totalDurationMs / 1000f)
    val durationText = String.format(Locale.US, "%.1fs", totalSec)

    Card(
        onClick = onOpen,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("project_card_${project.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(width = 88.dp, height = 64.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                when {
                    firstClip?.drawableResName == "img_sample_gaming" -> Image(
                        painter = painterResource(R.drawable.img_sample_gaming),
                        contentDescription = project.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    firstClip?.drawableResName == "img_sample_vlog" -> Image(
                        painter = painterResource(R.drawable.img_sample_vlog),
                        contentDescription = project.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    firstClip != null -> AsyncImage(
                        model = firstClip.uriString,
                        contentDescription = project.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    else -> Icon(
                        imageVector = Icons.Filled.MovieCreation,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(4.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.Black.copy(alpha = 0.72f))
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                ) {
                    Text(durationText, style = MaterialTheme.typography.labelSmall, color = Color.White)
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = project.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MiniBadge(text = project.aspectRatio.id, color = MaterialTheme.colorScheme.primary)
                    MiniBadge(text = "${project.clips.size} مقاطع", color = MaterialTheme.colorScheme.secondary)
                    MiniBadge(text = project.filterPreset.labelAr, color = MaterialTheme.colorScheme.tertiary)
                }
            }

            IconButton(
                onClick = onOpen,
                modifier = Modifier.testTag("open_project_${project.id}")
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = stringResource(R.string.open_project),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("delete_project_${project.id}")
            ) {
                Icon(
                    imageVector = Icons.Filled.DeleteOutline,
                    contentDescription = stringResource(R.string.delete_project),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun MiniBadge(text: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.16f))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(text = text, style = MaterialTheme.typography.labelMedium, color = color, maxLines = 1)
    }
}

@Composable
private fun EmptyProjectsCard(
    onPickMedia: () -> Unit,
    onCreateDemo: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.MovieCreation,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            }
            Text(
                text = stringResource(R.string.empty_projects_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = stringResource(R.string.empty_projects_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onPickMedia,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier.testTag("empty_pick_media_btn")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("اختيار وسائط")
                }
                OutlinedButton(
                    onClick = onCreateDemo,
                    modifier = Modifier.testTag("empty_demo_btn")
                ) {
                    Text("مشروع تجريبي")
                }
            }
        }
    }
}

@Composable
private fun LiveStudioAnd4kHomeCard(
    isLiveStreaming: Boolean,
    configuredRtmpCount: Int,
    onOpenLiveStudio: () -> Unit,
    onOpenExport4K: () -> Unit
) {
    val studioColors = LocalStudioColors.current
    val liveRed = Color(0xFFE11D48)

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(
            width = 1.dp,
            color = if (isLiveStreaming) liveRed else liveRed.copy(alpha = 0.55f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_live_studio_4k_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(
                            liveRed.copy(alpha = if (studioColors.isDark) 0.18f else 0.10f),
                            MaterialTheme.colorScheme.surface,
                            studioColors.broadcastAmber.copy(alpha = if (studioColors.isDark) 0.12f else 0.08f)
                        )
                    )
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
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
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(liveRed.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LiveTv,
                            contentDescription = null,
                            tint = liveRed,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "استوديو البث المباشر + 4K",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "بث مباشر بدون برامج خارجية وتصدير 60fps بمعدل بت مخصص",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = if (isLiveStreaming) liveRed else liveRed.copy(alpha = 0.22f)
                ) {
                    Text(
                        text = if (isLiveStreaming) "LIVE" else "جديد",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isLiveStreaming) Color.White else liveRed,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = studioColors.broadcastAmber.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = "4K • 60 FPS",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = studioColors.broadcastAmber,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = "RTMP جاهزة: $configuredRtmpCount",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = studioColors.liveGreenContainer
                ) {
                    Text(
                        text = "Bitrate مخصص",
                        style = MaterialTheme.typography.labelSmall,
                        color = studioColors.liveGreen,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onOpenLiveStudio,
                    colors = ButtonDefaults.buttonColors(containerColor = liveRed),
                    modifier = Modifier
                        .weight(1.25f)
                        .heightIn(min = 48.dp)
                        .testTag("home_open_live_studio_btn")
                ) {
                    Icon(Icons.Filled.LiveTv, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isLiveStreaming) "العودة للبث" else "بدء البث المباشر",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }

                OutlinedButton(
                    onClick = onOpenExport4K,
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        studioColors.broadcastAmber.copy(alpha = 0.7f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("home_open_export_4k_btn")
                ) {
                    Icon(
                        Icons.Filled.HighQuality,
                        contentDescription = null,
                        tint = studioColors.broadcastAmber,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("تصدير 4K", color = studioColors.broadcastAmber, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun ScreenRecorderHomeCard(
    isRecording: Boolean,
    onClick: () -> Unit
) {
    val studioColors = LocalStudioColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (isRecording) {
            MaterialTheme.colorScheme.error.copy(alpha = 0.14f)
        } else {
            studioColors.surfaceElevated
        },
        border = androidx.compose.foundation.BorderStroke(
            width = if (isRecording) 1.5.dp else 1.dp,
            color = if (isRecording) {
                MaterialTheme.colorScheme.error.copy(alpha = 0.55f)
            } else {
                studioColors.prismCyan.copy(alpha = 0.35f)
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .testTag("home_open_screen_recorder_btn")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isRecording) {
                    MaterialTheme.colorScheme.error.copy(alpha = 0.2f)
                } else {
                    studioColors.prismCyan.copy(alpha = 0.16f)
                }
            ) {
                Box(
                    modifier = Modifier.size(42.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isRecording) Icons.Filled.FiberManualRecord else Icons.Filled.Videocam,
                        contentDescription = "مسجل الشاشة",
                        tint = if (isRecording) MaterialTheme.colorScheme.error else studioColors.prismCyan,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isRecording) "جاري تسجيل الشاشة الآن..." else "مسجل الشاشة والصوت الداخلي",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "سجّل الألعاب والتطبيقات بدقة 1440p / 60fps مع الصوت الداخلي",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (isRecording) {
                    MaterialTheme.colorScheme.error
                } else {
                    studioColors.prismCyan.copy(alpha = 0.18f)
                }
            ) {
                Text(
                    text = if (isRecording) "REC" else "فتح",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isRecording) Color.White else studioColors.prismCyan,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}


