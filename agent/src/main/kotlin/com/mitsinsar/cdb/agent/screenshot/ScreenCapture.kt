package com.mitsinsar.cdb.agent.screenshot

import com.mitsinsar.cdb.protocol.response.CaptureMethod
import java.awt.AWTException
import java.awt.Rectangle
import java.awt.Robot
import java.awt.Window
import java.awt.image.BufferedImage
import javax.swing.RootPaneContainer

internal data class ScreenArea(
    val bounds: Rectangle,
    val scale: Double,
    val canWindowDrawItself: Boolean,
)

internal fun interface ScreenGrabber {
    fun grab(bounds: Rectangle): BufferedImage?
}

internal fun screenAreaOf(window: Window): ScreenArea =
    ScreenArea(Rectangle(window.locationOnScreen, window.size), scaleOf(window), window is RootPaneContainer)

internal fun captureScreenArea(
    area: ScreenArea,
    grabber: ScreenGrabber,
): WindowShot {
    val image = grabber.grab(area.bounds)
    if (image == null || isBlank(image)) return WindowShot.Blank(area.canWindowDrawItself)
    return WindowShot.Captured(image, CaptureMethod.SCREEN_CAPTURE, area.scale)
}

internal class ScreenCapture : ScreenGrabber {
    override fun grab(bounds: Rectangle): BufferedImage? {
        val robot = createRobot() ?: return null
        val variants = robot.createMultiResolutionScreenCapture(bounds).resolutionVariants
        return variants.filterIsInstance<BufferedImage>().maxByOrNull { variant -> variant.width }
    }

    private fun createRobot(): Robot? =
        try {
            Robot()
        } catch (ignoredUnsupported: AWTException) {
            null
        }
}
