package ru.delo

import org.junit.Test
import org.junit.Assert.*
import ru.delo.domain.recent

class HistoryTest {
    @Test fun limit() {
        val ids = (1L..12L).fold(emptyList<Long>(),::recent)
        assertEquals((12L downTo 3L).toList(),ids)
    }
    @Test fun newestFirst() {
        assertEquals(listOf(4L,8L,2L),recent(listOf(8L,4L,2L),4L))
    }
}
