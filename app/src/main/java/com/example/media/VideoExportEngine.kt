package com.example.media

import android.content.Context
import android.media.MediaCodecList
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Contrast
import androidx.media3.effect.FrameDropEffect
import androidx.media3.effect.HslAdjustment
import androidx.media3.effect.Presentation
import androidx.media3.effect.ScaleAndRotateTransformation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import com.example.R
import com.example.model.BgmAudioTrack
import com.example.model.ClipTransitionType
import com.example.model.ExportUiState
import com.example.model.SoundEffectItem
import com.example.model.TimelineClip
import com.example.model.VideoFilterPreset
import com.example.model.VideoProject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import kotlin.math.roundToInt

/**
 * Simple PCM16 gain processor so background music mixing respects user volume.
 */
@OptIn(UnstableApi::class)
private class GainAudioProcessor(private val gain: Float) : BaseAudioProcessor() {
    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        return if (inputAudioFormat.encoding == androidx.media3.common.C.ENCODING_PCM_16BIT) {
            inputAudioFormat
        } else {
            AudioProcessor.AudioFormat.NOT_SET
        }
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return
        val out = replaceOutputBuffer(remaining)
        val clampedGain = gain.coerceIn(0f, 1.5f)
        while (inputBuffer.remaining() >= 2) {
            val sample = inputBuffer.short
            val scaled = (sample * clampedGain).roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            out.putShort(scaled)
        }
        out.flip()
    }
}

/**
 * Real Jetpack Media3 Transformer export pipeline.
 * Supports multi-clip video/image sequences, trims, aspect ratio scaling, color filters,
 * and background music track mixing with audio trimming & looping.
 */
@OptIn(UnstableApi::class)
class VideoExportEngine(private val context: Context) {

    private val _exportState = MutableStateFlow<ExportUiState>(ExportUiState.Idle)
    val exportState: StateFlow<ExportUiState> = _exportState.asStateFlow()

    private val mainHandler = Handler(Looper.getMainLooper())
    private var activeTransformer: Transformer? = null
    private var progressRunnable: Runnable? = null

    fun resetState() {
        _exportState.value = ExportUiState.Idle
    }

    fun cancelExport() {
        mainHandler.post {
            progressRunnable?.let { mainHandler.removeCallbacks(it) }
            activeTransformer?.cancel()
            activeTransformer = null
            _exportState.value = ExportUiState.Idle
        }
    }

    fun exportProject(
        project: VideoProject,
        resolutionHeight: Int,
        targetFps: Int,
        bitrateMbps: Int = recommendedBitrateMbps(resolutionHeight, targetFps),
        useHevc: Boolean = false
    ) {
        if (project.clips.isEmpty()) {
            _exportState.value = ExportUiState.Failed("أضف مقطعاً واحداً على الأقل قبل التصدير")
            return
        }

        val exportDir = File(context.filesDir, "exports").apply { mkdirs() }
        val safeTitle = project.title.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifEmpty { "cut_and_live" }
        val outputFile = File(exportDir, "${safeTitle}_${System.currentTimeMillis()}.mp4")
        val outputPath = outputFile.absolutePath

        _exportState.value = ExportUiState.Exporting(progressPercent = 2, outputPath = outputPath)

        mainHandler.post {
            try {
                val editedItems = project.clips.mapIndexed { idx, clip ->
                    val prevClip = project.clips.getOrNull(idx - 1)
                    val inTrans = prevClip?.let { ClipTransitionType.fromId(it.transitionId) } ?: ClipTransitionType.NONE
                    val inDur = prevClip?.transitionDurationMs ?: 600L
                    buildEditedMediaItem(
                        clip = clip,
                        project = project,
                        resolutionHeight = resolutionHeight,
                        targetFps = targetFps,
                        inTransition = inTrans,
                        inTransitionDurationMs = inDur
                    )
                }

                val hasVideoClips = project.clips.any { !it.isImage }
                val videoSequence = if (hasVideoClips) {
                    EditedMediaItemSequence.withAudioAndVideoFrom(editedItems)
                } else {
                    EditedMediaItemSequence.withVideoFrom(editedItems)
                }

                val sequences = mutableListOf(videoSequence)
                val bgm = project.bgmTrack
                if (bgm != null && !project.masterMute && bgm.volume > 0.01f) {
                    sequences.add(buildBgmSequence(bgm))
                }
                if (!project.masterMute && project.soundEffects.isNotEmpty()) {
                    sequences.addAll(buildSfxSequences(project.soundEffects))
                }

                val composition = Composition.Builder(sequences).build()
                val safeBitrateBps = bitrateMbps.coerceIn(2, 80) * 1_000_000
                val videoMimeType = if (useHevc && supportsCodec(MimeTypes.VIDEO_H265, resolutionHeight, targetFps)) {
                    MimeTypes.VIDEO_H265
                } else {
                    MimeTypes.VIDEO_H264
                }

                val encoderFactory = DefaultEncoderFactory.Builder(context)
                    .setRequestedVideoEncoderSettings(
                        VideoEncoderSettings.Builder()
                            .setBitrate(safeBitrateBps)
                            .build()
                    )
                    .setEnableFallback(true)
                    .build()

                val transformer = Transformer.Builder(context)
                    .setVideoMimeType(videoMimeType)
                    .setEncoderFactory(encoderFactory)
                    .addListener(object : Transformer.Listener {
                        override fun onCompleted(composition: Composition, result: ExportResult) {
                            progressRunnable?.let { mainHandler.removeCallbacks(it) }
                            activeTransformer = null
                            val size = outputFile.length().coerceAtLeast(result.fileSizeBytes)
                            _exportState.value = ExportUiState.Completed(
                                outputPath = outputPath,
                                fileSizeBytes = size
                            )
                        }

                        override fun onError(
                            composition: Composition,
                            result: ExportResult,
                            exception: ExportException
                        ) {
                            progressRunnable?.let { mainHandler.removeCallbacks(it) }
                            activeTransformer = null
                            _exportState.value = ExportUiState.Failed(
                                exception.localizedMessage ?: "تعذر تصدير الفيديو عبر Media3"
                            )
                        }
                    })
                    .build()

                activeTransformer = transformer
                transformer.start(composition, outputPath)
                startProgressPolling(transformer, outputPath)
            } catch (t: Throwable) {
                _exportState.value = ExportUiState.Failed(
                    t.localizedMessage ?: "حدث خطأ غير متوقع أثناء التصدير"
                )
            }
        }
    }

