package com.shouji.notes.core

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

/** Date buckets and month-grid helpers behind the calendar archive; pure JVM for unit tests. */
object NoteCalendar {
    /** Fixed six-week rows so the sheet does not jump in height when flipping months. */
    const val WEEKS_IN_GRID = 6
    val WEEKDAY_LABELS = listOf("一", "二", "三", "四", "五", "六", "日")

    fun dateOf(epochMillis: Long, zone: ZoneId = ZoneId.systemDefault()): LocalDate =
        Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalDate()

    fun countByDay(notes: List<Note>, zone: ZoneId = ZoneId.systemDefault()): Map<LocalDate, Int> =
        notes.groupingBy { dateOf(it.createdAt, zone) }.eachCount()

    /** Calendar cells for [month], Monday first; days outside the month stay null. */
    fun monthGrid(month: YearMonth): List<LocalDate?> {
        val first = month.atDay(1)
        val lead = first.dayOfWeek.value - DayOfWeek.MONDAY.value
        val cells = MutableList<LocalDate?>(WEEKS_IN_GRID * 7) { null }
        for (day in 1..month.lengthOfMonth()) {
            val index = lead + day - 1
            if (index < cells.size) cells[index] = month.atDay(day)
        }
        return cells
    }

    fun monthLabel(month: YearMonth): String = "${month.year}年${month.monthValue}月"
}
