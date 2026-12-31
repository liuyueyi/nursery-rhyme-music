package com.hui.littlepiano

import org.junit.Assert.*
import org.junit.Test

class PiecePagesTest {
    @Test fun pagesCoverAllItemsAndClampAfterDeletion() {
        val works = (0 until 125).toList()
        val pages = (0 until 11).map { PiecePages(works, it) }
        assertEquals(works, pages.flatMap { it.visible })
        assertTrue(pages.all { it.visible.size <= 12 })
        assertEquals(11, pages.last().count)
        assertEquals(listOf(120, 121, 122, 123, 124), pages.last().visible)
        assertEquals(0, PiecePages(emptyList<Int>(), 99).page)
        assertEquals(listOf(0), PiecePages(listOf(0), 10).visible)
        assertEquals(0, PiecePages(works, -1).page)
    }
}
