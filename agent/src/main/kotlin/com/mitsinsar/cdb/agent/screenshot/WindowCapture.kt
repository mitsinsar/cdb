package com.mitsinsar.cdb.agent.screenshot

import com.mitsinsar.cdb.protocol.response.CaptureMethod
import java.awt.Component
import java.awt.Window
import java.awt.image.BufferedImage
import javax.swing.SwingUtilities
import kotlin.math.ceil

internal fun interface WindowCapture {
    fun capture(window: Window): BufferedImage?
}

internal data class CaptureStep(
    val method: CaptureMethod,
    val capture: WindowCapture,
)

internal fun scaleOf(window: Window): Double = window.graphicsConfiguration.defaultTransform.scaleX

internal fun imageSizedFor(
    component: Component,
    scale: Double,
): BufferedImage {
    val width = ceil(component.width * scale).toInt()
    val height = ceil(component.height * scale).toInt()
    return BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB)
}

internal fun placeInWindow(
    componentImage: BufferedImage,
    component: Component,
    window: Window,
): BufferedImage {
    val scale = scaleOf(window)
    val origin = SwingUtilities.convertPoint(component, 0, 0, window)
    val windowImage = imageSizedFor(window, scale)
    val graphics = windowImage.createGraphics()
    try {
        graphics.drawImage(componentImage, (origin.x * scale).toInt(), (origin.y * scale).toInt(), null)
    } finally {
        graphics.dispose()
    }
    return windowImage
}