    fun mergeTwoClips(
        first: TimelineClip,
        second: TimelineClip,
        project: VideoProject,
        onComplete: (Result<File>) -> Unit
    ) {
        val mergedDir = File(context.filesDir, "merged").apply { mkdirs() }
        val outputFile = File(mergedDir, "merged_${System.currentTimeMillis()}.mp4")
        val outputPath = outputFile.absolutePath

        mainHandler.post {
            try {
                val clipsToMerge = listOf(first, second)
                val items = clipsToMerge.mapIndexed { idx, clip ->
                    val prevClip = clipsToMerge.getOrNull(idx - 1)
                    val inTrans = prevClip?.let { ClipTransitionType.fromId(it.transitionId) } ?: ClipTransitionType.NONE
                    val inDur = prevClip?.transitionDurationMs ?: 600L
                    buildEditedMediaItem(
                        clip = clip,
                        project = project,
                        resolutionHeight = 720,
                        targetFps = 30,
                        inTransition = inTrans,
                        inTransitionDurationMs = inDur
                    )
                }
                val hasAudio = clipsToMerge.any { !it.isImage }
                val sequence = if (hasAudio) {
                    EditedMediaItemSequence.withAudioAndVideoFrom(items)
                } else {
                    EditedMediaItemSequence.withVideoFrom(items)
                }
                val composition = Composition.Builder(listOf(sequence)).build()
                val transformer = Transformer.Builder(context)
                    .setVideoMimeType(MimeTypes.VIDEO_H264)
                    .addListener(object : Transformer.Listener {
                        override fun onCompleted(composition: Composition, result: ExportResult) {
                            onComplete(Result.success(outputFile))
                        }

                        override fun onError(
                            composition: Composition,
                            result: ExportResult,
                            exception: ExportException
                        ) {
                            onComplete(Result.failure(exception))
                        }
                    })
                    .build()
                transformer.start(composition, outputPath)
            } catch (t: Throwable) {
                onComplete(Result.failure(t))
            }
        }
    }

    private fun buildBgmSequence(bgm: BgmAudioTrack): EditedMediaItemSequence {
        val bgmMediaItem = MediaItem.Builder()
            .setUri(Uri.parse(bgm.uriString))
            .setClippingConfiguration(
                MediaItem.ClippingConfiguration.Builder()
                    .setStartPositionMs(bgm.trimStartMs.coerceAtLeast(0L))
                    .setEndPositionMs(bgm.trimEndMs.coerceAtLeast(bgm.trimStartMs + 500L))
                    .build()
            )
            .build()

        val editedAudio = EditedMediaItem.Builder(bgmMediaItem)
            .setEffects(Effects(listOf(GainAudioProcessor(bgm.volume)), emptyList()))
            .build()

        return EditedMediaItemSequence.withAudioFrom(listOf(editedAudio))
            .buildUpon()
            .setIsLooping(true)
            .build()
    }

