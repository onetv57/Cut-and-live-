package com.example

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BroadcastOnHome
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.MovieFilter
import androidx.compose.material.icons.outlined.BroadcastOnHome
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.MovieFilter
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.remote.CloudAccountRepository
import com.example.data.remote.CloudUiState
import com.example.model.TextOverlayItem
import com.example.ui.components.attemptAutoSignIn
import com.example.ui.components.authStateFlow
import com.example.ui.screens.EditorScreen
import com.example.ui.screens.ExportBottomSheet
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LiveStudioScreen
import com.example.ui.screens.PrismConsoleScreen
import com.example.ui.screens.ScreenRecorderBottomSheet
import com.example.ui.theme.ShotCastTheme
import com.example.ui.viewmodel.CloudAccountViewModel
import com.example.ui.viewmodel.StudioViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import java.io.File

const val ROUTE_STUDIO = "studio_home"
const val ROUTE_EDITOR = "video_editor"
const val ROUTE_LIVE_STUDIO = "live_studio"
const val ROUTE_PRISM = "prism_console"

private data class NavDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ShotCastApp()
        }
    }
}

@Composable
fun ShotCastApp(
    viewModel: StudioViewModel = viewModel()
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_STUDIO

    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val prismProfiles by viewModel.prismProfiles.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val activeProject by viewModel.activeProject.collectAsStateWithLifecycle()
    val selectedClipId by viewModel.selectedClipId.collectAsStateWithLifecycle()
    val selectedOverlayId by viewModel.selectedOverlayId.collectAsStateWithLifecycle()
    val activeToolTab by viewModel.activeToolTab.collectAsStateWithLifecycle()
    val playheadMs by viewModel.playheadMs.collectAsStateWithLifecycle()
    val isPlaying by viewModel.isPlaying.collectAsStateWithLifecycle()
    val canUndo by viewModel.canUndo.collectAsStateWithLifecycle()
    val canRedo by viewModel.canRedo.collectAsStateWithLifecycle()
    val prismState by viewModel.prismState.collectAsStateWithLifecycle()
    val discoveredHosts by viewModel.discoveredHosts.collectAsStateWithLifecycle()
    val isScanningLan by viewModel.isScanningLan.collectAsStateWithLifecycle()
    val streamDeckButtons by viewModel.streamDeckButtons.collectAsStateWithLifecycle()
    val isBridgeServerRunning by viewModel.isBridgeServerRunning.collectAsStateWithLifecycle()
    val bridgeClients by viewModel.bridgeClients.collectAsStateWithLifecycle()
    val exportState by viewModel.exportState.collectAsStateWithLifecycle()
    val nativeLiveState by viewModel.nativeLiveState.collectAsStateWithLifecycle()
    val screenRecorderState by viewModel.screenRecorderState.collectAsStateWithLifecycle()
    val youtubeState by viewModel.youtubeState.collectAsStateWithLifecycle()
    val uiMessage by viewModel.uiMessage.collectAsStateWithLifecycle()
    val isMergingClips by viewModel.isMergingClips.collectAsStateWithLifecycle()
    val availableFonts by viewModel.availableFonts.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val auth = remember { Firebase.auth }
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)

    var showExportSheet by remember { mutableStateOf(false) }
    var showScreenRecorderSheet by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = CredentialManager.create(context),
            onAuthSuccess = {},
            onUnauthenticated = {},
            scope = scope
        )
    }

    LaunchedEffect(uiMessage) {
        val msg = uiMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessage()
        }
    }

    var syncedCloudProjectsCount by remember { mutableStateOf(0) }
    var isSyncingCloud by remember { mutableStateOf(false) }
    var triggerSyncAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val activeUser = currentUser
    if (activeUser != null) {
        key(activeUser.uid) {
            val uid = activeUser.uid
            val cloudVm: CloudAccountViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY])
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        CloudAccountViewModel(CloudAccountRepository(db, auth), uid)
                    }
                }
            )
            val cloudProjectsState by cloudVm.cloudProjects.collectAsStateWithLifecycle()
            val cloudSyncBusy by cloudVm.isSyncing.collectAsStateWithLifecycle()

            LaunchedEffect(cloudProjectsState, cloudSyncBusy) {
                syncedCloudProjectsCount = (cloudProjectsState as? CloudUiState.Success)?.data?.size ?: 0
                isSyncingCloud = cloudSyncBusy
            }

            LaunchedEffect(uid) {
                cloudVm.syncUserAndProjects(activeUser, projects)
            }

            DisposableEffect(uid, projects) {
                triggerSyncAction = {
                    cloudVm.syncUserAndProjects(activeUser, projects) { msg ->
                        scope.launch { snackbarHostState.showSnackbar(msg) }
                    }
                }
                onDispose {
                    triggerSyncAction = null
                    syncedCloudProjectsCount = 0
                    isSyncingCloud = false
                }
            }
        }
    } else {
        LaunchedEffect(Unit) {
            syncedCloudProjectsCount = 0
            isSyncingCloud = false
            triggerSyncAction = null
        }
    }

    val destinations = remember {
        listOf(
            NavDestination(
                route = ROUTE_STUDIO,
                labelRes = R.string.nav_studio,
                selectedIcon = Icons.Filled.Home,
                unselectedIcon = Icons.Outlined.Home,
                tag = "nav_studio"
            ),
            NavDestination(
                route = ROUTE_EDITOR,
                labelRes = R.string.nav_editor,
                selectedIcon = Icons.Filled.MovieFilter,
                unselectedIcon = Icons.Outlined.MovieFilter,
                tag = "nav_editor"
            ),
            NavDestination(
                route = ROUTE_LIVE_STUDIO,
                labelRes = R.string.nav_live_studio,
                selectedIcon = Icons.Filled.LiveTv,
                unselectedIcon = Icons.Outlined.LiveTv,
                tag = "nav_live_studio"
            ),
            NavDestination(
                route = ROUTE_PRISM,
                labelRes = R.string.nav_prism,
                selectedIcon = Icons.Filled.BroadcastOnHome,
                unselectedIcon = Icons.Outlined.BroadcastOnHome,
                tag = "nav_prism"
            )
        )
    }

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    if (showExportSheet) {
        ExportBottomSheet(
            project = activeProject,
            exportState = exportState,
            defaultResolution = prefs.preferredExportResolution,
            defaultFps = prefs.preferredExportFps,
            defaultBitrateMbps = prefs.preferredExportBitrateMbps,
            defaultUseHevc = prefs.preferredExportUseHevc,
            onDismiss = {
                showExportSheet = false
                viewModel.resetExportState()
            },
            onStartExport = { res, fps, bitrateMbps, useHevc ->
                viewModel.startExport(res, fps, bitrateMbps, useHevc)
            },
            onCancelExport = { viewModel.cancelExport() },
            onPushExportToPrism = { filePath ->
                viewModel.pushExportToPrism(filePath, sceneName = activeProject.linkedPrismScene)
                showExportSheet = false
                navigateTopLevel(ROUTE_PRISM)
            }
        )
    }

    ShotCastTheme(themeMode = prefs.themeMode) {
        if (showScreenRecorderSheet) {
            ScreenRecorderBottomSheet(
                state = screenRecorderState,
                onDismiss = { showScreenRecorderSheet = false },
                onUpdateSettings = viewModel::updateScreenRecordSettings,
                onOpenRecordingInEditor = { path ->
                    showScreenRecorderSheet = false
                    viewModel.createProjectFromUris(
                        listOf(Uri.fromFile(File(path))),
                        "تسجيل شاشة"
                    ) {
                        navigateTopLevel(ROUTE_EDITOR)
                    }
                },
                onSaveToGallery = viewModel::saveScreenRecordingToGallery,
                onDeleteRecording = viewModel::deleteScreenRecording,
                onClearNotices = viewModel::clearScreenRecorderNotices
            )
        }
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 6.dp
                    ) {
                        destinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = if (dest.route == ROUTE_PRISM) MaterialTheme.colorScheme.secondary
                                    else MaterialTheme.colorScheme.primary,
                                    selectedTextColor = if (dest.route == ROUTE_PRISM) MaterialTheme.colorScheme.secondary
                                    else MaterialTheme.colorScheme.primary,
                                    indicatorColor = if (dest.route == ROUTE_PRISM) MaterialTheme.colorScheme.secondaryContainer
                                    else MaterialTheme.colorScheme.primaryContainer
                                ),
                                modifier = Modifier.testTag(dest.tag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        destinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = if (dest.route == ROUTE_PRISM) MaterialTheme.colorScheme.secondary
                                    else MaterialTheme.colorScheme.primary,
                                    indicatorColor = if (dest.route == ROUTE_PRISM) MaterialTheme.colorScheme.secondaryContainer
                                    else MaterialTheme.colorScheme.primaryContainer
                                ),
                                modifier = Modifier.testTag(dest.tag)
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = ROUTE_STUDIO,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(ROUTE_STUDIO) {
                        HomeScreen(
                            projects = projects,
                            prismState = prismState,
                            prismProfiles = prismProfiles,
                            currentUser = currentUser,
                            syncedCloudProjectsCount = syncedCloudProjectsCount,
                            isSyncingCloud = isSyncingCloud,
                            themeMode = prefs.themeMode,
                            onSelectThemeMode = viewModel::setThemeMode,
                            youtubeState = youtubeState,
                            onYouTubeTokenReceived = viewModel::onYouTubeAccessTokenReceived,
                            onYouTubeAuthError = viewModel::setYouTubeError,
                            onRefreshYouTube = viewModel::refreshYouTubeData,
                            onDisconnectYouTube = viewModel::disconnectYouTubeAccount,
                            onAuthSuccess = { triggerSyncAction?.invoke() },
                            onAuthMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                            onSyncCloudNow = { triggerSyncAction?.invoke() },
                            onCreateProjectFromUris = { uris, title ->
                                viewModel.createProjectFromUris(uris, title) {
                                    navigateTopLevel(ROUTE_EDITOR)
                                }
                            },
                            onCreateDemoProject = {
                                viewModel.createAndOpenDemoProject {
                                    navigateTopLevel(ROUTE_EDITOR)
                                }
                            },
                            onOpenProject = { project ->
                                viewModel.openProject(project)
                                navigateTopLevel(ROUTE_EDITOR)
                            },
                            onDeleteProject = { viewModel.deleteProject(it) },
                            onOpenPrismConsole = { navigateTopLevel(ROUTE_PRISM) },
                            onOpenLiveStudio = { navigateTopLevel(ROUTE_LIVE_STUDIO) },
                            onOpenScreenRecorder = {
                                viewModel.refreshScreenRecordings()
                                showScreenRecorderSheet = true
                            },
                            isScreenRecording = screenRecorderState.isRecording,
                            onOpenExport4K = {
                                if (activeProject.clips.isNotEmpty()) {
                                    showExportSheet = true
                                } else {
                                    scope.launch {
                                        snackbarHostState.showSnackbar("افتح أو أنشئ مشروعاً أولاً لتصديره بدقة 4K")
                                    }
                                    navigateTopLevel(ROUTE_EDITOR)
                                }
                            },
                            isLiveStreaming = nativeLiveState.isStreaming,
                            configuredRtmpCount = prismState.simulcastTargets.count { it.enabled && it.isConfigured },
                            onQuickConnectProfile = { profile ->
                                viewModel.connectPrism(profile.host, profile.port, profile.password, profile.name)
                                navigateTopLevel(ROUTE_PRISM)
                            }
                        )
                    }

                    composable(ROUTE_EDITOR) {
                        EditorScreen(
                            project = activeProject,
                            selectedClipId = selectedClipId,
                            selectedOverlayId = selectedOverlayId,
                            activeToolTab = activeToolTab,
                            playheadMs = playheadMs,
                            isPlaying = isPlaying,
                            showSafeZones = prefs.showSafeZones,
                            canUndo = canUndo,
                            canRedo = canRedo,
                            prismState = prismState,
                            onRenameProject = viewModel::renameActiveProject,
                            onAppendMedia = viewModel::appendMediaUris,
                            onSelectClip = viewModel::selectClip,
                            onSelectToolTab = viewModel::selectToolTab,
                            onPlayheadChange = viewModel::setPlayheadMs,
                            onTogglePlaying = viewModel::setPlaying,
                            onToggleSafeZones = { viewModel.toggleSafeZones(!prefs.showSafeZones) },
                            onUndo = viewModel::undo,
                            onRedo = viewModel::redo,
                            onSelectAspectRatio = viewModel::setAspectRatio,
                            onSelectLinkedScene = viewModel::setPrismProgramScene,
                            onUpdateTrim = viewModel::updateSelectedClipTrim,
                            onBeginTrimDrag = viewModel::captureUndoSnapshot,
                            onTrimClipById = viewModel::trimClipById,
                            onMoveClip = viewModel::moveSelectedClip,
                            onDuplicateClip = viewModel::duplicateSelectedClip,
                            onMergeWithNext = viewModel::mergeSelectedWithNext,
                            onCycleTransition = viewModel::cycleClipTransition,
                            isMergingClips = isMergingClips,
                            onSelectTransition = viewModel::setSelectedClipTransition,
                            onSetClipTransition = viewModel::setClipTransition,
                            onSetClipTransitionDuration = viewModel::setClipTransitionDuration,
                            onApplyTransitionToAll = viewModel::applyTransitionToAllClips,
                            onPreviewTransition = viewModel::jumpToPreviewTransition,
                            onSplitClip = viewModel::splitSelectedClipAtPlayhead,
                            onDeleteClip = viewModel::deleteSelectedClip,
                            onSelectFilter = viewModel::setFilterPreset,
                            onAddOverlay = viewModel::addTextOverlay,
                            onSelectOverlay = viewModel::selectOverlay,
                            onUpdateOverlay = viewModel::updateTextOverlay,
                            onRemoveOverlay = viewModel::removeTextOverlay,
                            onPushOverlayToPrism = { overlay -> viewModel.pushOverlayToPrism(overlay) },
                            availableFonts = availableFonts,
                            resolveFontFamily = viewModel::resolveFontFamily,
                            onImportFontUri = viewModel::importCustomFont,
                            onDeleteFont = viewModel::deleteCustomFont,
                            onPickPipUri = viewModel::setPipFromUri,
                            onUpdatePip = viewModel::updatePipSettings,
                            onRemovePip = viewModel::removePipOverlay,
                            onSetSpeed = viewModel::setSelectedClipSpeed,
                            onRotateClip = viewModel::rotateSelectedClip,
                            onSetMusicVolume = viewModel::setMusicVolume,
                            onToggleMute = viewModel::toggleMasterMute,
                            onPickBgmUri = viewModel::setBgmFromUri,
                            onSelectBuiltInBgm = viewModel::setBuiltInBgm,
                            onUpdateBgmTrim = viewModel::updateBgmTrim,
                            onSetBgmVolume = viewModel::setBgmVolume,
                            onSetBgmFades = viewModel::setBgmFades,
                            onRemoveBgm = viewModel::removeBgmTrack,
                            onAddBuiltInSfx = viewModel::addBuiltInSoundEffect,
                            onAddCustomSfx = viewModel::addCustomSoundEffect,
                            onPrepareSfxPreview = viewModel::prepareSfxPreviewUri,
                            onUpdateSfxVolume = viewModel::updateSoundEffectVolume,
                            onRemoveSfx = viewModel::removeSoundEffect,
                            onSelectBackground = viewModel::setBackgroundStyle,
                            onUpdateChromaKey = viewModel::updateProjectChromaKey,
                            onSendChromaToPrism = viewModel::sendEditorChromaKeyToPrism,
                            onPushActiveClipToPrism = { viewModel.pushActiveClipToPrism() },
                            onApplyTemplate = viewModel::applyEditorTemplate,
                            themeMode = prefs.themeMode,
                            onSelectThemeMode = viewModel::setThemeMode,
                            onOpenExportSheet = { showExportSheet = true },
                            onOpenPrismConsole = { navigateTopLevel(ROUTE_PRISM) }
                        )
                    }

                    composable(ROUTE_LIVE_STUDIO) {
                        LiveStudioScreen(
                            liveState = nativeLiveState,
                            targets = prismState.simulcastTargets,
                            activeProject = activeProject,
                            resolveFontFamily = viewModel::resolveFontFamily,
                            onStartMicMonitor = viewModel::startLiveMicMonitor,
                            onStopMicMonitor = viewModel::stopLiveMicMonitor,
                            onToggleBroadcast = viewModel::toggleLiveBroadcast,
                            onToggleRecording = viewModel::toggleLiveRecording,
                            onCameraFrame = viewModel::onLiveCameraFrame,
                            onUpdateQuality = viewModel::updateLiveQuality,
                            onSelectScene = viewModel::selectLiveScene,
                            onToggleMicMute = viewModel::toggleLiveMicMute,
                            onSetMicGain = viewModel::setLiveMicGain,
                            onUpdateLowerThird = viewModel::updateLiveLowerThird,
                            onToggleTarget = viewModel::toggleSimulcastTarget,
                            onUpsertTarget = viewModel::upsertRtmpTarget,
                            onRemoveTarget = viewModel::removeRtmpTarget,
                            onAddImageLayer = viewModel::addLiveImageLayer,
                            onAddVideoLayer = viewModel::addLiveVideoLayer,
                            onAddHlsLayer = viewModel::addLiveHlsLayer,
                            onSelectLayer = viewModel::selectLiveLayer,
                            onToggleLayerVisibility = viewModel::toggleLiveLayerVisibility,
                            onMoveLayerOrder = viewModel::moveLiveLayerOrder,
                            onUpdateLayer = viewModel::updateLiveLayer,
                            onRemoveLayer = viewModel::removeLiveLayer,
                            onUpdateWatermark = viewModel::updateLiveWatermark,
                            onPickWatermarkLogo = viewModel::setLiveWatermarkLogoUri,
                            onClearWatermarkLogo = viewModel::clearLiveWatermarkLogo,
                            themeMode = prefs.themeMode,
                            onSelectThemeMode = viewModel::setThemeMode,
                            youtubeState = youtubeState,
                            onYouTubeTokenReceived = viewModel::onYouTubeAccessTokenReceived,
                            onYouTubeAuthError = viewModel::setYouTubeError,
                            onRefreshYouTube = viewModel::refreshYouTubeData,
                            onDisconnectYouTube = viewModel::disconnectYouTubeAccount,
                            onApplyYouTubeStreamKey = viewModel::applyYouTubeStreamKeyToRtmp,
                            onCreateYouTubeBroadcast = viewModel::createYouTubeBroadcast,
                            onUpdateNewsTicker = viewModel::updateLiveNewsTicker,
                            onToggleNewsSource = viewModel::toggleLiveNewsSource,
                            onRefreshLiveNews = viewModel::refreshLiveNewsHeadlines,
                            onAddCustomNewsSource = viewModel::addCustomNewsSource,
                            onRemoveCustomNewsSource = viewModel::removeCustomNewsSource,
                            onPinBreakingHeadline = viewModel::pinBreakingNewsHeadline,
                            onPrepareSfxPreview = viewModel::prepareSfxPreviewUri,
                            onClearNotices = viewModel::clearLiveNotices,
                            isScreenRecording = screenRecorderState.isRecording,
                            onOpenScreenRecorder = {
                                viewModel.refreshScreenRecordings()
                                showScreenRecorderSheet = true
                            }
                        )
                    }

                    composable(ROUTE_PRISM) {
                        PrismConsoleScreen(
                            prismState = prismState,
                            prismProfiles = prismProfiles,
                            discoveredHosts = discoveredHosts,
                            isScanningLan = isScanningLan,
                            streamDeckButtons = streamDeckButtons,
                            activeProject = activeProject,
                            defaultHost = prefs.lastPrismHost,
                            defaultPort = prefs.lastPrismPort,
                            isBridgeServerRunning = isBridgeServerRunning,
                            bridgeVideoUrl = viewModel.prismBridgeServer.videoStreamUrl,
                            bridgeOverlayUrl = viewModel.prismBridgeServer.overlayWebUrl,
                            bridgeClipUrl = viewModel.prismBridgeServer.exportedClipUrl,
                            bridgeClients = bridgeClients,
                            onScanLan = viewModel::scanLanForPrism,
                            onConnect = viewModel::connectPrism,
                            onDisconnect = viewModel::disconnectPrism,
                            onEnableSandbox = viewModel::enablePrismSandbox,
                            onToggleSimulcastTarget = viewModel::toggleSimulcastTarget,
                            onUpsertRtmpTarget = viewModel::upsertRtmpTarget,
                            onRemoveRtmpTarget = viewModel::removeRtmpTarget,
                            onSyncRtmpTargets = viewModel::syncRtmpTargetsToPrism,
                            onToggleBeautyFilter = viewModel::togglePrismBeautyFilter,
                            onToggleChromaKey = viewModel::togglePrismChromaKey,
                            onUpdateChromaKey = viewModel::updatePrismChromaKey,
                            onSelectChromaKeySource = viewModel::setPrismChromaKeySource,
                            onApplyChromaKeyToScene = viewModel::applyPrismChromaKeyToScene,
                            onSelectProgramScene = viewModel::setPrismProgramScene,
                            onSelectPreviewScene = viewModel::setPrismPreviewScene,
                            onTriggerTransition = viewModel::triggerPrismTransition,
                            onSelectTransition = viewModel::setPrismTransition,
                            onSetTransitionDuration = viewModel::setPrismTransitionDuration,
                            onToggleReplayBuffer = viewModel::togglePrismReplayBuffer,
                            onSaveReplayBuffer = viewModel::savePrismReplayBuffer,
                            onToggleStudioMode = viewModel::togglePrismStudioMode,
                            onToggleSceneItem = viewModel::togglePrismSceneItem,
                            onToggleInputMute = viewModel::togglePrismInputMute,
                            onSetInputVolume = viewModel::setPrismInputVolume,
                            onToggleStream = viewModel::togglePrismStream,
                            onToggleRecord = viewModel::togglePrismRecord,
                            onExecuteStreamDeck = viewModel::executeStreamDeckAction,
                            onPushTextToPrism = { source, text ->
                                viewModel.pushOverlayToPrism(
                                    TextOverlayItem(id = "live_push", text = text),
                                    sourceName = source
                                )
                            },
                            onPushActiveClipToPrism = { source ->
                                viewModel.pushActiveClipToPrism(source)
                            },
                            onStartBridgeServer = viewModel::startBridgeServer,
                            onStopBridgeServer = viewModel::stopBridgeServer,
                            onCameraFrameJpeg = viewModel::onCameraJpegFrame,
                            onPushMobileCamToPrism = { viewModel.pushMobileCamToPrism() }
                        )
                    }
                }
            }
        }
    }
    }
}
