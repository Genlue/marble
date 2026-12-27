package com.shouji.notes.core

import kotlinx.serialization.Serializable

/** The four editorial recipes chosen on-device by [NoteIntelligence]. */
@Serializable
enum class NoteLayout {
    MAGAZINE,
    POSTCARD,
    JOURNAL,
    QUOTE,
}

/**
 * Metadata extracted once when a photo is imported. Everything here is derived
 * on-device; no network model or remote service is involved.
 */
@Serializable
data class NoteImage(
    val id: String,
    val width: Int = 0,
    val height: Int = 0,
    val aspect: Float = 1f,
    /** Mean perceptual luminance, 0..1. */
    val brightness: Float = 0.6f,
    /** Mean HSV saturation, 0..1. */
    val saturation: Float = 0.25f,
    /** Warm (+1) to cool (-1) colour temperature tendency. */
    val warmth: Float = 0f,
    /** Saliency-weighted crop anchor, both 0..1. */
    val focusX: Float = 0.5f,
    val focusY: Float = 0.5f,
    /** An accent from [AccentPalette] that best represents the photograph. */
    val accent: Long = 0L,
    /** Three small, ordered swatches used by the layout for colour echoes. */
    val palette: List<Long> = emptyList(),
)

@Serializable
data class Note(
    val id: String,
    val createdAt: Long,
    val updatedAt: Long = createdAt,
    val title: String,
    val body: String = "",
    val images: List<NoteImage> = emptyList(),
    val moodKey: String = "daily",
    val moodLabel: String = "日常",
    val layout: NoteLayout = NoteLayout.QUOTE,
    /** ARGB packed in a Long, e.g. 0xFFD56F4E. */
    val accent: Long = 0xFFB8865B,
    val isFavorite: Boolean = false,
    val isDraft: Boolean = false,
    /** True when the title was typed by the author rather than suggested. */
    val titleEdited: Boolean = false,
    /** Human-readable place captured on-device when the author asked for it. */
    val locationName: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
) {
    val hasContent: Boolean get() = body.isNotBlank() || images.isNotEmpty()
    val imageCount: Int get() = images.size
}

/** Title shown when a note was deliberately saved without one. */
val Note.titleOrPlaceholder: String
    get() = title.ifBlank { "未命名手记" }

/**
 * Older builds fell back to "北纬 39.2373° · 东经 123.1500°" when reverse geocoding
 * failed. Coordinates are kept for lookup, but they are no longer a display name.
 */
fun isCoordinateLabel(text: String?): Boolean {
    val value = text?.trim().orEmpty()
    if (value.isEmpty()) return false
    return Regex("^[北南]纬\\s*\\d+(?:\\.\\d+)?°\\s*·\\s*[东西]经\\s*\\d+(?:\\.\\d+)?°$").matches(value)
}

/** A fully interpreted note ready for preview or persistence. */
data class Insight(
    val title: String,
    val body: String,
    val moodKey: String,
    val moodLabel: String,
    val moodLine: String,
    val layout: NoteLayout,
    val layoutCaption: String,
    val accent: Long,
    val accentName: String,
    val variants: List<NoteLayout>,
)

/** Editable copy for the two preset lines at the top of the home page. */
data class HomeCopy(
    val title: String,
    val subtitle: String,
)

object HomeCopyPresets {
    const val MAX_TITLE_LENGTH = 24
    const val MAX_SUBTITLE_LENGTH = 60

    val Default = HomeCopy(
        title = "随手记一下。",
        subtitle = "照片、文字，想到什么写什么。\n不用排版，也不用写得多好。",
    )

    /** A handful of plain-spoken starting points; all of them stay editable. */
    val all: List<HomeCopy> = listOf(
        Default,
        HomeCopy("记一下。", "今天发生了什么？\n写下来，以后还能翻到。"),
        HomeCopy("我的日常。", "一张照片，几句话。\n慢慢攒成自己的记录。"),
        HomeCopy("生活备忘。", "吃了什么、去了哪里、见了谁。\n随手记，省得以后想不起来。"),
        HomeCopy("想到什么写什么。", "照片可以放，文字可以短。\n这一页只用来记自己的事。"),
        HomeCopy("把日子，记成故事。", "照片不必完美，文字也不用工整。\nMarble 替你，把此刻排得刚刚好。"),
    )

    fun cleanTitle(raw: String): String = raw.trim().take(MAX_TITLE_LENGTH)

