package com.mitsinsar.cdb.cli.screenshot.annotate

import com.mitsinsar.cdb.cli.screenshot.PixelBox
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class LabelPlacementTest {
    @Test
    fun `places a label above the box`() {
        val request = LabelRequest(PixelBox(x = 10, y = 30, width = 50, height = 20), width = 20, height = 10)

        val placed = placeLabels(listOf(request), imageWidth = 200, imageHeight = 100)

        assertEquals(listOf(PixelBox(x = 10, y = 20, width = 20, height = 10)), placed)
    }

    @Test
    fun `places it inside when there is no room above`() {
        val request = LabelRequest(PixelBox(x = 10, y = 0, width = 50, height = 20), width = 20, height = 10)

        val placed = placeLabels(listOf(request), imageWidth = 200, imageHeight = 100)

        assertEquals(listOf(PixelBox(x = 10, y = 0, width = 20, height = 10)), placed)
    }

    @Test
    fun `moves a label off one placed before it`() {
        val first = LabelRequest(PixelBox(x = 10, y = 30, width = 50, height = 20), width = 20, height = 10)
        val second = LabelRequest(PixelBox(x = 10, y = 30, width = 60, height = 25), width = 20, height = 10)

        val placed = placeLabels(listOf(first, second), imageWidth = 200, imageHeight = 100)

        assertEquals(PixelBox(x = 10, y = 30, width = 20, height = 10), placed[1])
    }

    @Test
    fun `falls back to inside the top left corner`() {
        val column = LabelRequest(PixelBox(x = 0, y = 0, width = 20, height = 100), width = 20, height = 10)

        val placed = placeLabels(listOf(column, column), imageWidth = 200, imageHeight = 100)

        assertEquals(PixelBox(x = 0, y = 0, width = 20, height = 10), placed[1])
    }

    @Test
    fun `never places a label outside the image`() {
        val requests =
            listOf(
                LabelRequest(PixelBox(x = 0, y = 0, width = 10, height = 10), width = 30, height = 15),
                LabelRequest(PixelBox(x = 190, y = 95, width = 10, height = 5), width = 20, height = 10),
            )

        val placed = placeLabels(requests, imageWidth = 200, imageHeight = 100)

        assertTrue(
            placed.all { box -> box.x >= 0 && box.y >= 0 && box.x + box.width <= 200 && box.y + box.height <= 100 },
        )
    }
}
