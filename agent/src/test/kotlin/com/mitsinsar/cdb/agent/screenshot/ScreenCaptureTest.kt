package com.mitsinsar.cdb.agent.screenshot

import com.mitsinsar.cdb.protocol.response.CaptureMethod
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.awt.Rectangle
import java.awt.image.BufferedImage
import java.util.concurrent.CompletableFuture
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
        val stuckThread = AtomicReference<Thread>()
        val capture =
            ScreenCapture(SHORT_TIMEOUT_MS) {
                stuckThread.set(Thread.currentThread())
                release.await()
                ScreenGrab.Unavailable
            }

        val grab =
            try {
                capture.grab(area.bounds)
            } finally {
                release.countDown()
                stuckThread.get()?.join(LONG_TIMEOUT_MS)
            }

        assertEquals(ScreenGrab.TimedOut, grab)
    }

    @Test
    fun `fails fast while a timed out grab is still running and allows a new capture once it finishes`() {
        val started = CountDownLatch(1)
        val release = CountDownLatch(1)
        val stuckThread = AtomicReference<Thread>()
        val calls = AtomicInteger(0)
        val image = nonBlankImage()
        val capture =
            ScreenCapture(SHORT_TIMEOUT_MS) {
                if (calls.incrementAndGet() == 1) {
                    stuckThread.set(Thread.currentThread())
                    started.countDown()
                    release.await()
                    return@ScreenCapture ScreenGrab.Unavailable
                }
                ScreenGrab.Captured(image)
            }

        try {
            assertEquals(ScreenGrab.TimedOut, capture.grab(area.bounds))
            assertTrue(started.await(LONG_TIMEOUT_MS, TimeUnit.MILLISECONDS))
            assertEquals(ScreenGrab.TimedOut, capture.grab(area.bounds))
            assertEquals(1, calls.get())
        } finally {
            release.countDown()
        }

        awaitThreadFinish(stuckThread)
        assertEquals(ScreenGrab.Captured(image), capture.grab(area.bounds))
        assertEquals(2, calls.get())
    }

    @Test
    fun `allows a new capture after a timed out grab finishes with an error`() {
        val started = CountDownLatch(1)
        val release = CountDownLatch(1)
        val stuckThread = AtomicReference<Thread>()
        val calls = AtomicInteger(0)
        val image = nonBlankImage()
        val capture =
            ScreenCapture(SHORT_TIMEOUT_MS) {
                if (calls.incrementAndGet() == 1) {
                    stuckThread.set(Thread.currentThread())
                    started.countDown()
                    release.await()
                    error("portal cancelled")
                }
                ScreenGrab.Captured(image)
            }

        try {
            assertEquals(ScreenGrab.TimedOut, capture.grab(area.bounds))
            assertTrue(started.await(LONG_TIMEOUT_MS, TimeUnit.MILLISECONDS))
            assertEquals(ScreenGrab.TimedOut, capture.grab(area.bounds))
            assertEquals(1, calls.get())
        } finally {
            release.countDown()
        }

        awaitThreadFinish(stuckThread)
        assertEquals(ScreenGrab.Captured(image), capture.grab(area.bounds))
        assertEquals(2, calls.get())
    }

    @Test
    fun `waits for an active grab that has not timed out instead of failing fast`() {
        val started = CountDownLatch(1)
        val release = CountDownLatch(1)
        val calls = AtomicInteger(0)
        val image = nonBlankImage()
        val capture =
            ScreenCapture(LONG_TIMEOUT_MS) {
                if (calls.incrementAndGet() == 1) {
                    started.countDown()
                    release.await()
                }
                ScreenGrab.Captured(image)
            }
        val firstGrab = CompletableFuture.supplyAsync { capture.grab(area.bounds) }
        val secondGrab = CompletableFuture<ScreenGrab>()

        try {
            assertTrue(started.await(LONG_TIMEOUT_MS, TimeUnit.MILLISECONDS))
            val secondCaller =
                Thread { secondGrab.complete(capture.grab(area.bounds)) }.apply {
                    isDaemon = true
                    start()
                }
            awaitThreadWaiting(secondCaller)
            assertEquals(1, calls.get())
            assertFalse(secondGrab.isDone)
            release.countDown()
            assertEquals(ScreenGrab.Captured(image), firstGrab.get(LONG_TIMEOUT_MS, TimeUnit.MILLISECONDS))
            assertEquals(ScreenGrab.Captured(image), secondGrab.get(LONG_TIMEOUT_MS, TimeUnit.MILLISECONDS))
            secondCaller.join(LONG_TIMEOUT_MS)
        } finally {
            release.countDown()
        }

        assertEquals(2, calls.get())
    }

    @Test
    fun `timeout message explains the wayland portal hang without mentioning macos`() {
        assertTrue(SCREEN_CAPTURE_TIMEOUT_MESSAGE.contains("$SCREEN_CAPTURE_TIMEOUT_MS ms"))
        assertTrue(SCREEN_CAPTURE_TIMEOUT_MESSAGE.contains("Wayland"))
        assertTrue(SCREEN_CAPTURE_TIMEOUT_MESSAGE.contains("portal"))
        assertFalse(SCREEN_CAPTURE_TIMEOUT_MESSAGE.contains("macOS", ignoreCase = true))
        assertFalse(SCREEN_CAPTURE_TIMEOUT_MESSAGE.contains("Screen Recording", ignoreCase = true))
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

    private fun awaitThreadFinish(threadReference: AtomicReference<Thread>) {
        val thread = requireNotNull(threadReference.get())
        thread.join(LONG_TIMEOUT_MS)
        assertFalse(thread.isAlive)
    }

    private fun awaitThreadWaiting(thread: Thread) {
        val deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(LONG_TIMEOUT_MS)
        while (thread.state != Thread.State.TIMED_WAITING && System.nanoTime() < deadline) {
            Thread.onSpinWait()
        }
        assertEquals(Thread.State.TIMED_WAITING, thread.state)
    }

    private fun nonBlankImage(): BufferedImage = imageFilledWith(GREY).apply { setRGB(0, 0, RED) }

    private fun imageFilledWith(colour: Int): BufferedImage {
        val image = BufferedImage(IMAGE_SIZE, IMAGE_SIZE, BufferedImage.TYPE_INT_ARGB)
        val pixels = IntArray(IMAGE_SIZE * IMAGE_SIZE) { colour }
        image.setRGB(0, 0, IMAGE_SIZE, IMAGE_SIZE, pixels, 0, IMAGE_SIZE)
        return image
    }
}
