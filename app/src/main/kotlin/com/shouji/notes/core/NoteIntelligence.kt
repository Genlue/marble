package com.shouji.notes.core

import kotlin.math.abs

/**
 * 手记的端侧「智能」核心：标题提炼、情绪理解、配色与版式选择。
 *
 * It is intentionally deterministic, inspectable and offline: a blend of Chinese
 * editorial heuristics and image colour/brightness/salience features. No text or
 * photo ever leaves the device, and no cloud model is required.
 */
object NoteIntelligence {
    data class MoodSpec(
        val key: String,
        val label: String,
        val line: String,
        val accent: Long,
        val cues: List<Cue>,
    )

    data class Cue(val phrase: String, val weight: Float)

    private data class SubjectWord(val word: String, val tag: String, val weight: Float)

    private data class TitleCandidate(val text: String, val score: Float)

    private data class SubjectHit(val word: String, val tag: String, val weight: Float, val start: Int, val end: Int)

    private data class ActivityWord(val word: String, val tag: String, val weight: Float)

    private data class ActivityHit(val word: String, val tag: String, val start: Int)

    private data class ClauseForm(val text: String, val penalty: Float)

    private val cozy = MoodSpec(
        key = "cozy",
        label = "松弛",
        line = "什么都不做，也很好。",
        accent = AccentPalette.Clay.argb,
        cues = cues(
            "什么也没做" to 4f, "什么也不做" to 4f, "什么都不做" to 4f, "自然醒" to 4f,
            "松弛" to 3.5f, "慵懒" to 3.2f, "惬意" to 3.2f, "不慌不忙" to 3.2f, "悠闲" to 3f,
            "慢下来" to 2.8f, "发呆" to 2.8f, "放空" to 2.8f, "躺平" to 2.5f, "虚度" to 2.8f,
            "舒服" to 2.2f, "窝在" to 2.2f, "懒懒" to 2.2f, "随意" to 2f, "慢慢" to 1.6f,
            "周末" to 1.2f, "舍得" to 1f,
        ),
    )

    private val healing = MoodSpec(
        key = "healing",
        label = "治愈",
        line = "被细小的美好，轻轻接住。",
        accent = AccentPalette.Sage.argb,
        cues = cues(
            "治愈" to 4.2f, "小确幸" to 3.8f, "被接住" to 3.5f, "暖心" to 3.2f, "幸福" to 3.2f,
            "软乎乎" to 3f, "软软" to 2.8f, "没那么糟" to 2.8f, "舍不得" to 2.6f, "满足" to 2.6f,
            "温柔" to 2.4f, "温暖" to 2.2f, "幸运" to 2.2f, "甜甜" to 2.2f, "刚刚好" to 2f,
            "可爱" to 1.8f, "喜欢" to 1.8f, "好吃" to 1.8f, "好看" to 1.6f, "黄油香" to 2f, "香" to 0.9f,
        ),
    )

    private val joyful = MoodSpec(
        key = "joyful",
        label = "雀跃",
        line = "今天的快乐，有迹可循。",
        accent = AccentPalette.Persimmon.argb,
        cues = cues(
            "笑出声" to 4f, "笑了好久" to 4f, "雀跃" to 4f, "太棒" to 3.8f, "惊喜" to 3.8f,
            "大笑" to 3.6f, "欢呼" to 3.6f, "开心" to 3.4f, "快乐" to 3.4f, "高兴" to 3.4f,
            "激动" to 3.4f, "兴奋" to 3.4f, "成功" to 3.2f, "满分" to 3f, "笑了" to 3f,
            "好玩" to 3f, "下次还要" to 2.8f, "期待" to 2.6f, "完成了" to 2.8f, "看完了" to 2.8f,
            "哈哈" to 2.6f, "终于" to 2f, "赞" to 1.8f, "快乐有迹可循" to 3f,
        ),
    )

    private val calm = MoodSpec(
        key = "calm",
        label = "宁静",
        line = "心里有一小片安静的海。",
        accent = AccentPalette.Ocean.argb,
        cues = cues(
            "宁静" to 3.8f, "清静" to 3.4f, "清净" to 3.4f, "沉静" to 3.4f, "心安" to 3.4f,
            "寂静" to 3.4f, "安静" to 3.1f, "平静" to 3.1f, "听雨" to 3.1f, "静下心" to 3.1f,
            "深呼吸" to 2.8f, "风轻" to 2.8f, "慢悠悠" to 2.8f, "静静" to 2.6f, "安稳" to 2.6f,
            "雨后" to 2.4f, "微风" to 2.2f, "推开窗" to 1.8f, "青草" to 1.8f, "凉凉" to 1.8f,
            "蓝色" to 1.6f, "空气" to 1f, "下了一场大雨" to 2.2f, "雨声" to 2.4f, "风也软软" to 2f,
        ),
    )

    private val reflective = MoodSpec(
        key = "reflective",
        label = "感怀",
        line = "时间走得很慢，回忆很长。",
        accent = AccentPalette.BlueHour.argb,
        cues = cues(
            "想家" to 4.2f, "思念" to 3.8f, "怀念" to 3.8f, "孤独" to 3.8f, "离别" to 3.8f,
            "想念" to 3.6f, "感叹" to 3.3f, "感慨" to 3.3f, "遗憾" to 3.3f, "委屈" to 3.2f,
            "崩溃" to 3.4f, "心酸" to 3.3f, "焦虑" to 3.2f, "烦躁" to 3.2f, "很累" to 3.6f,
            "好累" to 3.6f, "疲惫" to 3.4f, "累了" to 3.2f, "回忆" to 3.2f, "难过" to 3.2f,
            "失落" to 3.2f, "有点想" to 2.8f, "辛苦了" to 2.8f, "好久不见" to 3.2f, "走散" to 3f,
            "曾经" to 2.6f, "那年" to 2.6f, "长大" to 2.4f, "时间" to 1.4f, "加班" to 1.8f,
            "很晚" to 1.8f, "路灯" to 1.4f, "影子" to 1.2f, "忽然" to 0.9f, "突然" to 0.7f,
            "安静下来" to 2.4f, "后来" to 1.8f, "眼泪" to 2.6f, "好久" to 1.1f,
            "好烦" to 3.2f, "烦死" to 3.4f, "心烦" to 3.1f, "生气" to 3.2f, "气死" to 3.2f,
            "郁闷" to 3.1f, "难受" to 3.0f, "无语" to 2.4f, "受不了" to 3.0f, "头大" to 2.2f, "头疼" to 2.2f,
        ),
    )

