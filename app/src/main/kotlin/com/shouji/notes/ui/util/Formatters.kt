package com.shouji.notes.ui.util

import com.shouji.notes.core.NoteIntelligence
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

object Formatters {
    private val weekdays = arrayOf("周一", "周二", "周三", "周四", "周五", "周六", "周日")
    private val chineseDigits = arrayOf("零", "一", "二", "三", "四", "五", "六", "七", "八", "九", "十", "十一", "十二")

    private fun zdt(epochMillis: Long, zone: ZoneId = ZoneId.systemDefault()): ZonedDateTime =
        Instant.ofEpochMilli(epochMillis).atZone(zone)

    fun month(epochMillis: Long): Int = zdt(epochMillis).monthValue
    fun day(epochMillis: Long): Int = zdt(epochMillis).dayOfMonth
    fun year(epochMillis: Long): Int = zdt(epochMillis).year
    fun hour(epochMillis: Long): Int = zdt(epochMillis).hour

    /** e.g. 12月27日 */
    fun dateShort(epochMillis: Long): String {
        val z = zdt(epochMillis)
        return "${z.monthValue}月${z.dayOfMonth}日"
    }

    /** e.g. 12.27 */
    fun dateDot(epochMillis: Long): String {
        val z = zdt(epochMillis)
        return "%02d.%02d".format(z.monthValue, z.dayOfMonth)
    }

    /** e.g. 2026年12月27日 · 周日 */
    fun dateLong(epochMillis: Long): String {
        val z = zdt(epochMillis)
        return "${z.year}年${z.monthValue}月${z.dayOfMonth}日 · ${weekdays[z.dayOfWeek.value - 1]}"
    }

    /** e.g. 12月27日 · 午后 */
    fun dateWithTimeWord(epochMillis: Long): String =
        "${dateShort(epochMillis)} · ${NoteIntelligence.timeWord(hour(epochMillis))}"

    /** e.g. 2026.12 */
    fun monthKey(epochMillis: Long): String {
        val z = zdt(epochMillis)
        return "%04d.%02d".format(z.year, z.monthValue)
    }

    fun monthTitle(epochMillis: Long): String {
        val z = zdt(epochMillis)
        return "${z.year}年${chineseDigits[z.monthValue]}月"
    }

    fun clock(epochMillis: Long): String {
        val z = zdt(epochMillis)
        return "%02d:%02d".format(z.hour, z.minute)
    }

    fun backupName(nowMillis: Long = System.currentTimeMillis()): String {
        val z = zdt(nowMillis)
        return "Marble-备份-%04d%02d%02d-%02d%02d.marble.zip".format(
            z.year, z.monthValue, z.dayOfMonth, z.hour, z.minute,
        )
    }

    fun readingMinutes(body: String): Int {
        val count = body.count { !it.isWhitespace() }
        return (count / 300).coerceAtLeast(if (count > 0) 1 else 0)
    }

    fun readingLabel(body: String): String {
        val minutes = readingMinutes(body)
        return if (minutes <= 0) "一瞬" else "约 $minutes 分钟"
    }
}
