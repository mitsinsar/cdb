package com.mitsinsar.cdb.agent.screenshot

import com.mitsinsar.cdb.protocol.response.CaptureMethod
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.awt.Rectangle
import java.awt.image.BufferedImage
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference

private const val IMAGE_SIZE = 4
private const val GREY = 0xFF808080.toInt()
private const val RED = 0xFFFF0000.toInt()
private const val SCALE = 2.0
private const val SHORT_TIMEOUT_MS = 50L
private const val LONG_TIMEOUT_MS = 5_000L

class ScreenCaptureTest {
    private val area = ScreenArea(Rectangle(10, 20, IMAGE_SIZE, IMAGE_SIZE), SCALE, canWindowDrawItself = true)

    @Test
    fun `captures the screen area with its scale when the capture is not blank`() {
        val image = nonBlankImage()

        val shot = captureScreenArea(area) { ScreenGrab.Captured(image) }

        assertEquals(WindowShot.Captured(image, CaptureMethod.SCREEN_CAPTURE, SCALE), shot)
    }

    @Test
    fun `counts a blank screen capture as blank`() {
        val shot = captureScreenArea(area) { ScreenGrab.Captured(imageFilledWith(GREY)) }

        assertEquals(WindowShot.Blank(canWindowDrawItself = true), shot)
    }

    @Test
    fun `counts a screen that cannot be captured as blank`() {
        val shot = captureScreenArea(area) { ScreenGrab.Unavailable }

        assertEquals(WindowShot.Blank(canWindowDrawItself = true), shot)
    }

    @Test
    fun `says a blank capture of a window that cannot draw itself is one`() {
        val plainWindowArea = area.copy(canWindowDrawItself = false)

        val shot = captureScreenArea(plainWindowArea) { ScreenGrab.Unavailable }

        assertEquals(WindowShot.Blank(canWindowDrawItself = false), shot)
    }

    @Test
    fun `asks for the screen bounds of the area`() {
        val asked = mutableListOf<Rectangle>()

        captureScreenArea(area) { bounds -> ScreenGrab.Unavailable.also { asked.add(bounds) } }

        assertEquals(listOf(area.bounds), asked)
    }

    @Test
    fun `reports a timed out screen capture`() {
        val shot = captureScreenArea(area) { ScreenGrab.TimedOut }

        assertEquals(WindowShot.ScreenCaptureTimedOut, shot)
    }

    @Test
    fun `runs the grab on a daemon thread`() {
        val image = nonBlankImage()
        val workThread = AtomicReference<Thread>()
        val capture =
            ScreenCapture(LONG_TIMEOUT_MS) {
                workThread.set(Thread.currentThread())
                ScreenGrab.Captured(image)
            }

        val grab = capture.grab(area.bounds)

        assertEquals(ScreenGrab.Captured(image), grab)
        assertNotEquals(Thread.currentThread(), workThread.get())
        assertEquals("cdb-screen-capture", workThread.get()?.name)
        assertEquals(true, workThread.get()?.isDaemon)
    }

    @Test
    fun `times out when the underlying grab blocks`() {
        val release = CountDownLatch(1)
        val capture =
            ScreenCapture(SHORT_TIMEOUT_MS) {
                release.await()
                ScreenGrab.Unavailable
            }

        val grab =
            try {
                capture.grab(area.bounds)
            } finally {
                release.countDown()
            }

        assertEquals(ScreenGrab.TimedOut, grab)
    }

    @Test
    fun `fails fast without calling the grabber again after the first timeout`() {
        val started = CountDownLatch(1)
        val release = CountDownLatch(1)
        val calls = AtomicInteger(0)
        val capture =
            ScreenCapture(SHORT_TIMEOUT_MS) {
                calls.incrementAndGet()
                started.countDown()
                release.await()
                ScreenGrab.Unavailable
            }

        try {
            assertEquals(ScreenGrab.TimedOut, capture.grab(area.bounds))
            assertEquals(ScreenGrab.TimedOut, capture.grab(area.bounds))
            assertTrue(started.await(LONG_TIMEOUT_MS, TimeUnit.MILLISECONDS))
        } finally {
            release.countDown()
        }

        assertEquals(1, calls.get())
    }

    @Test
    fun `rethrows unexpected grabber failures without marking screen capture timed out`() {
        val failure = IllegalStateException("screen device gone")
        val image = nonBlankImage()
        val calls = AtomicInteger(0)
        val capture =
            ScreenCapture(LONG_TIMEOUT_MS) {
                if (calls.incrementAndGet() == 1) throw failure
                ScreenGrab.Captured(image)
            }

        val thrown = assertThrows<IllegalStateException> { capture.grab(area.bounds) }

        assertEquals(failure, thrown)
        assertEquals(ScreenGrab.Captured(image), capture.grab(area.bounds))
    }

    @Test
    fun `restores the interrupt flag without marking screen capture timed out`() {
        val release = CountDownLatch(1)
        val image = nonBlankImage()
        val calls = AtomicInteger(0)
        val capture =
            ScreenCapture(LONG_TIMEOUT_MS) {
                if (calls.incrementAndGet() == 1) release.await()
                ScreenGrab.Captured(image)
            }

        Thread.currentThread().interrupt()
        val wasInterrupted =
            try {
                assertThrows<InterruptedException> { capture.grab(area.bounds) }
                Thread.interrupted()
            } finally {
                Thread.interrupted()
                release.countDown()
            }

        assertTrue(wasInterrupted)
        assertEquals(ScreenGrab.Captured(image), capture.grab(area.bounds))
    }

    private fun nonBlankImage(): BufferedImage = imageFilledWith(GREY).apply { setRGB(0, 0, RED) }

    private fun imageFilledWith(colour: Int): BufferedImage {
        val image = BufferedImage(IMAGE_SIZE, IMAGE_SIZE, BufferedImage.TYPE_INT_ARGB)
        val pixels = IntArray(IMAGE_SIZE * IMAGE_SIZE) { colour }
        image.setRGB(0, 0, IMAGE_SIZE, IMAGE_SIZE, pixels, 0, IMAGE_SIZE)
        return image
    }
}
