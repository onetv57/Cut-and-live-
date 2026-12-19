package com.example.prism

import android.util.Base64
import com.example.model.ChromaKeyColorPreset
import com.example.model.ChromaKeySettings
import com.example.model.PrismAudioInput
import com.example.model.PrismConnectionStatus
import com.example.model.PrismLiveState
import com.example.model.PrismScene
import com.example.model.PrismSceneItem
import com.example.model.PrismSimulcastTarget
import com.example.model.PrismTelemetry
import com.example.model.RtmpPlatformPreset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * PRISM Live Studio remote companion WebSocket client & simulcast deck controller.
 * Connects to PRISM Live Studio PC remote bridge over LAN WebSocket, supports SHA-256 auth,
 * scene/source/mixer switching, multi-platform simulcast toggles, replay buffer,
 * customizable transitions, and InShot-to-PRISM media/text bridging.
 */
class PrismLiveClient {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .pingInterval(15, TimeUnit.SECONDS)
        .build()

    private val _state = MutableStateFlow(PrismLiveState())
    val state: StateFlow<PrismLiveState> = _state.asStateFlow()

    private var webSocket: WebSocket? = null
    private var pendingPassword: String = ""
    private var telemetryJob: Job? = null
    private val pendingRequestTypes = ConcurrentHashMap<String, String>()

    fun connect(host: String, port: Int, password: String) {
        disconnect()
        val cleanHost = host.trim().ifEmpty { "192.168.1.100" }
        pendingPassword = password
        _state.update {
            it.copy(
                status = PrismConnectionStatus.CONNECTING,
                host = cleanHost,
                port = port,
                errorMessage = null,
                lastBridgeLog = "جاري الاتصال بـ PRISM Live Studio على ws://$cleanHost:$port..."
            )
        }

        val url = "ws://$cleanHost:$port"
        val request = Request.Builder().url(url).build()

        webSocket = okHttpClient.newWebSocket(request, object : WebSocketListener() {
            override fun onMessage(webSocket: WebSocket, text: String) {
                handleIncomingMessage(text)
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                webSocket.close(1000, null)
                telemetryJob?.cancel()
                _state.update {
                    if (it.status == PrismConnectionStatus.SANDBOX_PREVIEW) it
                    else it.copy(
                        status = PrismConnectionStatus.DISCONNECTED,
                        errorMessage = if (reason.isNotBlank()) reason else null
                    )
                }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                telemetryJob?.cancel()
                _state.update {
                    if (it.status == PrismConnectionStatus.SANDBOX_PREVIEW) it
                    else it.copy(
                        status = PrismConnectionStatus.ERROR,
                        errorMessage = t.localizedMessage ?: "تعذر الوصول إلى PRISM Live Studio على الشبكة",
                        lastBridgeLog = "فشل الاتصال: ${t.localizedMessage ?: "تحقق من IP والمنفذ"}"
                    )
                }
            }
        })
    }

    fun disconnect() {
        telemetryJob?.cancel()
        telemetryJob = null
        webSocket?.close(1000, "User disconnected")
        webSocket = null
        pendingRequestTypes.clear()
        _state.update {
            it.copy(
                status = PrismConnectionStatus.DISCONNECTED,
                errorMessage = null
            )
        }
    }

    fun enableSandboxPreview() {
        telemetryJob?.cancel()
        webSocket?.close(1000, "Switched to sandbox")
        webSocket = null
        _state.update {
            it.copy(
                status = PrismConnectionStatus.SANDBOX_PREVIEW,
                errorMessage = null,
                currentProgramScene = "PRISM Main Live",
                currentPreviewScene = "PRISM Gaming + Cam",
                isStudioMode = true,
                isStreaming = false,
                isRecording = false,
                isReplayBufferActive = true,
                beautyFilterEnabled = true,
                currentTransitionName = "Fade",
                currentTransitionDurationMs = 350,
                availableTransitions = listOf("Cut", "Fade", "Prism Slide", "Swipe", "Stinger"),
                simulcastTargets = it.simulcastTargets.ifEmpty { defaultSimulcastTargets() },
                scenes = listOf(
                    PrismScene("PRISM Main Live", 0),
                    PrismScene("PRISM Gaming + Cam", 1),
                    PrismScene("InShot Reel Showcase", 2),
                    PrismScene("Just Chatting + Beauty", 3),
                    PrismScene("Starting Soon", 4)
                ),
                sceneItems = defaultSandboxItemsFor("PRISM Main Live"),
                audioInputs = listOf(
                    PrismAudioInput("PRISM Mic / MV7", "wasapi_input_capture", isMuted = false, volumeMul = 0.85f),
                    PrismAudioInput("Desktop Audio", "wasapi_output_capture", isMuted = false, volumeMul = 0.72f),
                    PrismAudioInput("InShot_Clip_Player", "ffmpeg_source", isMuted = false, volumeMul = 0.90f),
                    PrismAudioInput("PRISM Music Playlist", "browser_source", isMuted = false, volumeMul = 0.65f)
                ),
                telemetry = PrismTelemetry(
                    activeFps = 60.0,
                    cpuUsage = 13.8,
                    memoryUsageMb = 438.0,
                    skippedFrames = 0,
                    totalFrames = 3600,
                    streamTimecode = "00:00:00",
                    recordTimecode = "00:00:00"
                ),
                lastBridgeLog = "تم تفعيل وضع المعاينة التجريبية لـ PRISM Live Studio"
            )
        }
    }

