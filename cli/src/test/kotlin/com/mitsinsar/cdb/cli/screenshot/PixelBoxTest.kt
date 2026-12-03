package com.mitsinsar.cdb.cli.screenshot

import com.mitsinsar.cdb.protocol.tree.Bounds
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class PixelBoxTest {
    @Test
    fun `rounds outward at scale two`() {
        val box = pixelBoxOf(Bounds(10.3, 5.0, 20.1, 7.6), scale = 2.0)

        assertEquals(PixelBox(x = 20, y = 10, width = 41, height = 16), box)
    }

    @Test
    fun `rounds outward at scale one and a half`() {
        val box = pixelBoxOf(Bounds(1.0, 1.0, 3.0, 3.0), scale = 1.5)

        assertEquals(PixelBox(x = 1, y = 1, width = 5, height = 5), box)
    }

    @Test
    fun `clips to the image`() {
        val box = PixelBox(x = -5, y = 90, width = 30, height = 20)

        assertEquals(
            PixelBox(x = 0, y = 90, width = 25, height = 10),
            box.clippedTo(imageWidth = 200, imageHeight = 100),
        )
    }

    @Test
    fun `clips to nothing outside the image`() {
        val box = PixelBox(x = 210, y = 10, width = 30, height = 20)

        assertNull(box.clippedTo(imageWidth = 200, imageHeight = 100))
    }
}
