package com.shouji.notes

import com.shouji.notes.core.NoteImage
import com.shouji.notes.core.NoteIntelligence
import com.shouji.notes.core.TitleAssist
import com.shouji.notes.core.TitleReasoning
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TitleAssistTest {
    @Test
    fun cleanTitleStripsQuotesPrefixesAndChatter() {
        assertEquals("海边的明信片", TitleAssist.cleanTitle("  “海边的明信片”。 "))
        assertEquals("窗台的多肉", TitleAssist.cleanTitle("标题：窗台的多肉"))
        assertEquals("雨后的巷子", TitleAssist.cleanTitle("好的。\n标题：《雨后的巷子》\n希望你喜欢"))
        assertEquals("周末爬山", TitleAssist.cleanTitle("<think>想一想</think>\n- 周末爬山"))
        assertEquals("清晨的雾气", TitleAssist.cleanTitle("1. 清晨的雾气\n\n这张照片里…"))
    }

    @Test
    fun cleanTitleKeepsLongTitlesWithinLimit() {
        val long = "一二三四五六七八九十".repeat(5)
        val cleaned = TitleAssist.cleanTitle(long)
        assertEquals(TitleAssist.MAX_TITLE_LENGTH, cleaned.length)
        assertEquals("", TitleAssist.cleanTitle("   "))
        assertEquals("", TitleAssist.cleanTitle("“”。"))
    }

    @Test
    fun pickImagesSpreadsAcrossTheNote() {
        val images = List(9) { NoteImage(id = "img" + it) }
        val picked = TitleAssist.pickImages(images)
        assertEquals(3, picked.size)
        assertEquals(listOf("img0", "img4", "img8"), picked.map { it.id })
        assertEquals(images.take(2), TitleAssist.pickImages(images.take(2)))
        assertTrue(TitleAssist.pickImages(emptyList()).isEmpty())
    }

    @Test
    fun promptsDescribeImagesAndText() {
        val user = TitleAssist.userPrompt(
            body = "傍晚在海边散步",
            locationName = "大连市 · 长海县",
            imageCount = 5,
            shownImages = 3,
        )
        assertTrue(user.contains("5 张照片"))
        assertTrue(user.contains("展示其中的 3 张"))
        assertTrue(user.contains("傍晚在海边散步"))
        assertTrue(user.contains("地点：大连市 · 长海县"))
        assertTrue(user.endsWith("请为这篇手记拟一个标题。"))

        val local = TitleAssist.localPrompt(listOf("黄昏", "湖边", "粉橘色晚霞", "散步"), imageCount = 3)
        assertEquals(3, Regex(Regex.escape(TitleAssist.MEDIA_MARKER)).findAll(local).count())
        assertTrue(local.startsWith("<|im_start|>user\n"))
        assertTrue(local.contains("<|im_start|>assistant\n<think>\n\n</think>\n\n"))
        assertTrue(local.contains("请为这张照片起一个中文标题"))
        assertTrue(local.contains("关键词：黄昏、湖边、粉橘色晚霞、散步"))
        assertFalse(local.contains("<|im_start|>system"))
    }

    @Test
    fun textOnlyPromptHasNoMediaMarker() {
        val user = TitleAssist.userPrompt("只有文字", null, imageCount = 0, shownImages = 0)
        assertFalse(user.contains("张照片"))
        assertFalse(user.contains("地点"))
        assertFalse(TitleAssist.localPrompt(emptyList(), 0).contains(TitleAssist.MEDIA_MARKER))
        assertTrue(TitleAssist.localPrompt(emptyList(), 0).contains("请根据下面的关键词拟一个中文标题"))
    }

    @Test
    fun extractsChineseKeywordsForTheLocalModel() {
        val keywords = NoteIntelligence.titleKeywords("傍晚在湖边散步，粉橘色的晚霞，风很轻。")
        assertTrue(keywords.contains("湖边"), "place: " + keywords)
        assertTrue(keywords.any { it.contains("晚霞") }, "subject: " + keywords)
        assertTrue(keywords.contains("散步"), "activity: " + keywords)
        assertTrue(keywords.size <= 5)
        assertTrue(NoteIntelligence.titleKeywords("   ").isEmpty())
    }

    @Test
    fun normalizesBaseUrls() {
        assertEquals("https://api.deepseek.com", TitleAssist.normalizeBaseUrl("api.deepseek.com/"))
        assertEquals("https://api.deepseek.com/v1", TitleAssist.normalizeBaseUrl("https://api.deepseek.com/v1/"))
        assertEquals("https://api.deepseek.com", TitleAssist.normalizeBaseUrl("https://api.deepseek.com/chat/completions"))
        assertEquals("http://127.0.0.1:11434/v1", TitleAssist.normalizeBaseUrl("http://127.0.0.1:11434/v1"))
        assertNull(TitleAssist.normalizeBaseUrl("ftp://example.com"))
        assertNull(TitleAssist.normalizeBaseUrl(""))
        assertNull(TitleAssist.normalizeBaseUrl("https://example.com?x=1"))
    }

    @Test
    fun buildsEndpointsAndReasoningWire() {
        assertEquals("https://api.deepseek.com/chat/completions", TitleAssist.chatEndpoint("https://api.deepseek.com"))
        assertEquals("https://api.deepseek.com/v1/models", TitleAssist.modelsEndpoint("https://api.deepseek.com/v1"))
        assertEquals("https://api.deepseek.com/user/balance", TitleAssist.balanceEndpoint("https://api.deepseek.com/v1"))
        assertTrue(TitleAssist.isDeepSeek("https://api.deepseek.com"))
        assertFalse(TitleAssist.isDeepSeek("https://openrouter.ai/api/v1"))
        assertEquals("none", TitleAssist.reasoningWire("https://api.deepseek.com", TitleReasoning.NONE))
        assertEquals("high", TitleAssist.reasoningWire("https://api.deepseek.com", TitleReasoning.HIGH))
        assertNull(TitleAssist.reasoningWire("https://api.deepseek.com", TitleReasoning.DEFAULT))
        assertNull(TitleAssist.reasoningWire("https://openrouter.ai/api/v1", TitleReasoning.NONE))
        assertEquals("medium", TitleAssist.reasoningWire("https://openrouter.ai/api/v1", TitleReasoning.MEDIUM))
    }

    @Test
    fun chatRequestBodyCarriesImagesAndReasoning() {
        val body = TitleAssist.chatRequestBody(
            baseUrl = "https://api.deepseek.com",
            model = "some-model",
            userPrompt = "请拟标题",
            imageDataUrls = listOf("data:image/jpeg;base64,AAAA"),
            reasoning = TitleReasoning.LOW,
        )
        val root = kotlinx.serialization.json.Json.parseToJsonElement(body).let { it as kotlinx.serialization.json.JsonObject }
        assertEquals("some-model", root["model"]!!.toString().trim('"'))
        assertEquals("low", root["reasoning_effort"]!!.toString().trim('"'))
        val messages = root["messages"]!!.let { it as kotlinx.serialization.json.JsonArray }
        val user = messages[1] as kotlinx.serialization.json.JsonObject
        val content = user["content"] as kotlinx.serialization.json.JsonArray
        assertEquals("image_url", (content[1] as kotlinx.serialization.json.JsonObject)["type"].toString().trim('"'))
        assertTrue(body.contains("data:image/jpeg;base64,AAAA"))

        val textOnly = TitleAssist.chatRequestBody(
            "https://openrouter.ai/api/v1", "m", "p", emptyList(), TitleReasoning.NONE,
        )
        assertFalse(textOnly.contains("reasoning_effort"))
        assertTrue(textOnly.contains("\"content\":\"p\""))
    }

    @Test
    fun parsesModelsBalanceChatAndErrors() {
        val models = TitleAssist.parseModels("""{"object":"list","data":[{"id":"b-model"},{"id":"a-model"},{"id":"b-model"}]}""")
        assertEquals(listOf("a-model", "b-model"), models)
        val balance = TitleAssist.parseBalance(
            """{"is_available":true,"balance_infos":[{"currency":"CNY","total_balance":"110.00","granted_balance":"10.00","topped_up_balance":"100.00"}]}""",
        )
        assertTrue(balance.available)
        assertEquals("110.00", balance.infos.single().total)
        assertEquals(1, balance.infos.size)
        assertEquals("窗台的多肉", TitleAssist.parseChatTitle("""{"choices":[{"message":{"role":"assistant","content":"标题：\"窗台的多肉\"。"}}]}"""))
        assertEquals("雨后的巷子", TitleAssist.parseChatTitle("""{"choices":[{"message":{"content":[{"type":"text","text":"雨后的巷子"}]}}]}"""))
        assertEquals("", TitleAssist.parseChatTitle("""{"choices":[{"message":{"content":""}}]}"""))
        assertEquals("Insufficient Balance", TitleAssist.parseErrorMessage("""{"error":{"message":"Insufficient Balance","type":"x"}}"""))
        assertNull(TitleAssist.parseErrorMessage("not json"))
    }
}