    fun toggleSimulcastTarget(platformId: String) {
        _state.update { state ->
            val updated = state.simulcastTargets.map { target ->
                if (target.id == platformId) target.copy(enabled = !target.enabled) else target
            }
            val toggled = updated.find { it.id == platformId }
            state.copy(
                simulcastTargets = updated,
                lastBridgeLog = if (toggled != null) {
                    "${if (toggled.enabled) "تفعيل" else "إيقاف"} البث المتزامن على ${toggled.name}"
                } else state.lastBridgeLog
            )
        }
    }

    fun loadSimulcastTargets(targets: List<PrismSimulcastTarget>) {
        _state.update { state ->
            state.copy(simulcastTargets = targets.ifEmpty { defaultSimulcastTargets() })
        }
    }

    fun upsertSimulcastTarget(target: PrismSimulcastTarget) {
        _state.update { state ->
            val exists = state.simulcastTargets.any { it.id == target.id }
            val updated = if (exists) {
                state.simulcastTargets.map { if (it.id == target.id) target else it }
            } else {
                state.simulcastTargets + target
            }
            state.copy(
                simulcastTargets = updated,
                lastBridgeLog = "[RTMP] تم حفظ إعدادات وجهة '${target.name}' (${target.hostLabel} • ${target.bitrateKbps} kbps)"
            )
        }
    }

    fun removeSimulcastTarget(platformId: String) {
        _state.update { state ->
            val removed = state.simulcastTargets.find { it.id == platformId }
            state.copy(
                simulcastTargets = state.simulcastTargets.filterNot { it.id == platformId },
                lastBridgeLog = if (removed != null) "[RTMP] تم حذف وجهة '${removed.name}'" else state.lastBridgeLog
            )
        }
    }

    fun syncRtmpTargetsToPrism() {
        val enabled = _state.value.simulcastTargets.filter { it.enabled }
        val configured = enabled.filter { it.isConfigured }
        val totalMbps = enabled.sumOf { it.bitrateKbps } / 1000.0

        if (_state.value.status == PrismConnectionStatus.CONNECTED) {
            val primary = configured.firstOrNull()
            if (primary != null) {
                sendRequest(
                    "SetStreamServiceSettings",
                    JSONObject()
                        .put("streamServiceType", "rtmp_custom")
                        .put(
                            "streamServiceSettings",
                            JSONObject()
                                .put("server", primary.serverUrl.trim())
                                .put("key", primary.streamKey.trim())
                                .put("use_auth", false)
                        )
                )
            }
            val targetsArray = JSONArray()
            configured.forEach { target ->
                targetsArray.put(
                    JSONObject()
                        .put("id", target.id)
                        .put("name", target.name)
                        .put("server", target.serverUrl.trim())
                        .put("key", target.streamKey.trim())
                        .put("bitrateKbps", target.bitrateKbps)
                        .put("resolution", target.resolution)
                        .put("fps", target.fps)
                )
            }
            sendRequest(
                "CallVendorRequest",
                JSONObject()
                    .put("vendorName", "prism_multi_rtmp")
                    .put("requestType", "UpdateTargets")
                    .put("requestData", JSONObject().put("targets", targetsArray))
            )
        }

        val summaryNames = enabled.joinToString(" + ") { it.name }.ifEmpty { "لا توجد وجهات مفعّلة" }
        val logText = String.format(
            java.util.Locale.US,
            "[RTMP] مزامنة %d وجهة (%d جاهزة بالمفتاح • %.1f Mbps): %s",
            enabled.size,
            configured.size,
            totalMbps,
            summaryNames
        )
        _state.update { it.copy(lastBridgeLog = logText) }
    }

    fun togglePrismBeautyFilter() {
        val next = !_state.value.beautyFilterEnabled
        _state.update {
            it.copy(
                beautyFilterEnabled = next,
                lastBridgeLog = if (next) "تم تفعيل فلتر PRISM Beauty & Lighting" else "تم إيقاف فلتر PRISM Beauty"
            )
        }
    }

    fun togglePrismChromaKey() {
        val current = _state.value.chromaKey
        updatePrismChromaKey(current.copy(enabled = !current.enabled))
    }

