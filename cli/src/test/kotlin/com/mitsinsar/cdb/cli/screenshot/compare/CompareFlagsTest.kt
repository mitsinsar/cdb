package com.mitsinsar.cdb.cli.screenshot.compare

import com.mitsinsar.cdb.protocol.tree.Bounds
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class CompareFlagsTest {
    @Test
    fun `reads a percentage`() {
        val tolerances = listOf("0%", "0.5%", "100%").map(::parseTolerance)

        assertEquals(listOf(0.0, 0.005, 1.0), tolerances)
    }

    @Test
    fun `refuses a tolerance without a percent sign`() {
        assertNull(parseTolerance("0.5"))
    }

    @Test
    fun `refuses a tolerance over a hundred percent`() {
        assertNull(parseTolerance("100.5%"))
    }

    @Test
    fun `reads a mask`() {
        assertEquals(Bounds(10.0, 20.5, 200.0, 30.25), parseMask("10,20.5,200,30.25"))
    }

    @Test
    fun `refuses a mask with three numbers`() {
        assertNull(parseMask("10,20,200"))
    }

    @Test
    fun `refuses a mask of zero width`() {
        assertNull(parseMask("10,20,0,30"))
    }
}
