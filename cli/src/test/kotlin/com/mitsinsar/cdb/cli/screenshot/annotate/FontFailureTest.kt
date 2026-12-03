package com.mitsinsar.cdb.cli.screenshot.annotate

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class FontFailureTest {
    private val fontManagerFailure = Error("Probable fatal error:No fonts found.")

    @Test
    fun `reports no font when the font manager finds no fonts`() {
        val drawing = drawnOrNoFont { throw fontManagerFailure }

        assertEquals(MarkDrawing.NoFont("Probable fatal error:No fonts found."), drawing)
    }

    @Test
    fun `reports no font when a font class cannot be loaded`() {
        val drawing = drawnOrNoFont { throw NoClassDefFoundError("sun/awt/X11FontManager") }

        assertEquals(MarkDrawing.NoFont("sun/awt/X11FontManager"), drawing)
    }

    @Test
    fun `lets an out of memory error through`() {
        assertThrows(OutOfMemoryError::class.java) { drawnOrNoFont { throw OutOfMemoryError("Java heap space") } }
    }
}