    fun setPrismChromaKeySource(sourceName: String) {
        val clean = sourceName.trim().ifEmpty { "PRISM_Mobile_Cam" }
        _state.update {
            it.copy(
                chromaKeySourceName = clean,
                lastBridgeLog = "[PRISM كروما] تم تحديد مصدر العزل: $clean"
            )
        }
    }

    fun updatePrismChromaKey(settings: ChromaKeySettings) {
        val sourceName = _state.value.chromaKeySourceName.ifBlank { "PRISM_Mobile_Cam" }
        val presetLabel = ChromaKeyColorPreset.fromId(settings.presetId).labelAr
        _state.update {
            it.copy(
                chromaKey = settings,
                lastBridgeLog = if (settings.enabled) {
                    "[PRISM كروما] تفعيل الشاشة ($presetLabel) على '$sourceName'"
                } else {
                    "[PRISM كروما] تم إيقاف طبقة الكروما عن '$sourceName'"
                }
            )
        }
        if (_state.value.status == PrismConnectionStatus.CONNECTED) {
            pushChromaKeyFilter(sourceName, settings)
        }
    }

    fun pushChromaKeyToScene(sceneName: String? = null) {
        val targetScene = sceneName?.takeIf { it.isNotBlank() } ?: _state.value.currentProgramScene
        val sourceName = _state.value.chromaKeySourceName.ifBlank { "PRISM_Mobile_Cam" }
        val settings = _state.value.chromaKey
        if (_state.value.status == PrismConnectionStatus.CONNECTED) {
            pushChromaKeyFilter(sourceName, settings)
        }
        _state.update {
            it.copy(
                lastBridgeLog = "[PRISM كروما] تطبيق العزل على مشهد '${targetScene.ifEmpty { "البث المباشر" }}' • المصدر: $sourceName"
            )
        }
    }

    private fun pushChromaKeyFilter(sourceName: String, settings: ChromaKeySettings) {
        val filterName = "CutAndLive Chroma Key"
        val r = ((settings.keyColorHex shr 16) and 0xFF).toInt()
        val g = ((settings.keyColorHex shr 8) and 0xFF).toInt()
        val b = (settings.keyColorHex and 0xFF).toInt()
        val abgrColor = (0xFF shl 24) or (b shl 16) or (g shl 8) or r
        val colorType = when (settings.presetId) {
            ChromaKeyColorPreset.GREEN.id, ChromaKeyColorPreset.NEON_GREEN.id -> "green"
            ChromaKeyColorPreset.BLUE.id -> "blue"
            ChromaKeyColorPreset.MAGENTA.id -> "magenta"
            else -> "custom"
        }
        val filterSettings = JSONObject()
            .put("key_color_type", colorType)
            .put("key_color", abgrColor)
            .put("similarity", (settings.similarity * 1000).toInt().coerceIn(1, 1000))
            .put("smoothness", (settings.smoothness * 1000).toInt().coerceIn(1, 1000))
            .put("spill", (settings.spillSuppression * 1000).toInt().coerceIn(1, 1000))

        sendRequest(
            "CreateSourceFilter",
            JSONObject()
                .put("sourceName", sourceName)
                .put("filterName", filterName)
                .put("filterKind", "chroma_key_filter_v2")
                .put("filterSettings", filterSettings)
        )
        sendRequest(
            "SetSourceFilterSettings",
            JSONObject()
                .put("sourceName", sourceName)
                .put("filterName", filterName)
                .put("filterSettings", filterSettings)
                .put("overlay", true)
        )
        sendRequest(
            "SetSourceFilterEnabled",
            JSONObject()
                .put("sourceName", sourceName)
                .put("filterName", filterName)
                .put("filterEnabled", settings.enabled)
        )
    }

    fun setProgramScene(sceneName: String) {
        if (_state.value.status == PrismConnectionStatus.SANDBOX_PREVIEW) {
            _state.update {
                it.copy(
                    currentProgramScene = sceneName,
                    sceneItems = defaultSandboxItemsFor(sceneName),
                    lastBridgeLog = "[PRISM معاينة] تم التبديل إلى المشهد: $sceneName"
                )
            }
            return
        }
        sendRequest("SetCurrentProgramScene", JSONObject().put("sceneName", sceneName))
        refreshSceneItems(sceneName)
    }

    fun setPreviewScene(sceneName: String) {
        if (_state.value.status == PrismConnectionStatus.SANDBOX_PREVIEW) {
            _state.update {
                it.copy(
                    currentPreviewScene = sceneName,
                    lastBridgeLog = "[PRISM معاينة] مشهد التحضير: $sceneName"
                )
            }
            return
        }
        sendRequest("SetCurrentPreviewScene", JSONObject().put("sceneName", sceneName))
    }

