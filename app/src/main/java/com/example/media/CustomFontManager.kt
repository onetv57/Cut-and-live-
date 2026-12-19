package com.example.media

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.ui.text.font.FontFamily
import com.example.model.CustomFontItem
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.CairoFontFamily
import com.example.ui.theme.ChangaFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.TajawalFontFamily
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * Manages built-in bundled Arabic/Studio fonts and user-imported .ttf / .otf custom font files.
 * Files are copied into app-private storage (filesDir/custom_fonts/) and validated via Typeface.createFromFile().
 */
class CustomFontManager(private val context: Context) {

    private val fontsDir: File = File(context.filesDir, "custom_fonts").apply { mkdirs() }
    private val manifestFile: File = File(fontsDir, "fonts_manifest.json")
    private val typefaceCache = ConcurrentHashMap<String, FontFamily>()

    fun getBuiltInFonts(): List<CustomFontItem> = listOf(
        CustomFontItem(
            id = ID_CAIRO,
            displayName = "القاهرة (Cairo)",
            formatLabel = "مدمج",
            isBuiltIn = true
        ),
        CustomFontItem(
            id = ID_TAJAWAL,
            displayName = "تجول (Tajawal)",
            formatLabel = "مدمج",
            isBuiltIn = true
        ),
        CustomFontItem(
            id = ID_AMIRI,
            displayName = "الأميري (Amiri)",
            formatLabel = "نسخ",
            isBuiltIn = true
        ),
        CustomFontItem(
            id = ID_CHANGA,
            displayName = "تشانجا (Changa)",
            formatLabel = "عنوان",
            isBuiltIn = true
        ),
        CustomFontItem(
            id = ID_MONO,
            displayName = "تقني (Mono)",
            formatLabel = "PRISM",
            isBuiltIn = true
        ),
        CustomFontItem(
            id = ID_SYSTEM,
            displayName = "النظام الافتراضي",
            formatLabel = "نظام",
            isBuiltIn = true
        )
    )

    fun loadAllFonts(): List<CustomFontItem> = getBuiltInFonts() + loadImportedFonts()

