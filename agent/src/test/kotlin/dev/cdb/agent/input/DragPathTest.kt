package dev.cdb.agent.input

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.awt.Point

class DragPathTest {
    @Test
    fun `spaces the path evenly and ends at the target`() {
        val path = dragPath(Point(0, 0), Point(40, 20), steps = 4)

        assertEquals(listOf(Point(10, 5), Point(20, 10), Point(30, 15), Point(40, 20)), path)
    }

    @Test
    fun `ends with a single point when there is one step`() {
        val path = dragPath(Point(3, 4), Point(50, 60), steps = 1)

        assertEquals(listOf(Point(50, 60)), path)
    }
}