    private fun buildSfxSequences(soundEffects: List<SoundEffectItem>): List<EditedMediaItemSequence> {
        val active = soundEffects.filter { it.volume > 0.01f }.sortedBy { it.startMs }
        if (active.isEmpty()) return emptyList()

        // Partition non-overlapping SFX into parallel sequences so startMs timing stays accurate
        val lanes = mutableListOf<MutableList<SoundEffectItem>>()
        for (sfx in active) {
            val targetLane = lanes.firstOrNull { lane ->
                val prev = lane.last()
                prev.startMs + prev.durationMs <= sfx.startMs
            }
            if (targetLane != null) {
                targetLane.add(sfx)
            } else {
                lanes.add(mutableListOf(sfx))
            }
        }

        return lanes.mapIndexedNotNull { laneIdx, laneItems ->
            val items = mutableListOf<EditedMediaItem>()
            var cursorMs = 0L
            for ((idx, sfx) in laneItems.withIndex()) {
                val gapMs = (sfx.startMs - cursorMs).coerceAtLeast(0L)
                if (gapMs >= 50L) {
                    val gapUri = SoundEffectsSynthesizer.createSilenceWavFile(
                        context = context,
                        durationMs = gapMs,
                        tag = "l${laneIdx}_i$idx"
                    )
                    val gapItem = EditedMediaItem.Builder(MediaItem.fromUri(gapUri))
                        .setEffects(Effects(listOf(GainAudioProcessor(0f)), emptyList()))
                        .build()
                    items.add(gapItem)
                    cursorMs += gapMs
                }
                val sfxMedia = MediaItem.fromUri(Uri.parse(sfx.uriString))
                val sfxItem = EditedMediaItem.Builder(sfxMedia)
                    .setEffects(Effects(listOf(GainAudioProcessor(sfx.volume)), emptyList()))
                    .build()
                items.add(sfxItem)
                cursorMs += sfx.durationMs.coerceAtLeast(250L)
            }
            if (items.isEmpty()) null else EditedMediaItemSequence.withAudioFrom(items)
        }
    }

    private fun startProgressPolling(transformer: Transformer, outputPath: String) {
        val holder = ProgressHolder()
        val runnable = object : Runnable {
            override fun run() {
                val currentTransformer = activeTransformer ?: return
                val state = currentTransformer.getProgress(holder)
                if (state == Transformer.PROGRESS_STATE_AVAILABLE) {
                    _exportState.value = ExportUiState.Exporting(
                        progressPercent = holder.progress.coerceIn(1, 99),
                        outputPath = outputPath
                    )
                }
                if (state != Transformer.PROGRESS_STATE_NOT_STARTED) {
                    mainHandler.postDelayed(this, 300L)
                }
            }
        }
        progressRunnable = runnable
        mainHandler.postDelayed(runnable, 250L)
    }