    fun triggerTransition() {
        if (_state.value.status == PrismConnectionStatus.SANDBOX_PREVIEW) {
            val prevProgram = _state.value.currentProgramScene
            val prevPreview = _state.value.currentPreviewScene.ifEmpty { prevProgram }
            _state.update {
                it.copy(
                    currentProgramScene = prevPreview,
                    currentPreviewScene = prevProgram,
                    sceneItems = defaultSandboxItemsFor(prevPreview),
                    lastBridgeLog = "[PRISM] انتقال (${it.currentTransitionName} ${it.currentTransitionDurationMs}ms) إلى: $prevPreview"
                )
            }
            return
        }
        sendRequest("TriggerStudioModeTransition")
    }

    fun setCurrentTransition(transitionName: String) {
        if (_state.value.status == PrismConnectionStatus.SANDBOX_PREVIEW) {
            _state.update {
                it.copy(
                    currentTransitionName = transitionName,
                    lastBridgeLog = "[PRISM] تم اختيار انتقال: $transitionName"
                )
            }
            return
        }
        sendRequest("SetCurrentSceneTransition", JSONObject().put("transitionName", transitionName))
        _state.update { it.copy(currentTransitionName = transitionName) }
    }

    fun setTransitionDuration(durationMs: Int) {
        val safe = durationMs.coerceIn(50, 3000)
        if (_state.value.status == PrismConnectionStatus.SANDBOX_PREVIEW) {
            _state.update {
                it.copy(
                    currentTransitionDurationMs = safe,
                    lastBridgeLog = "[PRISM] مدة الانتقال: ${safe}ms"
                )
            }
            return
        }
        sendRequest("SetCurrentSceneTransitionDuration", JSONObject().put("transitionDuration", safe))
        _state.update { it.copy(currentTransitionDurationMs = safe) }
    }

    fun toggleReplayBuffer() {
        if (_state.value.status == PrismConnectionStatus.SANDBOX_PREVIEW) {
            val next = !_state.value.isReplayBufferActive
            _state.update {
                it.copy(
                    isReplayBufferActive = next,
                    lastBridgeLog = if (next) "[PRISM] تم تشغيل Replay Buffer" else "[PRISM] تم إيقاف Replay Buffer"
                )
            }
            return
        }
        sendRequest("ToggleReplayBuffer")
    }

    fun saveReplayBuffer() {
        if (_state.value.status == PrismConnectionStatus.SANDBOX_PREVIEW) {
            _state.update {
                it.copy(lastBridgeLog = "[PRISM] تم حفظ لقطة Replay الفورية بنجاح!")
            }
            return
        }
        if (_state.value.status != PrismConnectionStatus.CONNECTED) return
        sendRequest("SaveReplayBuffer")
        _state.update { it.copy(lastBridgeLog = "تم حفظ لقطة Replay في PRISM Live Studio") }
    }

    fun toggleStudioMode() {
        val next = !_state.value.isStudioMode
        if (_state.value.status == PrismConnectionStatus.SANDBOX_PREVIEW) {
            _state.update { it.copy(isStudioMode = next) }
            return
        }
        sendRequest("SetStudioModeEnabled", JSONObject().put("studioModeEnabled", next))
    }

    fun toggleSceneItem(sceneItemId: Int, newEnabled: Boolean) {
        val sceneName = _state.value.currentProgramScene
        if (_state.value.status == PrismConnectionStatus.SANDBOX_PREVIEW) {
            _state.update { state ->
                state.copy(
                    sceneItems = state.sceneItems.map {
                        if (it.sceneItemId == sceneItemId) it.copy(isEnabled = newEnabled) else it
                    },
                    lastBridgeLog = "[PRISM] ${if (newEnabled) "إظهار" else "إخفاء"} المصدر #$sceneItemId"
                )
            }
            return
        }
        sendRequest(
            "SetSceneItemEnabled",
            JSONObject()
                .put("sceneName", sceneName)
                .put("sceneItemId", sceneItemId)
                .put("sceneItemEnabled", newEnabled)
        )
    }

    fun toggleInputMute(inputName: String) {
        if (_state.value.status == PrismConnectionStatus.SANDBOX_PREVIEW) {
            _state.update { state ->
                state.copy(
                    audioInputs = state.audioInputs.map {
                        if (it.inputName == inputName) it.copy(isMuted = !it.isMuted) else it
                    },
                    lastBridgeLog = "[PRISM] تبديل كتم الصوت: $inputName"
                )
            }
            return
        }
        sendRequest("ToggleInputMute", JSONObject().put("inputName", inputName))
    }

    fun setInputVolume(inputName: String, volumeMul: Float) {
        val clamped = volumeMul.coerceIn(0f, 1f)
        if (_state.value.status == PrismConnectionStatus.SANDBOX_PREVIEW) {
            _state.update { state ->
                state.copy(
                    audioInputs = state.audioInputs.map {
                        if (it.inputName == inputName) it.copy(volumeMul = clamped) else it
                    }
                )
            }
            return
        }
        sendRequest(
            "SetInputVolume",
            JSONObject()
                .put("inputName", inputName)
                .put("inputVolumeMul", clamped.toDouble())
        )
    }

