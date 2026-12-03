package com.mitsinsar.cdb.cli.screenshot.element

import com.mitsinsar.cdb.cli.screenshot.PixelBox
import com.mitsinsar.cdb.protocol.tree.Bounds
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class ElementCropTest {
    private val image = PixelSize(width = 200, height = 100)

    @Test
    fun `crops at scale one`() {
        val box = cropBoxOf(Bounds(10.0, 20.0, 40.0, 30.0), scale = 1.0, image)

        assertEquals(PixelBox(10, 20, 40, 30), box)
    }

    @Test
    fun `crops at scale two`() {
        val box = cropBoxOf(Bounds(10.0, 20.0, 40.0, 30.0), scale = 2.0, PixelSize(400, 200))

        assertEquals(PixelBox(20, 40, 80, 60), box)
    }

    @Test
    fun `rounds outward to whole pixels`() {
        val box = cropBoxOf(Bounds(10.4, 20.6, 40.2, 30.1), scale = 1.0, image)

        assertEquals(PixelBox(10, 20, 41, 31), box)
    }

    @Test
    fun `clips to the image`() {
        val box = cropBoxOf(Bounds(180.0, 90.0, 40.0, 30.0), scale = 1.0, image)

        assertEquals(PixelBox(180, 90, 20, 10), box)
    }

    @Test
    fun `gives nothing for an empty visible part`() {
        val box = cropBoxOf(Bounds(10.0, 20.0, 0.0, 30.0), scale = 1.0, image)

        assertNull(box)
    }
}
