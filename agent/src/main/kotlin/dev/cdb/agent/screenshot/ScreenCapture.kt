package dev.cdb.agent.screenshot

import java.awt.AWTException
import java.awt.Rectangle
import java.awt.Robot
import java.awt.Window
import java.awt.image.BufferedImage

internal class ScreenCapture : WindowCapture {
    override fun capture(window: Window): BufferedImage? {
        val robot = createRobot() ?: return null
        val screenBounds = Rectangle(window.locationOnScreen, window.size)
        val variants = robot.createMultiResolutionScreenCapture(screenBounds).resolutionVariants
        return variants.filterIsInstance<BufferedImage>().maxByOrNull { variant -> variant.width }
    }

    private fun createRobot(): Robot? =
        try {
            Robot()
        } catch (ignoredUnsupported: AWTException) {
            null
        }
}