    private val warm = MoodSpec(
        key = "warm",
        label = "温暖",
        line = "平常的话，也有温度。",
        accent = AccentPalette.Rose.argb,
        cues = cues(
            "热乎乎" to 3.2f, "热腾腾" to 3.2f, "团圆" to 3.2f, "爱你" to 3.6f, "陪伴" to 3.2f,
            "拥抱" to 3.2f, "家人" to 3.2f, "妈妈" to 3.1f, "爸爸" to 3.1f, "奶奶" to 3.1f,
            "爷爷" to 3.1f, "谢谢" to 3f, "感谢" to 3f, "想你" to 3f, "关心" to 2.6f,
            "照顾" to 2.6f, "朋友" to 2.8f, "带你" to 2f, "还要带" to 2.2f, "一起" to 1.8f,
            "见面" to 2.1f, "回家" to 2f, "分享" to 2f, "聚餐" to 2f, "带我" to 1.8f,
            "拥抱" to 3.2f, "陪伴" to 3.2f, "等你" to 2.2f, "陪" to 1.2f,
        ),
    )

    private val free = MoodSpec(
        key = "free",
        label = "自在",
        line = "跟着风，慢慢走。",
        accent = AccentPalette.Teal.argb,
        cues = cues(
            "看世界" to 3.6f, "追风" to 3.6f, "出发" to 3.6f, "旅行" to 3.6f, "自由" to 3.6f,
            "远方" to 3.2f, "骑行" to 3.2f, "兜风" to 3.2f, "露营" to 3.2f, "冒险" to 3.2f,
            "出走" to 3.2f, "自驾" to 3.2f, "去海边" to 3.2f, "海边" to 2.8f, "山顶" to 2.8f,
            "奔跑" to 2.8f, "吹风" to 2.6f, "假期" to 2.6f, "探索" to 2.6f, "风很大" to 1.8f,
            "路上" to 1.8f, "火车" to 2f, "飞机" to 2f, "出门" to 1.6f, "走走" to 2f, "外面的" to 2f,
        ),
    )

    private val daily = MoodSpec(
        key = "daily",
        label = "日常",
        line = "普通的一天，也值得记下。",
        accent = AccentPalette.Honey.argb,
        cues = cues(
            "日常" to 3.2f, "平常" to 2.8f, "普通" to 2.8f, "照常" to 2.8f, "习惯" to 2.2f,
            "打卡" to 2.2f, "第一次" to 2.1f, "尝试" to 2f, "做饭" to 2f, "早餐" to 2f,
            "上班" to 2f, "新出" to 1.9f, "买了" to 1.9f, "记录" to 1.9f, "下班" to 1.7f,
            "面包店" to 1.5f, "今天" to 1.3f, "最近" to 1.3f, "照旧" to 2.4f,
        ),
    )

    private val moods: List<MoodSpec> = listOf(cozy, healing, joyful, calm, reflective, warm, free, daily)
    private val moodByKey: Map<String, MoodSpec> = moods.associateBy { it.key }

    private val subjectWords: List<SubjectWord> = listOf(
        SubjectWord("牛油果吐司", "早餐", 8f), SubjectWord("冰美式", "咖啡", 8.2f),
        SubjectWord("手冲咖啡", "咖啡", 8.2f), SubjectWord("海盐卷", "烘焙", 8.4f),
        SubjectWord("可颂", "烘焙", 7.6f), SubjectWord("贝果", "烘焙", 7.2f),
        SubjectWord("吐司", "烘焙", 6.8f), SubjectWord("面包", "烘焙", 7f),
        SubjectWord("蛋糕", "甜点", 7.4f), SubjectWord("甜点", "甜点", 6.4f),
        SubjectWord("拿铁", "咖啡", 8.2f), SubjectWord("美式", "咖啡", 7.4f),
        SubjectWord("咖啡", "咖啡", 7.2f), SubjectWord("奶茶", "饮品", 7.4f),
        SubjectWord("茶", "茶", 6.4f), SubjectWord("冰淇淋", "冰淇淋", 7.2f),
        SubjectWord("草莓", "草莓", 7f), SubjectWord("火锅", "美食", 7.4f),
        SubjectWord("早餐", "早餐", 7f), SubjectWord("晚餐", "晚餐", 6.8f),
        SubjectWord("午餐", "午餐", 6.2f),
        SubjectWord("小猫", "猫", 8.2f), SubjectWord("猫咪", "猫", 8.2f), SubjectWord("猫", "猫", 6.4f),
        SubjectWord("小狗", "狗", 8.2f), SubjectWord("狗", "狗", 6.4f),
        SubjectWord("晚霞", "晚霞", 9f), SubjectWord("夕阳", "晚霞", 8.4f),
        SubjectWord("落日", "晚霞", 8.4f), SubjectWord("朝霞", "朝霞", 8.4f),
        SubjectWord("晚风", "晚风", 7.4f), SubjectWord("晚风", "晚风", 7.4f),
        SubjectWord("阳光", "阳光", 7.2f), SubjectWord("月亮", "月亮", 8f),
        SubjectWord("星空", "星空", 8f), SubjectWord("星星", "星空", 7.4f),
        SubjectWord("云朵", "云", 7.2f), SubjectWord("天空", "天空", 6.6f),
        SubjectWord("云", "云", 5.4f),
        SubjectWord("大雨", "雨", 7.8f), SubjectWord("小雨", "雨", 6.8f),
        SubjectWord("雨后", "雨", 7.6f), SubjectWord("下雨", "雨", 6.8f), SubjectWord("雨", "雨", 5.8f),
        SubjectWord("初雪", "雪", 8.2f), SubjectWord("雪", "雪", 5.8f),
        SubjectWord("海边", "海", 8.2f), SubjectWord("海", "海", 5.8f),
        SubjectWord("山顶", "山", 7.4f), SubjectWord("山", "山", 4.6f),
        SubjectWord("湖边", "湖", 7f), SubjectWord("湖", "湖", 5.8f),
        SubjectWord("花束", "花", 7.4f), SubjectWord("樱花", "花", 8.2f),
        SubjectWord("桂花", "花", 8.2f), SubjectWord("花", "花", 5.8f),
        SubjectWord("银杏", "银杏", 8f), SubjectWord("落叶", "落叶", 7.4f),
        SubjectWord("书", "书", 5.8f), SubjectWord("电影", "电影", 6.6f),
        SubjectWord("音乐", "音乐", 6.4f), SubjectWord("歌", "音乐", 5.4f),
        SubjectWord("路灯", "路灯", 6.4f), SubjectWord("影子", "影子", 6.2f),
        SubjectWord("晚风", "晚风", 7.4f),
        SubjectWord("山雾", "山雾", 8.2f), SubjectWord("晨雾", "山雾", 8.2f),
        SubjectWord("雾气", "山雾", 8.0f), SubjectWord("雾", "山雾", 4.8f),
        SubjectWord("雨声", "雨", 7.2f), SubjectWord("地铁", "地铁", 6.6f),
        SubjectWord("多肉", "多肉", 7.6f), SubjectWord("明信片", "明信片", 7.6f),
        SubjectWord("键盘", "键盘", 7.0f), SubjectWord("手机", "手机", 6.2f),
        SubjectWord("戚风蛋糕", "甜点", 8.2f), SubjectWord("红烧肉", "美食", 7.6f),
        SubjectWord("番茄炒蛋", "家常菜", 7.4f), SubjectWord("煎饼果子", "早餐", 7.2f),
        SubjectWord("面试", "面试", 7.2f), SubjectWord("考试", "考试", 7.0f),
        SubjectWord("论文", "论文", 6.8f), SubjectWord("报告", "报告", 6.6f),
        SubjectWord("方案", "方案", 6.4f), SubjectWord("复查", "复查", 6.6f),
    ).sortedByDescending { it.word.length }

