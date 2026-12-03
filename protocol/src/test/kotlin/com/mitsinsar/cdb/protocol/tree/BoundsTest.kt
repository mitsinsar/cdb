package com.mitsinsar.cdb.protocol.tree

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class BoundsTest {
    @Test
    fun `keeps the overlapping part of two bounds`() {
        val first = Bounds(0.0, 0.0, 100.0, 50.0)
        val second = Bounds(60.0, 20.0, 100.0, 100.0)

        val overlap = first.intersection(second)

        assertEquals(Bounds(60.0, 20.0, 40.0, 30.0), overlap)
    }

    @Test
    fun `gives zero size for bounds that only touch`() {
        val first = Bounds(0.0, 0.0, 50.0, 50.0)
        val second = Bounds(50.0, 0.0, 50.0, 50.0)

        val overlap = first.intersection(second)

        assertEquals(Bounds(50.0, 0.0, 0.0, 50.0), overlap)
    }

    @Test
    fun `gives zero size for bounds apart`() {
        val first = Bounds(0.0, 0.0, 10.0, 10.0)
        val second = Bounds(30.0, 40.0, 10.0, 10.0)

        val overlap = first.intersection(second)

        assertEquals(Bounds(30.0, 40.0, 0.0, 0.0), overlap)
    }

    @Test
    fun `holds a point on its edge`() {
        assertTrue(Point(100.0, 25.0) in Bounds(0.0, 0.0, 100.0, 50.0))
    }

    @Test
    fun `does not hold a point beyond its edge`() {
        assertFalse(Point(100.5, 25.0) in Bounds(0.0, 0.0, 100.0, 50.0))
    }
}
