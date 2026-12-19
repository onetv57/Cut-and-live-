package com.example.recorder

import android.content.ContentValues
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.example.model.ScreenRecordingItem
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ScreenRecorderStorage {

    fun recordingsDir(context: Context): File =
        File(context.applicationContext.filesDir, "recordings").apply { mkdirs() }

    fun createNewOutputFile(context: Context): File {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        return File(recordingsDir(context), "ScreenRec_$stamp.mp4")
    }

    fun listRecordings(context: Context): List<ScreenRecordingItem> {
        val dir = recordingsDir(context)
        val files = dir.listFiles { f -> f.isFile && f.extension.equals("mp4", ignoreCase = true) && f.length() > 1024L }
            ?: return emptyList()

        return files
            .sortedByDescending { it.lastModified() }
            .map { file ->
                ScreenRecordingItem(
                    filePath = file.absolutePath,
                    fileName = file.name,
                    durationMs = queryDurationMs(file),
                    sizeBytes = file.length(),
                    createdAtMs = file.lastModified()
                )
            }
    }

    fun deleteRecording(filePath: String): Boolean {
        val file = File(filePath)
        return file.exists() && file.delete()
    }

    /**
     * Copies a recorded MP4 into the public Movies/CutAndLive gallery folder using zero-permission
     * MediaStore on Android 10+.
     */
    fun saveToGallery(context: Context, filePath: String): Result<Uri> = runCatching {
        val sourceFile = File(filePath)
        require(sourceFile.exists() && sourceFile.length() > 0L) { "ملف التسجيل غير موجود" }

        val values = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, sourceFile.name)
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/CutAndLive")
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
        }

        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
            ?: error("تعذر إنشاء سجل الفيديو في المعرض")

        try {
            resolver.openOutputStream(uri)?.use { out ->
                sourceFile.inputStream().use { input -> input.copyTo(out) }
            } ?: error("تعذر الكتابة إلى المعرض")

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Video.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            uri
        } catch (e: Throwable) {
            resolver.delete(uri, null, null)
            throw e
        }
    }

    private fun queryDurationMs(file: File): Long {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(file.absolutePath)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        } catch (_: Throwable) {
            0L
        } finally {
            runCatching { retriever.release() }
        }
    }
}
