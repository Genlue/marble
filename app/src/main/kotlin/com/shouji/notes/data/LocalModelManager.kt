package com.shouji.notes.data

import android.content.Context
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.Proxy
import java.net.URL
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** One file of the VisionPsy2-850M-GGUF pack (Apache-2.0, published by qvac on Hugging Face). */
data class LocalModelFile(val name: String, val size: Long, val sha256: String) {
    val url: String get() = "https://huggingface.co/qvac/VisionPsy2-850M-GGUF/resolve/main/$name?download=true"
    val mirrorUrl: String get() = "https://hf-mirror.com/qvac/VisionPsy2-850M-GGUF/resolve/main/$name"
}

data class LocalModelProgress(
    val fileIndex: Int,
    val fileName: String,
    val fileDownloaded: Long,
    val fileTotal: Long,
    val totalDownloaded: Long,
    val totalBytes: Long,
)

class LocalModelException(message: String) : Exception(message)

/** Thrown when the author pauses the download; the .part files stay for a later resume. */
class LocalModelPausedException : Exception("已暂停下载")

/** Downloads, verifies, resumes and removes the local GGUF model pair. */
class LocalModelManager(context: Context) {
    private val appContext = context.applicationContext
    val directory: File = File(File(appContext.filesDir, "models"), "visionpsy2")

    @Volatile
    private var cancelled = false

    @Volatile
    private var activeConnection: HttpURLConnection? = null

    val mmprojFile: File get() = File(directory, FILES[0].name)
    val modelFile: File get() = File(directory, FILES[1].name)

    fun isDownloaded(): Boolean = FILES.all { spec ->
        File(directory, spec.name).let { it.isFile && it.length() == spec.size }
    }

    fun installedBytes(): Long = FILES.sumOf { spec ->
        File(directory, spec.name).let { if (it.isFile && it.length() == spec.size) it.length() else 0L }
    }

    fun pendingBytes(): Long = FILES.sumOf { spec ->
        File(directory, spec.name + ".part").let { if (it.isFile) it.length() else 0L }
    }

    fun modelPath(): String? = modelFile.takeIf { it.isFile && it.length() == FILES[1].size }?.absolutePath

    fun mmprojPath(): String? = mmprojFile.takeIf { it.isFile && it.length() == FILES[0].size }?.absolutePath

    fun cancel() {
        cancelled = true
        runCatching { activeConnection?.disconnect() }
    }

    fun deleteFiles() {
        cancel()
        directory.listFiles()?.forEach { runCatching { it.delete() } }
    }

    suspend fun download(onProgress: (LocalModelProgress) -> Unit): Unit = withContext(Dispatchers.IO) {
        cancelled = false
        if (!directory.isDirectory) directory.mkdirs()
        var alreadyDone = 0L
        var lastError: String? = null
        for ((index, spec) in FILES.withIndex()) {
            val target = File(directory, spec.name)
            if (target.isFile && target.length() == spec.size) {
                onProgress(LocalModelProgress(index, spec.name, spec.size, spec.size, alreadyDone + spec.size, TOTAL_BYTES))
                alreadyDone += spec.size
                continue
            }
            if (target.exists()) target.delete()
            val temp = File(directory, spec.name + ".part")
            var saved = false
            for ((attempt, source) in listOf(spec.url, spec.mirrorUrl).withIndex()) {
                if (cancelled) throw LocalModelPausedException()
                try {
                    downloadFrom(source, temp, spec) { fileDone, fileTotal ->
                        onProgress(
                            LocalModelProgress(
                                fileIndex = index,
                                fileName = spec.name,
                                fileDownloaded = fileDone,
                                fileTotal = fileTotal,
                                totalDownloaded = alreadyDone + fileDone,
                                totalBytes = TOTAL_BYTES,
                            ),
                        )
                    }
                    if (cancelled) throw LocalModelPausedException()
                    if (temp.length() != spec.size) {
                        temp.delete()
                        throw LocalModelException("下载的文件不完整，请重试")
                    }
                    verifySha256(temp, spec.sha256)?.let { reason ->
                        temp.delete()
                        throw LocalModelException(reason)
                    }
                    if (!temp.renameTo(target)) {
                        temp.copyTo(target, overwrite = true)
                        temp.delete()
                    }
                    if (!target.isFile || target.length() != spec.size) {
                        target.delete()
                        throw LocalModelException("保存模型文件失败，请重试")
                    }
                    saved = true
                    break
                } catch (e: LocalModelPausedException) {
                    throw e
                } catch (e: LocalModelException) {
                    lastError = e.message
                    if (cancelled) throw LocalModelPausedException()
                    if (attempt == 0) lastError = e.message
                } catch (_: Throwable) {
                    if (cancelled) throw LocalModelPausedException()
                    lastError = if (attempt == 0) "连不上模型源，正在换镜像重试…" else "下载失败，请检查网络后再试"
                }
            }
            if (!saved) throw LocalModelException(lastError ?: "下载失败，请检查网络后再试")
            alreadyDone += spec.size
        }
    }

