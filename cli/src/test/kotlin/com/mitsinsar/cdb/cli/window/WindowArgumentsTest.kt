package com.mitsinsar.cdb.cli.window

import com.mitsinsar.cdb.protocol.request.WindowChange
import com.mitsinsar.cdb.protocol.request.WindowSelector
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class WindowArgumentsTest {
    @Test
    fun `reads a positional window index for close`() {
        val read = readWindowArguments(listOf("1"), GeometryShape.NONE)

        assertEquals(WindowArgumentsRead.Read(WindowSelector.ByIndex(1), null), read)
    }

    @Test
    fun `reads a positional window title for focus`() {
        val read = readWindowArguments(listOf("Settings"), GeometryShape.NONE)

        assertEquals(WindowArgumentsRead.Read(WindowSelector.ByTitle("Settings"), null), read)
    }

    @Test
    fun `reads no window when none is given`() {
        assertEquals(WindowArgumentsRead.Read(null, null), readWindowArguments(emptyList(), GeometryShape.NONE))
    }

    @Test
    fun `refuses a second word for a command without geometry`() {
        val read = readWindowArguments(listOf("1", "2"), GeometryShape.NONE)

        assertEquals(WindowArgumentsRead.Refused("Too many arguments: \"1\" \"2\"."), read)
    }

    @Test
    fun `reads resize W H`() {
        val read = readWindowArguments(listOf("1600", "1000"), GeometryShape.SIZE)

        assertEquals(WindowArgumentsRead.Read(null, WindowChange.Resize(1600, 1000)), read)
    }

    @Test
    fun `reads resize window W H`() {
        val read = readWindowArguments(listOf("1", "800", "600"), GeometryShape.SIZE)

        assertEquals(WindowArgumentsRead.Read(WindowSelector.ByIndex(1), WindowChange.Resize(800, 600)), read)
    }

    @Test
    fun `reads resize window WxH`() {
        val read = readWindowArguments(listOf("Dialog", "800x600"), GeometryShape.SIZE)

        assertEquals(WindowArgumentsRead.Read(WindowSelector.ByTitle("Dialog"), WindowChange.Resize(800, 600)), read)
    }

    @Test
    fun `refuses resize 800x600 600`() {
        val read = readWindowArguments(listOf("800x600", "600"), GeometryShape.SIZE)

        val expected =
            "Give the size as [window] widthxheight or [window] width height in screen points, " +
                "such as 1280x800, not \"800x600 600\"."
        assertEquals(WindowArgumentsRead.Refused(expected), read)
    }

    @Test
    fun `refuses a size out of range given as two numbers`() {
        val read = readWindowArguments(listOf("0", "600"), GeometryShape.SIZE)

        val expected = "The size must be from 1x1 to 16384x16384, not 0x600."
        assertEquals(WindowArgumentsRead.Refused(expected), read)
    }

    @Test
    fun `reads move x y`() {
        val read = readWindowArguments(listOf("100", "-80"), GeometryShape.POSITION)

        assertEquals(WindowArgumentsRead.Read(null, WindowChange.Move(100, -80)), read)
    }

    @Test
    fun `reads move window x,y`() {
        val read = readWindowArguments(listOf("Dialog", "100,80"), GeometryShape.POSITION)

        assertEquals(WindowArgumentsRead.Read(WindowSelector.ByTitle("Dialog"), WindowChange.Move(100, 80)), read)
    }

    @Test
    fun `reads move window x y`() {
        val read = readWindowArguments(listOf("0", "100", "80"), GeometryShape.POSITION)

        assertEquals(WindowArgumentsRead.Read(WindowSelector.ByIndex(0), WindowChange.Move(100, 80)), read)
    }

    @Test
    fun `refuses a move without a position`() {
        val read = readWindowArguments(emptyList(), GeometryShape.POSITION)

        assertEquals(WindowArgumentsRead.Refused(WindowGeometryText.missingGeometry(GeometryShape.POSITION)), read)
    }

    @Test
    fun `refuses more than three words for a move`() {
        val read = readWindowArguments(listOf("1", "2", "3", "4"), GeometryShape.POSITION)

        assertEquals(WindowArgumentsRead.Refused("Too many arguments: \"1\" \"2\" \"3\" \"4\"."), read)
    }
}
