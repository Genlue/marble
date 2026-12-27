package com.shouji.notes.core

/** A month of the home archive together with the page of notes currently loaded for it. */
data class NoteMonthSection(
    val key: String,
    val title: String,
    /** Every matching note in this month, not only the loaded page. */
    val total: Int,
    val notes: List<Note>,
)

/**
 * Pure-JVM helpers behind the home feed: newest-first notes are archived by month and
 * revealed a page at a time, so a large archive never has to be composed all at once.
 */
object NoteFeed {
    const val PAGE_SIZE = 20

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
