package com.example.ui.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.compose.ui.text.font.FontFamily
import com.example.data.local.NewsTickerPrefsStore
import com.example.data.local.RtmpTargetsStore
import com.example.data.local.ScreenRecorderPrefsStore
import com.example.data.local.ShotCastDatabase
import com.example.data.local.StudioPreferences
import com.example.data.local.UserPrefsStore
import com.example.data.local.WatermarkPrefsStore
import com.example.data.local.YouTubeAccountStore
import com.example.data.remote.LiveNewsRssFetcher
import com.example.data.remote.YouTubeApiClient
import com.example.data.repository.StudioRepository
import com.example.live.DirectRtmpStreamEngine
import com.example.media.CustomFontManager
import com.example.media.SoundEffectsSynthesizer
import com.example.media.VideoExportEngine
import com.example.model.AspectRatioOption
import com.example.model.BgmAudioTrack
import com.example.model.BuiltInBgmPreset
import com.example.model.BuiltInNewsSources
import com.example.model.BuiltInSfxPreset
import com.example.model.LiveNewsTickerSettings
import com.example.model.NewsSourcePreset
import com.example.model.CanvasBackgroundStyle
import com.example.model.ChromaKeySettings
import com.example.model.ClipTransitionType
import com.example.model.CustomFontItem
import com.example.model.EditorTemplatePreset
import com.example.model.EditorToolTab
import com.example.model.ExportUiState
import com.example.model.LiveLayerMode
import com.example.model.LiveLayerType
import com.example.model.LiveMediaLayer
import com.example.model.LiveStreamQuality
import com.example.model.LiveStreamScene
import com.example.model.LiveWatermarkSettings
import com.example.model.NativeLiveState
import com.example.model.WatermarkType
import com.example.model.PipOverlayClip
import com.example.model.PipPosition
import com.example.model.PrismDiscoveredHost
import com.example.model.PrismLiveState
import com.example.model.PrismProfile
import com.example.model.PrismSimulcastTarget
import com.example.model.ScreenRecordSettings
import com.example.model.ScreenRecorderState
import com.example.model.SoundEffectItem
import com.example.model.StreamDeckActionType
import com.example.model.StreamDeckButton
import com.example.model.TextInOutAnimation
import com.example.model.TextLoopAnimation
import com.example.model.TextOverlayItem
import com.example.model.TimelineClip
import com.example.model.VideoFilterPreset
import com.example.model.VideoProject
import com.example.model.YouTubeAccountState
import com.example.model.YouTubeLiveStreamKey
import com.example.recorder.ScreenRecorderBus
import com.example.recorder.ScreenRecorderStorage
import com.example.ui.theme.StudioThemeMode
import com.example.prism.PrismBridgeServer
import com.example.prism.PrismLanScanner
import com.example.prism.PrismLiveClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

class StudioViewModel(application: Application) : AndroidViewModel(application) {

    private val context = application.applicationContext
    private val db = ShotCastDatabase.getInstance(context)
    private val repository = StudioRepository(db.shotCastDao())
    private val prefsStore = UserPrefsStore(context)
    private val rtmpTargetsStore = RtmpTargetsStore(context)
    private val watermarkStore = WatermarkPrefsStore(context)
    private val newsTickerStore = NewsTickerPrefsStore(context)
    private val screenRecorderPrefs = ScreenRecorderPrefsStore(context)
    private val newsRssFetcher = LiveNewsRssFetcher()
    private val youtubeStore = YouTubeAccountStore(context)
    private val youtubeApi = YouTubeApiClient()
    private var youtubeAccessToken: String? = null
    private val prismClient = PrismLiveClient()
    private val exportEngine = VideoExportEngine(context)
    private val liveEngine = DirectRtmpStreamEngine(context)
    private val fontManager = CustomFontManager(context)
    val prismBridgeServer = PrismBridgeServer(port = 8080)

    private val _availableFonts = MutableStateFlow(fontManager.loadAllFonts())
    val availableFonts: StateFlow<List<CustomFontItem>> = _availableFonts.asStateFlow()