    private fun downloadFrom(
        source: String,
        temp: File,
        spec: LocalModelFile,
        onProgress: (Long, Long) -> Unit,
    ) {
        var start = if (temp.isFile) temp.length() else 0L
        if (start >= spec.size) return
        val connection = (URL(source).openConnection(Proxy.NO_PROXY) as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 20_000
            readTimeout = 30_000
            instanceFollowRedirects = true
            setRequestProperty("Accept", "application/octet-stream")
            setRequestProperty("User-Agent", "Marble-Android")
            if (start > 0) setRequestProperty("Range", "bytes=" + start + "-")
        }
        activeConnection = connection
        try {
            val code = connection.responseCode
            if (code == 416) {
                if (temp.length() == spec.size) return
                temp.delete()
                throw LocalModelException("续传位置无效，已重新准备下载")
            }
            if (code !in 200..299) {
                throw LocalModelException(
                    when (code) {
                        404 -> "模型文件暂时找不到（404），请稍后再试"
                        429, 503 -> "模型站太忙了（" + code + "），请稍后再试"
                        else -> "下载模型失败（" + code + "），请稍后再试"
                    },
                )
            }
            val resuming = code == 206 && start > 0
            if (resuming) {
                val contentRange = connection.getHeaderField("Content-Range").orEmpty()
                if (!contentRange.startsWith("bytes " + start + "-")) {
                    temp.delete()
                    throw LocalModelException("续传范围不一致，请重试")
                }
            } else {
                if (temp.exists()) temp.delete()
                start = 0L
            }
            val total = spec.size
            FileOutputStream(temp, resuming).use { out ->
                connection.inputStream.use { input ->
                    val buffer = ByteArray(64 * 1024)
                    var written = if (resuming) temp.length() else 0L
                    var lastReport = 0L
                    while (true) {
                        if (cancelled) throw LocalModelPausedException()
                        val read = input.read(buffer)
                        if (read < 0) break
                        out.write(buffer, 0, read)
                        written += read
                        if (written > total) throw LocalModelException("模型文件大小异常，已停止下载")
                        val now = System.currentTimeMillis()
                        if (now - lastReport >= 120) {
                            lastReport = now
                            onProgress(written, total)
                        }
                    }
                    out.flush()
                    out.fd.sync()
                    onProgress(written, total)
                }
            }
        } finally {
            if (activeConnection === connection) activeConnection = null
            runCatching { connection.disconnect() }
        }
    }

    private fun verifySha256(file: File, expected: String): String? {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(256 * 1024)
            while (true) {
                if (cancelled) throw LocalModelPausedException()
                val read = input.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
        }
        val actual = digest.digest().joinToString("") { byte -> "%02x".format(byte) }
        return if (actual.equals(expected, ignoreCase = true)) null else "下载校验失败，文件不完整或已损坏，请重试"
    }

    companion object {
        /** Both files are required: an LM GGUF and its shared Q8_0 vision projector. */
        val FILES: List<LocalModelFile> = listOf(
            LocalModelFile(
                name = "mmproj-VisionPsy2-850M-q8.gguf",
                size = 113_564_288L,
                sha256 = "fb80f1cd24bc14b359cc19e5507bcd27b002b52bf82efe9e2810fed435cbc5d8",
            ),
            LocalModelFile(
                name = "VisionPsy2-850M-q4_k_m-imat.gguf",
                size = 463_741_120L,
                sha256 = "099b4eb34a15721bcc30f0213b8e46de86b2a7a4408b9d3c27cb1770233b4c46",
            ),
        )
        val TOTAL_BYTES: Long = FILES.sumOf { it.size }
    }
}