    private val activityWords: List<ActivityWord> = listOf(
        ActivityWord("朋友", "朋友", 5.2f), ActivityWord("聚会", "朋友", 4.2f),
        ActivityWord("散步", "散步", 4.6f), ActivityWord("下班", "下班", 4.2f),
        ActivityWord("回家", "回家", 4.2f), ActivityWord("旅行", "旅行", 5f),
        ActivityWord("出发", "出发", 4.6f), ActivityWord("周末", "周末", 5f),
        ActivityWord("假期", "假期", 4.4f), ActivityWord("发呆", "发呆", 4.2f),
        ActivityWord("阅读", "阅读", 4.4f), ActivityWord("看书", "阅读", 4.2f),
        ActivityWord("跑步", "跑步", 4.6f), ActivityWord("骑行", "骑行", 4.6f),
        ActivityWord("运动", "运动", 4.2f), ActivityWord("烘焙", "烘焙", 4.6f),
        ActivityWord("做饭", "做饭", 4.4f), ActivityWord("加班", "加班", 4.2f),
        ActivityWord("拍照", "记录", 4f), ActivityWord("自然醒", "好眠", 4.6f),
        ActivityWord("早起", "早起", 4.2f),
        ActivityWord("爬山", "爬山", 4.8f), ActivityWord("晨跑", "跑步", 4.8f),
        ActivityWord("看电影", "看电影", 4.4f), ActivityWord("冥想", "冥想", 4.4f),
        ActivityWord("复习", "复习", 4.2f), ActivityWord("收拾", "收拾", 4.2f),
    )

    // ---- Public API -------------------------------------------------------

    fun analyze(
        body: String,
        images: List<NoteImage>,
        hour: Int,
        nowMillis: Long,
    ): Insight {
        val normalizedBody = normalizeBody(body)
        val analysisText = normalizedBody
        val mood = detectMood(analysisText, images)
        val title = suggestTitle(analysisText, mood, hour, images.isNotEmpty(), nowMillis)
        val imageAccent = images.asSequence().map { it.accent }.firstOrNull { it != 0L }
        val accentSpec = imageAccent?.let { AccentPalette.fromArgb(it) } ?: AccentPalette.fromArgb(mood.accent)
        val layout = recommendLayout(normalizedBody, images, mood.key)
        return Insight(
            title = title,
            body = normalizedBody,
            moodKey = mood.key,
            moodLabel = mood.label,
            moodLine = mood.line,
            layout = layout,
            layoutCaption = layoutCaption(layout),
            accent = accentSpec.argb,
            accentName = accentSpec.name,
            variants = layoutVariants(layout, images),
        )
    }

    fun moodLine(moodKey: String): String = moodByKey[moodKey]?.line ?: daily.line
    fun moodLabel(moodKey: String): String = moodByKey[moodKey]?.label ?: daily.label

    fun layoutTitle(layout: NoteLayout): String = when (layout) {
        NoteLayout.MAGAZINE -> "杂志感"
        NoteLayout.POSTCARD -> "明信片"
        NoteLayout.JOURNAL -> "手账拼贴"
        NoteLayout.QUOTE -> "留白札记"
    }

    fun layoutCaption(layout: NoteLayout): String = when (layout) {
        NoteLayout.MAGAZINE -> "大图与留白，让画面先说话"
        NoteLayout.POSTCARD -> "把这一刻，装进一封温柔的信"
        NoteLayout.JOURNAL -> "像一张贴在日记本里的拍立得"
        NoteLayout.QUOTE -> "让文字，成为这一页的主角"
    }

    fun layoutVariants(recommended: NoteLayout, images: List<NoteImage>): List<NoteLayout> {
        val base = if (images.isEmpty()) {
            listOf(NoteLayout.QUOTE, NoteLayout.MAGAZINE, NoteLayout.JOURNAL)
        } else {
            listOf(NoteLayout.MAGAZINE, NoteLayout.POSTCARD, NoteLayout.JOURNAL, NoteLayout.QUOTE)
        }
        return listOf(recommended) + base.filter { it != recommended }
    }

    fun normalizeBody(raw: String): String {
        val lines = raw.replace("\r\n", "\n").replace('\r', '\n').split('\n').map { it.trimEnd() }
        val out = mutableListOf<String>()
        var blankRun = 0
        for (line in lines) {
            if (line.isBlank()) {
                blankRun++
                if (out.isNotEmpty() && blankRun <= 1) out.add("")
            } else {
                blankRun = 0
                out.add(line.trim())
            }
        }
        while (out.isNotEmpty() && out.last().isBlank()) out.removeAt(out.lastIndex)
        return out.joinToString("\n")
    }

    // ---- Mood -------------------------------------------------------------