    fun loadImportedFonts(): List<CustomFontItem> {
        if (!manifestFile.exists()) return emptyList()
        return runCatching {
            val raw = manifestFile.readText(Charsets.UTF_8)
            val arr = JSONArray(raw)
            val result = mutableListOf<CustomFontItem>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val path = obj.optString("filePath")
                val file = File(path)
                if (path.isNotBlank() && file.exists() && file.length() > 0L) {
                    result.add(
                        CustomFontItem(
                            id = obj.optString("id"),
                            displayName = obj.optString("displayName"),
                            formatLabel = obj.optString("formatLabel", "TTF"),
                            filePath = path,
                            isBuiltIn = false,
                            addedAtMs = obj.optLong("addedAtMs", 0L)
                        )
                    )
                }
            }
            result.sortedByDescending { it.addedAtMs }
        }.getOrDefault(emptyList())
    }

    fun importFontFromUri(uri: Uri): Result<CustomFontItem> {
        val originalName = queryDisplayName(uri) ?: "custom_font.ttf"
        val lower = originalName.lowercase()
        val ext = when {
            lower.endsWith(".otf") -> "otf"
            lower.endsWith(".ttf") -> "ttf"
            lower.endsWith(".ttc") -> "ttc"
            else -> {
                // Attempt to detect magic bytes if file manager omitted extension
                val guessed = detectFontExtension(uri)
                guessed ?: return Result.failure(
                    IllegalArgumentException("يرجى اختيار ملف خط صالح بصيغة TTF أو OTF")
                )
            }
        }

        val id = "font_${UUID.randomUUID().toString().take(8)}"
        val targetFile = File(fontsDir, "$id.$ext")

        return try {
            val maxFontBytes = 25L * 1024L * 1024L // 25 MB safety limit
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(targetFile).use { output ->
                    val buffer = ByteArray(8 * 1024)
                    var totalRead = 0L
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        totalRead += read
                        if (totalRead > maxFontBytes) {
                            targetFile.delete()
                            return Result.failure(
                                IllegalArgumentException("حجم ملف الخط كبير جداً (الحد الأقصى 25 ميجابايت)")
                            )
                        }
                        output.write(buffer, 0, read)
                    }
                }
            } ?: return Result.failure(
                IllegalStateException("تعذر قراءة ملف الخط المحدد")
            )

            // Validate that Android's font engine can genuinely load the font file
            val typeface = runCatching { Typeface.createFromFile(targetFile) }.getOrNull()
            if (typeface == null || targetFile.length() < 128L) {
                targetFile.delete()
                return Result.failure(
                    IllegalArgumentException("ملف الخط تالف أو غير مدعوم على النظام")
                )
            }

            val cleanName = originalName
                .substringBeforeLast(".")
                .replace(Regex("[_\\-]+"), " ")
                .trim()
                .take(40)
                .ifEmpty { "خط مستورد" }

            val item = CustomFontItem(
                id = id,
                displayName = cleanName,
                formatLabel = ext.uppercase(),
                filePath = targetFile.absolutePath,
                isBuiltIn = false,
                addedAtMs = System.currentTimeMillis()
            )

            val updated = listOf(item) + loadImportedFonts()
            saveManifest(updated)
            typefaceCache[id] = FontFamily(typeface)
            Result.success(item)
        } catch (t: Throwable) {
            runCatching { targetFile.delete() }
            Result.failure(
                IllegalArgumentException(t.localizedMessage ?: "تعذر استيراد الخط")
            )
        }
    }

    fun deleteFont(fontId: String): List<CustomFontItem> {
        val current = loadImportedFonts()
        val toDelete = current.find { it.id == fontId }
        if (toDelete?.filePath != null) {
            runCatching { File(toDelete.filePath).delete() }
        }
        typefaceCache.remove(fontId)
        val remaining = current.filterNot { it.id == fontId }
        saveManifest(remaining)
        return getBuiltInFonts() + remaining
    }

    fun resolveFontFamily(fontId: String?, allFonts: List<CustomFontItem> = loadAllFonts()): FontFamily {
        if (fontId.isNullOrBlank()) return CairoFontFamily
        return when (fontId) {
            ID_CAIRO -> CairoFontFamily
            ID_TAJAWAL -> TajawalFontFamily
            ID_AMIRI -> AmiriFontFamily
            ID_CHANGA -> ChangaFontFamily
            ID_MONO -> JetBrainsMonoFontFamily
            ID_SYSTEM -> FontFamily.Default
            else -> {
                typefaceCache[fontId]?.let { return it }
                val match = allFonts.find { it.id == fontId }
                val path = match?.filePath
                if (path != null) {
                    val file = File(path)
                    if (file.exists()) {
                        val loaded = runCatching {
                            FontFamily(Typeface.createFromFile(file))
                        }.getOrNull()
                        if (loaded != null) {
                            typefaceCache[fontId] = loaded
                            return loaded
                        }
                    }
                }
                CairoFontFamily
            }
        }
    }

    fun getFontFile(fontId: String?): File? {
        if (fontId.isNullOrBlank()) return null
        val path = loadImportedFonts().find { it.id == fontId }?.filePath ?: return null
        val file = File(path)
        return if (file.exists()) file else null
    }

    private fun saveManifest(items: List<CustomFontItem>) {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject()
                    .put("id", item.id)
                    .put("displayName", item.displayName)
                    .put("formatLabel", item.formatLabel)
                    .put("filePath", item.filePath ?: "")
                    .put("addedAtMs", item.addedAtMs)
            )
        }
        manifestFile.writeText(arr.toString(), Charsets.UTF_8)
    }

    private fun queryDisplayName(uri: Uri): String? {
        var name: String? = null
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) name = cursor.getString(idx)
                }
            }
        }
        return name
    }

    private fun detectFontExtension(uri: Uri): String? {
        val header = ByteArray(4)
        val read = runCatching {
            context.contentResolver.openInputStream(uri)?.use { it.read(header) } ?: 0
        }.getOrDefault(0)
        if (read < 4) return null
        val tag = String(header, Charsets.US_ASCII)
        return when {
            tag == "OTTO" -> "otf"
            tag == "ttcf" -> "ttc"
            header[0] == 0x00.toByte() && header[1] == 0x01.toByte() &&
                header[2] == 0x00.toByte() && header[3] == 0x00.toByte() -> "ttf"
            tag == "true" -> "ttf"
            else -> null
        }
    }

    companion object {
        const val ID_CAIRO = "builtin_cairo"
        const val ID_TAJAWAL = "builtin_tajawal"
        const val ID_AMIRI = "builtin_amiri"
        const val ID_CHANGA = "builtin_changa"
        const val ID_MONO = "builtin_mono"
        const val ID_SYSTEM = "builtin_system"
    }
}