    val projects: StateFlow<List<VideoProject>> = repository.projects
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val prismProfiles: StateFlow<List<PrismProfile>> = repository.prismProfiles
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val preferences: StateFlow<StudioPreferences> = prefsStore.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StudioPreferences())

    val prismState: StateFlow<PrismLiveState> = prismClient.state
    val exportState: StateFlow<ExportUiState> = exportEngine.exportState
    val nativeLiveState: StateFlow<NativeLiveState> = liveEngine.state
    val screenRecorderState: StateFlow<ScreenRecorderState> = ScreenRecorderBus.state

    private val _youtubeState = MutableStateFlow(
        youtubeStore.loadChannel()?.let { saved ->
            YouTubeAccountState(isLinked = true, channel = saved)
        } ?: YouTubeAccountState()
    )
    val youtubeState: StateFlow<YouTubeAccountState> = _youtubeState.asStateFlow()

    val isBridgeServerRunning: StateFlow<Boolean> = prismBridgeServer.isRunning
    val bridgeClients: StateFlow<Int> = prismBridgeServer.connectedClients

    private val _activeProject = MutableStateFlow(createDefaultEmptyProject())
    val activeProject: StateFlow<VideoProject> = _activeProject.asStateFlow()

    private val _selectedClipId = MutableStateFlow<String?>(null)
    val selectedClipId: StateFlow<String?> = _selectedClipId.asStateFlow()

    private val _selectedOverlayId = MutableStateFlow<String?>(null)
    val selectedOverlayId: StateFlow<String?> = _selectedOverlayId.asStateFlow()

    private val _activeToolTab = MutableStateFlow(EditorToolTab.CANVAS)
    val activeToolTab: StateFlow<EditorToolTab> = _activeToolTab.asStateFlow()

    private val _playheadMs = MutableStateFlow(0L)
    val playheadMs: StateFlow<Long> = _playheadMs.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _uiMessage = MutableStateFlow<String?>(null)
    val uiMessage: StateFlow<String?> = _uiMessage.asStateFlow()

    private val undoStack = ArrayDeque<VideoProject>()
    private val redoStack = ArrayDeque<VideoProject>()
    private val _canUndo = MutableStateFlow(false)
    val canUndo: StateFlow<Boolean> = _canUndo.asStateFlow()
    private val _canRedo = MutableStateFlow(false)
    val canRedo: StateFlow<Boolean> = _canRedo.asStateFlow()

    private val _discoveredHosts = MutableStateFlow<List<PrismDiscoveredHost>>(emptyList())
    val discoveredHosts: StateFlow<List<PrismDiscoveredHost>> = _discoveredHosts.asStateFlow()
    private val _isScanningLan = MutableStateFlow(false)
    val isScanningLan: StateFlow<Boolean> = _isScanningLan.asStateFlow()

    private val _streamDeckButtons = MutableStateFlow(defaultStreamDeckButtons())
    val streamDeckButtons: StateFlow<List<StreamDeckButton>> = _streamDeckButtons.asStateFlow()

    private val _isMergingClips = MutableStateFlow(false)
    val isMergingClips: StateFlow<Boolean> = _isMergingClips.asStateFlow()

    init {
        prismClient.loadSimulcastTargets(rtmpTargetsStore.loadTargets())
        liveEngine.updateWatermark(watermarkStore.load())
        liveEngine.updateNewsTicker(newsTickerStore.load())
        val savedRecorderSettings = screenRecorderPrefs.load()
        ScreenRecorderBus.update { it.copy(settings = savedRecorderSettings) }
        refreshScreenRecordings()
        viewModelScope.launch {
            repository.projects.collect { saved ->
                if (_activeProject.value.id == 0L && _activeProject.value.clips.isEmpty() && saved.isNotEmpty()) {
                    val first = saved.first()
                    _activeProject.value = first
                    _selectedClipId.value = first.clips.firstOrNull()?.id
                    _selectedOverlayId.value = first.overlays.firstOrNull()?.id
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        prismBridgeServer.stop()
        liveEngine.release()
    }

    fun clearMessage() {
        _uiMessage.value = null
    }

    fun openProject(project: VideoProject) {
        undoStack.clear()
        redoStack.clear()
        syncHistoryFlags()
        _activeProject.value = project
        _selectedClipId.value = project.clips.firstOrNull()?.id
        _selectedOverlayId.value = project.overlays.firstOrNull()?.id
        _playheadMs.value = 0L
        _isPlaying.value = false
    }

    fun createAndOpenDemoProject(onReady: (Long) -> Unit) {
        viewModelScope.launch {
            val demoProject = VideoProject(
                title = "بث + مونتاج: PRISM Live",
                aspectRatio = AspectRatioOption.RATIO_16_9,
                filterPreset = VideoFilterPreset.PRISM_NEON,
                backgroundStyle = CanvasBackgroundStyle.PRISM_CYAN,
                clips = listOf(
                    TimelineClip(
                        id = UUID.randomUUID().toString(),
                        title = "مقدمة الساحة (Gaming)",
                        uriString = "drawable://img_sample_gaming",
                        isImage = true,
                        drawableResName = "img_sample_gaming",
                        originalDurationMs = 5_000L,
                        trimStartMs = 0L,
                        trimEndMs = 5_000L,
                        transitionId = ClipTransitionType.CROSS_DISSOLVE.id
                    ),
                    TimelineClip(
                        id = UUID.randomUUID().toString(),
                        title = "لقطة الاستوديو (Vlog)",
                        uriString = "drawable://img_sample_vlog",
                        isImage = true,
                        drawableResName = "img_sample_vlog",
                        originalDurationMs = 5_000L,
                        trimStartMs = 0L,
                        trimEndMs = 5_000L
                    )
                ),
                overlays = listOf(
                    TextOverlayItem(
                        id = UUID.randomUUID().toString(),
                        text = "🔴 بث PRISM مباشر | جولة البطولة",
                        styleId = "live_badge",
                        isSticker = true,
                        animated = true,
                        colorHex = 0xFFFFFFFF,
                        bgColorHex = 0xE6FF3B6B,
                        startMs = 0L,
                        endMs = 5_000L,
                        yPositionFraction = 0.80f,
                        inAnimationId = TextInOutAnimation.LETTER_POP.id,
                        outAnimationId = TextInOutAnimation.FADE.id,
                        loopAnimationId = TextLoopAnimation.PULSE.id
                    )
                ),
                linkedPrismScene = "InShot Reel Showcase"
            )
            val savedId = repository.saveProject(demoProject)
            val persisted = demoProject.copy(id = savedId)
            openProject(persisted)
            onReady(savedId)
        }
    }

    fun createProjectFromUris(uris: List<Uri>, title: String, onReady: (Long) -> Unit) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val clips = withContext(Dispatchers.IO) {
                uris.map { uri -> inspectUriToClip(uri) }
            }
            val newProject = VideoProject(
                title = title.ifBlank { "مشروع مونتاج ${System.currentTimeMillis() % 1000}" },
                aspectRatio = if (clips.size == 1 && !clips.first().isImage) AspectRatioOption.RATIO_16_9 else AspectRatioOption.RATIO_9_16,
                clips = clips
            )
            val id = repository.saveProject(newProject)
            openProject(newProject.copy(id = id))
            onReady(id)
        }
    }

    fun appendMediaUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val newClips = withContext(Dispatchers.IO) {
                uris.map { inspectUriToClip(it) }
            }
            updateAndSaveProject { project ->
                project.copy(clips = project.clips + newClips)
            }
            if (_selectedClipId.value == null) {
                _selectedClipId.value = newClips.firstOrNull()?.id
            }
            _uiMessage.value = "تمت إضافة ${newClips.size} مقطع إلى الخط الزمني"
        }
    }

    fun deleteProject(id: Long) {
        viewModelScope.launch {
            repository.deleteProject(id)
            if (_activeProject.value.id == id) {
                _activeProject.value = createDefaultEmptyProject()
                _selectedClipId.value = null
            }
        }
    }

    fun renameActiveProject(newTitle: String) {
        if (newTitle.isBlank()) return
        updateAndSaveProject { it.copy(title = newTitle.trim()) }
    }

    fun undo() {
        val prev = undoStack.removeLastOrNull() ?: return
        redoStack.addLast(_activeProject.value)
        _activeProject.value = prev
        if (prev.clips.none { it.id == _selectedClipId.value }) {
            _selectedClipId.value = prev.clips.firstOrNull()?.id
        }
        syncHistoryFlags()
        viewModelScope.launch { repository.saveProject(prev) }
    }

    fun redo() {
        val next = redoStack.removeLastOrNull() ?: return
        undoStack.addLast(_activeProject.value)
        _activeProject.value = next
        if (next.clips.none { it.id == _selectedClipId.value }) {
            _selectedClipId.value = next.clips.firstOrNull()?.id
        }
        syncHistoryFlags()
        viewModelScope.launch { repository.saveProject(next) }
    }

    fun selectToolTab(tab: EditorToolTab) {
        _activeToolTab.value = tab
    }

    fun selectClip(clipId: String) {
        _selectedClipId.value = clipId
    }

    fun setPlayheadMs(ms: Long) {
        val maxMs = _activeProject.value.totalDurationMs.coerceAtLeast(1L)
        _playheadMs.value = ms.coerceIn(0L, maxMs)
    }

    fun setPlaying(playing: Boolean) {
        _isPlaying.value = playing
    }

    fun setAspectRatio(ratio: AspectRatioOption) {
        updateAndSaveProject { it.copy(aspectRatio = ratio) }
    }

    fun setFilterPreset(preset: VideoFilterPreset) {
        updateAndSaveProject { it.copy(filterPreset = preset) }
    }

    fun setBackgroundStyle(style: CanvasBackgroundStyle) {
        updateAndSaveProject { it.copy(backgroundStyle = style) }
    }

    fun setMusicVolume(volume: Float) {
        updateAndSaveProject { it.copy(musicVolume = volume.coerceIn(0f, 1f)) }
    }

    fun toggleMasterMute() {
        updateAndSaveProject { it.copy(masterMute = !it.masterMute) }
    }

    fun toggleProjectChromaKey() {
        val current = _activeProject.value.chromaKey
        updateProjectChromaKey(current.copy(enabled = !current.enabled))
    }

    fun updateProjectChromaKey(settings: ChromaKeySettings) {
        updateAndSaveProject(recordUndo = false) { it.copy(chromaKey = settings) }
    }

    fun sendEditorChromaKeyToPrism() {
        val settings = _activeProject.value.chromaKey.copy(enabled = true)
        prismClient.updatePrismChromaKey(settings)
        prismBridgeServer.updateLiveChromaKey(settings)
        _uiMessage.value = "تم إرسال إعدادات الكروما إلى مشهد PRISM Live"
    }

    fun captureUndoSnapshot() {
        undoStack.addLast(_activeProject.value)
        if (undoStack.size > 25) undoStack.removeFirst()
        redoStack.clear()
        syncHistoryFlags()
    }

    fun updateSelectedClipTrim(startMs: Long, endMs: Long) {
        val selectedId = _selectedClipId.value ?: return
        trimClipById(selectedId, startMs, endMs)
    }

    fun trimClipById(clipId: String, startMs: Long, endMs: Long) {
        updateAndSaveProject(recordUndo = false) { project ->
            project.copy(
                clips = project.clips.map { clip ->
                    if (clip.id == clipId) {
                        val safeStart = startMs.coerceIn(0L, (clip.originalDurationMs - 500L).coerceAtLeast(0L))
                        val safeEnd = endMs.coerceIn(safeStart + 500L, clip.originalDurationMs.coerceAtLeast(safeStart + 500L))
                        clip.copy(trimStartMs = safeStart, trimEndMs = safeEnd)
                    } else clip
                }
            )
        }
    }

    fun setSelectedClipSpeed(speed: Float) {
        val selectedId = _selectedClipId.value ?: return
        updateAndSaveProject { project ->
            project.copy(
                clips = project.clips.map { clip ->
                    if (clip.id == selectedId) clip.copy(speed = speed.coerceIn(0.5f, 2.5f)) else clip
                }
            )
        }
    }

    fun setSelectedClipTransition(transition: ClipTransitionType) {
        val selectedId = _selectedClipId.value ?: return
        setClipTransition(selectedId, transition)
    }

    fun setClipTransition(clipId: String, transition: ClipTransitionType) {
        updateAndSaveProject { project ->
            project.copy(
                clips = project.clips.map { clip ->
                    if (clip.id == clipId) clip.copy(transitionId = transition.id) else clip
                }
            )
        }
    }

    fun setClipTransitionDuration(clipId: String, durationMs: Long) {
        val safeDur = durationMs.coerceIn(200L, 1500L)
        updateAndSaveProject(recordUndo = false) { project ->
            project.copy(
                clips = project.clips.map { clip ->
                    if (clip.id == clipId) clip.copy(transitionDurationMs = safeDur) else clip
                }
            )
        }
    }

    fun applyTransitionToAllClips(transition: ClipTransitionType, durationMs: Long) {
        val safeDur = durationMs.coerceIn(200L, 1500L)
        updateAndSaveProject { project ->
            project.copy(
                clips = project.clips.mapIndexed { idx, clip ->
                    if (idx < project.clips.lastIndex || project.clips.size == 1) {
                        clip.copy(transitionId = transition.id, transitionDurationMs = safeDur)
                    } else clip
                }
            )
        }
        _uiMessage.value = "تم تطبيق انتقال '${transition.labelAr}' على جميع المقاطع"
    }

    fun jumpToPreviewTransition(clipId: String) {
        val clips = _activeProject.value.clips
        var acc = 0L
        for (clip in clips) {
            val dur = clip.effectiveDurationMs
            if (clip.id == clipId) {
                val clipEnd = acc + dur
                val startPreview = (clipEnd - clip.transitionDurationMs - 300L).coerceAtLeast(acc)
                _selectedClipId.value = clipId
                _playheadMs.value = startPreview
                _isPlaying.value = true
                return
            }
            acc += dur
        }
    }

    fun moveSelectedClip(direction: Int) {
        val selectedId = _selectedClipId.value ?: return
        val current = _activeProject.value.clips
        val idx = current.indexOfFirst { it.id == selectedId }
        if (idx < 0) return
        val targetIdx = (idx + direction).coerceIn(0, current.lastIndex)
        if (targetIdx == idx) return

        val reordered = current.toMutableList()
        val moved = reordered.removeAt(idx)
        reordered.add(targetIdx, moved)
        updateAndSaveProject { it.copy(clips = reordered) }
    }

    fun rotateSelectedClip() {
        val selectedId = _selectedClipId.value ?: return
        updateAndSaveProject { project ->
            project.copy(
                clips = project.clips.map { clip ->
                    if (clip.id == selectedId) {
                        clip.copy(rotationDegrees = (clip.rotationDegrees + 90f) % 360f)
                    } else clip
                }
            )
        }
    }

    fun cycleClipTransition(clipId: String) {
        val all = ClipTransitionType.entries
        updateAndSaveProject { project ->
            project.copy(
                clips = project.clips.map { clip ->
                    if (clip.id == clipId) {
                        val curIdx = all.indexOfFirst { it.id == clip.transitionId }.coerceAtLeast(0)
                        val next = all[(curIdx + 1) % all.size]
                        clip.copy(transitionId = next.id)
                    } else clip
                }
            )
        }
    }

    fun duplicateSelectedClip() {
        val selectedId = _selectedClipId.value ?: return
        val current = _activeProject.value.clips
        val idx = current.indexOfFirst { it.id == selectedId }
        if (idx < 0) return
        val copy = current[idx].copy(
            id = UUID.randomUUID().toString(),
            title = "${current[idx].title} (نسخة)"
        )
        val updated = current.toMutableList().apply { add(idx + 1, copy) }
        updateAndSaveProject { it.copy(clips = updated) }
        _selectedClipId.value = copy.id
        _uiMessage.value = "تم تكرار المقطع على الخط الزمني"
    }

    fun mergeSelectedWithNext() {
        if (_isMergingClips.value) return
        val project = _activeProject.value
        val clips = project.clips
        if (clips.size < 2) {
            _uiMessage.value = "أضف مقطعين على الأقل للدمج"
            return
        }
        val selectedId = _selectedClipId.value ?: clips.first().id
        val idx = clips.indexOfFirst { it.id == selectedId }.let {
            if (it >= 0 && it < clips.lastIndex) it else (clips.lastIndex - 1).coerceAtLeast(0)
        }
        val first = clips[idx]
        val second = clips[idx + 1]

        // Fast lossless heal when adjacent clips are contiguous splits of the same clip
        val isContiguousSplit = !first.isImage && !second.isImage &&
            first.uriString == second.uriString &&
            first.speed == second.speed &&
            first.rotationDegrees == second.rotationDegrees &&
            kotlin.math.abs(second.trimStartMs - first.trimEndMs) <= 300L

        if (isContiguousSplit) {
            val healed = first.copy(
                title = first.title.removeSuffix(" (2)"),
                trimEndMs = second.trimEndMs.coerceAtLeast(first.trimStartMs + 500L),
                transitionId = second.transitionId
            )
            val updated = clips.toMutableList().apply {
                set(idx, healed)
                removeAt(idx + 1)
            }
            updateAndSaveProject { it.copy(clips = updated) }
            _selectedClipId.value = healed.id
            _uiMessage.value = "تم دمج المقطعين المتجاورين بسلاسة"
            return
        }

        _isMergingClips.value = true
        _uiMessage.value = "جاري دمج '${first.title}' و '${second.title}'..."
        exportEngine.mergeTwoClips(first, second, project) { result ->
            viewModelScope.launch {
                result.onSuccess { mergedFile ->
                    val uri = Uri.fromFile(mergedFile)
                    val mergedDuration = withContext(Dispatchers.IO) {
                        queryDurationMs(uri, first.effectiveDurationMs + second.effectiveDurationMs)
                    }
                    val mergedClip = TimelineClip(
                        id = UUID.randomUUID().toString(),
                        title = "مدمج: ${first.title.take(12)} + ${second.title.take(12)}",
                        uriString = uri.toString(),
                        isImage = false,
                        drawableResName = null,
                        originalDurationMs = mergedDuration,
                        trimStartMs = 0L,
                        trimEndMs = mergedDuration,
                        transitionId = second.transitionId
                    )
                    val latestClips = _activeProject.value.clips
                    val i1 = latestClips.indexOfFirst { it.id == first.id }
                    val i2 = latestClips.indexOfFirst { it.id == second.id }
                    if (i1 >= 0 && i2 == i1 + 1) {
                        val updated = latestClips.toMutableList().apply {
                            set(i1, mergedClip)
                            removeAt(i2)
                        }
                        updateAndSaveProject { it.copy(clips = updated) }
                        _selectedClipId.value = mergedClip.id
                        _uiMessage.value = "تم دمج المقطعين في مقطع فيديو واحد بنجاح"
                    }
                }.onFailure { err ->
                    _uiMessage.value = err.localizedMessage ?: "تعذر دمج المقطعين عبر Media3"
                }
                _isMergingClips.value = false
            }
        }
    }

    fun splitSelectedClipAtPlayhead() {
        val project = _activeProject.value
        if (project.clips.isEmpty()) return

        // Prefer whichever clip currently spans the playhead needle
        var acc = 0L
        var playheadClipIdx = -1
        for (i in project.clips.indices) {
            val dur = project.clips[i].effectiveDurationMs
            if (_playheadMs.value in acc..(acc + dur)) {
                playheadClipIdx = i
                break
            }
            acc += dur
        }
        val selectedIdx = project.clips.indexOfFirst { it.id == _selectedClipId.value }
        val index = if (playheadClipIdx >= 0) playheadClipIdx else selectedIdx
        if (index < 0) return

        var offset = 0L
        for (i in 0 until index) {
            offset += project.clips[i].effectiveDurationMs
        }
        val target = project.clips[index]
        val localPlayhead = ((_playheadMs.value - offset) * target.speed).toLong()
        val splitPoint = target.trimStartMs + localPlayhead

        val finalSplit = if (splitPoint > target.trimStartMs + 400L && splitPoint < target.trimEndMs - 400L) {
            splitPoint
        } else {
            (target.trimStartMs + target.trimEndMs) / 2L
        }

        if (finalSplit <= target.trimStartMs + 300L || finalSplit >= target.trimEndMs - 300L) {
            _uiMessage.value = "المقطع قصير جداً للتجزئة"
            return
        }

        val firstHalf = target.copy(trimEndMs = finalSplit)
        val secondHalf = target.copy(
            id = UUID.randomUUID().toString(),
            title = "${target.title} (2)",
            trimStartMs = finalSplit
        )
        val updatedClips = project.clips.toMutableList().apply {
            set(index, firstHalf)
            add(index + 1, secondHalf)
        }
        updateAndSaveProject { it.copy(clips = updatedClips) }
        _selectedClipId.value = secondHalf.id
        _uiMessage.value = "تمت تجزئة المقطع عند مؤشر التشغيل"
    }

    fun deleteSelectedClip() {
        val selectedId = _selectedClipId.value ?: return
        val current = _activeProject.value.clips
        if (current.isEmpty()) return
        val remaining = current.filterNot { it.id == selectedId }
        updateAndSaveProject { it.copy(clips = remaining) }
        _selectedClipId.value = remaining.firstOrNull()?.id
    }

    fun addTextOverlay(text: String, styleId: String, isSticker: Boolean = false, animated: Boolean = false) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val total = _activeProject.value.totalDurationMs.coerceAtLeast(5_000L)
        val start = _playheadMs.value.coerceIn(0L, (total - 1000L).coerceAtLeast(0L))
        val end = (start + 5_000L).coerceAtMost(total)
        val (bgHex, fgHex) = when (styleId) {
            "live_badge" -> 0xE6FF3B6B to 0xFFFFFFFF
            "neon_title" -> 0xDD003B4D to 0xFF00E5FF
            "minimal" -> 0x990B0E17 to 0xFFF3F6FC
            "sticker_amber" -> 0xE6FFB020 to 0xFF0B0E17
            else -> 0xDD1C2336 to 0xFFFFB020
        }
        val overlay = TextOverlayItem(
            id = UUID.randomUUID().toString(),
            text = clean,
            styleId = styleId,
            isSticker = isSticker,
            animated = animated,
            colorHex = fgHex,
            bgColorHex = bgHex,
            startMs = start,
            endMs = end,
            inAnimationId = if (isSticker) TextInOutAnimation.LETTER_POP.id else TextInOutAnimation.FADE.id,
            outAnimationId = TextInOutAnimation.FADE.id,
            loopAnimationId = if (animated) TextLoopAnimation.PULSE.id else TextLoopAnimation.NONE.id
        )
        updateAndSaveProject { it.copy(overlays = it.overlays + overlay) }
        _selectedOverlayId.value = overlay.id
        _uiMessage.value = if (isSticker) "تمت إضافة الملصق المتحرك" else "تمت إضافة النص — اختر حركته الآن"
    }

    fun applyEditorTemplate(preset: EditorTemplatePreset, applyFullLook: Boolean) {
        val total = _activeProject.value.totalDurationMs.coerceAtLeast(5_000L)
        val start = _playheadMs.value.coerceIn(0L, (total - 1000L).coerceAtLeast(0L))
        val end = (start + 5_000L).coerceAtMost(total)
        val existing = _activeProject.value.overlays.find {
            it.id == _selectedOverlayId.value && it.templateId != null
        } ?: _activeProject.value.overlays.lastOrNull { it.templateId != null }

        val newOverlay = TextOverlayItem(
            id = existing?.id ?: UUID.randomUUID().toString(),
            text = if (existing != null && existing.templateId == preset.id && existing.text.isNotBlank()) {
                existing.text
            } else {
                preset.defaultMainText
            },
            styleId = "broadcast_template",
            isSticker = false,
            animated = false,
            colorHex = preset.primaryFgHex,
            bgColorHex = preset.primaryBgHex,
            startMs = existing?.startMs ?: start,
            endMs = existing?.endMs ?: end,
            yPositionFraction = 0.80f,
            inAnimationId = TextInOutAnimation.SLIDE_RIGHT.id,
            outAnimationId = TextInOutAnimation.FADE.id,
            loopAnimationId = TextLoopAnimation.NONE.id,
            animInDurationMs = 1100L,
            animOutDurationMs = 450L,
            fontFamilyId = preset.fontFamilyId,
            templateId = preset.id,
            secondaryText = if (existing != null && existing.templateId == preset.id && existing.secondaryText.isNotBlank()) {
                existing.secondaryText
            } else {
                preset.defaultSecondaryText
            },
            metaText = if (existing != null && existing.templateId == preset.id && existing.metaText.isNotBlank()) {
                existing.metaText
            } else {
                preset.defaultMetaText
            },
            accentColorHex = preset.accentStartHex,
            accentSecondaryHex = preset.accentEndHex
        )

        updateAndSaveProject { project ->
            val updatedOverlays = if (existing != null) {
                project.overlays.map { if (it.id == existing.id) newOverlay else it }
            } else {
                project.overlays + newOverlay
            }
            if (applyFullLook) {
                project.copy(
                    overlays = updatedOverlays,
                    aspectRatio = preset.aspectRatio,
                    filterPreset = preset.filterPreset,
                    backgroundStyle = preset.backgroundStyle,
                    clips = project.clips.mapIndexed { idx, clip ->
                        if (idx < project.clips.lastIndex || project.clips.size == 1) {
                            clip.copy(transitionId = preset.transitionType.id)
                        } else clip
                    }
                )
            } else {
                project.copy(overlays = updatedOverlays)
            }
        }
        _selectedOverlayId.value = newOverlay.id
        _uiMessage.value = if (applyFullLook) {
            "تم تطبيق قالب '${preset.titleAr}' مع الفلتر والانتقال"
        } else {
            "تم تطبيق قالب '${preset.titleAr}' — يمكنك تعديل النص والوقت"
        }
    }

    fun selectOverlay(overlayId: String?) {
        _selectedOverlayId.value = overlayId
    }

    fun updateTextOverlay(updated: TextOverlayItem) {
        updateAndSaveProject(recordUndo = false) { project ->
            project.copy(
                overlays = project.overlays.map { if (it.id == updated.id) updated else it }
            )
        }
    }

    fun removeTextOverlay(overlayId: String) {
        val remaining = _activeProject.value.overlays.filterNot { it.id == overlayId }
        updateAndSaveProject { it.copy(overlays = remaining) }
        if (_selectedOverlayId.value == overlayId) {
            _selectedOverlayId.value = remaining.firstOrNull()?.id
        }
    }

    fun importCustomFont(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                fontManager.importFontFromUri(uri)
            }
            result.onSuccess { imported ->
                _availableFonts.value = fontManager.loadAllFonts()
                val targetId = _selectedOverlayId.value ?: _activeProject.value.overlays.firstOrNull()?.id
                if (targetId != null) {
                    updateAndSaveProject(recordUndo = false) { project ->
                        project.copy(
                            overlays = project.overlays.map { item ->
                                if (item.id == targetId) item.copy(fontFamilyId = imported.id) else item
                            }
                        )
                    }
                }
                _uiMessage.value = "تم استيراد الخط: ${imported.displayName}"
            }.onFailure { err ->
                _uiMessage.value = err.localizedMessage ?: "تعذر استيراد ملف الخط"
            }
        }
    }

    fun deleteCustomFont(fontId: String) {
        viewModelScope.launch {
            val updatedList = withContext(Dispatchers.IO) { fontManager.deleteFont(fontId) }
            _availableFonts.value = updatedList
            updateAndSaveProject(recordUndo = false) { project ->
                project.copy(
                    overlays = project.overlays.map { item ->
                        if (item.fontFamilyId == fontId) item.copy(fontFamilyId = CustomFontManager.ID_CAIRO)
                        else item
                    }
                )
            }
            _uiMessage.value = "تم حذف الخط المستورد"
        }
    }

    fun resolveFontFamily(fontId: String?): FontFamily {
        return fontManager.resolveFontFamily(fontId, _availableFonts.value)
    }

    fun setPipFromUri(uri: Uri) {
        viewModelScope.launch {
            val inspected = withContext(Dispatchers.IO) { inspectUriToClip(uri) }
            val pip = PipOverlayClip(
                uriString = uri.toString(),
                title = inspected.title,
                isImage = inspected.isImage,
                positionId = PipPosition.TOP_END.id,
                scaleFraction = 0.30f,
                isCircular = false,
                startMs = 0L,
                durationMs = inspected.originalDurationMs
            )
            updateAndSaveProject { it.copy(pipOverlay = pip) }
            _uiMessage.value = "تمت إضافة طبقة PIP (${inspected.title})"
        }
    }

    fun updatePipSettings(position: PipPosition? = null, scale: Float? = null, isCircular: Boolean? = null) {
        val current = _activeProject.value.pipOverlay ?: return
        updateAndSaveProject(recordUndo = false) {
            it.copy(
                pipOverlay = current.copy(
                    positionId = position?.id ?: current.positionId,
                    scaleFraction = scale?.coerceIn(0.20f, 0.48f) ?: current.scaleFraction,
                    isCircular = isCircular ?: current.isCircular
                )
            )
        }
    }

    fun removePipOverlay() {
        updateAndSaveProject { it.copy(pipOverlay = null) }
    }

    fun setBgmFromUri(uri: Uri) {
        viewModelScope.launch {
            val info = withContext(Dispatchers.IO) { inspectAudioUri(uri) }
            updateAndSaveProject { it.copy(bgmTrack = info) }
            _uiMessage.value = "تمت إضافة موسيقى الخلفية: ${info.title}"
        }
    }

    fun setBuiltInBgm(preset: BuiltInBgmPreset) {
        viewModelScope.launch {
            val uri = withContext(Dispatchers.IO) {
                SoundEffectsSynthesizer.getOrCreateBgmUri(context, preset)
            }
            val track = BgmAudioTrack(
                uriString = uri.toString(),
                title = preset.labelAr,
                originalDurationMs = preset.durationMs,
                trimStartMs = 0L,
                trimEndMs = preset.durationMs,
                volume = 0.65f
            )
            updateAndSaveProject { it.copy(bgmTrack = track) }
            _uiMessage.value = "تمت إضافة موسيقى: ${preset.labelAr}"
        }
    }

    fun updateBgmTrim(startMs: Long, endMs: Long) {
        val current = _activeProject.value.bgmTrack ?: return
        val safeStart = startMs.coerceIn(0L, (current.originalDurationMs - 500L).coerceAtLeast(0L))
        val safeEnd = endMs.coerceIn(safeStart + 500L, current.originalDurationMs.coerceAtLeast(safeStart + 500L))
        updateAndSaveProject(recordUndo = false) {
            it.copy(bgmTrack = current.copy(trimStartMs = safeStart, trimEndMs = safeEnd))
        }
    }

    fun setBgmVolume(volume: Float) {
        val current = _activeProject.value.bgmTrack ?: return
        updateAndSaveProject(recordUndo = false) {
            it.copy(bgmTrack = current.copy(volume = volume.coerceIn(0f, 1f)))
        }
    }

    fun setBgmFades(fadeIn: Boolean? = null, fadeOut: Boolean? = null) {
        val current = _activeProject.value.bgmTrack ?: return
        updateAndSaveProject(recordUndo = false) {
            it.copy(
                bgmTrack = current.copy(
                    fadeInEnabled = fadeIn ?: current.fadeInEnabled,
                    fadeOutEnabled = fadeOut ?: current.fadeOutEnabled
                )
            )
        }
    }

    fun removeBgmTrack() {
        updateAndSaveProject { it.copy(bgmTrack = null) }
    }

    fun prepareSfxPreviewUri(preset: BuiltInSfxPreset, onReady: (Uri) -> Unit) {
        viewModelScope.launch {
            val uri = withContext(Dispatchers.IO) {
                SoundEffectsSynthesizer.getOrCreateSfxUri(context, preset)
            }
            onReady(uri)
        }
    }

    fun addBuiltInSoundEffect(preset: BuiltInSfxPreset, onReadyToPlay: (SoundEffectItem) -> Unit = {}) {
        viewModelScope.launch {
            val uri = withContext(Dispatchers.IO) {
                SoundEffectsSynthesizer.getOrCreateSfxUri(context, preset)
            }
            val item = SoundEffectItem(
                id = UUID.randomUUID().toString(),
                title = "${preset.emoji} ${preset.labelAr}",
                uriString = uri.toString(),
                presetId = preset.id,
                startMs = _playheadMs.value.coerceAtLeast(0L),
                durationMs = preset.durationMs,
                volume = 0.85f
            )
            updateAndSaveProject { it.copy(soundEffects = it.soundEffects + item) }
            onReadyToPlay(item)
            _uiMessage.value = "تمت إضافة مؤثر: ${preset.labelAr}"
        }
    }

    fun addCustomSoundEffect(uri: Uri, onReadyToPlay: (SoundEffectItem) -> Unit = {}) {
        viewModelScope.launch {
            val info = withContext(Dispatchers.IO) { inspectAudioUri(uri) }
            val item = SoundEffectItem(
                id = UUID.randomUUID().toString(),
                title = "🔊 ${info.title}",
                uriString = info.uriString,
                presetId = null,
                startMs = _playheadMs.value.coerceAtLeast(0L),
                durationMs = info.originalDurationMs.coerceIn(300L, 10_000L),
                volume = 0.85f
            )
            updateAndSaveProject { it.copy(soundEffects = it.soundEffects + item) }
            onReadyToPlay(item)
            _uiMessage.value = "تمت إضافة مؤثر صوتي: ${info.title}"
        }
    }

    fun updateSoundEffectVolume(sfxId: String, volume: Float) {
        updateAndSaveProject(recordUndo = false) { project ->
            project.copy(
                soundEffects = project.soundEffects.map { sfx ->
                    if (sfx.id == sfxId) sfx.copy(volume = volume.coerceIn(0f, 1f)) else sfx
                }
            )
        }
    }

    fun removeSoundEffect(sfxId: String) {
        updateAndSaveProject { project ->
            project.copy(soundEffects = project.soundEffects.filterNot { it.id == sfxId })
        }
    }

    fun toggleSafeZones(enabled: Boolean) {
        viewModelScope.launch { prefsStore.setSafeZones(enabled) }
    }

    fun setThemeMode(mode: StudioThemeMode) {
        viewModelScope.launch { prefsStore.setThemeMode(mode) }
    }

    fun startExport(
        resolutionHeight: Int,
        fps: Int,
        bitrateMbps: Int = VideoExportEngine.recommendedBitrateMbps(resolutionHeight, fps),
        useHevc: Boolean = false
    ) {
        viewModelScope.launch { prefsStore.saveExportSettings(resolutionHeight, fps, bitrateMbps, useHevc) }
        exportEngine.exportProject(_activeProject.value, resolutionHeight, fps, bitrateMbps, useHevc)
    }

    fun cancelExport() = exportEngine.cancelExport()
    fun resetExportState() = exportEngine.resetState()

    // Standalone In-App Live Streaming Studio (No external program required)
    fun startLiveMicMonitor() = liveEngine.startMicMonitor()
    fun stopLiveMicMonitor() = liveEngine.stopMicMonitor()
    fun toggleLiveBroadcast() {
        val state = liveEngine.state.value
        if (state.isStreaming || state.isConnecting) {
            liveEngine.stopBroadcast()
        } else {
            liveEngine.startBroadcast(prismClient.state.value.simulcastTargets)
        }
    }
    fun toggleLiveRecording() {
        if (liveEngine.state.value.isRecording) liveEngine.stopLocalRecording()
        else liveEngine.startLocalRecording()
    }
    fun onLiveCameraFrame(bitmap: Bitmap) = liveEngine.submitCameraFrame(bitmap)
    fun updateLiveQuality(quality: LiveStreamQuality, fps: Int, bitrateKbps: Int) =
        liveEngine.updateQuality(quality, fps, bitrateKbps)
    fun selectLiveScene(scene: LiveStreamScene) = liveEngine.selectScene(scene)
    fun toggleLiveMicMute() = liveEngine.toggleMicMute()
    fun setLiveMicGain(gain: Float) = liveEngine.setMicGain(gain)
    fun updateLiveLowerThird(visible: Boolean?, title: String?, subtitle: String?, time: String?) =
        liveEngine.updateLowerThird(visible, title, subtitle, time)
    fun clearLiveNotices() = liveEngine.clearNotices()

    fun addLiveImageLayer(uri: Uri) {
        val name = queryDisplayName(uri, "صورة")
        liveEngine.addMediaLayer(
            LiveMediaLayer(
                id = UUID.randomUUID().toString(),
                type = LiveLayerType.IMAGE,
                title = name,
                sourceUri = uri.toString(),
                mode = LiveLayerMode.PIP_TOP_END,
                scaleFraction = 0.32f,
                opacity = 1.0f
            )
        )
    }

    fun addLiveVideoLayer(uri: Uri) {
        val name = queryDisplayName(uri, "فيديو")
        liveEngine.addMediaLayer(
            LiveMediaLayer(
                id = UUID.randomUUID().toString(),
                type = LiveLayerType.VIDEO,
                title = name,
                sourceUri = uri.toString(),
                mode = LiveLayerMode.PIP_BOTTOM_END,
                scaleFraction = 0.38f,
                loop = true
            )
        )
    }

    fun addLiveHlsLayer(title: String, url: String) {
        liveEngine.addMediaLayer(
            LiveMediaLayer(
                id = UUID.randomUUID().toString(),
                type = LiveLayerType.HLS_STREAM,
                title = title.ifBlank { "رابط M3U8" },
                sourceUri = url.trim(),
                mode = LiveLayerMode.FULLSCREEN,
                loop = false
            )
        )
    }

    fun selectLiveLayer(layerId: String?) = liveEngine.selectLayer(layerId)
    fun toggleLiveLayerVisibility(layerId: String) = liveEngine.toggleLayerVisibility(layerId)
    fun updateLiveLayer(layer: LiveMediaLayer) = liveEngine.updateLayer(layer)
    fun moveLiveLayerOrder(layerId: String, delta: Int) = liveEngine.moveLayerOrder(layerId, delta)
    fun removeLiveLayer(layerId: String) = liveEngine.removeMediaLayer(layerId)

    fun updateLiveWatermark(settings: LiveWatermarkSettings) {
        liveEngine.updateWatermark(settings)
        watermarkStore.save(settings)
    }

    fun setLiveWatermarkLogoUri(uri: Uri) {
        viewModelScope.launch {
            val savedUriResult = withContext(Dispatchers.IO) {
                runCatching {
                    val dir = File(context.filesDir, "watermarks").apply { mkdirs() }
                    val previousPath = liveEngine.state.value.watermark.logoUriString
                        ?.let { runCatching { Uri.parse(it).path }.getOrNull() }
                    val destFile = File(dir, "live_logo_${System.currentTimeMillis()}.png")
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        destFile.outputStream().use { output ->
                            input.copyTo(output)
                        }
                    } ?: error("تعذر قراءة ملف الشعار المحدد")
                    if (!previousPath.isNullOrBlank()) {
                        val prevFile = File(previousPath)
                        if (prevFile.parentFile?.absolutePath == dir.absolutePath && prevFile.exists()) {
                            prevFile.delete()
                        }
                    }
                    Uri.fromFile(destFile).toString()
                }
            }
            savedUriResult.onSuccess { localUri ->
                val updated = liveEngine.state.value.watermark.copy(
                    enabled = true,
                    type = WatermarkType.LOGO,
                    logoUriString = localUri
                )
                liveEngine.updateWatermark(updated)
                watermarkStore.save(updated)
                _uiMessage.value = "تم حفظ شعار العلامة المائية وتفعيله على البث"
            }.onFailure { err ->
                _uiMessage.value = err.localizedMessage ?: "تعذر حفظ ملف الشعار"
            }
        }
    }

    fun clearLiveWatermarkLogo() {
        val current = liveEngine.state.value.watermark
        val prevPath = current.logoUriString?.let { runCatching { Uri.parse(it).path }.getOrNull() }
        val updated = current.copy(logoUriString = null)
        liveEngine.updateWatermark(updated)
        watermarkStore.save(updated)
        if (!prevPath.isNullOrBlank()) {
            viewModelScope.launch(Dispatchers.IO) {
                runCatching {
                    val dir = File(context.filesDir, "watermarks")
                    val prevFile = File(prevPath)
                    if (prevFile.parentFile?.absolutePath == dir.absolutePath && prevFile.exists()) {
                        prevFile.delete()
                    }
                }
            }
        }
        _uiMessage.value = "تم حذف شعار العلامة المائية"
    }

    // Live Studio Breaking News Ticker & Real-Time RSS News Sources
    fun updateLiveNewsTicker(settings: LiveNewsTickerSettings) {
        liveEngine.updateNewsTicker(settings)
        newsTickerStore.save(settings)
    }

    fun toggleLiveNewsSource(sourceId: String) {
        val current = liveEngine.state.value.newsTicker
        val updatedIds = if (sourceId in current.selectedSourceIds) {
            current.selectedSourceIds - sourceId
        } else {
            current.selectedSourceIds + sourceId
        }
        val updated = current.copy(selectedSourceIds = updatedIds)
        liveEngine.updateNewsTicker(updated)
        newsTickerStore.save(updated)
    }

    fun addCustomNewsSource(name: String, rssUrl: String, badge: String) {
        val current = liveEngine.state.value.newsTicker
        val newSource = NewsSourcePreset(
            id = "custom_${UUID.randomUUID().toString().take(8)}",
            nameAr = name.trim(),
            rssUrl = rssUrl.trim(),
            websiteUrl = rssUrl.trim(),
            badgeLabel = badge.trim().ifBlank { name.trim().take(10) },
            accentHex = 0xFF22D9F0,
            categoryAr = "RSS مخصص",
            isCustom = true
        )
        val updated = current.copy(
            customSources = current.customSources + newSource,
            selectedSourceIds = current.selectedSourceIds + newSource.id,
            statusMessage = "تمت إضافة المصدر: ${newSource.nameAr}"
        )
        liveEngine.updateNewsTicker(updated)
        newsTickerStore.save(updated)
        refreshLiveNewsHeadlines()
    }

    fun removeCustomNewsSource(sourceId: String) {
        val current = liveEngine.state.value.newsTicker
        val updated = current.copy(
            customSources = current.customSources.filterNot { it.id == sourceId },
            selectedSourceIds = current.selectedSourceIds.filterNot { it == sourceId }
        )
        liveEngine.updateNewsTicker(updated)
        newsTickerStore.save(updated)
    }

    fun pinBreakingNewsHeadline(headline: String) {
        val current = liveEngine.state.value.newsTicker
        val updated = current.copy(
            enabled = true,
            customHeadlineText = headline.trim(),
            statusMessage = "تم تثبيت الخبر في مقدمة الشريط الإخباري"
        )
        liveEngine.updateNewsTicker(updated)
        newsTickerStore.save(updated)
    }

    fun refreshLiveNewsHeadlines() {
        val current = liveEngine.state.value.newsTicker
        val allSources = BuiltInNewsSources.all + current.customSources
        val activeSources = allSources.filter { it.id in current.selectedSourceIds }
        if (activeSources.isEmpty()) {
            liveEngine.updateNewsTicker(
                current.copy(errorMessage = "اختر موقعاً إخبارياً واحداً على الأقل لجلب الأخبار")
            )
            return
        }

        liveEngine.updateNewsTicker(
            current.copy(isFetching = true, errorMessage = null, statusMessage = "جاري جلب الأخبار المباشرة...")
        )

        viewModelScope.launch {
            val result = newsRssFetcher.fetchFromSources(activeSources, maxItemsPerSource = 8)
            val latest = liveEngine.state.value.newsTicker
            if (result.headlines.isNotEmpty()) {
                val failNote = if (result.failedSources.isNotEmpty()) {
                    " (تعذر الوصول إلى: ${result.failedSources.joinToString("، ")})"
                } else ""
                liveEngine.updateNewsTicker(
                    latest.copy(
                        enabled = true,
                        isFetching = false,
                        headlines = result.headlines,
                        lastUpdatedAtMs = System.currentTimeMillis(),
                        statusMessage = "تم جلب ${result.headlines.size} خبر من ${result.succeededSources} مصادر$failNote",
                        errorMessage = null
                    )
                )
            } else {
                liveEngine.updateNewsTicker(
                    latest.copy(
                        isFetching = false,
                        statusMessage = null,
                        errorMessage = "تعذر جلب الأخبار الآن — تحقق من اتصال الإنترنت أو جرّب مصدراً آخر"
                    )
                )
            }
        }
    }

    // YouTube Account Linking & YouTube Live Data API v3
    fun onYouTubeAccessTokenReceived(accessToken: String) {
        youtubeAccessToken = accessToken
        _youtubeState.update {
            it.copy(isLoading = true, hasActiveToken = true, errorMessage = null, statusMessage = "جاري جلب بيانات قناة YouTube...")
        }
        viewModelScope.launch {
            val channelRes = youtubeApi.fetchMyChannel(accessToken)
            channelRes.onSuccess { channel ->
                youtubeStore.saveChannel(channel)
                val streamsRes = youtubeApi.fetchLiveStreams(accessToken)
                val broadcastsRes = youtubeApi.fetchLiveBroadcasts(accessToken)
                _youtubeState.value = YouTubeAccountState(
                    isLinked = true,
                    isLoading = false,
                    hasActiveToken = true,
                    channel = channel,
                    streamKeys = streamsRes.getOrDefault(emptyList()),
                    broadcasts = broadcastsRes.getOrDefault(emptyList()),
                    statusMessage = "تم ربط قناة ${channel.title} بنجاح",
                    errorMessage = streamsRes.exceptionOrNull()?.localizedMessage
                )
                _uiMessage.value = "تم ربط قناة يوتيوب: ${channel.title}"
            }.onFailure { err ->
                _youtubeState.update {
                    it.copy(
                        isLoading = false,
                        hasActiveToken = false,
                        statusMessage = null,
                        errorMessage = err.localizedMessage ?: "تعذر الاتصال بـ YouTube Data API"
                    )
                }
            }
        }
    }

    fun refreshYouTubeData() {
        val token = youtubeAccessToken
        if (token.isNullOrBlank()) {
            _youtubeState.update {
                it.copy(hasActiveToken = false, errorMessage = "اضغط مزامنة لتجديد صلاحية YouTube")
            }
            return
        }
        onYouTubeAccessTokenReceived(token)
    }

    fun createYouTubeBroadcast(title: String, description: String, privacyStatus: String) {
        val token = youtubeAccessToken
        if (token.isNullOrBlank()) {
            _youtubeState.update { it.copy(hasActiveToken = false, errorMessage = "يرجى تجديد جلسة YouTube أولاً") }
            return
        }
        _youtubeState.update { it.copy(isCreatingBroadcast = true, errorMessage = null) }
        viewModelScope.launch {
            val res = youtubeApi.createLiveBroadcast(token, title, description, privacyStatus)
            res.onSuccess { created ->
                _youtubeState.update { state ->
                    state.copy(
                        isCreatingBroadcast = false,
                        broadcasts = listOf(created) + state.broadcasts,
                        statusMessage = "تم إنشاء البث المباشر: ${created.title}"
                    )
                }
                _uiMessage.value = "تم إنشاء بث YouTube مباشر بنجاح"
            }.onFailure { err ->
                _youtubeState.update {
                    it.copy(
                        isCreatingBroadcast = false,
                        errorMessage = err.localizedMessage ?: "تعذر إنشاء البث المباشر"
                    )
                }
            }
        }
    }

    fun applyYouTubeStreamKeyToRtmp(streamKey: YouTubeLiveStreamKey) {
        val existingTargets = prismClient.state.value.simulcastTargets
        val existingYt = existingTargets.find { it.id == "youtube" || it.name.contains("YouTube", ignoreCase = true) }
        val updated = (existingYt ?: PrismSimulcastTarget(
            id = "youtube",
            name = "YouTube Live",
            enabled = true,
            colorHex = 0xFFFF1E34,
            serverUrl = streamKey.ingestionAddress,
            streamKey = streamKey.streamKey,
            bitrateKbps = 6000
        )).copy(
            serverUrl = streamKey.ingestionAddress,
            streamKey = streamKey.streamKey,
            enabled = true
        )
        upsertRtmpTarget(updated)
        _youtubeState.update { it.copy(statusMessage = "تم تطبيق مفتاح البث '${streamKey.title}' في وجهة YouTube RTMP") }
    }

    fun disconnectYouTubeAccount() {
        youtubeAccessToken = null
        youtubeStore.clear()
        _youtubeState.value = YouTubeAccountState()
        _uiMessage.value = "تم فصل حساب YouTube"
    }

    fun setYouTubeError(message: String) {
        _youtubeState.update { it.copy(isLoading = false, errorMessage = message) }
    }

    // PRISM Live Studio LAN Scanner, Bridge Server, Simulcast & Remote Control
    fun scanLanForPrism(port: Int = 4455) {
        if (_isScanningLan.value) return
        viewModelScope.launch {
            _isScanningLan.value = true
            _discoveredHosts.value = PrismLanScanner.scanForPrismHosts(port)
            _isScanningLan.value = false
        }
    }

    fun startBridgeServer() = prismBridgeServer.start()
    fun stopBridgeServer() = prismBridgeServer.stop()
    fun onCameraJpegFrame(bytes: ByteArray) = prismBridgeServer.updateFrame(bytes)

    fun pushMobileCamToPrism(sourceName: String = "PRISM_Mobile_Cam") {
        prismClient.pushCameraUrlToPrism(sourceName, prismBridgeServer.videoStreamUrl)
        _uiMessage.value = "رابط كاميرا PRISM: ${prismBridgeServer.videoStreamUrl}"
    }

    fun connectPrism(host: String, port: Int, password: String, profileName: String = "PRISM Live Studio") {
        prismClient.connect(host, port, password)
        viewModelScope.launch {
            prefsStore.savePrismEndpoint(host, port)
            repository.savePrismProfile(
                PrismProfile(
                    name = profileName.ifBlank { "PRISM Live Studio" },
                    host = host.trim(),
                    port = port,
                    password = password
                )
            )
        }
    }

    fun disconnectPrism() = prismClient.disconnect()
    fun enablePrismSandbox() = prismClient.enableSandboxPreview()
    fun toggleSimulcastTarget(platformId: String) {
        prismClient.toggleSimulcastTarget(platformId)
        rtmpTargetsStore.saveTargets(prismClient.state.value.simulcastTargets)
    }

    fun upsertRtmpTarget(target: PrismSimulcastTarget) {
        prismClient.upsertSimulcastTarget(target)
        rtmpTargetsStore.saveTargets(prismClient.state.value.simulcastTargets)
        _uiMessage.value = "تم حفظ وجهة البث: ${target.name}"
    }

    fun removeRtmpTarget(platformId: String) {
        prismClient.removeSimulcastTarget(platformId)
        rtmpTargetsStore.saveTargets(prismClient.state.value.simulcastTargets)
        _uiMessage.value = "تم حذف وجهة البث"
    }

    fun syncRtmpTargetsToPrism() {
        prismClient.syncRtmpTargetsToPrism()
        val enabled = prismClient.state.value.simulcastTargets.filter { it.enabled }
        val configured = enabled.count { it.isConfigured }
        _uiMessage.value = "تمت مزامنة ${enabled.size} وجهة RTMP ($configured جاهزة بالمفتاح)"
    }

    fun togglePrismBeautyFilter() = prismClient.togglePrismBeautyFilter()

    fun togglePrismChromaKey() {
        prismClient.togglePrismChromaKey()
        prismBridgeServer.updateLiveChromaKey(prismClient.state.value.chromaKey)
    }

    fun updatePrismChromaKey(settings: ChromaKeySettings) {
        prismClient.updatePrismChromaKey(settings)
        prismBridgeServer.updateLiveChromaKey(settings)
    }

    fun setPrismChromaKeySource(sourceName: String) {
        prismClient.setPrismChromaKeySource(sourceName)
    }

    fun applyPrismChromaKeyToScene() {
        prismBridgeServer.updateLiveChromaKey(prismClient.state.value.chromaKey)
        prismClient.pushChromaKeyToScene()
        _uiMessage.value = "تم تطبيق طبقة الكروما على مشهد PRISM Live"
    }

    fun setPrismProgramScene(sceneName: String) {
        prismClient.setProgramScene(sceneName)
        updateAndSaveProject(recordUndo = false) { it.copy(linkedPrismScene = sceneName) }
    }

    fun setPrismPreviewScene(sceneName: String) = prismClient.setPreviewScene(sceneName)
    fun triggerPrismTransition() = prismClient.triggerTransition()
    fun setPrismTransition(name: String) = prismClient.setCurrentTransition(name)
    fun setPrismTransitionDuration(ms: Int) = prismClient.setTransitionDuration(ms)
    fun togglePrismReplayBuffer() = prismClient.toggleReplayBuffer()
    fun savePrismReplayBuffer() = prismClient.saveReplayBuffer()
    fun togglePrismStudioMode() = prismClient.toggleStudioMode()
    fun togglePrismSceneItem(itemId: Int, enabled: Boolean) = prismClient.toggleSceneItem(itemId, enabled)
    fun togglePrismInputMute(inputName: String) = prismClient.toggleInputMute(inputName)
    fun setPrismInputVolume(inputName: String, volume: Float) = prismClient.setInputVolume(inputName, volume)
    fun togglePrismStream() = prismClient.toggleStream()
    fun togglePrismRecord() = prismClient.toggleRecord()

    fun executeStreamDeckAction(button: StreamDeckButton) {
        when (button.actionType) {
            StreamDeckActionType.SWITCH_SCENE -> setPrismProgramScene(button.targetName)
            StreamDeckActionType.TOGGLE_MUTE -> togglePrismInputMute(button.targetName)
            StreamDeckActionType.SAVE_REPLAY -> savePrismReplayBuffer()
            StreamDeckActionType.TRIGGER_TRANSITION -> triggerPrismTransition()
            StreamDeckActionType.PUSH_LOWER_THIRD -> {
                prismBridgeServer.updateLiveOverlay(button.targetName)
                prismClient.pushTextOverlayToPrism("PRISM_Lower_Third", button.targetName, prismBridgeServer.overlayWebUrl)
            }
            StreamDeckActionType.TOGGLE_STREAM -> togglePrismStream()
        }
    }

    fun pushOverlayToPrism(overlay: TextOverlayItem, sourceName: String = "PRISM_Lower_Third") {
        val customFontFile = fontManager.getFontFile(overlay.fontFamilyId)
        val fontName = _availableFonts.value.find { it.id == overlay.fontFamilyId }?.displayName.orEmpty()
        prismBridgeServer.updateLiveOverlay(
            text = overlay.text,
            inAnim = overlay.inAnimationId,
            loopAnim = overlay.loopAnimationId,
            durationMs = overlay.animInDurationMs,
            fontName = fontName,
            fontFilePath = customFontFile?.absolutePath
        )
        prismClient.pushTextOverlayToPrism(sourceName, overlay.text, prismBridgeServer.overlayWebUrl)
        _uiMessage.value = "تم تحديث شريط PRISM Web Overlay بحركته وخطه: ${overlay.text}"
    }

    fun pushExportToPrism(filePath: String, sourceName: String = "InShot_Clip_Player", sceneName: String? = null) {
        prismBridgeServer.publishExportedClip(filePath)
        prismClient.pushMediaToPrism(sourceName, prismBridgeServer.exportedClipUrl, sceneName)
        _uiMessage.value = "تم نشر الفيديو إلى PRISM (${prismBridgeServer.exportedClipUrl})"
    }

    fun pushActiveClipToPrism(sourceName: String = "InShot_Clip_Player") {
        val selected = _activeProject.value.clips.firstOrNull { it.id == _selectedClipId.value }
            ?: _activeProject.value.clips.firstOrNull()
        if (selected == null) {
            _uiMessage.value = "لا يوجد مقطع محدد لإرساله إلى PRISM"
            return
        }
        prismClient.pushMediaToPrism(sourceName, selected.uriString, _activeProject.value.linkedPrismScene)
        _uiMessage.value = "تم إرسال '${selected.title}' إلى PRISM Live Studio"
    }

    // ---- Internal Screen Recorder ----

    fun updateScreenRecordSettings(settings: ScreenRecordSettings) {
        screenRecorderPrefs.save(settings)
        ScreenRecorderBus.update { it.copy(settings = settings) }
    }

    fun refreshScreenRecordings() {
        viewModelScope.launch(Dispatchers.IO) {
            val list = ScreenRecorderStorage.listRecordings(context)
            ScreenRecorderBus.update { it.copy(recordings = list) }
        }
    }

    fun saveScreenRecordingToGallery(filePath: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val result = ScreenRecorderStorage.saveToGallery(context, filePath)
            if (result.isSuccess) {
                ScreenRecorderBus.update {
                    it.copy(
                        statusMessage = "تم حفظ تسجيل الشاشة في معرض الصور (Movies/CutAndLive)",
                        errorMessage = null
                    )
                }
            } else {
                ScreenRecorderBus.update {
                    it.copy(
                        errorMessage = "تعذر حفظ الفيديو في المعرض: ${result.exceptionOrNull()?.localizedMessage ?: "خطأ غير معروف"}",
                        statusMessage = null
                    )
                }
            }
        }
    }

    fun deleteScreenRecording(filePath: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val deleted = ScreenRecorderStorage.deleteRecording(filePath)
            val updatedList = ScreenRecorderStorage.listRecordings(context)
            ScreenRecorderBus.update {
                it.copy(
                    recordings = updatedList,
                    statusMessage = if (deleted) "تم حذف تسجيل الشاشة" else it.statusMessage,
                    errorMessage = if (!deleted) "تعذر حذف الملف" else null
                )
            }
        }
    }

    fun clearScreenRecorderNotices() {
        ScreenRecorderBus.update { it.copy(statusMessage = null, errorMessage = null) }
    }

    private fun updateAndSaveProject(
        recordUndo: Boolean = true,
        transform: (VideoProject) -> VideoProject
    ) {
        val current = _activeProject.value
        if (recordUndo) {
            undoStack.addLast(current)
            if (undoStack.size > 25) undoStack.removeFirst()
            redoStack.clear()
            syncHistoryFlags()
        }
        val updated = transform(current).copy(updatedAtMs = System.currentTimeMillis())
        _activeProject.value = updated
        viewModelScope.launch {
            val savedId = repository.saveProject(updated)
            if (updated.id == 0L && savedId > 0L) {
                _activeProject.update { it.copy(id = savedId) }
            }
        }
    }

    private fun syncHistoryFlags() {
        _canUndo.value = undoStack.isNotEmpty()
        _canRedo.value = redoStack.isNotEmpty()
    }

    private fun inspectUriToClip(uri: Uri): TimelineClip {
        val cr = context.contentResolver
        val mime = cr.getType(uri).orEmpty()
        val isImage = mime.startsWith("image/")
        val displayName = queryDisplayName(uri, "مقطع وسائط")
        val durationMs = if (isImage) 5_000L else queryDurationMs(uri, 8_000L)

        return TimelineClip(
            id = UUID.randomUUID().toString(),
            title = displayName,
            uriString = uri.toString(),
            isImage = isImage,
            originalDurationMs = durationMs,
            trimStartMs = 0L,
            trimEndMs = durationMs
        )
    }

    private fun inspectAudioUri(uri: Uri): BgmAudioTrack {
        val name = queryDisplayName(uri, "موسيقى خلفية")
        val dur = queryDurationMs(uri, 30_000L)
        return BgmAudioTrack(
            uriString = uri.toString(),
            title = name,
            originalDurationMs = dur,
            trimStartMs = 0L,
            trimEndMs = dur,
            volume = 0.65f
        )
    }

    private fun queryDisplayName(uri: Uri, fallback: String): String {
        var name = fallback
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) name = cursor.getString(idx) ?: name
                }
            }
        }
        return name
    }

    private fun queryDurationMs(uri: Uri, fallback: Long): Long {
        var durationMs = fallback
        val retriever = MediaMetadataRetriever()
        runCatching {
            retriever.setDataSource(context, uri)
            val durStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
            val parsed = durStr?.toLongOrNull()
            if (parsed != null && parsed > 0L) durationMs = parsed
        }
        runCatching { retriever.release() }
        return durationMs
    }

    private fun createDefaultEmptyProject(): VideoProject = VideoProject(
        title = "مشروع جديد",
        aspectRatio = AspectRatioOption.RATIO_16_9
    )

    private fun defaultStreamDeckButtons(): List<StreamDeckButton> = listOf(
        StreamDeckButton("sd_main", "مشهد PRISM", "Main Live", StreamDeckActionType.SWITCH_SCENE, "PRISM Main Live", 0xFF00E5FF),
        StreamDeckButton("sd_reel", "عرض InShot", "Reel Showcase", StreamDeckActionType.SWITCH_SCENE, "InShot Reel Showcase", 0xFFFF3B6B),
        StreamDeckButton("sd_mic", "كتم المايك", "PRISM Mic", StreamDeckActionType.TOGGLE_MUTE, "PRISM Mic / MV7", 0xFFFFB020),
        StreamDeckButton("sd_replay", "حفظ Replay", "لقطة فورية", StreamDeckActionType.SAVE_REPLAY, "", 0xFF22E584),
        StreamDeckButton("sd_trans", "انتقال Studio", "Prism Slide", StreamDeckActionType.TRIGGER_TRANSITION, "", 0xFF8C7BFF),
        StreamDeckButton("sd_live_txt", "شارة PRISM", "Web Overlay", StreamDeckActionType.PUSH_LOWER_THIRD, "🔴 بث مباشر على PRISM!", 0xFFFF3B6B)
    )
}
