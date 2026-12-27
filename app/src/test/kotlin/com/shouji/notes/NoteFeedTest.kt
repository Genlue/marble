package com.shouji.notes

import com.shouji.notes.core.Note
import com.shouji.notes.core.NoteFeed
import com.shouji.notes.ui.util.Formatters
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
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
}
