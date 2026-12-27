package com.shouji.notes.data

import com.shouji.notes.core.TitleAssist
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class LocalTitleException(message: String) : Exception(message)

/** On-device title generation with llama.cpp + libmtmd and the VisionPsy2-850M GGUF pair. */
class LocalTitleEngine(private val manager: LocalModelManager) {
    fun cancel() {
        try {
            nativeCancel()
        } catch (_: Throwable) {
            // The native library is not loaded yet; nothing to cancel.
        }
    }

    suspend fun generate(
        keywords: List<String>,
        imageFiles: List<File>,
    ): String = withContext(Dispatchers.IO) {
        val modelPath = manager.modelPath() ?: throw LocalTitleException("本地模型还没下载完整，请到设置里重新下载")
        val mmprojPath = manager.mmprojPath() ?: throw LocalTitleException("视觉投影文件还没下载完整，请到设置里重新下载")
        val images = ArrayList<RgbImage>()
        for (file in imageFiles) {
            if (images.size >= TitleAssist.MAX_IMAGES) break
            val decoded = TitleImageCodec.decodeRgb(file, TitleAssist.LOCAL_IMAGE_MAX_SIDE) ?: continue
            images.add(decoded)
        }
        val prompt = TitleAssist.localPrompt(keywords = keywords, imageCount = images.size)
        val threads = Runtime.getRuntime().availableProcessors().coerceIn(1, 4)
        val rawBytes = try {
            nativeGenerate(
                modelPath,
                mmprojPath,
                prompt.toByteArray(Charsets.UTF_8),
                Array(images.size) { images[it].rgb },
                IntArray(images.size) { images[it].width },
                IntArray(images.size) { images[it].height },
                threads,
                CONTEXT_TOKENS,
                MAX_NEW_TOKENS,
                IMAGE_MIN_TOKENS,
                IMAGE_MAX_TOKENS,
            )
        } catch (e: UnsatisfiedLinkError) {
            throw LocalTitleException("当前设备架构不支持本地模型")
        } catch (e: NoClassDefFoundError) {
            throw LocalTitleException("本地推理组件没能加载，请重新安装应用")
        } catch (e: OutOfMemoryError) {
            throw LocalTitleException("内存不够，加载不了本地模型")
        }
        val title = TitleAssist.cleanTitle(String(rawBytes, Charsets.UTF_8))
        if (title.isBlank()) throw LocalTitleException("本地模型没有返回可用的标题")
        title
    }

    private external fun nativeGenerate(
        modelPath: String,
        mmprojPath: String,
        promptUtf8: ByteArray,
        rgbImages: Array<ByteArray>,
        widths: IntArray,
        heights: IntArray,
        threads: Int,
        contextTokens: Int,
        maxNewTokens: Int,
        imageMinTokens: Int,
        imageMaxTokens: Int,
    ): ByteArray

    private external fun nativeCancel()

    companion object {
        private const val CONTEXT_TOKENS = 4096
        private const val MAX_NEW_TOKENS = 48
        private const val IMAGE_MIN_TOKENS = 64
        private const val IMAGE_MAX_TOKENS = 1024

        init {
            System.loadLibrary("shouji_llama")
        }
    }
}
