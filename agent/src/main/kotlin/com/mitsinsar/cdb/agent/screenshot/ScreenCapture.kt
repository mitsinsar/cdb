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
// blocking every later capture too. Run each grab on a daemon thread with a timeout and fail fast after the first hang.
internal class ScreenCapture(
    private val timeoutMs: Long = SCREEN_CAPTURE_TIMEOUT_MS,
    private val grabber: ScreenGrabber = ScreenGrabber(::grabWithRobot),
) : ScreenGrabber {
    private val hasTimedOut = AtomicBoolean(false)

    override fun grab(bounds: Rectangle): ScreenGrab {
        if (hasTimedOut.get()) return ScreenGrab.TimedOut
        val outcome = CompletableFuture<Result<ScreenGrab>>()
        Thread({ outcome.complete(runCatching { grabber.grab(bounds) }) }, SCREEN_CAPTURE_THREAD_NAME)
            .apply { isDaemon = true }
            .start()
        return awaitGrab(outcome)
    }

    private fun awaitGrab(outcome: CompletableFuture<Result<ScreenGrab>>): ScreenGrab =
        try {
            outcome.get(timeoutMs, TimeUnit.MILLISECONDS).getOrThrow()
        } catch (ignoredTimedOut: TimeoutException) {
            hasTimedOut.set(true)
            ScreenGrab.TimedOut
        } catch (interrupted: InterruptedException) {
            Thread.currentThread().interrupt()
            throw interrupted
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