    private fun detectMood(text: String, images: List<NoteImage>): MoodSpec {
        val first = images.firstOrNull()
        val brightness = first?.brightness ?: 0.6f
        val saturation = first?.saturation ?: 0.25f
        val warmth = first?.warmth ?: 0f
        val hasImage = first != null

        val scores = LinkedHashMap<String, Float>()
        for (mood in moods) {
            var score = scoreCues(text, mood.cues)
            if (hasImage) {
                score += when (mood.key) {
                    "joyful" -> if (warmth > 0.08f && brightness > 0.56f && saturation > 0.24f) 0.85f else 0f
                    "warm" -> if (warmth > 0.1f && brightness > 0.5f && saturation < 0.45f) 0.6f else 0f
                    "free" -> if (warmth < 0.04f && saturation > 0.2f && brightness > 0.45f) 0.7f else 0f
                    "calm" -> if (warmth < 0.0f && brightness > 0.35f) 0.65f else 0f
                    "cozy" -> if (warmth > 0.02f && brightness > 0.62f && saturation < 0.28f) 0.65f else 0f
                    "reflective" -> if (brightness < 0.36f) 0.85f else 0f
                    "healing" -> if (warmth > 0.04f && brightness > 0.66f && saturation > 0.16f && saturation < 0.5f) 0.55f else 0f
                    else -> 0f
                }
            }
            scores[mood.key] = score
        }

        val bestText = moods.maxOf { scoreCues(text, it.cues) }
        if (text.isBlank()) {
            if (!hasImage) {
                // A brand-new blank page should feel like warm, everyday paper.
                scores["daily"] = (scores["daily"] ?: 0f) + 3f
            }
            // Image-only notes: make a confident, explainable reading from colour.
            val imagePicks = if (!hasImage) emptyList() else when {
                brightness < 0.35f -> listOf("reflective" to 3.4f, "calm" to 1.4f)
                warmth > 0.1f && brightness > 0.58f && saturation > 0.3f -> listOf("joyful" to 3.1f, "warm" to 2.0f)
                warmth > 0.02f && brightness > 0.62f && saturation < 0.26f -> listOf("cozy" to 3.2f, "healing" to 2.0f)
                warmth < 0.02f && saturation > 0.2f -> listOf("free" to 3.1f, "calm" to 2.2f)
                warmth < 0.04f -> listOf("calm" to 3.1f, "reflective" to 1.2f)
                else -> listOf("daily" to 2.4f, "cozy" to 2.0f)
            }
            for ((key, value) in imagePicks) scores[key] = (scores[key] ?: 0f) + value
        } else if (bestText < 1.6f && hasImage) {
            // Faint textual signal: let the photograph's light & palette help decide.
            val imageBias = when {
                brightness < 0.35f -> "reflective"
                warmth > 0.1f && brightness > 0.56f && saturation > 0.26f -> "joyful"
                warmth > 0.02f && brightness > 0.6f -> "cozy"
                warmth < 0.02f && saturation > 0.22f -> "free"
                else -> "calm"
            }
            scores[imageBias] = (scores[imageBias] ?: 0f) + 1.5f
        }

        // Priority on ties favours the gentler reading, then the stronger text cue.
        val priority = listOf("healing", "cozy", "calm", "joyful", "warm", "free", "reflective", "daily")
        var winner: MoodSpec? = null
        var best = 0.0001f
        for (key in priority) {
            val score = scores[key] ?: 0f
            if (score > best + 0.0001f) {
                best = score
                winner = moodByKey.getValue(key)
            }
        }
        // No cue at all (e.g. a plain errand or an offhand complaint) should read as an
        // ordinary day, not inherit "healing" just for being first in the priority list.
        return winner ?: daily
    }

    private fun scoreCues(text: String, cues: List<Cue>): Float {
        if (text.isBlank()) return 0f
        data class Match(val start: Int, val end: Int, val weight: Float)
        val matches = mutableListOf<Match>()
        for (cue in cues) {
            var from = 0
            while (from < text.length) {
                val index = text.indexOf(cue.phrase, from)
                if (index < 0) break
                matches.add(Match(index, index + cue.phrase.length, cue.weight))
                from = index + cue.phrase.length
            }
        }
        matches.sortWith(compareByDescending<Match> { it.weight }.thenByDescending { it.end - it.start })
        val occupied = BooleanArray(text.length)
        var total = 0f
        for (match in matches) {
            var overlap = false
            for (i in match.start until match.end) {
                if (occupied[i]) {
                    overlap = true
                    break
                }
            }
            if (!overlap) {
                total += match.weight
                for (i in match.start until match.end) occupied[i] = true
            }
        }
        return total
    }

    // ---- Layout -----------------------------------------------------------

    private fun recommendLayout(body: String, images: List<NoteImage>, moodKey: String): NoteLayout {
        if (images.isEmpty()) return NoteLayout.QUOTE
        val first = images.first()
        val length = body.count { !it.isWhitespace() }
        if (length >= 95) return if (images.size >= 2) NoteLayout.MAGAZINE else NoteLayout.QUOTE
        val bright = first.brightness
        val warm = first.warmth
        val saturation = first.saturation
        val portrait = first.aspect < 0.86f
        val warmMoods = setOf("cozy", "healing", "joyful", "warm", "daily")

        if (images.size >= 2) {
            return if (warm > 0.06f && bright > 0.5f && moodKey in setOf("cozy", "healing", "joyful", "warm")) {
                NoteLayout.JOURNAL
            } else {
                NoteLayout.MAGAZINE
            }
        }
        if (bright < 0.36f) return NoteLayout.MAGAZINE
        if (moodKey == "calm" || moodKey == "reflective") {
            return if (portrait && warm > 0.02f && bright > 0.48f && moodKey == "calm") NoteLayout.POSTCARD else NoteLayout.MAGAZINE
        }
        if (warm > 0.07f && bright > 0.48f && saturation > 0.17f && moodKey in warmMoods) {
            return if (first.aspect > 1.04f) NoteLayout.POSTCARD else NoteLayout.JOURNAL
        }
        if (portrait && saturation < 0.2f && bright > 0.58f) return NoteLayout.JOURNAL
        return if (first.aspect > 0.9f) NoteLayout.POSTCARD else NoteLayout.MAGAZINE
    }

    // ---- Titles -----------------------------------------------------------

    private val foodTags = setOf("咖啡", "烘焙", "饮品", "茶", "早餐", "晚餐", "午餐", "甜点", "冰淇淋", "美食", "家常菜", "草莓")
    private val leisureActivities = setOf("散步", "爬山", "跑步", "骑行", "旅行", "发呆", "阅读", "烘焙", "做饭", "看电影", "冥想")
    private val timeHintOrder = listOf(
        "大半夜" to "深夜", "半夜" to "深夜", "深夜" to "深夜", "凌晨" to "凌晨",
        "清晨" to "清晨", "早晨" to "清晨", "早上" to "清晨", "上午" to "上午",
        "中午" to "午后", "午后" to "午后", "下午" to "午后",
        "傍晚" to "黄昏", "黄昏" to "黄昏", "晚上" to "夜晚", "夜里" to "夜晚", "夜晚" to "夜晚",
        "周末" to "周末", "假期" to "假期",
    )
    private val descriptorStop = "的了着过地得在是把被和与又还就都也很不没我你他她它这那两几去来到有而而且但却再才只刚更最太真今昨明发现看见拍买收找坐躺放站走片场阵次份杯壶个种些条张之其所以为"
    private val descriptorBanned = "的了着过地得在是把被和与又还就都也很不没我你他她它这那几些个种份杯壶片场阵次去来到而而且但却再才只刚更最太真今昨明之其所以为"
    private val singleCharDescriptors = setOf("新", "旧", "小", "大", "老", "甜", "冰", "热", "暖", "冷", "软", "好", "美")
    private val bareFillers = setOf(
        "今天", "明天", "昨天", "最近", "刚才", "刚刚", "现在", "然后", "所以", "但是", "可是", "不过",
        "就是", "这个", "那个", "什么", "怎么", "为什么", "然后呢", "还好", "好吧", "算了",
    )

