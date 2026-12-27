package com.shouji.notes.data

import com.shouji.notes.core.TitleAssist
import com.shouji.notes.core.TitleEngineMode
import com.shouji.notes.core.NoteIntelligence
import java.io.File
import kotlinx.coroutines.CancellationException

data class TitleOutcome(
    val title: String,
    val sourceLabel: String,
    val notice: String?,
)

/** Picks cloud, local model or the built-in heuristic according to the saved mode, with fallbacks. */
class TitleAssistant(
    private val cloud: CloudTitleClient,
    private val local: LocalTitleEngine,
    private val manager: LocalModelManager,
) {
    suspend fun suggest(
        body: String,
        locationName: String?,
        imageFiles: List<File>,
        totalImages: Int,
        builtInTitle: String,
        settings: TitleAssistSettings,
        isCancelled: () -> Boolean,
    ): TitleOutcome {
        val picked = imageFiles.take(TitleAssist.MAX_IMAGES)
        val keywords = NoteIntelligence.titleKeywords(body)
        val hasLocalCues = picked.isNotEmpty() || keywords.isNotEmpty()
        when (settings.mode) {
            TitleEngineMode.BUILT_IN -> return TitleOutcome(builtInTitle, "内置拟题", null)
            TitleEngineMode.LOCAL -> {
                if (!manager.isDownloaded()) {
                    return TitleOutcome(builtInTitle, "内置拟题", "本地模型还没下载，请到设置里下载；先用内置标题")
                }
                return try {
                    if (!hasLocalCues) {
                        return TitleOutcome(builtInTitle, "内置拟题", "本地模型需要照片或中文文字线索，先用内置标题")
                    }
                    val title = local.generate(keywords, picked)
                    TitleOutcome(title, LOCAL_LABEL, null)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    TitleOutcome(builtInTitle, "内置拟题", "本地模型没能完成拟题（" + reason(e, "未知原因") + "），先用内置标题")
                }
            }
            TitleEngineMode.CLOUD, TitleEngineMode.CLOUD_FIRST -> {
                var cloudError: String
                val cloudConfigured = settings.hasCloudConfig
                if (!cloudConfigured) {
                    cloudError = "还没配置 Base URL、API Key 或模型"
                } else {
                    try {
                        if (isCancelled()) throw CancellationException("已取消")
                        val title = cloud.suggestTitle(
                            baseUrl = settings.baseUrl,
                            apiKey = settings.apiKey.orEmpty(),
                            model = settings.model,
                            reasoning = settings.reasoning,
                            body = body,
                            locationName = locationName,
                            imageFiles = picked,
                            totalImages = totalImages,
                        )
                        return TitleOutcome(title, "外部 API · " + settings.model, null)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: CloudTitleException) {
                        cloudError = reason(e, "调用失败")
                    } catch (e: Throwable) {
                        cloudError = reason(e, "调用失败")
                    }
                }
                if (settings.mode == TitleEngineMode.CLOUD) {
                    return TitleOutcome(builtInTitle, "内置拟题", "外部 API 不可用（" + cloudError + "），先用内置标题")
                }
                val localError: String
                if (!manager.isDownloaded()) {
                    localError = "本地模型还没下载"
                } else if (!hasLocalCues) {
                    localError = "没有照片或可识别的中文文字线索"
                } else {
                    try {
                        if (isCancelled()) throw CancellationException("已取消")
                        val title = local.generate(keywords, picked)
                        val notice = if (!cloudConfigured) {
                            "还没配置外部 API，已改用本地模型"
                        } else {
                            "外部 API 不可用（" + cloudError + "），已改用本地模型"
                        }
                        return TitleOutcome(title, LOCAL_LABEL, notice)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Throwable) {
                        localError = reason(e, "本地模型没能完成拟题")
                    }
                }
                val notice = if (!cloudConfigured) {
                    "还没配置外部 API，本地模型也不可用（" + localError + "），先用内置标题"
                } else {
                    "云端与本地模型都不可用（" + cloudError + "；" + localError + "），先用内置标题"
                }
                return TitleOutcome(builtInTitle, "内置拟题", notice)
            }
        }
    }

    private fun reason(error: Throwable, fallback: String): String =
        error.message?.trim()?.takeIf { it.isNotEmpty() }?.take(120) ?: fallback

    companion object {
        const val LOCAL_LABEL = "本地模型 · VisionPsy2-850M"
    }
}
