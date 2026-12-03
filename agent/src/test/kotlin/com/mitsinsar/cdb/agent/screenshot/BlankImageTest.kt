package com.mitsinsar.cdb.agent.screenshot

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.awt.image.BufferedImage

private const val IMAGE_SIZE = 4
private const val GREY = 0xFF808080.toInt()
private const val RED = 0xFFFF0000.toInt()

class BlankImageTest {
    @Test
    fun `treats a single-colour image as blank`() {
        val image = imageFilledWith(GREY)

        assertTrue(isBlank(image))
    }

    @Test
    fun `treats an image with a second colour as not blank`() {
        val image = imageFilledWith(GREY)
        image.setRGB(IMAGE_SIZE - 1, IMAGE_SIZE - 1, RED)

        assertFalse(isBlank(image))
    }

    private fun imageFilledWith(colour: Int): BufferedImage {
        val image = BufferedImage(IMAGE_SIZE, IMAGE_SIZE, BufferedImage.TYPE_INT_ARGB)
        for (row in 0 until IMAGE_SIZE) {
            for (column in 0 until IMAGE_SIZE) image.setRGB(column, row, colour)
        }
        return image
    }
}