    fun toggleStream() {
        val activeTargets = _state.value.simulcastTargets.filter { it.enabled }.joinToString(" + ") { it.name }
        if (_state.value.status == PrismConnectionStatus.SANDBOX_PREVIEW) {
            val next = !_state.value.isStreaming
            _state.update {
                it.copy(
                    isStreaming = next,
                    telemetry = it.telemetry.copy(streamTimecode = if (next) "00:00:01" else "00:00:00"),
                    lastBridgeLog = if (next) "[PRISM بث متزامن] بدأ البث على: ${activeTargets.ifEmpty { "PRISM" }}"
                    else "[PRISM] تم إيقاف البث المتزامن"
                )
            }
            return
        }
        sendRequest("ToggleStream")
    }

    fun toggleRecord() {
        if (_state.value.status == PrismConnectionStatus.SANDBOX_PREVIEW) {
            val next = !_state.value.isRecording
            _state.update {
                it.copy(
                    isRecording = next,
                    telemetry = it.telemetry.copy(recordTimecode = if (next) "00:00:01" else "00:00:00"),
                    lastBridgeLog = if (next) "[PRISM] بدأ التسجيل المحلي" else "[PRISM] تم إيقاف التسجيل"
                )
            }
            return
        }
        sendRequest("ToggleRecord")
    }

    fun pushTextOverlayToPrism(sourceName: String, text: String, webOverlayUrl: String) {
        val cleanSource = sourceName.trim().ifEmpty { "PRISM_Lower_Third" }
        if (_state.value.status == PrismConnectionStatus.SANDBOX_PREVIEW) {
            _state.update {
                it.copy(lastBridgeLog = "[جسر InShot → PRISM] تم تحديث '$text' (Web Overlay: $webOverlayUrl)")
            }
            return
        }
        if (_state.value.status != PrismConnectionStatus.CONNECTED) {
            _state.update {
                it.copy(lastBridgeLog = "تم تحديث شريط PRISM Web Overlay على $webOverlayUrl")
            }
            return
        }
        sendRequest(
            "SetInputSettings",
            JSONObject()
                .put("inputName", cleanSource)
                .put("inputSettings", JSONObject().put("text", text))
                .put("overlay", true)
        )
        _state.update { it.copy(lastBridgeLog = "تم إرسال النص إلى PRISM ($cleanSource)") }
    }

    fun pushMediaToPrism(sourceName: String, mediaPathOrUrl: String, targetScene: String? = null) {
        val cleanSource = sourceName.trim().ifEmpty { "InShot_Clip_Player" }
        if (_state.value.status == PrismConnectionStatus.SANDBOX_PREVIEW) {
            if (!targetScene.isNullOrBlank()) setProgramScene(targetScene)
            _state.update {
                it.copy(lastBridgeLog = "[جسر InShot → PRISM] تم تحميل المقطع في '$cleanSource'")
            }
            return
        }
        if (_state.value.status != PrismConnectionStatus.CONNECTED) {
            _state.update {
                it.copy(lastBridgeLog = "المقطع جاهز عبر رابط PRISM Wi-Fi: $mediaPathOrUrl")
            }
            return
        }
        if (!targetScene.isNullOrBlank()) setProgramScene(targetScene)
        sendRequest(
            "SetInputSettings",
            JSONObject()
                .put("inputName", cleanSource)
                .put(
                    "inputSettings",
                    JSONObject()
                        .put("local_file", mediaPathOrUrl)
                        .put("input", mediaPathOrUrl)
                        .put("is_local_file", !mediaPathOrUrl.startsWith("http"))
                        .put("restart_on_activate", true)
                )
                .put("overlay", true)
        )
        sendRequest(
            "TriggerMediaInputAction",
            JSONObject()
                .put("inputName", cleanSource)
                .put("mediaAction", "OBS_WEBSOCKET_MEDIA_INPUT_ACTION_RESTART")
        )
        _state.update { it.copy(lastBridgeLog = "تم تشغيل المقطع في PRISM ($cleanSource)") }
    }

    fun pushCameraUrlToPrism(sourceName: String, streamUrl: String) {
        val cleanSource = sourceName.trim().ifEmpty { "PRISM_Mobile_Cam" }
        if (_state.value.status == PrismConnectionStatus.SANDBOX_PREVIEW) {
            _state.update {
                it.copy(lastBridgeLog = "[PRISM معاينة] ربط كاميرا الجوال '$streamUrl' بمصدر '$cleanSource'")
            }
            return
        }
        if (_state.value.status != PrismConnectionStatus.CONNECTED) {
            _state.update {
                it.copy(lastBridgeLog = "أضف الرابط $streamUrl كمصدر Web/Media داخل PRISM Live Studio")
            }
            return
        }
        sendRequest(
            "SetInputSettings",
            JSONObject()
                .put("inputName", cleanSource)
                .put("inputSettings", JSONObject().put("url", streamUrl).put("input", streamUrl))
                .put("overlay", true)
        )
        _state.update { it.copy(lastBridgeLog = "تم إرسال بث الكاميرا $streamUrl إلى PRISM ($cleanSource)") }
    }

