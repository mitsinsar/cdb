package com.mitsinsar.cdb.agent.screenshot

import com.mitsinsar.cdb.protocol.response.CaptureMethod
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.awt.Rectangle
import java.awt.image.BufferedImage

private const val IMAGE_SIZE = 4
private const val GREY = 0xFF808080.toInt()
private const val RED = 0xFFFF0000.toInt()
private const val SCALE = 2.0

class ScreenCaptureTest {
    private val area = ScreenArea(Rectangle(10, 20, IMAGE_SIZE, IMAGE_SIZE), SCALE, canWindowDrawItself = true)

    @Test
    fun `captures the screen area with its scale when the capture is not blank`() {
        val image = imageFilledWith(GREY).apply { setRGB(0, 0, RED) }

        val shot = captureScreenArea(area) { image }

        assertEquals(WindowShot.Captured(image, CaptureMethod.SCREEN_CAPTURE, SCALE), shot)
    }

    @Test
    fun `counts a blank screen capture as blank`() {
        val shot = captureScreenArea(area) { imageFilledWith(GREY) }

        assertEquals(WindowShot.Blank(canWindowDrawItself = true), shot)
    }

    @Test
    fun `counts a screen that cannot be captured as blank`() {
        val shot = captureScreenArea(area) { null }

        assertEquals(WindowShot.Blank(canWindowDrawItself = true), shot)
    }

    @Test
    fun `says a blank capture of a window that cannot draw itself is one`() {
        val plainWindowArea = area.copy(canWindowDrawItself = false)

        val shot = captureScreenArea(plainWindowArea) { null }

        assertEquals(WindowShot.Blank(canWindowDrawItself = false), shot)
    }

    @Test
    fun `asks for the screen bounds of the area`() {
        val asked = mutableListOf<Rectangle>()

        captureScreenArea(area) { bounds -> null.also { asked.add(bounds) } }

        assertEquals(listOf(area.bounds), asked)
    }

    private fun imageFilledWith(colour: Int): BufferedImage {
        val image = BufferedImage(IMAGE_SIZE, IMAGE_SIZE, BufferedImage.TYPE_INT_ARGB)
        val pixels = IntArray(IMAGE_SIZE * IMAGE_SIZE) { colour }
        image.setRGB(0, 0, IMAGE_SIZE, IMAGE_SIZE, pixels, 0, IMAGE_SIZE)
        return image
    }
}
