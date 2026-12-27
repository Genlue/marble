package com.shouji.notes.core

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject

/** How a title is produced. Persisted by name, so keep older names stable. */
enum class TitleEngineMode(val label: String, val caption: String) {
    BUILT_IN(
        "内置",
        "不下载模型、不联网：沿用本机的文字线索与照片色彩拟题。",
    ),
    LOCAL(
        "仅本地",
        "只用本机的 VisionPsy2-850M 模型看图和文字，不联网。",
    ),
    CLOUD(
        "仅云端",
        "只用外部 API 拟题；调用失败时回退到内置拟题。",
    ),
    CLOUD_FIRST(
        "云端优先",
        "先调外部 API，失败或没配置时自动改用本地模型，再不行用内置拟题。",
    ),
}

/** Reasoning effort passed to OpenAI-compatible APIs. Wire names follow DeepSeek's current API. */
enum class TitleReasoning(val label: String, val wire: String?) {
    DEFAULT("默认", null),
    NONE("关闭", "none"),
    LOW("低", "low"),
    MEDIUM("中", "medium"),
    HIGH("高", "high"),
    MAX("最高", "max"),
}

data class CloudBalanceInfo(
    val currency: String,
    val total: String,
    val granted: String,
    val toppedUp: String,
)

data class CloudBalance(
    val available: Boolean,
    val infos: List<CloudBalanceInfo>,
)

/** Pure helpers for the title assistant: prompts, URL handling, response parsing and cleanup. */
object TitleAssist {
    const val MAX_TITLE_LENGTH = 32
    const val MAX_IMAGES = 3
    const val LOCAL_IMAGE_MAX_SIDE = 512
    const val CLOUD_IMAGE_MAX_SIDE = 768
    /** Title prompts only need the gist; keeping the excerpt short leaves room for photos. */
    const val MAX_BODY_CHARS = 900
    const val DEFAULT_BASE_URL = "https://api.deepseek.com"
    const val LOCAL_MODEL_NAME = "VisionPsy2-850M-GGUF"
    const val MEDIA_MARKER = "<__media__>"

    const val SYSTEM_PROMPT = "你是一位中文手记编辑，擅长为图文记录拟标题。请根据用户提供的照片和文字拟一个贴切的中文标题。\n" +
        "规则：\n" +
        "1. 只输出标题本身，不要解释，不要引号、书名号或“标题：”前缀。\n" +
        "2. 6 到 16 个汉字为宜，最多 20 个汉字。\n" +
        "3. 抓住照片或文字里具体的人、物、地点、动作、细节或情绪，不要编造没有出现的信息。\n" +
        "4. 不要用“美好的一天”“我的日常”“难忘的一天”这类空泛标题。\n" +
        "5. 标题末尾不加句号，只有一行。"

    /** At most [MAX_IMAGES] photos, spread across the note so long notes keep their range. */
    fun pickImages(images: List<NoteImage>, max: Int = MAX_IMAGES): List<NoteImage> {
        if (max <= 0 || images.isEmpty()) return emptyList()
        if (images.size <= max) return images
        if (max == 1) return listOf(images[images.size / 2])
        return List(max) { index ->
            val position = index * (images.size - 1).toFloat() / (max - 1).toFloat()
            images[position.toInt().coerceIn(0, images.lastIndex)]
        }.distinct()
    }

    fun userPrompt(body: String, locationName: String?, imageCount: Int, shownImages: Int): String {
        val sb = StringBuilder()
        if (imageCount > 0) {
            sb.append("这篇手记有 ").append(imageCount).append(" 张照片")
            if (shownImages in 1 until imageCount) sb.append("，这里展示其中的 ").append(shownImages).append(" 张")
            sb.append("。\n")
        }
        sb.append("手记文字：\n")
        val clean = body.trim()
        val excerpt = if (clean.length > MAX_BODY_CHARS) clean.take(MAX_BODY_CHARS) + "…（后面省略）" else clean
        sb.append(excerpt.ifEmpty { "（没有文字）" })
        if (!locationName.isNullOrBlank()) sb.append("\n地点：").append(locationName.trim())
        sb.append("\n\n请为这篇手记拟一个标题。")
        return sb.toString()
    }

