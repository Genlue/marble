package com.shouji.notes.core

import kotlin.math.abs

/**
 * 手记的端侧「智能」核心：标题提炼、情绪理解、标签提取、配色与版式选择。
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
    )

    // ---- Public API -------------------------------------------------------

    fun analyze(
        body: String,
        images: List<NoteImage>,
        hour: Int,
        nowMillis: Long,
    ): Insight {
        val normalizedBody = normalizeBody(body)
        val analysisText = extractHashtags(normalizedBody).second
        val mood = detectMood(analysisText, images)
        val tags = extractTags(normalizedBody, analysisText, mood, images, hour)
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
            tags = tags,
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
        var winner = moods.first()
        var best = -1f
        for (key in priority) {
            val score = scores[key] ?: 0f
            if (score > best + 0.0001f) {
                best = score
                winner = moodByKey.getValue(key)
            }
        }
        return winner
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

    // ---- Tags -------------------------------------------------------------

    private fun extractHashtags(body: String): Pair<List<String>, String> {
        val regex = Regex("#([\\p{L}\\p{N}_]{1,14})")
        val tags = regex.findAll(body)
            .map { it.groupValues[1].trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .take(3)
            .toList()
        val stripped = regex.replace(body, " ").replace(Regex("[ \\t]{2,}"), " ").trim()
        return tags to stripped
    }

    private fun extractTags(
        body: String,
        analysisText: String,
        mood: MoodSpec,
        images: List<NoteImage>,
        hour: Int,
    ): List<String> {
        val tags = LinkedHashSet<String>()
        tags.addAll(extractHashtags(body).first)
        val hits = findSubjectHits(analysisText).sortedByDescending { it.weight }
        for (hit in hits) {
            if (tags.size >= 3) break
            tags.add(hit.tag)
        }
        if (tags.size < 3) {
            for (act in activityWords.sortedByDescending { it.weight }) {
                if (tags.size >= 3) break
                if (analysisText.contains(act.word) && act.tag !in tags) tags.add(act.tag)
            }
        }
        if (tags.isEmpty()) {
            tags.add(timeWord(hour))
            tags.add(if (images.isNotEmpty()) "影像" else "随记")
        } else if (tags.size == 1) {
            val tw = timeWord(hour)
            if (tw !in tags) tags.add(tw)
            else if (images.isNotEmpty()) tags.add("影像")
        }
        return tags.take(3)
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

    fun suggestTitle(
        text: String,
        mood: MoodSpec,
        hour: Int,
        hasImages: Boolean,
        nowMillis: Long,
    ): String {
        val clean = text.trim()
        if (clean.isBlank()) return fallbackTitle(mood.key, hour, hasImages, 0)
        val sentences = splitSentences(clean).take(3)
        val joined = sentences.joinToString("，")
        val subjects = findSubjectHits(joined).sortedByDescending { it.weight }
        val primary = subjects.firstOrNull()
        val secondary = subjects.firstOrNull { it.tag != primary?.tag }
        val candidates = mutableListOf<TitleCandidate>()

        // 1. Highly idiomatic, hand-curated patterns that make casual writing shine.
        if (joined.contains("自然醒") && joined.contains("周末")) {
            candidates += TitleCandidate("睡到自然醒的周末", 40f)
        }
        if (Regex("什么[也]?(没|不)做").containsMatchIn(joined)) {
            candidates += TitleCandidate("什么也不做的${timeWord(hour)}", 31f)
        }

        // 2. Two food/drink nouns joined by 「配」 read like a café menu line.
        val foodTags = setOf("咖啡", "烘焙", "饮品", "茶", "早餐", "晚餐", "午餐", "甜点", "冰淇淋", "美食", "草莓")
        val foodSubjects = subjects.filter { it.tag in foodTags }.distinctBy { it.tag }
        if (foodSubjects.size >= 2) {
            val a = foodSubjects[0].word
            val b = foodSubjects[1].word
            if (a != b && a.length + b.length <= 12) {
                candidates += TitleCandidate("${a}配${b}", 34f)
            }
        }

        // 3. Subject-led editorial titles: place + descriptor + subject.
        val place = detectPlace(joined)
        if (primary != null) {
            val descriptor = detectDescriptor(joined, primary)
            val subject = primary.word
            if (place != null && place != subject && !place.contains(subject) && !subject.contains(place)) {
                val descriptorPrefix = descriptor?.let { if (it.endsWith("色")) it else "${it}的" }
                val merged = buildString {
                    append(place).append('的')
                    if (descriptorPrefix != null && descriptorPrefix.length + subject.length + place.length + 2 <= 15) {
                        append(descriptorPrefix)
                    }
                    append(subject)
                }
                if (merged.length in 5..15) candidates += TitleCandidate(merged, 33f)
            }
            if (descriptor != null) {
                val phrased = "${descriptor}的${subject}"
                if (phrased.length in 4..14) candidates += TitleCandidate(phrased, 30f)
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

        // 4. Verbatim clauses from the opening sentences.
        var sentenceIndex = 0
        for (sentence in sentences.take(2)) {
            val clauses = sentence.split(Regex("[，,、：:；;—]+")).filter { it.isNotBlank() }
            var clauseIndex = 0
            for (raw in clauses.take(5)) {
                val original = stripOuterParticles(raw)
                val cleaned = cleanClause(raw)
                for ((candidateText, penalty) in listOf(original to 0f, cleaned to 0.2f)) {
                    if (candidateText.length !in 4..16) continue
                    if (isDiscourseOnly(candidateText)) continue
                    var score = 11f - abs(candidateText.length - 9) * 0.72f
                    val clauseHits = findSubjectHits(candidateText)
                    if (clauseHits.isNotEmpty()) score += 3.0f + (clauseHits.first().weight - 5f) * 0.3f
                    score -= sentenceIndex * 1.2f
                    score -= clauseIndex * 0.35f
                    score -= penalty
                    if (clauseHits.isEmpty() && primary != null && primary.weight >= 7.4f) score -= 2.2f
                    if (candidateText.endsWith("了") && candidateText.length > 10) score -= 0.4f
                    candidates += TitleCandidate(candidateText, score)
                }
                clauseIndex++
            }
            sentenceIndex++
        }

        val best = candidates.maxByOrNull { it.score }
        val chosen = best?.text?.let { tidyTitle(it) }
        if (!chosen.isNullOrBlank() && chosen.length >= 3) return chosen.take(16)
        return fallbackTitle(mood.key, hour, hasImages, clean.hashCode())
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
                "reflective" -> listOf("夜色里的一点心事", "时间留下的轻轻回响", "想对今天说声辛苦")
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
        val interjections = listOf("嗯", "呃", "额", "哎", "诶", "啊", "哦", "噢", "唉", "害")
        var changed = true
        while (changed) {
            changed = false
            for (word in interjections) {
                if (s.startsWith(word) && s.length > word.length + 3) {
                    s = s.removePrefix(word)
                    changed = true
                }
            }
        }
        val transitions = listOf(
            "怎么说呢", "说实话", "老实说", "总之", "然后", "其实", "就是", "还有", "而且", "不过", "但是",
            "所以", "于是", "另外", "对了", "刚好", "正好",
        )
        changed = true
        while (changed) {
            changed = false
            for (word in transitions) {
                if (s.startsWith(word) && s.length > word.length + 3) {
                    s = s.removePrefix(word)
                    changed = true
                }
            }
        }
        val timePrefixes = listOf("今天", "昨天", "前天", "最近", "刚刚", "刚才", "早上", "上午", "中午", "下午", "傍晚", "晚上", "这天", "那天")
        for (word in timePrefixes) {
            if (s.startsWith(word) && s.length - word.length >= 4) {
                s = s.removePrefix(word)
                break
            }
        }
        return stripOuterParticles(s)
    }

    private fun isDiscourseOnly(text: String): Boolean {
        val t = text.trim()
        if (t.length < 3) return true
        return Regex("^(就是|其实|然后|还有|突然|忽然|感觉|觉得|发现|原来|总之|怎么说呢|说实话|老实说|有点|有一点)+$").matches(t)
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
            Regex("(下班|回家|上班|放学|出门|散步)路上"),
            Regex("楼下(?:的)?[\\u4e00-\\u9fa5]{0,4}(?:店|馆|铺|摊|咖啡店|书店)"),
            Regex("(街角|巷口|窗边|阳台|公园|山顶|湖边|河边|咖啡馆|咖啡店|书店|图书馆|车站|地铁上|厨房里|房间里)"),
        )
        var best: Pair<Int, String>? = null
        for (regex in patterns) {
            val match = regex.find(text) ?: continue
            val value = if (match.value.endsWith("路上")) {
                match.value
            } else if (match.groupValues.size > 1 && match.groupValues[1].isNotEmpty()) {
                match.groupValues[1]
            } else {
                match.value
            }
            if (best == null || match.range.first < best.first) best = match.range.first to value
        }
        return best?.second
    }

    private fun detectDescriptor(text: String, subject: SubjectHit): String? {
        // Only adjectives immediately before the subject: 「粉橘色的晚霞」.
        var idx = text.indexOf(subject.word)
        while (idx >= 0) {
            if (idx >= 1) {
                var cursor = idx - 1
                if (text[cursor] == '的') cursor--
                if (cursor >= 0) {
                    val stop = "在是把被和与又还就都也很不没今昨明我你他她它这那两几些个种份杯壶片场阵次去来到有里上中下着过了得地之其所为以而且但却再才只刚更最太真太好"
                    var start = cursor
                    while (start > 0 && cursor - start < 4 && text[start - 1] !in stop && !text[start - 1].isWhitespace()) start--
                    val raw = text.substring(start, cursor + 1)
                    val candidate = cleanupDescriptor(raw)
                    if (candidate != null) return candidate
                }
            }
            idx = text.indexOf(subject.word, idx + 1)
        }
        return null
    }

    private fun cleanupDescriptor(raw: String): String? {
        val banned = "在是把被和与又还就都也很不没今昨明我你他她它这那两几些个种份杯壶片场阵次去来到有里上中下着过了得地之其所为以而且但却再才只刚更最太真好"
        var s = raw.trim()
        while (s.endsWith("的")) s = s.dropLast(1)
        if (s.length !in 2..4) return null
        if (s.any { it in banned }) return null
        if (!s.all { it.isLetter() }) return null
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