    fun suggestTitle(
        text: String,
        mood: MoodSpec,
        hour: Int,
        hasImages: Boolean,
        nowMillis: Long,
    ): String {
        val clean = text.trim()
        if (clean.isBlank()) return fallbackTitle(mood.key, hour, hasImages, 0)
        shortNoteTitle(clean)?.let { return it }

        val sentences = splitSentences(clean).take(3)
        val joined = sentences.joinToString("，")
        val subjects = findSubjectHits(joined).sortedByDescending { it.weight }
        val primary = subjects.firstOrNull()
        val secondary = subjects.firstOrNull { it.tag != primary?.tag }
        val timeHint = detectTimeHint(joined)
        val candidates = mutableListOf<TitleCandidate>()

        // 1. Highly idiomatic, hand-curated patterns that make casual writing shine.
        if (joined.contains("自然醒") && joined.contains("周末")) {
            candidates += TitleCandidate("睡到自然醒的周末", 40f)
        }
        if (Regex("什么[也]?(没|不)(做|干)").containsMatchIn(joined)) {
            candidates += TitleCandidate("什么也不做的${timeWord(hour)}", 31f)
        }

        // 2. Two food/drink nouns make a café-menu style title.
        val foodSubjects = subjects.filter { it.tag in foodTags }.distinctBy { it.tag }
        if (foodSubjects.size >= 2) {
            val a = foodSubjects[0].word
            val b = foodSubjects[1].word
            if (a != b && a.length + b.length <= 11) {
                val linkedByPei = joined.contains("配")
                val connector = if (linkedByPei) "配" else "与"
                candidates += TitleCandidate("$a$connector$b", if (linkedByPei) 34f else 25f)
            }
        }

        // 3. Subject-led editorial titles: place / descriptor / time + subject.
        val place = detectPlace(joined)
        if (primary != null) {
            val subject = primary.word
            val descriptor = detectDescriptor(joined, primary)
            if (place != null) {
                // 「海边的明信片」「公园的小狗」: anchor on the strongest subject that is not the place itself.
                val placeSubject = subjects.firstOrNull {
                    it.word != place && !place.contains(it.word) && !it.word.contains(place) && it.weight >= 6.2f
                }
                if (placeSubject != null) {
                    val placeDescriptor = detectDescriptor(joined, placeSubject)?.takeIf {
                        !it.contains(place) && !place.contains(it)
                    }
                    val descriptorPrefix = placeDescriptor?.let { if (it.endsWith("色")) it else "${it}的" }
                    val merged = buildString {
                        append(place).append('的')
                        if (descriptorPrefix != null && descriptorPrefix.length + placeSubject.word.length + place.length + 2 <= 15) {
                            append(descriptorPrefix)
                        }
                        append(placeSubject.word)
                    }
                    if (merged.length in 5..15) candidates += TitleCandidate(merged, 33f)
                }
            }
            if (descriptor != null) {
                val phrased = "${descriptor}的${subject}"
                if (phrased.length in 4..14) candidates += TitleCandidate(phrased, 30f)
            }
            if (timeHint != null && primary.weight >= 7.2f && timeHint !in setOf("周末", "假期")) {
                val rooted = "${timeHint}的${subject}"
                if (rooted.length in 5..14) candidates += TitleCandidate(rooted, 28.5f)
            }
            if (secondary != null && primary.weight >= 6.4f && secondary.weight >= 6.4f) {
                if (primary.word != secondary.word) {
                    val paired = "${primary.word}与${secondary.word}"
                    if (paired.length <= 11) candidates += TitleCandidate(paired, 24f)
                }
            }
            if (mood.key == "healing" && subject.length <= 5 && !subject.contains("早餐")) {
                val t = "被${subject}治愈的${timeWord(hour)}"
                if (t.length <= 13) candidates += TitleCandidate(t, 21f)
            }
        }

        // 4. Light activity titles: "周末爬山" / "公园散步".
        val activity = findActivityHits(joined).firstOrNull { it.tag in leisureActivities }
        if (activity != null) {
            if (timeHint != null && timeHint != activity.tag && timeHint.length + activity.tag.length <= 8 &&
                shareSentence(joined, timeHint, activity.word)
            ) {
                candidates += TitleCandidate("${timeHint}${activity.tag}", 26.5f)
            }
            if (place != null && place.length + activity.tag.length <= 9 &&
                place != activity.tag && !place.contains(activity.tag) && !activity.tag.contains(place) &&
                !place.contains(activity.word) && !activity.word.contains(place) &&
                shareClause(joined, place, activity.word)
            ) {
                candidates += TitleCandidate("${place}${activity.tag}", 26f)
            }
        }

        // 5. Cleaned opening clauses — stripped of fillers, never raw sentence dumps.
        val clauseCandidates = mutableListOf<TitleCandidate>()
        var sentenceIndex = 0
        for (sentence in sentences.take(2)) {
            val clauses = splitClauses(sentence).take(6)
            var clauseIndex = 0
            for (raw in clauses) {
                for (form in clauseTitleForms(raw)) {
                    val candidateText = form.text
                    if (candidateText.length !in 2..10) continue
                    if (isDiscourseOnly(candidateText) || isNoise(candidateText)) continue
                    if (startsWithBadLeader(candidateText) || hasBadEnding(candidateText)) continue
                    var score = 11.5f - abs(candidateText.length - 8) * 0.82f
                    val clauseHits = findSubjectHits(candidateText)
                    if (clauseHits.isNotEmpty()) score += 3.2f + (clauseHits.maxOf { it.weight } - 5f) * 0.32f
                    score -= sentenceIndex * 1.25f
                    score -= clauseIndex * 0.36f
                    score -= form.penalty
                    score += sentenceLikePenalty(candidateText)
                    if (candidateText.endsWith("的一天") || candidateText.endsWith("的日子") ||
                        candidateText.endsWith("的时光") || candidateText.endsWith("的瞬间") ||
                        candidateText.endsWith("的时刻") || candidateText.endsWith("的片刻") ||
                        candidateText.endsWith("的午后") || candidateText.endsWith("的清晨") ||
                        candidateText.endsWith("的早晨") || candidateText.endsWith("的夜晚") ||
                        candidateText.endsWith("的黄昏") || candidateText.endsWith("的周末")
                    ) score += 1.6f
                    if (candidateText.contains("《") && candidateText.contains("》")) score += 1.6f
                    if (Regex("(到(深夜|凌晨|很晚|天亮)|到[一二两三四五六七八九十\\d]+点|一整[天晚]|一上午|一下午)").containsMatchIn(candidateText)) {
                        score += 0.8f
                    }
                    clauseCandidates += TitleCandidate(candidateText, score)
                }
                clauseIndex++
            }
            sentenceIndex++
        }
        val bestClause = clauseCandidates.maxByOrNull { it.score }
        if (bestClause != null) {
            // Editorial phrases outrank a merely passable clause; clauses still win when
            // there is no strong subject / place / time to build a title around.
            candidates += TitleCandidate(bestClause.text, (bestClause.score - 4.5f).coerceAtMost(19f))
        }
        clauseCandidates.firstOrNull {
            it.text.endsWith("的一天") || it.text.endsWith("的日子") || it.text.endsWith("的时光")
        }?.let { candidates += it }

        val best = candidates.maxByOrNull { it.score }
        val chosen = best?.text?.let { tidyTitle(it) }
        if (!chosen.isNullOrBlank() && chosen.length >= 2) return chosen.take(16)
        return fallbackTitle(mood.key, hour, hasImages, clean.hashCode())
    }

