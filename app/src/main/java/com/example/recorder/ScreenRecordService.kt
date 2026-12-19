package com.example.recorder

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioPlaybackCaptureConfiguration
import android.media.AudioRecord
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.media.MediaRecorder
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.DisplayMetrics
import android.view.Surface
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.ScreenRecorderPrefsStore
import com.example.model.ScreenRecordAudioMode
import com.example.model.ScreenRecordSettings
import com.example.model.ScreenRecorderState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

object ScreenRecorderBus {
    private val _state = MutableStateFlow(ScreenRecorderState())
    val state: StateFlow<ScreenRecorderState> = _state.asStateFlow()

    fun update(transform: (ScreenRecorderState) -> ScreenRecorderState) {
        _state.update(transform)
    }
}

/**
 * Foreground Service powering high-resolution internal Screen Recording (H.264 AVC)
 * with Android 10+ AudioPlaybackCapture internal game/app audio and optional microphone mixing (AAC-LC).
 */
class ScreenRecordService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val isRecordingFlag = AtomicBoolean(false)
    private val isStoppingFlag = AtomicBoolean(false)

    private var mediaProjection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var videoEncoder: MediaCodec? = null
    private var videoInputSurface: Surface? = null
    private var audioEncoder: MediaCodec? = null
    private var internalAudioRecord: AudioRecord? = null
    private var micAudioRecord: AudioRecord? = null
    private var mediaMuxer: MediaMuxer? = null

    private var outputFile: File? = null
    private val muxerLock = Any()
    private var muxerStarted = false
    private var videoTrackIndex = -1
    private var audioTrackIndex = -1
    private var expectAudioTrack = false
    private var firstVideoPtsUs = -1L

    private var videoDrainThread: Thread? = null
    private var audioPumpThread: Thread? = null
    private var audioDrainThread: Thread? = null
    private var timerJob: Job? = null
    private var countdownJob: Job? = null

    private val projectionCallback = object : MediaProjection.Callback() {
        override fun onStop() {
            stopRecordingAndShutdown("تم إيقاف تسجيل الشاشة من النظام")
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopRecordingAndShutdown("تم حفظ تسجيل الشاشة بنجاح")
                return START_NOT_STICKY
            }

            ACTION_START -> {
                if (isRecordingFlag.get() || countdownJob?.isActive == true) {
                    return START_NOT_STICKY
                }
                isStoppingFlag.set(false)
                val resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, 0)
                val resultData = IntentCompat.getParcelableExtra(intent, EXTRA_RESULT_DATA, Intent::class.java)
                val settings = ScreenRecorderPrefsStore(this).load()

                if (resultData == null) {
                    ScreenRecorderBus.update {
                        it.copy(
                            isStarting = false,
                            isRecording = false,
                            errorMessage = "تعذر الحصول على إذن التقاط الشاشة"
                        )
                    }
                    stopSelf()
                    return START_NOT_STICKY
                }

                startAsMediaProjectionForeground(buildNotification("جاري تجهيز مسجل الشاشة...", showStop = true))

                countdownJob = serviceScope.launch {
                    ScreenRecorderBus.update {
                        it.copy(
                            isStarting = true,
                            settings = settings,
                            errorMessage = null,
                            statusMessage = null
                        )
                    }
                    for (sec in settings.countdownSeconds downTo 1) {
                        ScreenRecorderBus.update { it.copy(countdownRemaining = sec) }
                        updateNotification("يبدأ تسجيل الشاشة خلال $sec ث...")
                        delay(1_000L)
                    }
                    ScreenRecorderBus.update { it.copy(countdownRemaining = 0) }
                    beginRecording(resultCode, resultData, settings)
                }
            }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        countdownJob?.cancel()
        if (isRecordingFlag.get() && !isStoppingFlag.get()) {
            stopRecordingAndShutdown(null)
        }
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun startAsMediaProjectionForeground(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIF_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
            )
        } else {
            startForeground(NOTIF_ID, notification)
        }
    }

    private fun beginRecording(resultCode: Int, resultData: Intent, settings: ScreenRecordSettings) {
        try {
            val mgr = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            val projection = mgr.getMediaProjection(resultCode, resultData)
                ?: error("تعذر تشغيل MediaProjection")
            mediaProjection = projection
            projection.registerCallback(projectionCallback, Handler(Looper.getMainLooper()))

            val (width, height, dpi) = computeCaptureDimensions(settings.resolution.shortSidePx)
            val file = ScreenRecorderStorage.createNewOutputFile(this)
            outputFile = file

            synchronized(muxerLock) {
                mediaMuxer = MediaMuxer(file.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
                muxerStarted = false
                videoTrackIndex = -1
                audioTrackIndex = -1
                firstVideoPtsUs = -1L
            }

            // 1. Configure High-Quality H.264 Video Encoder
            val bitrateBps = settings.bitrateMbps.coerceIn(4, 32) * 1_000_000
            val videoFormat = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
                setInteger(MediaFormat.KEY_BIT_RATE, bitrateBps)
                setInteger(MediaFormat.KEY_FRAME_RATE, settings.fps)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            }
            val vEnc = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
            vEnc.configure(videoFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            val inputSurface = vEnc.createInputSurface()
            vEnc.start()
            videoEncoder = vEnc
            videoInputSurface = inputSurface

            // 2. Configure Audio Capture (Internal Game/App Audio + optional Mic Mixer)
            val audioSetupNote = setupAudioPipeline(projection, settings)

            // 3. Attach VirtualDisplay to MediaCodec Surface
            virtualDisplay = projection.createVirtualDisplay(
                "CutAndLiveScreenRecorder",
                width,
                height,
                dpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                inputSurface,
                null,
                null
            )

            isRecordingFlag.set(true)
            ScreenRecorderBus.update {
                it.copy(
                    isStarting = false,
                    isRecording = true,
                    elapsedSeconds = 0L,
                    timecode = "00:00:00",
                    activeAudioNote = audioSetupNote,
                    statusMessage = "جاري تسجيل الشاشة ($width×$height • ${settings.fps}fps)",
                    errorMessage = null
                )
            }
            updateNotification("جاري تسجيل الشاشة • 00:00:00")

            startEncodingThreads(settings)
            startTimerLoop()
        } catch (e: Throwable) {
            ScreenRecorderBus.update {
                it.copy(
                    isStarting = false,
                    isRecording = false,
                    errorMessage = e.localizedMessage ?: "تعذر بدء تسجيل الشاشة"
                )
            }
            stopRecordingAndShutdown(null)
        }
    }

    @SuppressLint("MissingPermission")
    private fun setupAudioPipeline(
        projection: MediaProjection,
        settings: ScreenRecordSettings
    ): String {
        expectAudioTrack = false
        val mode = settings.audioMode
        if (mode == ScreenRecordAudioMode.NONE) {
            return "تسجيل فيديو صامت (بدون صوت)"
        }

        val hasMicPerm = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasMicPerm) {
            return "لا يوجد إذن RECORD_AUDIO — سيتم تسجيل الفيديو فقط"
        }

        val sampleRate = AUDIO_SAMPLE_RATE
        val stereoMask = AudioFormat.CHANNEL_IN_STEREO
        val encoding = AudioFormat.ENCODING_PCM_16BIT
        val minBufStereo = AudioRecord.getMinBufferSize(sampleRate, stereoMask, encoding)
            .coerceAtLeast(AUDIO_FRAME_BYTES * 2)

        var gotInternal = false
        var gotMic = false

        if (mode.requiresInternalAudio && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching {
                val captureConfig = AudioPlaybackCaptureConfiguration.Builder(projection)
                    .addMatchingUsage(AudioAttributes.USAGE_MEDIA)
                    .addMatchingUsage(AudioAttributes.USAGE_GAME)
                    .addMatchingUsage(AudioAttributes.USAGE_UNKNOWN)
                    .build()
                val audioFormat = AudioFormat.Builder()
                    .setEncoding(encoding)
                    .setSampleRate(sampleRate)
                    .setChannelMask(stereoMask)
                    .build()
                val record = AudioRecord.Builder()
                    .setAudioFormat(audioFormat)
                    .setBufferSizeInBytes(minBufStereo * 2)
                    .setAudioPlaybackCaptureConfig(captureConfig)
                    .build()
                if (record.state == AudioRecord.STATE_INITIALIZED) {
                    record.startRecording()
                    internalAudioRecord = record
                    gotInternal = true
                } else {
                    record.release()
                }
            }
        }

        if (mode.requiresMic) {
            runCatching {
                val micRecord = AudioRecord(
                    MediaRecorder.AudioSource.MIC,
                    sampleRate,
                    AudioFormat.CHANNEL_IN_MONO,
                    encoding,
                    minBufStereo
                )
                if (micRecord.state == AudioRecord.STATE_INITIALIZED) {
                    micRecord.startRecording()
                    micAudioRecord = micRecord
                    gotMic = true
                } else {
                    micRecord.release()
                }
            }
        }

        if (!gotInternal && !gotMic) {
            return if (mode.requiresInternalAudio && Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                "تسجيل الصوت الداخلي يتطلب Android 10+"
            } else {
                "تعذر فتح مصدر الصوت — جاري التسجيل بالفيديو فقط"
            }
        }

        // Configure 48kHz Stereo AAC-LC 192 kbps Audio Encoder
        val aacFormat = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, sampleRate, 2).apply {
            setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
            setInteger(MediaFormat.KEY_BIT_RATE, 192_000)
            setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, AUDIO_FRAME_BYTES * 2)
        }
        val aEnc = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
        aEnc.configure(aacFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        aEnc.start()
        audioEncoder = aEnc
        expectAudioTrack = true

        return when {
            gotInternal && gotMic -> "صوت اللعبة/التطبيق الداخلي + الميكروفون (48kHz)"
            gotInternal -> "صوت اللعبة/التطبيق الداخلي النقي (48kHz)"
            else -> "صوت الميكروفون (48kHz)"
        }
    }

    private fun startEncodingThreads(settings: ScreenRecordSettings) {
        val vEnc = videoEncoder ?: return

        videoDrainThread = Thread({
            val info = MediaCodec.BufferInfo()
            while (isRecordingFlag.get() || !isStoppingFlag.get()) {
                val outIdx = try {
                    vEnc.dequeueOutputBuffer(info, 10_000L)
                } catch (_: Throwable) {
                    break
                }
                when {
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        synchronized(muxerLock) {
                            if (!muxerStarted && videoTrackIndex < 0) {
                                videoTrackIndex = mediaMuxer?.addTrack(vEnc.outputFormat) ?: -1
                                tryStartMuxerLocked()
                            }
                        }
                    }

                    outIdx >= 0 -> {
                        val buffer = vEnc.getOutputBuffer(outIdx)
                        if (buffer != null && info.size > 0 && (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0) {
                            if (firstVideoPtsUs < 0L) firstVideoPtsUs = info.presentationTimeUs
                            synchronized(muxerLock) {
                                if (!muxerStarted && videoTrackIndex >= 0 &&
                                    (info.presentationTimeUs - firstVideoPtsUs) > 700_000L
                                ) {
                                    // Safety fallback: start video-only muxer if audio encoder takes too long
                                    expectAudioTrack = false
                                    tryStartMuxerLocked()
                                }
                                if (muxerStarted && videoTrackIndex >= 0) {
                                    buffer.position(info.offset)
                                    buffer.limit(info.offset + info.size)
                                    runCatching {
                                        mediaMuxer?.writeSampleData(videoTrackIndex, buffer, info)
                                    }
                                }
                            }
                        }
                        runCatching { vEnc.releaseOutputBuffer(outIdx, false) }
                        if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break
                    }

                    else -> {
                        if (isStoppingFlag.get() && !isRecordingFlag.get()) break
                    }
                }
            }
        }, "ScreenRec-VideoDrain").apply { start() }

        val aEnc = audioEncoder
        if (aEnc != null) {
            audioPumpThread = Thread({
                val sampleFrames = AUDIO_FRAMES_PER_CHUNK
                val internalShortBuf = ShortArray(sampleFrames * 2)
                val micShortBuf = ShortArray(sampleFrames)
                val mixedByteBuf = ByteBuffer.allocate(sampleFrames * 4).order(ByteOrder.LITTLE_ENDIAN)
                val internalBytes = ByteArray(sampleFrames * 4)
                val micBytes = ByteArray(sampleFrames * 2)

                val internalGain = settings.internalGain.coerceIn(0.2f, 2.0f)
                val micGain = settings.micGain.coerceIn(0.2f, 2.0f)
                val startNs = System.nanoTime()

                while (isRecordingFlag.get()) {
                    val intRec = internalAudioRecord
                    val micRec = micAudioRecord

                    var intReadBytes = 0
                    if (intRec != null) {
                        intReadBytes = runCatching {
                            intRec.read(internalBytes, 0, internalBytes.size)
                        }.getOrDefault(0).coerceAtLeast(0)
                    }

                    var micReadBytes = 0
                    if (micRec != null) {
                        micReadBytes = runCatching {
                            micRec.read(micBytes, 0, micBytes.size)
                        }.getOrDefault(0).coerceAtLeast(0)
                    }

                    val framesFromInt = intReadBytes / 4
                    val framesFromMic = micReadBytes / 2
                    val frames = maxOf(framesFromInt, framesFromMic)
                    if (frames <= 0) continue

                    ByteBuffer.wrap(internalBytes, 0, intReadBytes)
                        .order(ByteOrder.LITTLE_ENDIAN)
                        .asShortBuffer()
                        .get(internalShortBuf, 0, framesFromInt * 2)
                    ByteBuffer.wrap(micBytes, 0, micReadBytes)
                        .order(ByteOrder.LITTLE_ENDIAN)
                        .asShortBuffer()
                        .get(micShortBuf, 0, framesFromMic)

                    mixedByteBuf.clear()
                    for (i in 0 until frames) {
                        val intL = if (i < framesFromInt) internalShortBuf[i * 2] * internalGain else 0f
                        val intR = if (i < framesFromInt) internalShortBuf[i * 2 + 1] * internalGain else 0f
                        val mic = if (i < framesFromMic) micShortBuf[i] * micGain else 0f
                        val outL = (intL + mic).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                        val outR = (intR + mic).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                        mixedByteBuf.putShort(outL)
                        mixedByteBuf.putShort(outR)
                    }
                    mixedByteBuf.flip()

                    val inIdx = try {
                        aEnc.dequeueInputBuffer(10_000L)
                    } catch (_: Throwable) {
                        break
                    }
                    if (inIdx >= 0) {
                        val dst = aEnc.getInputBuffer(inIdx)
                        if (dst != null) {
                            dst.clear()
                            val size = mixedByteBuf.remaining().coerceAtMost(dst.remaining())
                            dst.put(mixedByteBuf.array(), 0, size)
                            val ptsUs = (System.nanoTime() - startNs) / 1_000L
                            runCatching { aEnc.queueInputBuffer(inIdx, 0, size, ptsUs, 0) }
                        }
                    }
                }

                // Signal end of audio stream
                runCatching {
                    val eosIdx = aEnc.dequeueInputBuffer(10_000L)
                    if (eosIdx >= 0) {
                        aEnc.queueInputBuffer(eosIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                    }
                }
            }, "ScreenRec-AudioPump").apply { start() }

            audioDrainThread = Thread({
                val info = MediaCodec.BufferInfo()
                while (isRecordingFlag.get() || !isStoppingFlag.get()) {
                    val outIdx = try {
                        aEnc.dequeueOutputBuffer(info, 10_000L)
                    } catch (_: Throwable) {
                        break
                    }
                    when {
                        outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            synchronized(muxerLock) {
                                if (!muxerStarted && audioTrackIndex < 0) {
                                    audioTrackIndex = mediaMuxer?.addTrack(aEnc.outputFormat) ?: -1
                                    tryStartMuxerLocked()
                                }
                            }
                        }

                        outIdx >= 0 -> {
                            val buffer = aEnc.getOutputBuffer(outIdx)
                            if (buffer != null && info.size > 0 && (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0) {
                                synchronized(muxerLock) {
                                    if (muxerStarted && audioTrackIndex >= 0) {
                                        buffer.position(info.offset)
                                        buffer.limit(info.offset + info.size)
                                        runCatching {
                                            mediaMuxer?.writeSampleData(audioTrackIndex, buffer, info)
                                        }
                                    }
                                }
                            }
                            runCatching { aEnc.releaseOutputBuffer(outIdx, false) }
                            if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break
                        }

                        else -> {
                            if (isStoppingFlag.get() && !isRecordingFlag.get()) break
                        }
                    }
                }
            }, "ScreenRec-AudioDrain").apply { start() }
        }
    }

    private fun tryStartMuxerLocked() {
        if (muxerStarted) return
        val videoReady = videoTrackIndex >= 0
        val audioReady = !expectAudioTrack || audioTrackIndex >= 0
        if (videoReady && audioReady) {
            runCatching {
                mediaMuxer?.start()
                muxerStarted = true
            }
        }
    }

    private fun startTimerLoop() {
        timerJob?.cancel()
        timerJob = serviceScope.launch {
            var elapsed = 0L
            while (isRecordingFlag.get()) {
                delay(1_000L)
                if (!isRecordingFlag.get()) break
                elapsed += 1L
                val tc = formatTimecode(elapsed)
                ScreenRecorderBus.update {
                    it.copy(elapsedSeconds = elapsed, timecode = tc)
                }
                updateNotification("جاري تسجيل الشاشة • $tc")
            }
        }
    }

    private fun stopRecordingAndShutdown(statusNote: String?) {
        if (!isStoppingFlag.compareAndSet(false, true)) return
        countdownJob?.cancel()
        timerJob?.cancel()
        isRecordingFlag.set(false)

        runCatching { videoEncoder?.signalEndOfInputStream() }
        runCatching { audioPumpThread?.join(1_500L) }
        runCatching { videoDrainThread?.join(1_500L) }
        runCatching { audioDrainThread?.join(1_500L) }

        runCatching { virtualDisplay?.release() }
        virtualDisplay = null

        runCatching { internalAudioRecord?.stop() }
        runCatching { internalAudioRecord?.release() }
        internalAudioRecord = null

        runCatching { micAudioRecord?.stop() }
        runCatching { micAudioRecord?.release() }
        micAudioRecord = null

        runCatching { videoEncoder?.stop() }
        runCatching { videoEncoder?.release() }
        videoEncoder = null

        runCatching { videoInputSurface?.release() }
        videoInputSurface = null

        runCatching { audioEncoder?.stop() }
        runCatching { audioEncoder?.release() }
        audioEncoder = null

        synchronized(muxerLock) {
            if (muxerStarted) {
                runCatching { mediaMuxer?.stop() }
            }
            runCatching { mediaMuxer?.release() }
            mediaMuxer = null
            muxerStarted = false
        }

        runCatching { mediaProjection?.unregisterCallback(projectionCallback) }
        runCatching { mediaProjection?.stop() }
        mediaProjection = null

        val savedPath = outputFile?.takeIf { it.exists() && it.length() > 1024L }?.absolutePath
        val recordings = ScreenRecorderStorage.listRecordings(this)
        ScreenRecorderBus.update {
            it.copy(
                isStarting = false,
                isRecording = false,
                countdownRemaining = 0,
                lastRecordedPath = savedPath ?: it.lastRecordedPath,
                recordings = recordings,
                statusMessage = if (savedPath != null) statusNote ?: "تم حفظ التسجيل بنجاح" else it.statusMessage
            )
        }

        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun computeCaptureDimensions(shortSideTarget: Int): Triple<Int, Int, Int> {
        val wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val rawW: Int
        val rawH: Int
        val dpi: Int
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = wm.maximumWindowMetrics.bounds
            rawW = bounds.width().coerceAtLeast(1)
            rawH = bounds.height().coerceAtLeast(1)
            dpi = resources.displayMetrics.densityDpi
        } else {
            val metrics = DisplayMetrics()
            @Suppress("DEPRECATION")
            wm.defaultDisplay.getRealMetrics(metrics)
            rawW = metrics.widthPixels.coerceAtLeast(1)
            rawH = metrics.heightPixels.coerceAtLeast(1)
            dpi = metrics.densityDpi
        }

        val isLandscape = rawW >= rawH
        val targetShort = minOf(shortSideTarget, minOf(rawW, rawH).coerceAtLeast(480))
        val ratio = if (isLandscape) rawW.toFloat() / rawH.toFloat() else rawH.toFloat() / rawW.toFloat()
        val targetLong = (targetShort * ratio).toInt()

        val outW = (if (isLandscape) targetLong else targetShort).let { if (it % 2 == 0) it else it - 1 }
        val outH = (if (isLandscape) targetShort else targetLong).let { if (it % 2 == 0) it else it - 1 }
        return Triple(outW.coerceAtLeast(320), outH.coerceAtLeast(320), dpi)
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                "مسجل الشاشة - Cut And Live",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "إشعار تسجيل الشاشة والصوت الداخلي"
                setShowBadge(false)
            }
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(text: String, showStop: Boolean): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPi = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("تسجيل الشاشة المباشر")
            .setContentText(text)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openPi)
            .setPriority(NotificationCompat.PRIORITY_LOW)

        if (showStop) {
            val stopIntent = Intent(this, ScreenRecordService::class.java).apply {
                action = ACTION_STOP
            }
            val stopPi = PendingIntent.getService(
                this,
                1,
                stopIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(android.R.drawable.ic_media_pause, "إيقاف وحفظ", stopPi)
        }

        return builder.build()
    }

    private fun updateNotification(text: String) {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(NOTIF_ID, buildNotification(text, showStop = true))
    }

    private fun formatTimecode(totalSeconds: Long): String {
        val h = totalSeconds / 3600L
        val m = (totalSeconds % 3600L) / 60L
        val s = totalSeconds % 60L
        return String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
    }

    companion object {
        const val ACTION_START = "com.example.recorder.ACTION_START"
        const val ACTION_STOP = "com.example.recorder.ACTION_STOP"
        const val EXTRA_RESULT_CODE = "extra_result_code"
        const val EXTRA_RESULT_DATA = "extra_result_data"

        private const val CHANNEL_ID = "cut_and_live_screen_recorder"
        private const val NOTIF_ID = 4102
        private const val AUDIO_SAMPLE_RATE = 48_000
        private const val AUDIO_FRAMES_PER_CHUNK = 1_024
        private const val AUDIO_FRAME_BYTES = AUDIO_FRAMES_PER_CHUNK * 4

        fun startService(context: Context, resultCode: Int, data: Intent) {
            val intent = Intent(context, ScreenRecordService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_RESULT_CODE, resultCode)
                putExtra(EXTRA_RESULT_DATA, data)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun stopService(context: Context) {
            val intent = Intent(context, ScreenRecordService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }
}
