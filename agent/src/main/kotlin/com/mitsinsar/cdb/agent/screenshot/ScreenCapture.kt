package com.mitsinsar.cdb.agent.screenshot

import com.mitsinsar.cdb.protocol.response.CaptureMethod
import java.awt.AWTException
import java.awt.Rectangle
import java.awt.Robot
import java.awt.Window
import java.awt.image.BufferedImage
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import javax.swing.RootPaneContainer

internal const val SCREEN_CAPTURE_TIMEOUT_MS = 3_000L
private const val SCREEN_CAPTURE_THREAD_NAME = "cdb-screen-capture"

internal data class ScreenArea(
    val bounds: Rectangle,
    val scale: Double,
    val canWindowDrawItself: Boolean,
)

internal sealed interface ScreenGrab {
    data class Captured(
        val image: BufferedImage,
    ) : ScreenGrab

    data object Unavailable : ScreenGrab

    data object TimedOut : ScreenGrab
}

internal fun interface ScreenGrabber {
    fun grab(bounds: Rectangle): ScreenGrab
}

internal fun screenAreaOf(window: Window): ScreenArea =
    ScreenArea(Rectangle(window.locationOnScreen, window.size), scaleOf(window), window is RootPaneContainer)

internal fun captureScreenArea(
    area: ScreenArea,
    grabber: ScreenGrabber,
): WindowShot =
    when (val grab = grabber.grab(area.bounds)) {
        is ScreenGrab.Captured -> capturedOrBlank(grab.image, area)
        ScreenGrab.Unavailable -> WindowShot.Blank(area.canWindowDrawItself)
        ScreenGrab.TimedOut -> WindowShot.ScreenCaptureTimedOut
    }

private fun capturedOrBlank(
    image: BufferedImage,
    area: ScreenArea,
): WindowShot {
    if (isBlank(image)) return WindowShot.Blank(area.canWindowDrawItself)
    return WindowShot.Captured(image, CaptureMethod.SCREEN_CAPTURE, area.scale)
}

// On Linux Wayland, Robot screen capture can hang indefinitely while holding JDK's internal ScreencastHelper lock,
// blocking every later capture too. Run each grab on a daemon thread with a timeout; fail fast while a timed-out grab
// is still running, and allow a new capture once it finishes.
internal class ScreenCapture(
    private val timeoutMs: Long = SCREEN_CAPTURE_TIMEOUT_MS,
    private val grabber: ScreenGrabber = ScreenGrabber(::grabWithRobot),
) : ScreenGrabber {
    private val inFlight = AtomicReference<InFlightGrab?>()

    override fun grab(bounds: Rectangle): ScreenGrab {
        val deadlineNanos = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(timeoutMs)
        while (true) {
            val existing = inFlight.get()
            if (existing != null && !waitForInFlight(existing, deadlineNanos)) return ScreenGrab.TimedOut
            if (existing != null) continue
            val current = InFlightGrab()
            if (inFlight.compareAndSet(null, current)) return runGrab(bounds, current, deadlineNanos)
        }
    }

    private fun runGrab(
        bounds: Rectangle,
        grab: InFlightGrab,
        deadlineNanos: Long,
    ): ScreenGrab {
        runCatching { startGrabThread(bounds, grab) }
            .onFailure { failure ->
                inFlight.compareAndSet(grab, null)
                grab.outcome.complete(Result.failure(failure))
            }.getOrThrow()
        return awaitGrab(grab, deadlineNanos)
    }

    private fun startGrabThread(
        bounds: Rectangle,
        grab: InFlightGrab,
    ) {
        Thread(
            {
                val result =
                    try {
                        runCatching { grabber.grab(bounds) }
                    } finally {
                        inFlight.compareAndSet(grab, null)
                    }
                grab.outcome.complete(result)
            },
            SCREEN_CAPTURE_THREAD_NAME,
        ).apply { isDaemon = true }.start()
    }

    private fun awaitGrab(
        grab: InFlightGrab,
        deadlineNanos: Long,
    ): ScreenGrab =
        try {
            grab.outcome.get(remainingNanos(deadlineNanos), TimeUnit.NANOSECONDS).getOrThrow()
        } catch (ignoredTimedOut: TimeoutException) {
            grab.markTimedOut()
            ScreenGrab.TimedOut
        } catch (interrupted: InterruptedException) {
            Thread.currentThread().interrupt()
            throw interrupted
        }

    private fun waitForInFlight(
        existing: InFlightGrab,
        deadlineNanos: Long,
    ): Boolean {
        if (existing.isTimedOut.get()) return false
        return try {
            existing.outcome.get(remainingNanos(deadlineNanos), TimeUnit.NANOSECONDS)
            inFlight.get() !== existing && deadlineNanos - System.nanoTime() > 0L
        } catch (ignoredTimedOut: TimeoutException) {
            existing.markTimedOut()
            false
        } catch (interrupted: InterruptedException) {
            Thread.currentThread().interrupt()
            throw interrupted
        }
    }

    private fun remainingNanos(deadlineNanos: Long): Long = (deadlineNanos - System.nanoTime()).coerceAtLeast(0L)

    private class InFlightGrab {
        val isTimedOut = AtomicBoolean(false)
        val outcome = CompletableFuture<Result<ScreenGrab>>()

        fun markTimedOut() {
            isTimedOut.set(true)
            outcome.complete(Result.success(ScreenGrab.TimedOut))
        }
    }
}

private fun grabWithRobot(bounds: Rectangle): ScreenGrab {
    val robot = createRobot() ?: return ScreenGrab.Unavailable
    val variants = robot.createMultiResolutionScreenCapture(bounds).resolutionVariants
    val image = variants.filterIsInstance<BufferedImage>().maxByOrNull { variant -> variant.width }
    return if (image == null) ScreenGrab.Unavailable else ScreenGrab.Captured(image)
}

private fun createRobot(): Robot? =
    try {
        Robot()
    } catch (ignoredUnsupported: AWTException) {
        null
    }