    /**
     * Salient Chinese keywords for the on-device vision model: time, place, descriptor+nouns and
     * activities. Returns an empty list for text without recognizable Chinese cues (for example
     * English notes); the vision model then works from the photo alone.
     */
    fun titleKeywords(text: String, limit: Int = 5): List<String> {
        val clean = text.trim()
        if (clean.isBlank() || limit <= 0) return emptyList()
        val joined = splitSentences(clean).take(3).joinToString("，")
        val out = LinkedHashSet<String>()
        fun add(value: String?) {
            val v = value?.trim().orEmpty()
            if (v.length in 1..8) out += v
        }
        val timeHint = detectTimeHint(joined)
        val place = detectPlace(joined)
        val subjects = findSubjectHits(joined).sortedByDescending { it.weight }
        val primary = subjects.firstOrNull()
        add(timeHint)
        add(place)
        if (primary != null) {
            val descriptor = detectDescriptor(joined, primary)
            val combined = if (descriptor != null) descriptor + primary.word else primary.word
            if (combined.length in 2..10) out += combined else add(primary.word)
            subjects.firstOrNull { it.tag != primary.tag && it.word != place }?.let { secondary ->
                val secondaryDescriptor = detectDescriptor(joined, secondary)
                val secondaryCombined = if (secondaryDescriptor != null) secondaryDescriptor + secondary.word else secondary.word
                if (secondaryCombined.length in 2..10) out += secondaryCombined
            }
        } else if (place == null && timeHint == null) {
            val clause = splitClauses(joined)
                .map { tidyTitle(cleanClause(it)) }
                .firstOrNull { it.length in 2..8 && !isNoise(it) && !isDiscourseOnly(it) }
            add(clause)
        }
        findActivityHits(joined).firstOrNull { it.tag in leisureActivities }?.let { add(it.word) }
        return out.filter { it.isNotBlank() }.take(limit)
    }

    /** A short, single-phrase note is already its own headline ("好累", "下雨了", "晚安"). */
    private fun shortNoteTitle(clean: String): String? {
        if (splitSentences(clean).size != 1) return null
        val raw = stripOuterParticles(clean)
        if (raw.isEmpty() || raw.any { it.isWhitespace() }) return null
        val normalized = cleanClause(raw)
        val candidate = normalized.takeIf { it.length in 2..6 } ?: raw
        if (candidate.length !in 2..8) return null
        if (candidate.any { it.isWhitespace() }) return null
        if (isNoise(candidate) || isDiscourseOnly(candidate) || candidate in bareFillers) return null
        return tidyTitle(candidate)
    }

