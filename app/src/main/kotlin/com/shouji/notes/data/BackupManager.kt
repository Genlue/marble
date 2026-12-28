package com.shouji.notes.data

import android.content.Context
import android.net.Uri
import com.shouji.notes.core.Note
import com.shouji.notes.core.NoteFeed
import com.shouji.notes.core.NoteImage
import com.shouji.notes.core.isCoordinateLabel
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class BackupException(message: String) : Exception(message)

@Serializable
data class BackupDocument(
    val format: String = NoteRepository.BACKUP_FORMAT,
    val version: Int = NoteRepository.BACKUP_VERSION,
    val exportedAt: Long = 0L,
    val appVersion: String = "1.1.0",
    val notes: List<Note> = emptyList(),
)

data class ExportSummary(val notes: Int, val images: Int, val bytes: Long)

data class ImportSummary(val added: Int, val skipped: Int, val images: Int, val totalNotes: Int)

data class ImportResult(val summary: ImportSummary, val notes: List<Note>)

/**
 * Portable, self-contained backup as a .marble.zip archive (older .shouji.zip files still import):
 *   backup.json      — notes, layout recipes, image analysis metadata
 *   images/<id>.jpg  — full-resolution, already-cropped-to-2048 private copies
 *
 * Import is merge-only and validates every archive member before committing.
 */