    private fun handleIncomingMessage(raw: String) {
        val json = runCatching { JSONObject(raw) }.getOrNull() ?: return
        val op = json.optInt("op", -1)
        val d = json.optJSONObject("d") ?: JSONObject()

        when (op) {
            0 -> {
                val authObj = d.optJSONObject("authentication")
                val identifyData = JSONObject()
                    .put("rpcVersion", 1)
                    .put("eventSubscriptions", 1023)

                if (authObj != null && pendingPassword.isNotEmpty()) {
                    val challenge = authObj.optString("challenge")
                    val salt = authObj.optString("salt")
                    identifyData.put("authentication", computeAuth(pendingPassword, salt, challenge))
                }
                val identifyMsg = JSONObject().put("op", 1).put("d", identifyData)
                webSocket?.send(identifyMsg.toString())
            }

            2 -> {
                _state.update {
                    it.copy(
                        status = PrismConnectionStatus.CONNECTED,
                        errorMessage = null,
                        lastBridgeLog = "تم الاتصال بـ PRISM Live Studio بنجاح"
                    )
                }
                fetchInitialState()
                startTelemetryPolling()
            }

            5 -> {
                val eventType = d.optString("eventType")
                val eventData = d.optJSONObject("eventData") ?: JSONObject()
                handleRemoteEvent(eventType, eventData)
            }

            7 -> {
                val requestId = d.optString("requestId")
                val requestType = pendingRequestTypes.remove(requestId) ?: d.optString("requestType")
                val statusObj = d.optJSONObject("requestStatus")
                val isOk = statusObj?.optBoolean("result", false) ?: false
                if (isOk) {
                    val responseData = d.optJSONObject("responseData") ?: JSONObject()
                    handleRequestResponse(requestType, responseData)
                } else {
                    val comment = statusObj?.optString("comment").orEmpty()
                    if (comment.isNotBlank()) {
                        _state.update { it.copy(lastBridgeLog = "PRISM: $comment") }
                    }
                }
            }
        }
    }

    private fun fetchInitialState() {
        sendRequest("GetSceneList")
        sendRequest("GetStudioModeEnabled")
        sendRequest("GetStreamStatus")
        sendRequest("GetRecordStatus")
        sendRequest("GetReplayBufferStatus")
        sendRequest("GetSceneTransitionList")
        sendRequest("GetCurrentSceneTransition")
        sendRequest("GetInputList")
        sendRequest("GetStats")
    }

    private fun refreshSceneItems(sceneName: String) {
        if (sceneName.isNotBlank()) {
            sendRequest("GetSceneItemList", JSONObject().put("sceneName", sceneName))
        }
    }

    private fun startTelemetryPolling() {
        telemetryJob?.cancel()
        telemetryJob = scope.launch {
            while (isActive && _state.value.status == PrismConnectionStatus.CONNECTED) {
                sendRequest("GetStats")
                if (_state.value.isStreaming) sendRequest("GetStreamStatus")
                if (_state.value.isRecording) sendRequest("GetRecordStatus")
                delay(2000L)
            }
        }
    }

    private fun handleRemoteEvent(eventType: String, data: JSONObject) {
        when (eventType) {
            "CurrentProgramSceneChanged" -> {
                val scene = data.optString("sceneName")
                _state.update { it.copy(currentProgramScene = scene) }
                refreshSceneItems(scene)
            }
            "CurrentPreviewSceneChanged" -> {
                _state.update { it.copy(currentPreviewScene = data.optString("sceneName")) }
            }
            "StudioModeStateChanged" -> {
                _state.update { it.copy(isStudioMode = data.optBoolean("studioModeEnabled")) }
            }
            "StreamStateChanged" -> {
                _state.update { it.copy(isStreaming = data.optBoolean("outputActive")) }
            }
            "RecordStateChanged" -> {
                _state.update { it.copy(isRecording = data.optBoolean("outputActive")) }
            }
            "ReplayBufferStateChanged" -> {
                _state.update { it.copy(isReplayBufferActive = data.optBoolean("outputActive")) }
            }
            "CurrentSceneTransitionChanged" -> {
                _state.update { it.copy(currentTransitionName = data.optString("transitionName")) }
            }
            "SceneItemEnableStateChanged" -> {
                val itemId = data.optInt("sceneItemId")
                val enabled = data.optBoolean("sceneItemEnabled")
                _state.update { state ->
                    state.copy(
                        sceneItems = state.sceneItems.map {
                            if (it.sceneItemId == itemId) it.copy(isEnabled = enabled) else it
                        }
                    )
                }
            }
            "InputMuteStateChanged" -> {
                val name = data.optString("inputName")
                val muted = data.optBoolean("inputMuted")
                _state.update { state ->
                    state.copy(
                        audioInputs = state.audioInputs.map {
                            if (it.inputName == name) it.copy(isMuted = muted) else it
                        }
                    )
                }
            }
        }
    }

