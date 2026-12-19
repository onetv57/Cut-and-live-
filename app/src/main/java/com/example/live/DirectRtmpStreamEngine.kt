package com.example.live

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.media.MediaRecorder
import com.example.model.LiveStreamQuality
import com.example.model.LiveStreamScene
import com.example.model.NativeLiveState
import com.example.model.PrismSimulcastTarget
import com.example.model.RtmpTargetRuntimeState
import com.example.model.RtmpTargetStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.nio.ByteBuffer
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Standalone on-device Live Streaming & Local Recording Engine.
 * Encodes CameraX frames (H.264/AVC) + AudioRecord microphone (AAC) via MediaCodec,
 * pushes directly to one or multiple RTMP/RTMPS servers simultaneously, and/or records MP4 via MediaMuxer.
 */
class DirectRtmpStreamEngine(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _state = MutableStateFlow(NativeLiveState())
    val state: StateFlow<NativeLiveState> = _state.asStateFlow()

    private val rtmpClients = ConcurrentHashMap<String, RtmpProtocolClient>()
    private var videoEncoder: MediaCodec? = null
    private var audioEncoder: MediaCodec? = null
    private var mediaMuxer: MediaMuxer? = null
    private var muxerVideoTrackIndex = -1
    private var muxerAudioTrackIndex = -1
    private var muxerStarted = false
    private val muxerLock = Any()

    private var cachedSps: ByteArray? = null
    private var cachedPps: ByteArray? = null
    private var cachedAacConfig: ByteArray? = null

    private var startTimeNs = 0L
    private var sentVideoFrames = 0L
    private var sentBytesTotal = 0L
    private var droppedFrames = 0
    private var lastFrameSubmitMs = 0L

    private var micMonitorJob: Job? = null
    private var timerJob: Job? = null
    private var audioDrainJob: Job? = null
    private var videoDrainJob: Job? = null
    private var currentRecordedFile: File? = null

    private val sampleRate = 44_100
    private val channelCount = 1

    fun updateQuality(quality: LiveStreamQuality, fps: Int, bitrateKbps: Int) {
        if (_state.value.isStreaming || _state.value.isRecording) return
        _state.update {
            it.copy(
                quality = quality,
                fps = if (fps >= 60) 60 else 30,
                bitrateKbps = bitrateKbps.coerceIn(1000, 25000)
            )
        }
    }

    fun selectScene(scene: LiveStreamScene) {
        _state.update { it.copy(activeScene = scene) }
    }

    fun addMediaLayer(layer: com.example.model.LiveMediaLayer) {
        _state.update { cur ->
            val nextOrder = (cur.mediaLayers.maxOfOrNull { it.zOrder } ?: -1) + 1
            val inserted = layer.copy(zOrder = nextOrder)
            cur.copy(
                mediaLayers = cur.mediaLayers + inserted,
                selectedLayerId = inserted.id,
                statusMessage = "تمت إضافة طبقة: ${inserted.title}"
            )
        }
    }

    fun toggleLayerVisibility(layerId: String) {
        _state.update { cur ->
            cur.copy(
                mediaLayers = cur.mediaLayers.map { layer ->
                    if (layer.id == layerId) layer.copy(visible = !layer.visible) else layer
                }
            )
        }
    }

    fun selectLayer(layerId: String?) {
        _state.update { it.copy(selectedLayerId = layerId) }
    }

    fun updateLayer(updated: com.example.model.LiveMediaLayer) {
        _state.update { cur ->
            cur.copy(
                mediaLayers = cur.mediaLayers.map { if (it.id == updated.id) updated else it }
            )
        }
    }

    fun moveLayerOrder(layerId: String, delta: Int) {
        _state.update { cur ->
            val sorted = cur.mediaLayers.sortedBy { it.zOrder }.toMutableList()
            val idx = sorted.indexOfFirst { it.id == layerId }
            if (idx < 0) return@update cur
            val targetIdx = (idx + delta).coerceIn(0, sorted.lastIndex)
            if (targetIdx == idx) return@update cur
            val moved = sorted.removeAt(idx)
            sorted.add(targetIdx, moved)
            cur.copy(
                mediaLayers = sorted.mapIndexed { order, item -> item.copy(zOrder = order) }
            )
        }
    }

    fun removeMediaLayer(layerId: String) {
        _state.update { cur ->
            val remaining = cur.mediaLayers.filterNot { it.id == layerId }
                .sortedBy { it.zOrder }
                .mapIndexed { order, item -> item.copy(zOrder = order) }
            cur.copy(
                mediaLayers = remaining,
                selectedLayerId = if (cur.selectedLayerId == layerId) remaining.lastOrNull()?.id else cur.selectedLayerId
            )
        }
    }

    fun updateWatermark(settings: com.example.model.LiveWatermarkSettings) {
        _state.update { it.copy(watermark = settings) }
    }

    fun updateNewsTicker(settings: com.example.model.LiveNewsTickerSettings) {
        _state.update { it.copy(newsTicker = settings) }
    }

    fun toggleMicMute() {
        _state.update { it.copy(isMicMuted = !it.isMicMuted) }
    }

    fun setMicGain(gain: Float) {
        _state.update { it.copy(micGain = gain.coerceIn(0f, 2f)) }
    }

    fun updateLowerThird(visible: Boolean? = null, title: String? = null, subtitle: String? = null, time: String? = null) {
        _state.update {
            it.copy(
                lowerThirdVisible = visible ?: it.lowerThirdVisible,
                lowerThirdTitle = title ?: it.lowerThirdTitle,
                lowerThirdSubtitle = subtitle ?: it.lowerThirdSubtitle,
                lowerThirdTime = time ?: it.lowerThirdTime
            )
        }
    }

    fun clearNotices() {
        _state.update { it.copy(errorMessage = null, statusMessage = null) }
    }

    @SuppressLint("MissingPermission")
    fun startMicMonitor() {
        if (micMonitorJob?.isActive == true) return
        micMonitorJob = scope.launch {
            val minBuf = AudioRecord.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(4096)

            val recorder = runCatching {
                AudioRecord(
                    MediaRecorder.AudioSource.MIC,
                    sampleRate,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    minBuf * 2
                )
            }.getOrNull() ?: return@launch

            if (recorder.state != AudioRecord.STATE_INITIALIZED) {
                runCatching { recorder.release() }
                return@launch
            }

            val pcmBuffer = ShortArray(1024)
            val byteBuf = ByteArray(2048)

            try {
                recorder.startRecording()
                while (isActive) {
                    val readShorts = recorder.read(pcmBuffer, 0, pcmBuffer.size)
                    if (readShorts > 0) {
                        val muted = _state.value.isMicMuted
                        val gain = if (muted) 0f else _state.value.micGain
                        var sumSq = 0.0
                        for (i in 0 until readShorts) {
                            val scaled = (pcmBuffer[i] * gain).roundToInt()
                                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                            pcmBuffer[i] = scaled
                            val norm = scaled / 32768.0
                            sumSq += norm * norm
                            byteBuf[i * 2] = (scaled.toInt() and 0xFF).toByte()
                            byteBuf[i * 2 + 1] = ((scaled.toInt() shr 8) and 0xFF).toByte()
                        }
                        val rms = sqrt(sumSq / readShorts).toFloat()
                        val displayLevel = (rms * 3.8f).coerceIn(0f, 1f)
                        _state.update { it.copy(micLevel = displayLevel) }

                        if (_state.value.isStreaming || _state.value.isRecording) {
                            feedAudioPcm(byteBuf, readShorts * 2)
                        }
                    }
                }
            } finally {
                runCatching { recorder.stop() }
                runCatching { recorder.release() }
                _state.update { it.copy(micLevel = 0f) }
            }
        }
    }

    fun stopMicMonitor() {
        micMonitorJob?.cancel()
        micMonitorJob = null
    }

    fun startBroadcast(targets: List<PrismSimulcastTarget>) {
        if (_state.value.isStreaming || _state.value.isConnecting) return
        val activeTargets = targets.filter { it.enabled && it.isConfigured }
        if (activeTargets.isEmpty()) {
            _state.update {
                it.copy(
                    errorMessage = "فعّل وجهة بث واحدة على الأقل مع رابط RTMP ومفتاح بث صحيحين"
                )
            }
            return
        }

        _state.update {
            it.copy(
                isConnecting = true,
                errorMessage = null,
                statusMessage = "جاري الاتصال بخوادم البث (${activeTargets.size})...",
                targetStates = activeTargets.map { t ->
                    RtmpTargetRuntimeState(t.id, t.name, RtmpTargetStatus.CONNECTING, "جاري المصادقة...")
                }
            )
        }

        scope.launch {
            val results = activeTargets.map { target ->
                async {
                    val client = RtmpProtocolClient(target.serverUrl, target.streamKey)
                    runCatching {
                        client.connect()
                        client
                    }.fold(
                        onSuccess = {
                            rtmpClients[target.id] = it
                            RtmpTargetRuntimeState(target.id, target.name, RtmpTargetStatus.LIVE, "متصل")
                        },
                        onFailure = { err ->
                            client.disconnect()
                            RtmpTargetRuntimeState(
                                target.id,
                                target.name,
                                RtmpTargetStatus.FAILED,
                                err.localizedMessage ?: "فشل الاتصال"
                            )
                        }
                    )
                }
            }.awaitAll()

            val connectedCount = results.count { it.status == RtmpTargetStatus.LIVE }
            if (connectedCount == 0) {
                _state.update {
                    it.copy(
                        isConnecting = false,
                        isStreaming = false,
                        targetStates = results,
                        errorMessage = results.firstOrNull()?.detail ?: "تعذر الاتصال بأي وجهة RTMP"
                    )
                }
                return@launch
            }

            val encoderOk = ensureEncodersStarted()
            if (!encoderOk) {
                disconnectAllClients()
                _state.update {
                    it.copy(
                        isConnecting = false,
                        isStreaming = false,
                        targetStates = results.map { r ->
                            r.copy(status = RtmpTargetStatus.FAILED, detail = "فشل تشغيل مرمّز الفيديو")
                        },
                        errorMessage = "تعذر تشغيل مرمّز H.264/AAC على هذا الجهاز"
                    )
                }
                return@launch
            }

            sentVideoFrames = 0L
            sentBytesTotal = 0L
            droppedFrames = 0
            startTimeNs = System.nanoTime()
            _state.update {
                it.copy(
                    isConnecting = false,
                    isStreaming = true,
                    targetStates = results,
                    statusMessage = "البث مباشر الآن على $connectedCount وجهة"
                )
            }
            startTimerLoop()
        }
    }

    fun stopBroadcast() {
        disconnectAllClients()
        _state.update { state ->
            state.copy(
                isConnecting = false,
                isStreaming = false,
                encodedFps = 0.0,
                statusMessage = "تم إيقاف البث المباشر",
                targetStates = state.targetStates.map {
                    if (it.status == RtmpTargetStatus.LIVE || it.status == RtmpTargetStatus.CONNECTING) {
                        it.copy(status = RtmpTargetStatus.IDLE, detail = "متوقف")
                    } else it
                }
            )
        }
        if (!_state.value.isRecording) {
            releaseEncodersAndTimers()
        }
    }

    fun startLocalRecording() {
        if (_state.value.isRecording) return
        scope.launch {
            val encoderOk = ensureEncodersStarted()
            if (!encoderOk) {
                _state.update { it.copy(errorMessage = "تعذر تشغيل التسجيل المحلي على الجهاز") }
                return@launch
            }

            val dir = File(context.filesDir, "live_recordings").apply { mkdirs() }
            val file = File(dir, "live_${System.currentTimeMillis()}.mp4")
            currentRecordedFile = file
            synchronized(muxerLock) {
                val created = runCatching {
                    MediaMuxer(file.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
                }.getOrNull()
                if (created == null) {
                    _state.update { it.copy(errorMessage = "فشل إنشاء ملف MP4 للتسجيل") }
                    return@launch
                }
                mediaMuxer = created
                muxerVideoTrackIndex = -1
                muxerAudioTrackIndex = -1
                muxerStarted = false

                videoEncoder?.outputFormat?.let { fmt ->
                    if (fmt.containsKey(MediaFormat.KEY_MIME)) {
                        runCatching { muxerVideoTrackIndex = created.addTrack(fmt) }
                    }
                }
                audioEncoder?.outputFormat?.let { fmt ->
                    if (fmt.containsKey(MediaFormat.KEY_MIME)) {
                        runCatching { muxerAudioTrackIndex = created.addTrack(fmt) }
                    }
                }
                if (muxerVideoTrackIndex >= 0 && muxerAudioTrackIndex >= 0) {
                    runCatching {
                        created.start()
                        muxerStarted = true
                    }
                }
            }

            if (startTimeNs == 0L) startTimeNs = System.nanoTime()
            _state.update {
                it.copy(
                    isRecording = true,
                    errorMessage = null,
                    statusMessage = "جاري التسجيل المحلي MP4..."
                )
            }
            startTimerLoop()
        }
    }

    fun stopLocalRecording() {
        val savedFile = currentRecordedFile
        synchronized(muxerLock) {
            if (muxerStarted) {
                runCatching { mediaMuxer?.stop() }
            }
            runCatching { mediaMuxer?.release() }
            mediaMuxer = null
            muxerVideoTrackIndex = -1
            muxerAudioTrackIndex = -1
            muxerStarted = false
        }
        val path = savedFile?.takeIf { it.exists() && it.length() > 0L }?.absolutePath
        _state.update {
            it.copy(
                isRecording = false,
                lastRecordedPath = path ?: it.lastRecordedPath,
                statusMessage = if (path != null) "تم حفظ تسجيل البث محلياً" else "تم إيقاف التسجيل"
            )
        }
        if (!_state.value.isStreaming) {
            releaseEncodersAndTimers()
        }
    }

    /**
     * Feeds a live camera Bitmap into the hardware H.264 encoder when streaming or recording.
     */
    fun submitCameraFrame(bitmap: Bitmap) {
        if (!_state.value.isStreaming && !_state.value.isRecording) return
        val encoder = videoEncoder ?: return
        val targetIntervalMs = (1000L / _state.value.fps.coerceAtLeast(15))
        val nowMs = System.currentTimeMillis()
        if (nowMs - lastFrameSubmitMs < targetIntervalMs - 4L) {
            return
        }
        lastFrameSubmitMs = nowMs

        val encodeW = safeEncodeWidth(_state.value.quality)
        val encodeH = safeEncodeHeight(_state.value.quality)
        val scaled = if (bitmap.width != encodeW || bitmap.height != encodeH) {
            Bitmap.createScaledBitmap(bitmap, encodeW, encodeH, false)
        } else {
            bitmap
        }

        val yuv = bitmapToNv12(scaled)
        if (scaled !== bitmap) scaled.recycle()

        runCatching {
            val inputIdx = encoder.dequeueInputBuffer(0L)
            if (inputIdx >= 0) {
                val inputBuf = encoder.getInputBuffer(inputIdx) ?: return@runCatching
                inputBuf.clear()
                val copyLen = min(yuv.size, inputBuf.remaining())
                inputBuf.put(yuv, 0, copyLen)
                val ptsUs = ((System.nanoTime() - startTimeNs) / 1000L).coerceAtLeast(0L)
                encoder.queueInputBuffer(inputIdx, 0, copyLen, ptsUs, 0)
            } else {
                droppedFrames++
            }
        }
    }

    fun release() {
        stopMicMonitor()
        stopBroadcast()
        stopLocalRecording()
        releaseEncodersAndTimers()
    }

    private fun safeEncodeWidth(quality: LiveStreamQuality): Int = when (quality) {
        LiveStreamQuality.UHD_4K -> 1920 // Cap software bitmap conversion smoothly to avoid OOM; MediaCodec uses target bitrate
        else -> quality.width.coerceAtMost(1280)
    }

    private fun safeEncodeHeight(quality: LiveStreamQuality): Int = when (quality) {
        LiveStreamQuality.UHD_4K -> 1080
        else -> quality.height.coerceAtMost(720)
    }

    private fun ensureEncodersStarted(): Boolean {
        if (videoEncoder != null && audioEncoder != null) return true
        val cur = _state.value
        val w = safeEncodeWidth(cur.quality)
        val h = safeEncodeHeight(cur.quality)
        val fps = cur.fps.coerceIn(15, 60)
        val videoBitrateBps = cur.bitrateKbps.coerceIn(1000, 25000) * 1000

        return runCatching {
            val vFmt = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, w, h).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible)
                setInteger(MediaFormat.KEY_BIT_RATE, videoBitrateBps)
                setInteger(MediaFormat.KEY_FRAME_RATE, fps)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 2)
            }
            val vEnc = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC).apply {
                configure(vFmt, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                start()
            }

            val aFmt = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, sampleRate, channelCount).apply {
                setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
                setInteger(MediaFormat.KEY_BIT_RATE, 128_000)
                setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16_384)
            }
            val aEnc = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC).apply {
                configure(aFmt, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                start()
            }

            videoEncoder = vEnc
            audioEncoder = aEnc
            startTimeNs = System.nanoTime()
            startDrainLoops(vEnc, aEnc)
            true
        }.getOrElse {
            releaseEncodersAndTimers()
            false
        }
    }

    private fun feedAudioPcm(pcmBytes: ByteArray, length: Int) {
        val encoder = audioEncoder ?: return
        runCatching {
            val inputIdx = encoder.dequeueInputBuffer(5_000L)
            if (inputIdx >= 0) {
                val buf = encoder.getInputBuffer(inputIdx) ?: return@runCatching
                buf.clear()
                val n = min(length, buf.remaining())
                buf.put(pcmBytes, 0, n)
                val ptsUs = ((System.nanoTime() - startTimeNs) / 1000L).coerceAtLeast(0L)
                encoder.queueInputBuffer(inputIdx, 0, n, ptsUs, 0)
            }
        }
    }

    private fun startDrainLoops(vEnc: MediaCodec, aEnc: MediaCodec) {
        videoDrainJob?.cancel()
        videoDrainJob = scope.launch {
            val info = MediaCodec.BufferInfo()
            while (isActive) {
                val outIdx = runCatching { vEnc.dequeueOutputBuffer(info, 10_000L) }.getOrDefault(-1)
                when {
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val fmt = vEnc.outputFormat
                        cachedSps = fmt.getByteBuffer("csd-0")?.let { toByteArray(it) }
                        cachedPps = fmt.getByteBuffer("csd-1")?.let { toByteArray(it) }
                        val sps = cachedSps
                        val pps = cachedPps
                        if (sps != null && pps != null) {
                            rtmpClients.values.forEach { client ->
                                runCatching { client.sendAvcSequenceHeader(sps, pps, 0) }
                            }
                        }
                        synchronized(muxerLock) {
                            val mux = mediaMuxer
                            if (mux != null && muxerVideoTrackIndex < 0) {
                                runCatching { muxerVideoTrackIndex = mux.addTrack(fmt) }
                                if (muxerVideoTrackIndex >= 0 && muxerAudioTrackIndex >= 0 && !muxerStarted) {
                                    runCatching {
                                        mux.start()
                                        muxerStarted = true
                                    }
                                }
                            }
                        }
                    }
                    outIdx >= 0 -> {
                        val buf = vEnc.getOutputBuffer(outIdx)
                        if (buf != null && info.size > 0 && (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0) {
                            val packet = ByteArray(info.size)
                            buf.position(info.offset)
                            buf.limit(info.offset + info.size)
                            buf.get(packet)
                            val tsMs = (info.presentationTimeUs / 1000L).toInt().coerceAtLeast(0)
                            val isKey = (info.flags and MediaCodec.BUFFER_FLAG_KEY_FRAME) != 0

                            if (_state.value.isStreaming) {
                                rtmpClients.entries.forEach { (id, client) ->
                                    runCatching {
                                        client.sendVideoFrame(packet, isKey, tsMs)
                                    }.onFailure { err ->
                                        handleClientDrop(id, err.localizedMessage ?: "انقطع الاتصال")
                                    }
                                }
                                sentVideoFrames++
                                sentBytesTotal += packet.size
                            }

                            synchronized(muxerLock) {
                                if (muxerStarted && muxerVideoTrackIndex >= 0) {
                                    buf.position(info.offset)
                                    buf.limit(info.offset + info.size)
                                    runCatching { mediaMuxer?.writeSampleData(muxerVideoTrackIndex, buf, info) }
                                }
                            }
                        }
                        runCatching { vEnc.releaseOutputBuffer(outIdx, false) }
                    }
                }
            }
        }

        audioDrainJob?.cancel()
        audioDrainJob = scope.launch {
            val info = MediaCodec.BufferInfo()
            while (isActive) {
                val outIdx = runCatching { aEnc.dequeueOutputBuffer(info, 10_000L) }.getOrDefault(-1)
                when {
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val fmt = aEnc.outputFormat
                        cachedAacConfig = fmt.getByteBuffer("csd-0")?.let { toByteArray(it) }
                        val cfg = cachedAacConfig
                        if (cfg != null) {
                            rtmpClients.values.forEach { client ->
                                runCatching { client.sendAacSequenceHeader(cfg, 0) }
                            }
                        }
                        synchronized(muxerLock) {
                            val mux = mediaMuxer
                            if (mux != null && muxerAudioTrackIndex < 0) {
                                runCatching { muxerAudioTrackIndex = mux.addTrack(fmt) }
                                if (muxerVideoTrackIndex >= 0 && muxerAudioTrackIndex >= 0 && !muxerStarted) {
                                    runCatching {
                                        mux.start()
                                        muxerStarted = true
                                    }
                                }
                            }
                        }
                    }
                    outIdx >= 0 -> {
                        val buf = aEnc.getOutputBuffer(outIdx)
                        if (buf != null && info.size > 0 && (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0) {
                            val packet = ByteArray(info.size)
                            buf.position(info.offset)
                            buf.limit(info.offset + info.size)
                            buf.get(packet)
                            val tsMs = (info.presentationTimeUs / 1000L).toInt().coerceAtLeast(0)

                            if (_state.value.isStreaming) {
                                rtmpClients.entries.forEach { (id, client) ->
                                    runCatching { client.sendAacFrame(packet, tsMs) }
                                }
                                sentBytesTotal += packet.size
                            }

                            synchronized(muxerLock) {
                                if (muxerStarted && muxerAudioTrackIndex >= 0) {
                                    buf.position(info.offset)
                                    buf.limit(info.offset + info.size)
                                    runCatching { mediaMuxer?.writeSampleData(muxerAudioTrackIndex, buf, info) }
                                }
                            }
                        }
                        runCatching { aEnc.releaseOutputBuffer(outIdx, false) }
                    }
                }
            }
        }
    }

    private fun handleClientDrop(targetId: String, reason: String) {
        rtmpClients.remove(targetId)?.disconnect()
        _state.update { state ->
            val updated = state.targetStates.map {
                if (it.targetId == targetId) it.copy(status = RtmpTargetStatus.FAILED, detail = reason)
                else it
            }
            val anyLive = updated.any { it.status == RtmpTargetStatus.LIVE }
            state.copy(
                targetStates = updated,
                isStreaming = anyLive,
                errorMessage = if (!anyLive) "انقطع البث عن جميع الوجهات: $reason" else state.errorMessage
            )
        }
    }

    private fun startTimerLoop() {
        if (timerJob?.isActive == true) return
        timerJob = scope.launch {
            var seconds = 0L
            while (isActive && (_state.value.isStreaming || _state.value.isRecording)) {
                delay(1000L)
                seconds++
                val hh = seconds / 3600
                val mm = (seconds % 3600) / 60
                val ss = seconds % 60
                val tc = String.format(Locale.US, "%02d:%02d:%02d", hh, mm, ss)
                val fps = if (seconds > 0) sentVideoFrames.toDouble() / seconds.toDouble() else 0.0
                _state.update {
                    it.copy(
                        elapsedSeconds = seconds,
                        streamTimecode = tc,
                        encodedFps = fps,
                        sentBytes = sentBytesTotal,
                        droppedFrames = droppedFrames
                    )
                }
            }
        }
    }

    private fun disconnectAllClients() {
        rtmpClients.values.forEach { runCatching { it.disconnect() } }
        rtmpClients.clear()
    }

    private fun releaseEncodersAndTimers() {
        timerJob?.cancel()
        timerJob = null
        videoDrainJob?.cancel()
        videoDrainJob = null
        audioDrainJob?.cancel()
        audioDrainJob = null
        runCatching { videoEncoder?.stop() }
        runCatching { videoEncoder?.release() }
        videoEncoder = null
        runCatching { audioEncoder?.stop() }
        runCatching { audioEncoder?.release() }
        audioEncoder = null
        cachedSps = null
        cachedPps = null
        cachedAacConfig = null
        startTimeNs = 0L
    }

    private fun toByteArray(buffer: ByteBuffer): ByteArray {
        val dup = buffer.duplicate()
        val arr = ByteArray(dup.remaining())
        dup.get(arr)
        return arr
    }

    private fun bitmapToNv12(bitmap: Bitmap): ByteArray {
        val w = bitmap.width
        val h = bitmap.height
        val argb = IntArray(w * h)
        bitmap.getPixels(argb, 0, w, 0, 0, w, h)
        val ySize = w * h
        val nv12 = ByteArray(ySize + ySize / 2)
        var yIndex = 0
        var uvIndex = ySize
        for (j in 0 until h) {
            for (i in 0 until w) {
                val c = argb[j * w + i]
                val r = (c shr 16) and 0xFF
                val g = (c shr 8) and 0xFF
                val b = c and 0xFF
                val y = ((66 * r + 129 * g + 25 * b + 128) shr 8) + 16
                nv12[yIndex++] = y.coerceIn(16, 235).toByte()
                if (j % 2 == 0 && i % 2 == 0 && uvIndex + 1 < nv12.size) {
                    val u = ((-38 * r - 74 * g + 112 * b + 128) shr 8) + 128
                    val v = ((112 * r - 94 * g - 18 * b + 128) shr 8) + 128
                    nv12[uvIndex++] = u.coerceIn(16, 240).toByte()
                    nv12[uvIndex++] = v.coerceIn(16, 240).toByte()
                }
            }
        }
        return nv12
    }
}
