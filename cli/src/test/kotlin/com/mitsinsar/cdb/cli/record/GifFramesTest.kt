package com.mitsinsar.cdb.cli.record

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

private const val WHITE = 0xFFFFFFFF.toInt()
private const val BLACK = 0xFF000000.toInt()

class GifFramesTest {
    @Test
    fun `scales a frame to its logical size`() {
        val frame = gifFrameOf(solidPng(200, 100, WHITE), scale = 2.0, canvas = null)

        assertEquals(100 to 50, frame.width to frame.height)
    }

    @Test
    fun `crops a larger frame to the canvas`() {
        val frame = gifFrameOf(solidPng(200, 100, WHITE), scale = 2.0, canvas = CanvasSize(60, 30))

        assertEquals(60 to 30, frame.width to frame.height)
        assertEquals(WHITE, frame.getRGB(59, 29))
    }

    @Test
    fun `pads a smaller frame with black`() {
        val frame = gifFrameOf(solidPng(40, 20, WHITE), scale = 2.0, canvas = CanvasSize(100, 50))

        assertEquals(WHITE, frame.getRGB(19, 9))
        assertEquals(BLACK, frame.getRGB(20, 10))
    }
}
