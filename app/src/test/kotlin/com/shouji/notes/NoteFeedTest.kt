package com.shouji.notes

import com.shouji.notes.core.Note
import com.shouji.notes.core.HomeLayout
import com.shouji.notes.core.NoteCalendar
import com.shouji.notes.core.NoteFeed
import com.shouji.notes.ui.util.Formatters
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class NoteFeedTest {
    private fun note(id: String, month: Int, day: Int = 1) = Note(
        id = id,
        createdAt = LocalDateTime.of(2026, month, day, 12, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(),
        title = "title-$id",
    )

    @Test
    fun `home feed reveals an archive one page at a time by month`() {
        val notes = (1..12).map { note("d$it", 12, (it % 28) + 1) } + (1..8).map { note("n$it", 11, it) }
        val first = NoteFeed.sections(notes, 8, Formatters::monthKey, Formatters::monthTitle)
        assertEquals(1, first.size)
        assertEquals("2026.12", first[0].key)
        assertEquals("2026年十二月", first[0].title)
        assertEquals(8, first[0].notes.size)
        // The header still knows the whole month, even while only one page is loaded.
        assertEquals(12, first[0].total)

        val next = NoteFeed.nextLimit(8, notes.size)
        assertEquals(NoteFeed.PAGE_SIZE, next)
        val second = NoteFeed.sections(notes, next, Formatters::monthKey, Formatters::monthTitle)
        assertEquals(listOf("2026.12", "2026.11"), second.map { it.key })
        assertEquals(listOf(12, 8), second.map { it.notes.size })
        assertEquals(listOf(12, 8), second.map { it.total })
    }

    @Test
    fun `paging never runs past the end of the archive`() {
        assertEquals(20, NoteFeed.nextLimit(0, 86))
        assertEquals(40, NoteFeed.nextLimit(20, 86))
        assertEquals(86, NoteFeed.nextLimit(80, 86))
        assertEquals(86, NoteFeed.nextLimit(86, 86))
        assertEquals(0, NoteFeed.nextLimit(20, 0))
        assertTrue(NoteFeed.nextLimit(20, 5) == 5)
    }

    private fun at(month: Int, day: Int, hour: Int, minute: Int = 0): Long =
        LocalDateTime.of(2026, month, day, hour, minute).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    @Test
    fun `ordering is strictly by creation time and ignores edit time or draft state`() {
        val notes = listOf(
            Note(id = "old-edited", createdAt = at(12, 1, 8), updatedAt = at(12, 20, 9), title = "old", isDraft = true),
            Note(id = "newest", createdAt = at(12, 3, 8), updatedAt = at(12, 3, 8), title = "new"),
            Note(id = "middle", createdAt = at(12, 2, 8), updatedAt = at(12, 25, 9), title = "mid"),
        )
        assertEquals(listOf("newest", "middle", "old-edited"), NoteFeed.newestFirst(notes).map { it.id })
        assertEquals(listOf("old-edited", "middle", "newest"), NoteFeed.oldestFirst(notes).map { it.id })
    }

    @Test
    fun `random shuffle is reproducible for one seed and keeps every note`() {
        val notes = (1..12).map { note("n$it", 12, it) }
        val first = NoteFeed.shuffled(notes, 42)
        val second = NoteFeed.shuffled(notes, 42)
        assertEquals(first.map { it.id }, second.map { it.id })
        assertEquals(notes.map { it.id }.toSet(), first.map { it.id }.toSet())
        assertTrue(first.map { it.id } != notes.map { it.id })
    }

    @Test
    fun `home feed groups by calendar day and keeps the creation order inside a day`() {
        val notes = NoteFeed.newestFirst(
            listOf(
                Note(id = "d28-early", createdAt = at(12, 28, 8), title = "a"),
                Note(id = "d28-late", createdAt = at(12, 28, 21), title = "b"),
                Note(id = "d27", createdAt = at(12, 27, 12), title = "c"),
            ),
        )
        val today = at(12, 28, 23)
        val firstPage = NoteFeed.daySections(notes, 2, Formatters::dayKey) { Formatters.dayTitle(it, today) }
        assertEquals(listOf("2026-12-28"), firstPage.map { it.key })
        assertEquals(2, firstPage[0].total)
        assertEquals(listOf("d28-late", "d28-early"), firstPage[0].notes.map { it.id })
        assertEquals("12月28日 · 周一", firstPage[0].title)

        val all = NoteFeed.daySections(notes, 10, Formatters::dayKey) { Formatters.dayTitle(it, today) }
        assertEquals(listOf("2026-12-28", "2026-12-27"), all.map { it.key })
        assertEquals(listOf(2, 1), all.map { it.total })
        assertEquals("12月27日 · 周日", all[1].title)
    }

    @Test
    fun `calendar grid starts on Monday and note counts land on their local date`() {
        val grid = NoteCalendar.monthGrid(YearMonth.of(2026, 12))
        assertEquals(42, grid.size)
        assertNull(grid[0])
        assertEquals(LocalDate.of(2026, 12, 1), grid[1])
        assertEquals(LocalDate.of(2026, 12, 31), grid[31])
        assertNull(grid[32])
        assertEquals("2026年12月", NoteCalendar.monthLabel(YearMonth.of(2026, 12)))

        val counts = NoteCalendar.countByDay(
            listOf(
                Note(id = "a", createdAt = at(12, 28, 0, 5), title = "a"),
                Note(id = "b", createdAt = at(12, 28, 23, 55), title = "b"),
                Note(id = "c", createdAt = at(12, 27, 12), title = "c"),
            ),
        )
        assertEquals(2, counts[LocalDate.of(2026, 12, 28)])
        assertEquals(1, counts[LocalDate.of(2026, 12, 27)])
    }

    @Test
    fun `waterfall columns are clamped to one through three`() {
        assertEquals(1, HomeLayout.sanitizeColumns(0))
        assertEquals(1, HomeLayout.sanitizeColumns(1))
        assertEquals(2, HomeLayout.sanitizeColumns(2))
        assertEquals(3, HomeLayout.sanitizeColumns(3))
        assertEquals(3, HomeLayout.sanitizeColumns(9))
    }
}
