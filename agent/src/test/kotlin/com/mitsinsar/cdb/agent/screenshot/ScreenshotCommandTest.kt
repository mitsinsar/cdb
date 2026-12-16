package com.mitsinsar.cdb.agent.screenshot

import com.mitsinsar.cdb.agent.edt.EDT_TIMEOUT_MS
import com.mitsinsar.cdb.agent.edt.EdtRunner
import com.mitsinsar.cdb.agent.tree.FocusAnnouncementRetry
import com.mitsinsar.cdb.agent.tree.TreeReader
import com.mitsinsar.cdb.agent.tree.WindowRead
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.Response.Outcome
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.awt.Rectangle
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

private const val COMMAND_SHORT_TIMEOUT_MS = 50L
private const val COMMAND_LONG_TIMEOUT_MS = 5_000L
private const val WINDOW_EXTENT = 4
private const val WINDOW_SCALE = 1.0

class ScreenshotCommandTest {
    private val plainWindowArea =
        ScreenArea(Rectangle(0, 0, WINDOW_EXTENT, WINDOW_EXTENT), WINDOW_SCALE, canWindowDrawItself = false)
    private val drawableWindowArea = plainWindowArea.copy(canWindowDrawItself = true)

    @Test
    fun `answers a timeout error when screen capture times out`() {
        val command = commandWith { ScreenGrab.TimedOut }

        val outcome = command.answer(WindowShot.OnScreen(plainWindowArea), selector = null)

        assertEquals(Outcome.Failure(AgentError.Timeout(SCREEN_CAPTURE_TIMEOUT_MESSAGE)), outcome)
    }

    @Test
    fun `fails fast with a timeout error on later screenshots after screen capture hangs`() {
        val started = CountDownLatch(1)
        val release = CountDownLatch(1)
        val calls = AtomicInteger(0)
        val capture =
            ScreenCapture(COMMAND_SHORT_TIMEOUT_MS) {
                calls.incrementAndGet()
                started.countDown()
                release.await()
                ScreenGrab.Unavailable
            }
        val command = commandWith(capture)

        try {
            val firstOutcome = command.answer(WindowShot.OnScreen(plainWindowArea), selector = null)
            val secondOutcome = command.answer(WindowShot.OnScreen(plainWindowArea), selector = null)

            assertEquals(Outcome.Failure(AgentError.Timeout(SCREEN_CAPTURE_TIMEOUT_MESSAGE)), firstOutcome)
            assertEquals(Outcome.Failure(AgentError.Timeout(SCREEN_CAPTURE_TIMEOUT_MESSAGE)), secondOutcome)
            assertTrue(started.await(COMMAND_LONG_TIMEOUT_MS, TimeUnit.MILLISECONDS))
        } finally {
            release.countDown()
        }

        assertEquals(1, calls.get())
    }

    @Test
    fun `keeps the bad request error when a plain awt window screen capture is unavailable`() {
        val command = commandWith { ScreenGrab.Unavailable }

        val outcome = command.answer(WindowShot.OnScreen(plainWindowArea), selector = null)

        val error = (outcome as Outcome.Failure).error as AgentError.BadRequest
        assertEquals(PLAIN_WINDOW_BLANK_MESSAGE, error.message)
        assertTrue(error.message.startsWith("The window is a plain AWT window"))
    }

    @Test
    fun `keeps the internal error when a drawable window screen capture is unavailable`() {
        val command = commandWith { ScreenGrab.Unavailable }

        val outcome = command.answer(WindowShot.OnScreen(drawableWindowArea), selector = null)

        assertEquals(Outcome.Failure(AgentError.Internal(BLANK_SCREENSHOT_MESSAGE)), outcome)
    }

    private fun commandWith(grabber: ScreenGrabber): ScreenshotCommand =
        ScreenshotCommand(unusedTreeCapture(), emptyList(), grabber)

    private fun unusedTreeCapture(): TreeCapture =
        TreeCapture(
            EdtRunner(EDT_TIMEOUT_MS, System::nanoTime),
            TreeReader { _, _ -> WindowRead.NoWindowMatches(emptyList()) },
            FocusAnnouncementRetry(nanoTime = { 0L }, sleepNanos = {}),
        )
}