    fun cleanSubtitle(raw: String): String = raw.trim().take(MAX_SUBTITLE_LENGTH)
}

data class AccentSpec(
    val argb: Long,
    val name: String,
    val red: Int,
    val green: Int,
    val blue: Int,
)

/** Curated editorial accents shared by the photo analyser, chips and artwork. */
object AccentPalette {
    val Persimmon = AccentSpec(0xFFD56F4E, "晚霞橘", 213, 111, 78)
    val Honey = AccentSpec(0xFFC4903F, "蜂蜜金", 196, 144, 63)
    val Clay = AccentSpec(0xFFA97861, "陶土棕", 169, 120, 97)
    val Rose = AccentSpec(0xFFBA6C78, "玫瑰茶", 186, 108, 120)
    val Sage = AccentSpec(0xFF6F8C70, "鼠尾草", 111, 140, 112)
    val Teal = AccentSpec(0xFF4F8A84, "松石青", 79, 138, 132)
    val Ocean = AccentSpec(0xFF547B94, "海盐蓝", 84, 123, 148)
    val BlueHour = AccentSpec(0xFF5C6889, "暮山蓝", 92, 104, 137)
    val Lavender = AccentSpec(0xFF8570A2, "鸢尾紫", 133, 112, 162)
    val Ink = AccentSpec(0xFF6C707C, "墨石灰", 108, 112, 124)

    val all: List<AccentSpec> = listOf(
        Persimmon, Honey, Clay, Rose, Sage, Teal, Ocean, BlueHour, Lavender, Ink,
    )

    fun byArgb(argb: Long): AccentSpec? = all.firstOrNull { it.argb == argb }

    fun nearest(red: Int, green: Int, blue: Int): AccentSpec {
        var best = all.first()
        var bestDistance = Double.MAX_VALUE
        for (accent in all) {
            // Weighted RGB distance is a close, cheap approximation to Lab.
            val dr = (accent.red - red) * 0.95
            val dg = (accent.green - green) * 1.15
            val db = (accent.blue - blue) * 1.05
            val distance = dr * dr + dg * dg + db * db
            if (distance < bestDistance) {
                bestDistance = distance
                best = accent
            }
        }
        return best
    }

    fun fromArgb(argb: Long): AccentSpec {
        val r = ((argb shr 16) and 0xFF).toInt()
        val g = ((argb shr 8) and 0xFF).toInt()
        val b = (argb and 0xFF).toInt()
        return byArgb(argb) ?: nearest(r, g, b)
    }
}

/** Lightweight ARGB helpers usable in pure-JVM tests. */
object ColorMath {
    fun red(argb: Long): Int = ((argb shr 16) and 0xFF).toInt()
    fun green(argb: Long): Int = ((argb shr 8) and 0xFF).toInt()
    fun blue(argb: Long): Int = (argb and 0xFF).toInt()

    fun pack(r: Int, g: Int, b: Int): Long =
        (0xFFL shl 24) or ((r.coerceIn(0, 255).toLong()) shl 16) or
            ((g.coerceIn(0, 255).toLong()) shl 8) or b.coerceIn(0, 255).toLong()

    /** Returns hue (0..360), saturation (0..1) and value (0..1). */
    fun hsv(argb: Long): Triple<Float, Float, Float> {
        val r = red(argb) / 255f
        val g = green(argb) / 255f
        val b = blue(argb) / 255f
        val max = maxOf(r, g, b)
        val min = minOf(r, g, b)
        val delta = max - min
        val hue = when {
            delta < 1e-5f -> 0f
            max == r -> 60f * (((g - b) / delta) % 6f)
            max == g -> 60f * (((b - r) / delta) + 2f)
            else -> 60f * (((r - g) / delta) + 4f)
        }.let { if (it < 0f) it + 360f else it }
        val sat = if (max < 1e-5f) 0f else delta / max
        return Triple(hue, sat, max)
    }

    fun luminance(argb: Long): Float =
        0.2126f * red(argb) / 255f + 0.7152f * green(argb) / 255f + 0.0722f * blue(argb) / 255f

    fun blend(a: Long, b: Long, fraction: Float): Long {
        val f = fraction.coerceIn(0f, 1f)
        fun mix(x: Int, y: Int) = (x + (y - x) * f).toInt().coerceIn(0, 255)
        return pack(mix(red(a), red(b)), mix(green(a), green(b)), mix(blue(a), blue(b)))
    }
}