    private fun buildEditedMediaItem(
        clip: TimelineClip,
        project: VideoProject,
        resolutionHeight: Int,
        targetFps: Int,
        inTransition: ClipTransitionType = ClipTransitionType.NONE,
        inTransitionDurationMs: Long = 600L
    ): EditedMediaItem {
        val resolvedUri = resolveClipUri(clip)
        val mediaItemBuilder = MediaItem.Builder().setUri(resolvedUri)

        if (clip.isImage) {
            mediaItemBuilder.setImageDurationMs(clip.effectiveDurationMs.coerceAtLeast(1500L))
        } else {
            mediaItemBuilder.setClippingConfiguration(
                MediaItem.ClippingConfiguration.Builder()
                    .setStartPositionMs(clip.trimStartMs.coerceAtLeast(0L))
                    .setEndPositionMs(clip.trimEndMs.coerceAtLeast(clip.trimStartMs + 500L))
                    .build()
            )
        }

        val videoEffects = buildList<Effect> {
            val targetRatio = project.aspectRatio.widthRatio / project.aspectRatio.heightRatio
            add(Presentation.createForAspectRatio(targetRatio, Presentation.LAYOUT_SCALE_TO_FIT))
            add(Presentation.createForHeight(resolutionHeight))
            if (!clip.isImage) {
                add(FrameDropEffect.createDefaultFrameDropEffect(targetFps.toFloat()))
            }

            if (clip.rotationDegrees != 0f) {
                add(
                    ScaleAndRotateTransformation.Builder()
                        .setRotationDegrees(clip.rotationDegrees)
                        .build()
                )
            }

            val filter = project.filterPreset
            if (filter != VideoFilterPreset.ORIGINAL) {
                if (filter.contrastDelta != 0f) {
                    add(Contrast(filter.contrastDelta))
                }
                if (filter.saturationDelta != 0f || filter.hueShift != 0f) {
                    add(
                        HslAdjustment.Builder()
                            .adjustSaturation(filter.saturationDelta)
                            .adjustHue(filter.hueShift)
                            .build()
                    )
                }
            }

            if (project.chromaKey.enabled) {
                add(
                    ChromaKeyGlEffect(
                        settings = project.chromaKey,
                        backgroundStyle = project.backgroundStyle,
                        transparentBackground = false
                    )
                )
            }

            val outTransition = ClipTransitionType.fromId(clip.transitionId)
            if (inTransition != ClipTransitionType.NONE || outTransition != ClipTransitionType.NONE) {
                add(
                    VideoTransitionGlEffect(
                        inTransition = inTransition,
                        inDurationMs = inTransitionDurationMs,
                        outTransition = outTransition,
                        outDurationMs = clip.transitionDurationMs,
                        clipDurationMs = clip.effectiveDurationMs
                    )
                )
            }
        }

        val effectiveVideoVolume = (project.musicVolume * clip.volume).coerceIn(0f, 1f)
        val muteVideoAudio = project.masterMute || effectiveVideoVolume <= 0.01f || clip.isImage
        val audioProcessors = if (!muteVideoAudio && effectiveVideoVolume < 0.99f) {
            listOf(GainAudioProcessor(effectiveVideoVolume))
        } else {
            emptyList()
        }

        val itemBuilder = EditedMediaItem.Builder(mediaItemBuilder.build())
            .setEffects(Effects(audioProcessors, videoEffects))
            .setRemoveAudio(muteVideoAudio)

        if (clip.isImage) {
            itemBuilder.setFrameRate(targetFps)
        }

        return itemBuilder.build()
    }

    private fun resolveClipUri(clip: TimelineClip): Uri {
        if (clip.drawableResName != null) {
            val resId = when (clip.drawableResName) {
                "img_sample_gaming" -> R.drawable.img_sample_gaming
                "img_sample_vlog" -> R.drawable.img_sample_vlog
                else -> R.drawable.img_studio_hero
            }
            val cacheFile = File(context.cacheDir, "${clip.drawableResName}.jpg")
            if (!cacheFile.exists()) {
                context.resources.openRawResource(resId).use { input ->
                    FileOutputStream(cacheFile).use { output ->
                        input.copyTo(output)
                    }
                }
            }
            return Uri.fromFile(cacheFile)
        }
        return Uri.parse(clip.uriString)
    }

    private fun supportsCodec(mimeType: String, height: Int, fps: Int): Boolean {
        return runCatching {
            val list = MediaCodecList(MediaCodecList.REGULAR_CODECS)
            list.codecInfos.any { info ->
                info.isEncoder && info.supportedTypes.any { it.equals(mimeType, ignoreCase = true) } &&
                    runCatching {
                        val caps = info.getCapabilitiesForType(mimeType).videoCapabilities ?: return@runCatching false
                        val width = (height * 16) / 9
                        caps.areSizeAndRateSupported(width, height, fps.toDouble())
                    }.getOrDefault(false)
            }
        }.getOrDefault(false)
    }

    companion object {
        fun recommendedBitrateMbps(resolutionHeight: Int, fps: Int): Int = when {
            resolutionHeight >= 2160 && fps >= 60 -> 55
            resolutionHeight >= 2160 -> 35
            resolutionHeight >= 1080 && fps >= 60 -> 18
            resolutionHeight >= 1080 -> 12
            fps >= 60 -> 9
            else -> 6
        }

        fun is4k60SupportedOnDevice(): Boolean = runCatching {
            val list = MediaCodecList(MediaCodecList.REGULAR_CODECS)
            list.codecInfos.any { info ->
                info.isEncoder && info.supportedTypes.any {
                    it.equals(MimeTypes.VIDEO_H264, ignoreCase = true) ||
                        it.equals(MimeTypes.VIDEO_H265, ignoreCase = true)
                } && runCatching {
                    val mime = info.supportedTypes.firstOrNull {
                        it.equals(MimeTypes.VIDEO_H264, ignoreCase = true) ||
                            it.equals(MimeTypes.VIDEO_H265, ignoreCase = true)
                    } ?: return@runCatching false
                    val caps = info.getCapabilitiesForType(mime).videoCapabilities ?: return@runCatching false
                    caps.areSizeAndRateSupported(3840, 2160, 60.0)
                }.getOrDefault(false)
            }
        }.getOrDefault(false)
    }
}
