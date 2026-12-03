package com.mitsinsar.cdb.agent.input

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.awt.Point

class DragPathTest {
    @Test
    fun `gives today's points for two points`() {
        val path = pathThrough(listOf(Point(0, 0), Point(40, 20)), steps = 4)

        assertEquals(listOf(Point(10, 5), Point(20, 10), Point(30, 15), Point(40, 20)), path)
    }

    @Test
    fun `ends with a single point when there is one step`() {
        val path = pathThrough(listOf(Point(3, 4), Point(50, 60)), steps = 1)

        assertEquals(listOf(Point(50, 60)), path)
    }

    @Test
    fun `shares steps by segment length`() {
        val path = pathThrough(listOf(Point(0, 0), Point(30, 0), Point(30, 10)), steps = 6)

        val expected = listOf(Point(8, 0), Point(15, 0), Point(23, 0), Point(30, 0), Point(30, 5), Point(30, 10))
        assertEquals(expected, path)
    }

    @Test
    fun `gives every segment at least one step`() {
        val path = pathThrough(listOf(Point(0, 0), Point(100, 0), Point(101, 0)), steps = 2)

        assertEquals(listOf(Point(100, 0), Point(101, 0)), path)
    }

    @Test
    fun `adds up to the steps asked for`() {
        val path = pathThrough(listOf(Point(0, 0), Point(10, 0), Point(10, 33), Point(0, 7)), steps = 7)

        assertEquals(7, path.size)
    }

    @Test
    fun `ends on the last point`() {
        val path = pathThrough(listOf(Point(0, 0), Point(17, 3), Point(5, 41)), steps = 9)

        assertEquals(Point(5, 41), path.last())
    }

    @Test
    fun `shares steps evenly when every point is the same`() {
        val path = pathThrough(listOf(Point(5, 5), Point(5, 5), Point(5, 5)), steps = 4)

        assertEquals(List(4) { Point(5, 5) }, path)
    }
}
