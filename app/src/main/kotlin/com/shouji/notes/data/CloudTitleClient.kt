package com.shouji.notes.data

import com.shouji.notes.core.CloudBalance
import com.shouji.notes.core.TitleAssist
import com.shouji.notes.core.TitleReasoning
import java.io.File
import java.net.HttpURLConnection
import java.net.Proxy
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException
import java.util.Base64
import javax.net.ssl.SSLException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class CloudTitleException(message: String) : Exception(message)

/** OpenAI-compatible client: /models, /user/balance and /chat/completions with image content parts. */
class CloudTitleClient {
    @Volatile
    private var active: HttpURLConnection? = null

    fun cancelActive() {
        try {
            active?.disconnect()
        } catch (_: Throwable) {
            // Best effort: a disconnect racing with the response is harmless.
        }
    }

    suspend fun fetchModels(baseUrl: String, apiKey: String): List<String> = withContext(Dispatchers.IO) {
        val body = request(
            method = "GET",
            url = TitleAssist.modelsEndpoint(baseUrl),
            apiKey = apiKey,
            body = null,
            connectTimeout = 12_000,
            readTimeout = 20_000,
        )
        try {
            TitleAssist.parseModels(body)
        } catch (_: Throwable) {
            throw CloudTitleException("模型列表的返回格式不对，请确认是 OpenAI 兼容接口")
        }
    }

    suspend fun fetchBalance(baseUrl: String, apiKey: String): CloudBalance = withContext(Dispatchers.IO) {
        val body = request(
            method = "GET",
            url = TitleAssist.balanceEndpoint(baseUrl),
            apiKey = apiKey,
            body = null,
            connectTimeout = 12_000,
            readTimeout = 20_000,
        )
        try {
            TitleAssist.parseBalance(body)
        } catch (_: Throwable) {
            throw CloudTitleException("余额的返回格式不对（余额接口目前仅确认支持 DeepSeek）")
        }
    }

    suspend fun suggestTitle(
        baseUrl: String,
        apiKey: String,
        model: String,
        reasoning: TitleReasoning,
        body: String,
        locationName: String?,
        imageFiles: List<File>,
        totalImages: Int,
    ): String = withContext(Dispatchers.IO) {
        val dataUrls = ArrayList<String>()
        for (file in imageFiles) {
            if (dataUrls.size >= TitleAssist.MAX_IMAGES) break
            val jpeg = TitleImageCodec.decodeJpeg(file, TitleAssist.CLOUD_IMAGE_MAX_SIDE, 80) ?: continue
            dataUrls.add("data:image/jpeg;base64," + Base64.getEncoder().encodeToString(jpeg))
        }
        val prompt = TitleAssist.userPrompt(body, locationName, totalImages, dataUrls.size)
        val deepSeek = TitleAssist.isDeepSeek(baseUrl)
        val maxTokens = when (reasoning) {
            TitleReasoning.NONE -> 256
            TitleReasoning.LOW -> 1024
            TitleReasoning.MEDIUM -> 1536
            TitleReasoning.HIGH -> 2048
            TitleReasoning.MAX -> 4096
            TitleReasoning.DEFAULT -> if (deepSeek) 4096 else 320
        }
        val readTimeout = when (reasoning) {
            TitleReasoning.NONE -> 45_000
            TitleReasoning.LOW -> 60_000
            TitleReasoning.MEDIUM -> 75_000
            TitleReasoning.HIGH -> 90_000
            TitleReasoning.MAX -> 120_000
            TitleReasoning.DEFAULT -> if (deepSeek) 120_000 else 45_000
        }
        val payload = TitleAssist.chatRequestBody(
            baseUrl = baseUrl,
            model = model,
            userPrompt = prompt,
            imageDataUrls = dataUrls,
            reasoning = reasoning,
            maxTokens = maxTokens,
        )
        val response = request(
            method = "POST",
            url = TitleAssist.chatEndpoint(baseUrl),
            apiKey = apiKey,
            body = payload,
            connectTimeout = 12_000,
            readTimeout = readTimeout,
        )
        val title = try {
            TitleAssist.parseChatTitle(response)
        } catch (_: Throwable) {
            throw CloudTitleException("接口返回的内容不是预期的对话格式")
        }
        if (title.isBlank()) throw CloudTitleException("API 没有返回可用的标题（可能被截断或不支持图片输入）")
        title
    }

    private fun request(
        method: String,
        url: String,
        apiKey: String,
        body: String?,
        connectTimeout: Int,
        readTimeout: Int,
    ): String {
        val connection = try {
            URL(url).openConnection(Proxy.NO_PROXY) as HttpURLConnection
        } catch (_: Throwable) {
            throw CloudTitleException("接口地址无效，请检查 Base URL")
        }
        active = connection
        try {
            connection.requestMethod = method
            connection.connectTimeout = connectTimeout
            connection.readTimeout = readTimeout
            connection.instanceFollowRedirects = false
            connection.useCaches = false
            connection.setRequestProperty("Authorization", "Bearer " + apiKey.trim())
            connection.setRequestProperty("Accept", "application/json")
            connection.setRequestProperty("User-Agent", "Marble-Android")
            if (body != null) {
                val bytes = body.toByteArray(Charsets.UTF_8)
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                connection.setFixedLengthStreamingMode(bytes.size)
                connection.outputStream.use { it.write(bytes) }
            }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (code !in 200..299) throw CloudTitleException(describeError(code, text))
            return text
        } catch (e: CloudTitleException) {
            throw e
        } catch (_: SocketTimeoutException) {
            throw CloudTitleException("连接超时，请检查网络或调低推理强度")
        } catch (_: UnknownHostException) {
            throw CloudTitleException("找不到接口地址，请检查 Base URL 和网络")
        } catch (_: SSLException) {
            throw CloudTitleException("安全连接失败，请检查 Base URL")
        } catch (_: Throwable) {
            throw CloudTitleException("调用外部 API 失败，请检查网络后再试")
        } finally {
            if (active === connection) active = null
            try {
                connection.disconnect()
            } catch (_: Throwable) {
                // Already closed.
            }
        }
    }

    private fun describeError(code: Int, body: String): String {
        val server = TitleAssist.parseErrorMessage(body)
        val base = when (code) {
            400 -> "请求被拒绝（400）"
            401 -> "API Key 无效或已过期（401）"
            402 -> "账户余额不足（402）"
            403 -> "没有权限调用这个模型（403）"
            404 -> "接口地址或模型不存在（404）"
            422 -> "请求参数不被支持（422）"
            429 -> "请求太频繁或额度不足（429）"
            in 500..599 -> "API 服务暂时不可用（$code）"
            in 300..399 -> "接口地址发生了跳转，请检查 Base URL（$code）"
            else -> "API 返回错误（$code）"
        }
        return if (server.isNullOrBlank()) base else base + "：" + server
    }
}
