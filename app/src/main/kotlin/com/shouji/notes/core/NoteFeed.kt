package com.shouji.notes.core

import kotlin.random.Random

/** A month of the home archive together with the page of notes currently loaded for it. */
data class NoteMonthSection(
    val key: String,
    val title: String,
    /** Every matching note in this month, not only the loaded page. */
    val total: Int,
    val notes: List<Note>,
)

/** One calendar day of the home archive together with the page of notes loaded for it. */
data class NoteDaySection(
    val key: String,
    val title: String,
    /** Every matching note on this day, not only the loaded page. */
    val total: Int,
    val notes: List<Note>,
)

/** Settings for the home waterfall; kept pure so both storage and UI clamp to the same range. */
object HomeLayout {
    const val MIN_COLUMNS = 1
    const val MAX_COLUMNS = 3
    const val DEFAULT_COLUMNS = 1

    fun sanitizeColumns(value: Int): Int = value.coerceIn(MIN_COLUMNS, MAX_COLUMNS)
}

/**
 * Pure-JVM helpers behind the home feed: notes are ordered strictly by creation time,
 * grouped into calendar days (or shuffled) and revealed a page at a time, so a large
 * archive never has to be composed all at once.
 */
object NoteFeed {
    const val PAGE_SIZE = 20

    /**
     * Strictly newest-created first. Editing a note (updatedAt), saving it as a draft or
     * favoriting it must never move it: only createdAt decides the order. The id only
     * breaks exact same-millisecond ties so the order stays deterministic.
     */
    fun newestFirst(notes: List<Note>): List<Note> =
        notes.sortedWith(compareByDescending<Note> { it.createdAt }.thenByDescending { it.id })

    /** Strictly oldest-created first, used by the rewind selection. */
    fun oldestFirst(notes: List<Note>): List<Note> =
        notes.sortedWith(compareBy<Note> { it.createdAt }.thenBy { it.id })

    /** Stable random order for the random selection: the same seed always shuffles the same way. */
    fun shuffled(notes: List<Note>, seed: Int): List<Note> = notes.shuffled(Random(seed))

    /** Groups a page of already-ordered notes into calendar days, keeping their feed order. */
    fun daySections(
        notes: List<Note>,
        limit: Int,
        dayKey: (Long) -> String,
        dayTitle: (Long) -> String,
    ): List<NoteDaySection> {
        val totals = notes.groupingBy { dayKey(it.createdAt) }.eachCount()
        return notes.take(limit.coerceAtLeast(0))
            .groupBy { dayKey(it.createdAt) }
            .map { (key, items) ->
                NoteDaySection(
                    key = key,
                    title = dayTitle(items.first().createdAt),
                    total = totals[key] ?: items.size,
                    notes = items,
                )
            }
    }

    fun sections(
        notes: List<Note>,
        limit: Int,
        monthKey: (Long) -> String,
        monthTitle: (Long) -> String,
    ): List<NoteMonthSection> {
        val totals = notes.groupingBy { monthKey(it.createdAt) }.eachCount()
        return notes.take(limit.coerceAtLeast(0))
            .groupBy { monthKey(it.createdAt) }
            .map { (key, items) ->
                NoteMonthSection(
                    key = key,
                    title = monthTitle(items.first().createdAt),
                    total = totals[key] ?: items.size,
                    notes = items,
                )
            }
    }

    /** Advances a page without ever running past the end of the archive. */
    fun nextLimit(current: Int, total: Int, pageSize: Int = PAGE_SIZE): Int {
        val safeCurrent = current.coerceIn(0, total.coerceAtLeast(0))
        return (safeCurrent + pageSize).coerceAtMost(total.coerceAtLeast(0))
    }
}