    private fun handleRequestResponse(requestType: String, data: JSONObject) {
        when (requestType) {
            "GetSceneList" -> {
                val currentProgram = data.optString("currentProgramSceneName")
                val currentPreview = data.optString("currentPreviewSceneName")
                val arr = data.optJSONArray("scenes") ?: JSONArray()
                val scenes = buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        add(PrismScene(obj.optString("sceneName"), obj.optInt("sceneIndex", i)))
                    }
                }.reversed()
                _state.update {
                    it.copy(
                        currentProgramScene = currentProgram,
                        currentPreviewScene = currentPreview,
                        scenes = scenes
                    )
                }
                refreshSceneItems(currentProgram)
            }
            "GetSceneTransitionList" -> {
                val arr = data.optJSONArray("transitions") ?: JSONArray()
                val names = buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val name = obj.optString("transitionName")
                        if (name.isNotBlank()) add(name)
                    }
                }
                if (names.isNotEmpty()) {
                    _state.update { it.copy(availableTransitions = names) }
                }
            }
            "GetCurrentSceneTransition" -> {
                val name = data.optString("transitionName")
                val duration = data.optInt("transitionDuration", 300)
                _state.update {
                    it.copy(
                        currentTransitionName = name.ifBlank { it.currentTransitionName },
                        currentTransitionDurationMs = duration
                    )
                }
            }
            "GetReplayBufferStatus" -> {
                _state.update { it.copy(isReplayBufferActive = data.optBoolean("outputActive")) }
            }
            "GetSceneItemList" -> {
                val arr = data.optJSONArray("sceneItems") ?: JSONArray()
                val items = buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        add(
                            PrismSceneItem(
                                sceneItemId = obj.optInt("sceneItemId"),
                                sourceName = obj.optString("sourceName"),
                                sourceKind = obj.optString("inputKind", obj.optString("sourceType")),
                                isEnabled = obj.optBoolean("sceneItemEnabled", true)
                            )
                        )
                    }
                }.reversed()
                _state.update { it.copy(sceneItems = items) }
            }
            "GetInputList" -> {
                val arr = data.optJSONArray("inputs") ?: JSONArray()
                val inputs = buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val name = obj.optString("inputName")
                        val kind = obj.optString("inputKind")
                        if (kind.contains("capture") || kind.contains("audio") || kind.contains("ffmpeg") || kind.contains("browser")) {
                            add(PrismAudioInput(inputName = name, inputKind = kind, isMuted = false))
                        }
                    }
                }
                _state.update { it.copy(audioInputs = inputs) }
                inputs.forEach { input ->
                    sendRequest("GetInputMute", JSONObject().put("inputName", input.inputName))
                }
            }
            "GetStudioModeEnabled" -> {
                _state.update { it.copy(isStudioMode = data.optBoolean("studioModeEnabled")) }
            }
            "GetStreamStatus" -> {
                val active = data.optBoolean("outputActive")
                val timecode = data.optString("outputTimecode", "00:00:00").substringBefore(".")
                _state.update {
                    it.copy(
                        isStreaming = active,
                        telemetry = it.telemetry.copy(streamTimecode = timecode)
                    )
                }
            }
            "GetRecordStatus" -> {
                val active = data.optBoolean("outputActive")
                val timecode = data.optString("outputTimecode", "00:00:00").substringBefore(".")
                _state.update {
                    it.copy(
                        isRecording = active,
                        telemetry = it.telemetry.copy(recordTimecode = timecode)
                    )
                }
            }
            "GetStats" -> {
                val fps = data.optDouble("activeFps", 0.0)
                val cpu = data.optDouble("cpuUsage", 0.0)
                val mem = data.optDouble("memoryUsage", 0.0)
                val skipped = data.optInt("renderSkippedFrames", 0)
                val total = data.optInt("renderTotalFrames", 0)
                _state.update {
                    it.copy(
                        telemetry = it.telemetry.copy(
                            activeFps = fps,
                            cpuUsage = cpu,
                            memoryUsageMb = mem,
                            skippedFrames = skipped,
                            totalFrames = total
                        )
                    )
                }
            }
        }
    }

    private fun sendRequest(requestType: String, requestData: JSONObject? = null) {
        val ws = webSocket ?: return
        val requestId = UUID.randomUUID().toString()
        pendingRequestTypes[requestId] = requestType
        val d = JSONObject()
            .put("requestType", requestType)
            .put("requestId", requestId)
        if (requestData != null) {
            d.put("requestData", requestData)
        }
        val payload = JSONObject().put("op", 6).put("d", d)
        ws.send(payload.toString())
    }

    private fun computeAuth(password: String, salt: String, challenge: String): String {
        val sha256 = MessageDigest.getInstance("SHA-256")
        val secretBytes = sha256.digest((password + salt).toByteArray(Charsets.UTF_8))
        val secretBase64 = Base64.encodeToString(secretBytes, Base64.NO_WRAP)
        val authBytes = sha256.digest((secretBase64 + challenge).toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(authBytes, Base64.NO_WRAP)
    }

    private fun defaultSimulcastTargets(): List<PrismSimulcastTarget> = listOf(
        PrismSimulcastTarget(
            id = RtmpPlatformPreset.YOUTUBE.id,
            name = RtmpPlatformPreset.YOUTUBE.displayName,
            enabled = true,
            colorHex = RtmpPlatformPreset.YOUTUBE.colorHex,
            serverUrl = RtmpPlatformPreset.YOUTUBE.defaultServerUrl,
            bitrateKbps = RtmpPlatformPreset.YOUTUBE.recommendedBitrateKbps,
            resolution = "1080p",
            fps = 60,
            presetId = RtmpPlatformPreset.YOUTUBE.id
        ),
        PrismSimulcastTarget(
            id = RtmpPlatformPreset.TWITCH.id,
            name = RtmpPlatformPreset.TWITCH.displayName,
            enabled = true,
            colorHex = RtmpPlatformPreset.TWITCH.colorHex,
            serverUrl = RtmpPlatformPreset.TWITCH.defaultServerUrl,
            bitrateKbps = RtmpPlatformPreset.TWITCH.recommendedBitrateKbps,
            resolution = "1080p",
            fps = 60,
            presetId = RtmpPlatformPreset.TWITCH.id
        ),
        PrismSimulcastTarget(
            id = RtmpPlatformPreset.FACEBOOK.id,
            name = RtmpPlatformPreset.FACEBOOK.displayName,
            enabled = false,
            colorHex = RtmpPlatformPreset.FACEBOOK.colorHex,
            serverUrl = RtmpPlatformPreset.FACEBOOK.defaultServerUrl,
            bitrateKbps = RtmpPlatformPreset.FACEBOOK.recommendedBitrateKbps,
            resolution = "1080p",
            fps = 30,
            presetId = RtmpPlatformPreset.FACEBOOK.id
        ),
        PrismSimulcastTarget(
            id = RtmpPlatformPreset.TIKTOK.id,
            name = RtmpPlatformPreset.TIKTOK.displayName,
            enabled = false,
            colorHex = RtmpPlatformPreset.TIKTOK.colorHex,
            serverUrl = RtmpPlatformPreset.TIKTOK.defaultServerUrl,
            bitrateKbps = RtmpPlatformPreset.TIKTOK.recommendedBitrateKbps,
            resolution = "1080p",
            fps = 60,
            presetId = RtmpPlatformPreset.TIKTOK.id
        ),
        PrismSimulcastTarget(
            id = RtmpPlatformPreset.KICK.id,
            name = RtmpPlatformPreset.KICK.displayName,
            enabled = false,
            colorHex = RtmpPlatformPreset.KICK.colorHex,
            serverUrl = RtmpPlatformPreset.KICK.defaultServerUrl,
            bitrateKbps = RtmpPlatformPreset.KICK.recommendedBitrateKbps,
            resolution = "1080p",
            fps = 60,
            presetId = RtmpPlatformPreset.KICK.id
        )
    )

    private fun defaultSandboxItemsFor(sceneName: String): List<PrismSceneItem> {
        return when (sceneName) {
            "PRISM Gaming + Cam" -> listOf(
                PrismSceneItem(1, "Game Capture (1080p60)", "game_capture", true),
                PrismSceneItem(2, "PRISM Lens Facecam", "dshow_input", true),
                PrismSceneItem(3, "PRISM_Lower_Third", "browser_source", true),
                PrismSceneItem(4, "InShot_Clip_Player", "ffmpeg_source", false)
            )
            "InShot Reel Showcase" -> listOf(
                PrismSceneItem(10, "InShot_Clip_Player", "ffmpeg_source", true),
                PrismSceneItem(11, "PRISM_Lower_Third", "browser_source", true),
                PrismSceneItem(12, "PRISM_Mobile_Cam", "browser_source", true)
            )
            else -> listOf(
                PrismSceneItem(20, "PRISM Beauty Camera", "dshow_input", true),
                PrismSceneItem(21, "InShot_Clip_Player", "ffmpeg_source", true),
                PrismSceneItem(22, "PRISM_Lower_Third", "browser_source", true),
                PrismSceneItem(23, "PRISM Chat & Alerts", "browser_source", true)
            )
        }
    }
}