class BackupManager(
    context: Context,
    private val processor: ImageProcessor,
) {
    private val appContext = context.applicationContext
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        isLenient = false
    }
    private val imageIdRegex = Regex("^[A-Za-z0-9_-]{1,64}$")
    private val noteIdRegex = Regex("^[A-Za-z0-9_-]{1,64}$")

    suspend fun exportToUri(uri: Uri, notes: List<Note>): ExportSummary = withContext(Dispatchers.IO) {
        val temp = File(appContext.cacheDir, "shouji-export-${UUID.randomUUID()}.zip")
        try {
            val summary = buildArchive(temp, notes)
            val out = appContext.contentResolver.openOutputStream(uri, "w")
                ?: throw BackupException("无法写入所选位置")
            out.use { target ->
                temp.inputStream().use { input -> input.copyTo(target, DEFAULT_BUFFER_SIZE) }
                (target as? FileOutputStream)?.fd?.sync()
            }
            summary.copy(bytes = temp.length())
        } finally {
            temp.delete()
        }
    }

    /** Pure archive builder, also handy for tests and for sharing a backup file. */
    fun buildArchive(target: File, notes: List<Note>): ExportSummary {
        if (notes.size > NoteRepository.MAX_NOTES) throw BackupException("手记数量超过导出上限")
        val imageIds = linkedSetOf<String>()
        for ((index, note) in notes.withIndex()) {
            for (image in note.images) {
                if (!imageIdRegex.matches(image.id)) {
                    throw BackupException("第 ${index + 1} 篇手记的图片编号异常，无法导出")
                }
                if (!processor.imageFile(image.id).exists()) {
                    throw BackupException("《${note.title.take(12)}》的图片文件缺失，无法导出")
                }
                imageIds.add(image.id)
            }
        }
        val document = BackupDocument(
            exportedAt = System.currentTimeMillis(),
            notes = notes,
        )
        val jsonBytes = json.encodeToString(document).toByteArray(Charsets.UTF_8)
        if (jsonBytes.size > MAX_JSON_BYTES) throw BackupException("手记文字过多，超出备份上限")
        ZipOutputStream(BufferedOutputStream(FileOutputStream(target))).use { zip ->
            zip.putNextEntry(ZipEntry("backup.json"))
            zip.write(jsonBytes)
            zip.closeEntry()
            for (id in imageIds) {
                zip.putNextEntry(ZipEntry("images/$id.jpg"))
                BufferedInputStream(processor.imageFile(id).inputStream()).use { input ->
                    input.copyTo(zip, DEFAULT_BUFFER_SIZE)
                }
                zip.closeEntry()
            }
        }
        return ExportSummary(notes = notes.size, images = imageIds.size, bytes = target.length())
    }

    suspend fun importFromUri(uri: Uri, existing: List<Note>): ImportResult = withContext(Dispatchers.IO) {
        val temp = File(appContext.cacheDir, "shouji-import-${UUID.randomUUID()}.zip")
        try {
            val input = appContext.contentResolver.openInputStream(uri)
                ?: throw BackupException("无法读取所选文件")
            input.use { source ->
                FileOutputStream(temp).use { output -> copyLimited(source, output, MAX_ARCHIVE_BYTES, "备份文件过大") }
            }
            importFromFile(temp, existing)
        } finally {
            temp.delete()
        }
    }

    fun importFromFile(file: File, existing: List<Note>): ImportResult {
        if (file.length() > MAX_ARCHIVE_BYTES) throw BackupException("备份文件过大")
        val zip = try {
            ZipFile(file, Charsets.UTF_8)
        } catch (_: Throwable) {
            throw BackupException("这不是有效的手记备份文件")
        }
        zip.use { archive ->
            val entries = archive.entries().toList()
            if (entries.size > MAX_ENTRIES) throw BackupException("备份文件包含过多项目")
            val backupEntry = entries.firstOrNull { it.name == "backup.json" }
                ?: throw BackupException("备份文件中缺少手记数据")
            if (backupEntry.isDirectory) throw BackupException("备份文件格式不正确")
            val document = try {
                val bytes = archive.getInputStream(backupEntry).use {
                    readBounded(it, MAX_JSON_BYTES, "手记数据过大")
                }
                json.decodeFromString<BackupDocument>(bytes.toString(Charsets.UTF_8))
            } catch (e: BackupException) {
                throw e
            } catch (_: Throwable) {
                throw BackupException("备份文件内容损坏，无法解析")
            }
            if (document.format != NoteRepository.BACKUP_FORMAT) throw BackupException("这不是手记的备份文件")
            if (document.version !in 1..NoteRepository.BACKUP_VERSION) {
            throw BackupException("备份来自更新版本的 Marble（v${document.version}），请先升级应用")
            }
            if (document.notes.size > NoteRepository.MAX_NOTES) throw BackupException("备份中的手记数量超出上限")

            val imageEntries = HashMap<String, ZipEntry>()
            var declaredTotal = 0L
            for (entry in entries) {
                if (entry.isDirectory) continue
                when {
                    entry.name == "backup.json" -> Unit
                    entry.name.startsWith("images/") -> {
                        val fileName = entry.name.removePrefix("images/")
                        val match = Regex("^([A-Za-z0-9_-]{1,64})\\.(jpg|jpeg|png|webp)$").matchEntire(fileName)
                            ?: throw BackupException("备份中包含不安全的文件路径")
                        declaredTotal += entry.size.coerceAtLeast(0L).coerceAtMost(MAX_IMAGE_BYTES.toLong())
                        if (imageEntries.put(match.groupValues[1], entry) != null) {
                            throw BackupException("备份中存在重复图片")
                        }
                    }
                    else -> throw BackupException("备份中包含无法识别的文件")
                }
            }
            if (declaredTotal > MAX_UNCOMPRESSED_BYTES) throw BackupException("备份解压后过大")

            val existingIds = existing.map { it.id }.toHashSet()
            val seenIds = HashSet<String>()
            val merged = existing.toMutableList()
            val stagedFiles = ArrayList<String>()
            var added = 0
            var skipped = 0
            var importedImages = 0
            try {
                for ((index, raw) in document.notes.withIndex()) {
                    val id = raw.id.takeIf { noteIdRegex.matches(it) }
                        ?: UUID.randomUUID().toString().replace("-", "")
                    if (id in existingIds || !seenIds.add(id)) {
                        skipped++
                        continue
                    }
                    val title = raw.title.trim().take(80)
                    val body = raw.body.trim().take(MAX_BODY_CHARS)
                    val validImages = mutableListOf<Pair<NoteImage, ZipEntry>>()
                    for (image in raw.images.take(MAX_IMAGES_PER_NOTE)) {
                        if (!imageIdRegex.matches(image.id)) throw BackupException("第 ${index + 1} 篇手记包含异常图片编号")
                        if (validImages.any { it.first.id == image.id }) continue
                        val entry = imageEntries[image.id]
                            ?: throw BackupException("备份中缺少《${title.ifBlank { "未命名手记" }}》的一张图片")
                        validImages.add(image to entry)
                    }
                    if (body.isBlank() && validImages.isEmpty()) {
                        skipped++
                        continue
                    }
                    val newImages = ArrayList<NoteImage>()
                    for ((_, entry) in validImages) {
                        val bytes = archive.getInputStream(entry).use {
                            readBounded(it, MAX_IMAGE_BYTES, "单张图片超过大小限制")
                        }
                        val imported = try {
                            processor.importFromBytes(bytes)
                        } catch (_: Throwable) {
                            throw BackupException("《${title.ifBlank { "未命名手记" }}》中有一张图片已损坏")
                        }
                        stagedFiles.add(imported.id)
                        newImages.add(imported)
                        importedImages++
                    }
                    val sanitized = raw.copy(
                        id = id,
                        createdAt = raw.createdAt.takeIf { it > 0L } ?: System.currentTimeMillis(),
                        updatedAt = maxOf(raw.updatedAt, raw.createdAt).takeIf { it > 0L } ?: System.currentTimeMillis(),
                        // A deliberately empty title is valid now; keep it empty.
                        title = title,
                        body = body,
                        images = newImages,
                        moodKey = raw.moodKey.takeIf { it in VALID_MOODS } ?: "daily",
                        moodLabel = raw.moodLabel.takeIf { it.isNotBlank() }?.take(8)
                            ?: com.shouji.notes.core.NoteIntelligence.moodLabel(raw.moodKey),
                        isDraft = raw.isDraft,
                        locationName = raw.locationName?.trim()?.take(40)?.takeIf { it.isNotEmpty() && !isCoordinateLabel(it) },
                        latitude = raw.latitude?.takeIf { it.isFinite() && it in -90.0..90.0 },
                        longitude = raw.longitude?.takeIf { it.isFinite() && it in -180.0..180.0 },
                    )
                    merged.add(sanitized)
                    added++
                }
            } catch (t: Throwable) {
                stagedFiles.forEach { processor.deleteImage(it) }
                if (t is BackupException) throw t
                throw BackupException("导入失败，未修改现有手记")
            }
            // Same strict creation-time order as the local store: imports never reorder by edit time.
            val ordered = NoteFeed.newestFirst(merged)
            return ImportResult(
                summary = ImportSummary(
                    added = added,
                    skipped = skipped,
                    images = importedImages,
                    totalNotes = ordered.size,
                ),
                notes = ordered,
            )
        }
    }

    private fun copyLimited(input: InputStream, output: OutputStream, limit: Long, message: String) {
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        var total = 0L
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            total += read
            if (total > limit) throw BackupException(message)
            output.write(buffer, 0, read)
        }
    }

    private fun readBounded(input: InputStream, limit: Int, message: String): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        var total = 0L
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            total += read
            if (total > limit) throw BackupException(message)
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }

    companion object {
        const val MAX_ARCHIVE_BYTES = 200L * 1024 * 1024
        const val MAX_UNCOMPRESSED_BYTES = 360L * 1024 * 1024
        const val MAX_IMAGE_BYTES = 32 * 1024 * 1024
        private const val MAX_JSON_BYTES = 16 * 1024 * 1024
        private const val MAX_ENTRIES = 4000
        private const val MAX_IMAGES_PER_NOTE = 9
        private const val MAX_BODY_CHARS = 20000
        private val VALID_MOODS = setOf("cozy", "healing", "joyful", "calm", "reflective", "warm", "free", "daily")
    }
}
