package com.shouji.notes

import com.shouji.notes.core.AccentPalette
import com.shouji.notes.core.NoteImage
import com.shouji.notes.core.NoteIntelligence
import com.shouji.notes.core.NoteLayout
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class NoteIntelligenceTest {
    private val now = 1_798_300_000_000L

    private fun image(
        brightness: Float = 0.64f,
        saturation: Float = 0.36f,
        warmth: Float = 0.14f,
        aspect: Float = 1.5f,
        accent: Long = AccentPalette.Persimmon.argb,
    ) = NoteImage(
        id = "img",
        width = 1200,
        height = (1200 / aspect).toInt(),
        aspect = aspect,
        brightness = brightness,
        saturation = saturation,
        warmth = warmth,
        accent = accent,
    )

    @Test
    fun `sunset note gets editorial title and healing mood`() {
        val text = "下班路上抬头看见一大片粉橘色的晚霞，风也软软的，忽然觉得今天也没那么糟。"
        val result = NoteIntelligence.analyze(text, listOf(image(brightness = 0.29f, warmth = 0.03f, saturation = 0.6f)), 17, now)
        assertEquals("下班路上的粉橘色晚霞", result.title)
        assertEquals("治愈", result.moodLabel)
        assertTrue(result.tags.contains("晚霞"))
        assertTrue(result.tags.contains("下班"))
        assertEquals(AccentPalette.Persimmon.argb, result.accent)
        assertEquals("晚霞橘", result.accentName)
        assertEquals(NoteLayout.MAGAZINE, result.layout)
    }

    @Test
    fun `lazy weekend becomes a cozy two character mood`() {
        val text = "周末难得没定闹钟，睡到自然醒，煮了一壶茶，窗外的光慢慢挪到了桌子上。原来什么都不做，也可以很满足。"
        val result = NoteIntelligence.analyze(text, listOf(image(brightness = 0.72f, saturation = 0.22f, warmth = 0.1f, aspect = 1.0f, accent = AccentPalette.Clay.argb)), 14, now)
        assertEquals("睡到自然醒的周末", result.title)
        assertEquals("松弛", result.moodLabel)
        assertEquals("cozy", result.moodKey)
        assertEquals(NoteLayout.JOURNAL, result.layout)
    }

    @Test
    fun `bakery note prefers the menu style two noun title`() {
        val text = "楼下面包店新出了一款海盐卷，咸咸的黄油香，配冰美式刚刚好。下次还要带朋友来。"
        val result = NoteIntelligence.analyze(text, listOf(image(brightness = 0.7f, saturation = 0.38f, warmth = 0.18f, accent = AccentPalette.Honey.argb)), 15, now)
        assertEquals("海盐卷配冰美式", result.title)
        assertEquals("温暖", result.moodLabel)
        assertEquals(NoteLayout.POSTCARD, result.layout)
        assertTrue(result.tags.contains("烘焙"))
        assertTrue(result.tags.contains("咖啡"))
    }

    @Test
    fun `blank page defaults to warm daily paper`() {
        val result = NoteIntelligence.analyze("", emptyList(), 14, now)
        assertEquals("daily", result.moodKey)
        assertEquals("日常", result.moodLabel)
        assertEquals(AccentPalette.Honey.argb, result.accent)
        assertEquals(NoteLayout.QUOTE, result.layout)
        assertFalse(result.variants.contains(NoteLayout.POSTCARD))
        assertTrue(result.title.isNotBlank())
    }

    @Test
    fun `quiet reflection stays gentle for tired writing`() {
        val text = "今天加班到很晚，走出写字楼的时候，整条街都安静下来了。路灯把影子拉得很长，突然有点想家。"
        val result = NoteIntelligence.analyze(text, emptyList(), 22, now)
        assertEquals("感怀", result.moodLabel)
        assertEquals(NoteLayout.QUOTE, result.layout)
        assertEquals("夜晚", NoteIntelligence.timeWord(22))
        assertTrue(result.title.contains("影子") || result.title.contains("想家") || result.title.contains("街"), "unexpected title: ${result.title}")
        assertTrue(result.tags.isNotEmpty())
    }

    @Test
    fun `short very casual writing keeps the phrase itself as the title`() {
        val result = NoteIntelligence.analyze("好累。", emptyList(), 23, now)
        assertEquals("感怀", result.moodLabel)
        assertEquals("好累", result.title)
        assertEquals(NoteLayout.QUOTE, result.layout)
    }

    @Test
    fun `image only note is read from light and colour`() {
        val bright = NoteIntelligence.analyze("", listOf(image(brightness = 0.72f, saturation = 0.42f, warmth = 0.24f, aspect = 1.35f)), 15, now)
        assertEquals("joyful", bright.moodKey)
        assertEquals(NoteLayout.POSTCARD, bright.layout)
        assertEquals("被镜头留住的午后", bright.title)
        assertTrue(bright.tags.contains("影像"))

        val dark = NoteIntelligence.analyze("", listOf(image(brightness = 0.24f, saturation = 0.2f, warmth = -0.1f, accent = AccentPalette.BlueHour.argb)), 21, now)
        assertEquals("reflective", dark.moodKey)
        assertEquals(NoteLayout.MAGAZINE, dark.layout)
        assertTrue(dark.title.contains("夜色"))
        assertEquals("暮山蓝", dark.accentName)
    }

    @Test
    fun `long text with one photo gives writing the center stage`() {
        val text = "最近一直在重新整理房间里的小角落，把很久没有翻过的书一本本拿下来，擦掉灰尘，又按颜色重新排好。傍晚的光落在书脊上，忽然觉得，原来让生活重新有秩序的办法，有时候只是从一个书架开始。慢慢来，好像也没什么不好。"
        val result = NoteIntelligence.analyze(text, listOf(image()), 16, now)
        assertEquals(NoteLayout.QUOTE, result.layout)
    }

    @Test
    fun `multiple warm photos become a scrapbook collage`() {
        val result = NoteIntelligence.analyze(
            "周末和好朋友去喝咖啡，三杯拿铁碰在一起，拍了张照片留念。",
            listOf(image(), image(accent = AccentPalette.Honey.argb)),
            15,
            now,
        )
        assertEquals(NoteLayout.JOURNAL, result.layout)
        assertTrue(result.variants.first() == NoteLayout.JOURNAL)
        assertEquals(4, result.variants.distinct().size)
    }

    @Test
    fun `layout variants cycle in a predictable order`() {
        val variants = NoteIntelligence.layoutVariants(NoteLayout.POSTCARD, listOf(image()))
        assertEquals(NoteLayout.POSTCARD, variants.first())
        assertEquals(listOf(NoteLayout.MAGAZINE, NoteLayout.POSTCARD, NoteLayout.JOURNAL, NoteLayout.QUOTE).toSet(), variants.toSet())
        val textOnly = NoteIntelligence.layoutVariants(NoteLayout.MAGAZINE, emptyList())
        assertEquals(NoteLayout.MAGAZINE, textOnly.first())
        assertFalse(textOnly.contains(NoteLayout.POSTCARD))
    }

    @Test
    fun `old note gets its title without repeating today`() {
        val result = NoteIntelligence.analyze("今天终于把那本拖了很久的书看完了！", emptyList(), 15, now)
        assertEquals("把那本书看完", result.title)
        assertEquals("雀跃", result.moodLabel)
    }

    @Test
    fun `title never reads like a raw opening sentence`() {
        val cases = listOf(
            "下雨了，没带伞，淋成落汤鸡，但是空气好清新。" to "下雨了",
            "大半夜突然想吃火锅，拉了室友一起点外卖，吃得太撑了哈哈。" to "深夜的火锅",
            "早上起来发现窗台上的多肉长出了新叶子，小小的惊喜。" to "窗台的多肉",
            "收到了朋友寄来的明信片，上面是海边的照片，好开心。" to "海边的明信片",
            "洗完澡躺在床上，听着窗外的雨声，突然觉得很安心。" to "窗外的雨声",
            "第一次尝试做戚风蛋糕，居然没塌！虽然表面有点裂，但味道很不错，下次还要做。" to "第一次做戚风蛋糕",
        )
        for ((body, expected) in cases) {
            val title = NoteIntelligence.analyze(body, emptyList(), 15, now).title
            assertEquals(expected, title, "unexpected title for: $body")
            for (bad in listOf("但是", "虽然", "今天", "希望", "感觉")) {
                assertFalse(title.startsWith(bad), "title $title should not start with $bad")
            }
        }
    }

    @Test
    fun `mountain mist note gets a calm subject instead of a raw clause`() {
        val text = "清晨爬到半山腰，雾气还没散。远处的山一层叠着一层，像被水洗过一样，安静得只剩下风声。"
        val result = NoteIntelligence.analyze(text, emptyList(), 8, now)
        assertEquals("清晨的雾气", result.title)
        assertEquals("宁静", result.moodLabel)
    }

    @Test
    fun `short single phrase notes are their own title`() {
        assertEquals("下雨了", NoteIntelligence.analyze("下雨了", emptyList(), 15, now).title)
        assertEquals("晚安", NoteIntelligence.analyze("晚安", emptyList(), 23, now).title)
        assertEquals("开心", NoteIntelligence.analyze("开心！", emptyList(), 15, now).title)
        // Pure interjection still falls back to a complete, gentle title.
        val noise = NoteIntelligence.analyze("啊啊啊", emptyList(), 15, now)
        assertTrue(noise.title.length in 4..16, "unexpected title: ${noise.title}")
    }

    @Test
    fun `plain offhand complaint defaults to an ordinary day instead of healing`() {
        val result = NoteIntelligence.analyze("周三，阴天，工作一如既往地忙。", emptyList(), 15, now)
        assertEquals("daily", result.moodKey)
        val annoyed = NoteIntelligence.analyze("好烦啊，论文改了三遍还没过，导师又提了一堆意见。", emptyList(), 15, now)
        assertEquals("感怀", annoyed.moodLabel)
    }

    @Test
    fun `title strips fillers and keeps the meaningful action`() {
        assertEquals(
            "把房间收拾干净",
            NoteIntelligence.analyze("今天终于把拖了很久的房间收拾干净了，扔掉好多没用的东西，心里也轻快了不少。", emptyList(), 15, now).title,
        )
        assertEquals("读了《活着》", NoteIntelligence.analyze("这周读了《活着》，看完久久不能平静。", emptyList(), 15, now).title)
        assertEquals("周末爬山", NoteIntelligence.analyze("周末和朋友去爬山，山顶风很大，视野超好，拍了很多照片。", emptyList(), 15, now).title)
        assertEquals("好热的天气", NoteIntelligence.analyze("今天天气好热，空调坏了，整个人都快化了。", emptyList(), 15, now).title)
        assertEquals("楼下的花", NoteIntelligence.analyze("随手拍了一张楼下的花，开得正好。", emptyList(), 15, now).title)
    }

    @Test
    fun `body normalization keeps paragraphs and trims trailing blank lines`() {
        val raw = "  第一段。  \r\n\r\n\r\n\r\n第二段。   \r\n   \r\n"
        assertEquals("第一段。\n\n第二段。", NoteIntelligence.normalizeBody(raw))
    }

    @Test
    fun `explicit hashtags are respected first`() {
        val result = NoteIntelligence.analyze("周末去公园散步，樱花开得正好。 #春日 #散步", emptyList(), 10, now)
        assertTrue(result.tags.contains("春日"))
        assertTrue(result.tags.contains("散步"))
        assertTrue(result.tags.size <= 3)
    }
}