    fun localUserPrompt(keywords: List<String>, hasImages: Boolean): String {
        val lead = if (hasImages) {
            "请为这张照片起一个中文标题，只输出标题，不要解释。"
        } else {
            "请根据下面的关键词拟一个中文标题，只输出标题，不要解释。"
        }
        if (keywords.isEmpty()) return lead
        return lead + "\n关键词：" + keywords.joinToString("、")
    }

    /**
     * Manual Qwen3.5 chat template for the small local model. It works best with one short
     * instruction plus a few keywords instead of the full note (which it tends to echo back).
     * The media marker is expanded by libmtmd; the empty think block disables thinking.
     */
    fun localPrompt(keywords: List<String>, imageCount: Int): String {
        val media = MEDIA_MARKER.repeat(imageCount.coerceAtLeast(0))
        val gap = if (imageCount > 0) "\n" else ""
        return "<|im_start|>user\n" + media + gap + localUserPrompt(keywords, imageCount > 0) + "<|im_end|>\n" +
            "<|im_start|>assistant\n<think>\n\n</think>\n\n"
    }

    private val thinkBlock = Regex("(?s)<think>.*?</think>")
    private val titlePrefix = Regex("^(?:标题|题目|建议标题|手记标题|拟题|title)\\s*[:：]\\s*", RegexOption.IGNORE_CASE)
    private val listPrefix = Regex("^(?:[-*•]|#{1,6}|\\d+[.、)）]|\\d+\\s*[)）])\\s*")
    private val edgeQuotes = "\"'“”‘’「」『』《》〈〉【】[]()（）".toSet()
    private val edgePunctuation = "，,。.！!？?：:；;、…~～-—– 　".toSet()

