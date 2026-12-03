package com.mitsinsar.cdb.cli.window

import com.mitsinsar.cdb.protocol.request.WindowChange
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class WindowGeometryTest {
    @Test
    fun `reads a position`() {
        assertEquals(GeometryRead.Read(WindowChange.Move(100, 80)), parseWindowPosition("100,80"))
    }

    @Test
    fun `reads a negative position`() {
        assertEquals(GeometryRead.Read(WindowChange.Move(-19_000, -19_500)), parseWindowPosition("-19000,-19500"))
    }

    @Test
    fun `refuses a position without a comma`() {
        val expected = "Give the position as x,y in screen points, such as 100,80, not \"100\"."

        assertEquals(GeometryRead.Refused(expected), parseWindowPosition("100"))
    }

    @Test
    fun `refuses a position beyond the maximum`() {
        val expected = "The position must be within 100000 points of 0,0, not 200000,0."

        assertEquals(GeometryRead.Refused(expected), parseWindowPosition("200000,0"))
    }

    @Test
    fun `reads a size`() {
        assertEquals(GeometryRead.Read(WindowChange.Resize(1280, 800)), parseWindowSize("1280x800"))
    }

    @Test
    fun `refuses a size of zero`() {
        val expected = "The size must be from 1x1 to 16384x16384, not 0x600."

        assertEquals(GeometryRead.Refused(expected), parseWindowSize("0x600"))
    }

    @Test
    fun `refuses a size over the maximum`() {
        val expected = "The size must be from 1x1 to 16384x16384, not 16385x600."

        assertEquals(GeometryRead.Refused(expected), parseWindowSize("16385x600"))
    }

    @Test
    fun `refuses a size without an x`() {
        val expected = "Give the size as widthxheight in screen points, such as 1280x800, not \"1280\"."

        assertEquals(GeometryRead.Refused(expected), parseWindowSize("1280"))
    }
}