    private fun splitClauses(sentence: String): List<String> =
        sentence.split(Regex("[，,、：:；;—]+|(?=但是|可是|不过|所以|于是|然后|结果|而且|虽然|因为|如果)"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }

    private fun detectTimeHint(text: String): String? {
        var best: Pair<Int, String>? = null
        for ((phrase, canonical) in timeHintOrder) {
            val idx = text.indexOf(phrase)
            if (idx >= 0 && (best == null || idx < best.first)) best = idx to canonical
        }
        return best?.second
    }

    private fun findActivityHits(text: String): List<ActivityHit> =
        activityWords.mapNotNull { act ->
            val idx = text.indexOf(act.word)
            if (idx < 0) null else ActivityHit(act.word, act.tag, idx)
        }.sortedBy { it.start }

    private fun shareClause(text: String, a: String, b: String): Boolean =
        text.split(Regex("[，,。！？!?；;\\n]+")).any { it.contains(a) && it.contains(b) }

    private fun shareSentence(text: String, a: String, b: String): Boolean =
        text.split(Regex("[。！？!?；;\\n]+")).any { it.contains(a) && it.contains(b) }

    private fun clauseTitleForms(raw: String): List<ClauseForm> {
        val out = mutableListOf<ClauseForm>()
        val base = stripOuterParticles(raw)
        if (base.isEmpty()) return out
        fun add(text: String, penalty: Float) {
            val t = tidyTitle(text)
            if (t.isNotEmpty() && out.none { it.text == t }) out += ClauseForm(t, penalty)
        }
        val cleaned = cleanClause(raw)
        add(cleaned, 0f)
        // 「第一次…」 is already a headline in itself.
        val firstIdx = base.indexOf("第一次")
        if (firstIdx > 0) add(cleanClause(base.substring(firstIdx)), -0.6f)
        // X好Y → Y的X / 好Y的X (空气好清新 → 清新的空气; 天气好热 → 好热的天气).
        Regex("^([\\u4e00-\\u9fa5]{2})(好|很|太|真|超|挺|非常|特别|有点)([\\u4e00-\\u9fa5]{1,2})$")
            .matchEntire(cleaned)?.let { m ->
                val prefix = m.groupValues[1]
                val adv = m.groupValues[2]
                val adj = m.groupValues[3]
                val adjective = if (adj.length == 1) "${if (adv == "很") "很" else adv}$adj" else adj
                add("${adjective}的${prefix}", -0.8f)
            }
        // Drop a leftover 了 in the middle: 「去了医院」→「去医院」.
        if (cleaned.contains("了")) {
            val without = tidyTitle(cleaned.replace("了", ""))
            if (without.length >= 3) add(without, 0.4f)
        }
        return out
    }

    private fun startsWithBadLeader(text: String): Boolean {
        val leaders = listOf(
            "但是", "可是", "不过", "所以", "因为", "如果", "虽然", "而且", "然后", "结果", "就是", "其实", "还有",
            "突然", "忽然", "感觉", "觉得", "发现", "希望", "终于", "居然", "竟然", "那么", "这个", "那个",
            "今天", "昨天", "明天", "最近", "刚才", "刚刚", "正在", "一直", "总是",
        )
        return leaders.any { text.startsWith(it) } || text.first() in "的了着过吧啊吗呢啦哦呀嘛"
    }

    private fun hasBadEnding(text: String): Boolean {
        if (text.last() in "吧啊吗呢啦哦嘛呀哈") return true
        val endings = listOf("的时候", "然后", "但是", "因为", "所以", "如果", "而且", "不过", "可是", "然后呢", "的")
        return endings.any { text.endsWith(it) }
    }

    private fun sentenceLikePenalty(text: String): Float {
        var penalty = 0f
        if (Regex("[我你他她它]|咱们|我们|你们|他们").containsMatchIn(text)) penalty += 1.4f
        // Count 了 only; 着/过 are far too common inside ordinary words (活着、听着…).
        val particles = text.count { it == '了' }
        penalty += particles * 0.9f
        for (marker in listOf(
            "但是", "可是", "不过", "所以", "因为", "如果", "虽然", "而且", "然后", "结果", "希望", "感觉", "觉得",
            "发现", "突然", "忽然", "终于", "居然", "竟然", "其实", "真的", "有点", "非常", "特别", "好像", "似乎",
            "还是", "又是",
        )) {
            if (text.contains(marker)) penalty += 0.9f
        }
        val degree = Regex("(很|太|真|超|挺|非常|特别|有点)").findAll(text).count()
        penalty += degree * 1.0f
        if (text.startsWith("把")) penalty -= 0.6f
        if (Regex("^(看完|读完|听完|写完|做完|吃完|跑完)").containsMatchIn(text) && text.length > 6) penalty += 0.9f
        return -penalty.coerceAtMost(4.2f)
    }

    private fun isNoise(text: String): Boolean {
        val letters = text.filter { it.isLetterOrDigit() }
        if (letters.isEmpty()) return true
        if (letters.length >= 2 && letters.all { it == letters.first() }) return true
        val meaningful = letters.filterNot { it in "嗯呃额哎诶啊哦噢唉害哈呀吧呢吗啦嘛呵" }
        return meaningful.length < 2
    }

    private fun fallbackTitle(moodKey: String, hour: Int, hasImages: Boolean, seed: Int): String {
        val time = timeWord(hour)
        val pool = if (hasImages) {
            when (time) {
                "清晨" -> listOf("被晨光叫醒的瞬间", "清晨的一帧安静", "把清晨装进镜头里")
                "午后" -> listOf("被镜头留住的午后", "午后的一小片闲心", "光和影都刚刚好")
                "黄昏" -> listOf("被晚风收好的黄昏", "黄昏里的一帧温柔", "把落日悄悄留下")
                else -> listOf("被夜色轻轻包住", "夜色里的一点微光", "夜晚收藏的一片安静")
            }
        } else {
            when (moodKey) {
                "cozy" -> listOf("慢下来的一天", "什么都不做的片刻", "给自己留一点空白")
                "healing" -> listOf("被今天轻轻接住", "细小而确定的幸福", "今天也有被好好对待")
                "joyful" -> listOf("今天的小小雀跃", "把快乐记在这里", "值得开心的一件小事")
                "reflective" -> listOf("时间留下的轻轻回响", "想对今天说声辛苦", "心里的一点小波澜")
                "warm" -> listOf("平常日子里的温度", "被惦记的一个瞬间", "把暖意写下来")
                "free" -> listOf("跟着风走一走", "去更远一点的地方", "把自由写进今天")
                else -> when (time) {
                    "清晨" -> listOf("清晨的短短几行", "把今天轻轻打开")
                    "午后" -> listOf("午后的一点闲话", "写给平常的一天")
                    "黄昏" -> listOf("黄昏里的小心情", "日落之前的小记")
                    else -> listOf("夜晚的几句碎碎念", "睡前留下一点心情")
                }
            }
        }
        return pool[Math.floorMod(seed, pool.size)]
    }

    private fun tidyTitle(raw: String): String {
        var title = raw.trim().trim('，', ',', '。', '.', '！', '!', '？', '?', '：', ':', '；', ';', '、', '…', '～', '~', ' ')
        title = title.replace(Regex("\\s+"), " ")
        // A trailing standalone particle rarely helps a headline.
        while (title.length > 8 && title.endsWith("的时候")) title = title.removeSuffix("的时候")
        return title
    }

    private fun stripOuterParticles(raw: String): String = raw.trim().trim('，', ',', '。', '.', '！', '!', '？', '?', '～', '~', '…', ' ')

    private fun cleanClause(raw: String): String {
        var s = stripOuterParticles(raw)
        val interjections = listOf("嗯", "呃", "额", "哎", "诶", "啊", "哦", "噢", "唉", "害", "哈哈", "嘿嘿")
        val transitions = listOf(
            "又是一整天", "又是一天", "怎么说呢", "说实话", "老实说", "老实讲", "总之", "然后", "其实", "就是", "还有", "而且", "不过", "但是",
            "可是", "所以", "于是", "另外", "对了", "刚好", "正好", "结果", "居然", "竟然", "好在", "终于", "后来",
            "最后", "首先", "突然", "忽然", "感觉", "觉得", "发现", "原来", "好像", "似乎", "希望", "真想", "好想",
            "试着", "尝试", "我在想", "我想", "在想", "又是", "还是", "只是", "怕",
        )
        val withPeople = listOf("和朋友", "和室友", "和同事", "和同学", "和闺蜜", "和家人", "和爸妈")
        val timePrefixes = listOf(
            "今天早上", "今天上午", "今天中午", "今天下午", "今天傍晚", "今天晚上", "昨天早上", "昨天晚上",
            "今天", "昨天", "前天", "最近", "刚刚", "刚才", "早上", "上午", "中午", "下午", "傍晚", "晚上",
            "大半夜", "半夜", "深夜", "凌晨", "清晨", "早晨", "这天", "那天", "这周", "上周", "今年", "去年",
        )
        // Peel filler layers repeatedly: 「今天终于…」→「终于…」→…
        var changed = true
        var guard = 0
        while (changed && guard < 5) {
            changed = false
            guard++
            while (true) {
                val hit = interjections.firstOrNull { s.startsWith(it) && s.length > it.length + 2 } ?: break
                s = s.removePrefix(hit)
                changed = true
            }
            while (true) {
                val hit = transitions.firstOrNull { s.startsWith(it) && s.length > it.length + 2 } ?: break
                s = s.removePrefix(hit)
                changed = true
            }
            withPeople.firstOrNull { s.startsWith(it) && s.length > it.length + 3 }?.let {
                s = s.removePrefix(it)
                changed = true
            }
            timePrefixes.firstOrNull { s.startsWith(it) && s.length - it.length >= 4 }?.let {
                s = s.removePrefix(it)
                changed = true
            }
        }
        s = s.replace("第一次尝试", "第一次").replace("尝试着", "")
        s = s.replace(Regex("(把|将|被)?[\\u4e00-\\u9fa5]{1}了很久的")) { it.groupValues[1] }
        s = s.replace(Regex("^去(?=[看吃买做拍爬跑走逛听读写喝玩])"), "")
        s = s.replace(Regex("了(?=[一二两三四五六七八九十半几个])"), "")
        s = stripOuterParticles(s)
        while (s.length > 3 && s.last() in "了吧啊呀呢啦哦嘛哈") s = s.dropLast(1)
        while (s.length > 4 && s.endsWith("的时候")) s = s.removeSuffix("的时候")
        return stripOuterParticles(s)
    }

    private fun isDiscourseOnly(text: String): Boolean {
        val t = text.trim()
        if (t.length < 2) return true
        return Regex("^(就是|其实|然后|还有|突然|忽然|感觉|觉得|发现|原来|总之|怎么说呢|说实话|老实说|有点|有一点|希望|但是|可是|不过|所以|因为|如果|虽然|而且|结果|还是|又是|今天|昨天|明天|最近|刚才|刚刚|现在|真的|确实|好像|似乎|终于|居然|竟然|反正|算了|嗯+|啊+|哦+|哈+|呃+|额+|唉+)+$").matches(t)
    }

    private fun splitSentences(text: String): List<String> =
        text.split(Regex("[。！？!?；;\\n]+")).map { it.trim() }.filter { it.isNotEmpty() }

    private fun findSubjectHits(text: String): List<SubjectHit> {
        val candidates = mutableListOf<SubjectHit>()
        for (subject in subjectWords) {
            var from = 0
            while (from < text.length) {
                val idx = text.indexOf(subject.word, from)
                if (idx < 0) break
                candidates.add(SubjectHit(subject.word, subject.tag, subject.weight, idx, idx + subject.word.length))
                from = idx + subject.word.length
            }
        }
        // Prefer longer (more specific) nouns when spans overlap.
        candidates.sortWith(compareByDescending<SubjectHit> { it.end - it.start }.thenByDescending { it.weight }.thenBy { it.start })
        val chosen = mutableListOf<SubjectHit>()
        for (candidate in candidates) {
            if (chosen.any { it.start < candidate.end && candidate.start < it.end }) continue
            chosen.add(candidate)
        }
        return chosen
    }

    private fun detectPlace(text: String): String? {
        val patterns = listOf(
            Regex("(下班|回家|上班|放学|出门|散步|晨跑)路上"),
            Regex("楼下(?:的)?[\\u4e00-\\u9fa5]{0,4}(?:店|馆|铺|摊)"),
            Regex("(街角|巷口|窗边|窗台|阳台|公园|山顶|湖边|河边|海边|咖啡馆|咖啡店|小酒馆|酒馆|书店|图书馆|车站|地铁上|厨房里|房间里|食堂|操场)"),
        )
        var best: Pair<Int, String>? = null
        for (regex in patterns) {
            val match = regex.find(text) ?: continue
            val groups = match.groupValues.drop(1).filter { it.isNotEmpty() }
            val value = if (match.value.endsWith("路上")) match.value else groups.firstOrNull() ?: match.value
            if (best == null || match.range.first < best.first) best = match.range.first to value
        }
        return best?.second
    }

    private fun detectDescriptor(text: String, subject: SubjectHit): String? {
        var idx = text.indexOf(subject.word)
        while (idx >= 0) {
            // 「……的 + subject」 (粉橘色的晚霞 / 窗台上的多肉).
            if (idx >= 1 && text[idx - 1] == '的') {
                var start = idx - 1
                while (start > 0 && idx - 1 - start < 4) {
                    val c = text[start - 1]
                    if (!c.isLetter() || c in descriptorStop) break
                    start--
                }
                val raw = text.substring(start, idx - 1)
                cleanupDescriptor(raw)?.let { return it }
            }
            // Attached adjective without 的 (粉橘色晚霞 / 新键盘). Keep the bar high so a verb
            // phrase like 「早上挤」 never becomes a descriptor.
            if (idx >= 1) {
                var start = idx
                while (start > 0 && idx - start < 3) {
                    val c = text[start - 1]
                    if (!c.isLetter() || c in descriptorStop) break
                    start--
                }
                val raw = text.substring(start, idx)
                val looksLikeModifier = (raw.length == 1 && raw in singleCharDescriptors) ||
                    (raw.length in 2..3 && raw.endsWith("色"))
                if (looksLikeModifier) cleanupDescriptor(raw)?.let { return it }
            }
            val next = text.indexOf(subject.word, idx + subject.word.length)
            if (next <= idx) break
            idx = next
        }
        return null
    }

    private fun cleanupDescriptor(raw: String): String? {
        var s = raw.trim().trim('的')
        s = s.replace(Regex("^[一两几半][个只张条份杯壶片场阵次件些]"), "")
        if (s.length !in 1..4) return null
        if (!s.all { it.isLetter() }) return null
        if (s.any { it in descriptorBanned }) return null
        if (s.length == 1 && s !in singleCharDescriptors) return null
        if (s in setOf("这样", "那样", "这种", "那种", "一切", "所有", "很多", "好多", "有些", "一点", "一片", "一场", "一款")) return null
        return s
    }

    // ---- Shared helpers ---------------------------------------------------

    fun timeWord(hour: Int): String = when (hour.coerceIn(0, 23)) {
        in 5..10 -> "清晨"
        in 11..16 -> "午后"
        in 17..19 -> "黄昏"
        else -> "夜晚"
    }

    fun greeting(hour: Int): String = when (hour.coerceIn(0, 23)) {
        in 5..10 -> "早安，今天也慢慢来。"
        in 11..13 -> "午安，给忙碌留一点空白。"
        in 14..17 -> "下午好，把此刻随手记下。"
        in 18..22 -> "晚上好，今天过得怎么样？"
        else -> "夜深了，写几句就休息吧。"
    }

    private fun cues(vararg pairs: Pair<String, Float>): List<Cue> = pairs.map { Cue(it.first, it.second) }
}