    /** Cut model chatter down to one clean single-line title. */
    fun cleanTitle(raw: String): String {
        var text = raw.replace(thinkBlock, " ").trim()
        if (text.isEmpty()) return ""
        val lines = text.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.isEmpty()) return ""
        text = lines.first()
        // Some models add a separate "标题：xxx" line after a lead-in; prefer that line when present.
        val labelled = lines.lastOrNull { titlePrefix.containsMatchIn(it) }
        if (labelled != null && labelled.length <= MAX_TITLE_LENGTH + 12) text = labelled
        text = titlePrefix.replace(text, "")
        text = listPrefix.replace(text, "")
        text = stripEdges(text)
        text = text.replace(Regex("\\s+"), " ")
        text = stripEdges(text)
        if (text.length > MAX_TITLE_LENGTH) text = text.take(MAX_TITLE_LENGTH)
        text = stripEdges(text)
        return text
    }

    private fun stripEdges(raw: String): String {
        var start = 0
        var end = raw.length
        while (start < end && (raw[start] in edgeQuotes || raw[start] in edgePunctuation)) start++
        while (end > start && (raw[end - 1] in edgeQuotes || raw[end - 1] in edgePunctuation)) end--
        return raw.substring(start, end).trim()
    }

    /** Normalizes a user-entered base URL; returns null when it is not an http(s) URL with a host. */
    fun normalizeBaseUrl(raw: String): String? {
        var value = raw.trim()
        if (value.isEmpty()) return null
        if (!value.contains("://")) value = "https://$value"
        value = value.trimEnd('/')
        value = value.removeSuffix("/chat/completions").trimEnd('/')
        val uri = runCatching { java.net.URI(value) }.getOrNull() ?: return null
        val scheme = uri.scheme?.lowercase() ?: return null
        if (scheme != "https" && scheme != "http") return null
        if (uri.host.isNullOrBlank()) return null
        if (uri.rawQuery != null || uri.rawFragment != null) return null
        return value
    }

    fun isDeepSeek(baseUrl: String): Boolean {
        val host = runCatching { java.net.URI(baseUrl).host }.getOrNull()?.lowercase() ?: return false
        return host == "api.deepseek.com" || host.endsWith(".deepseek.com") || host == "deepseek.com"
    }

    fun chatEndpoint(baseUrl: String): String = baseUrl.trimEnd('/') + "/chat/completions"

    fun modelsEndpoint(baseUrl: String): String = baseUrl.trimEnd('/') + "/models"

    fun balanceEndpoint(baseUrl: String): String {
        val uri = runCatching { java.net.URI(baseUrl) }.getOrNull()
        if (uri != null && isDeepSeek(baseUrl)) {
            val port = if (uri.port >= 0) ":" + uri.port else ""
            return uri.scheme + "://" + uri.host + port + "/user/balance"
        }
        return baseUrl.trimEnd('/') + "/user/balance"
    }

    /** DeepSeek accepts none/low/high/max; generic OpenAI-compatible servers usually only take low/medium/high. */
    fun reasoningWire(baseUrl: String, effort: TitleReasoning): String? {
        val wire = effort.wire ?: return null
        if (isDeepSeek(baseUrl)) return wire
        return wire.takeIf { it != "none" }
    }

    fun chatRequestBody(
        baseUrl: String,
        model: String,
        userPrompt: String,
        imageDataUrls: List<String>,
        reasoning: TitleReasoning,
        maxTokens: Int = 1024,
        temperature: Double = 0.8,
    ): String {
        val content: JsonElement = if (imageDataUrls.isEmpty()) {
            JsonPrimitive(userPrompt)
        } else {
            buildJsonArray {
                add(buildJsonObject { put("type", "text"); put("text", userPrompt) })
                imageDataUrls.forEach { url ->
                    add(
                        buildJsonObject {
                            put("type", "image_url")
                            putJsonObject("image_url") {
                                put("url", url)
                                put("detail", "low")
                            }
                        },
                    )
                }
            }
        }
        val body = buildJsonObject {
            put("model", model)
            put(
                "messages",
                buildJsonArray {
                    add(buildJsonObject { put("role", "system"); put("content", SYSTEM_PROMPT) })
                    add(buildJsonObject { put("role", "user"); put("content", content) })
                },
            )
            put("stream", false)
            put("temperature", temperature)
            put("max_tokens", maxTokens)
            reasoningWire(baseUrl, reasoning)?.let { put("reasoning_effort", it) }
        }
        return body.toString()
    }

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    fun parseModels(body: String): List<String> {
        val root = json.parseToJsonElement(body).jsonObject
        val data = root["data"] as? JsonArray ?: return emptyList()
        return data.mapNotNull { element ->
            (element as? JsonObject)?.get("id")?.let { (it as? JsonPrimitive)?.contentOrNull }
        }.map { it.trim() }.filter { it.isNotEmpty() }.distinct().sorted()
    }

    fun parseBalance(body: String): CloudBalance {
        val root = json.parseToJsonElement(body).jsonObject
        val available = (root["is_available"] as? JsonPrimitive)?.contentOrNull?.toBooleanStrictOrNull() ?: false
        val infos = (root["balance_infos"] as? JsonArray).orEmpty().mapNotNull { element ->
            val obj = element as? JsonObject ?: return@mapNotNull null
            CloudBalanceInfo(
                currency = obj.text("currency").orEmpty(),
                total = obj.text("total_balance").orEmpty(),
                granted = obj.text("granted_balance").orEmpty(),
                toppedUp = obj.text("topped_up_balance").orEmpty(),
            )
        }
        return CloudBalance(available, infos)
    }

    fun parseChatTitle(body: String): String {
        val root = json.parseToJsonElement(body).jsonObject
        val choices = root["choices"] as? JsonArray ?: return ""
        val message = ((choices.firstOrNull() as? JsonObject)?.get("message") as? JsonObject) ?: return ""
        val content = message["content"]
        val text = when (content) {
            is JsonPrimitive -> content.contentOrNull.orEmpty()
            is JsonArray -> content.mapNotNull { part ->
                (part as? JsonObject)?.text("text") ?: run {
                    (part as? JsonObject)?.get("text")?.let { (it as? JsonPrimitive)?.contentOrNull }
                }
            }.joinToString("")
            else -> ""
        }
        return cleanTitle(text)
    }

    fun parseErrorMessage(body: String): String? {
        val root = runCatching { json.parseToJsonElement(body).jsonObject }.getOrNull() ?: return null
        val error = root["error"]
        val message = when (error) {
            is JsonObject -> error.text("message")
            is JsonPrimitive -> error.contentOrNull
            else -> null
        }
        return message?.trim()?.takeIf { it.isNotEmpty() }?.take(200)
    }

    private fun JsonObject.text(name: String): String? =
        (this[name] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }
}
