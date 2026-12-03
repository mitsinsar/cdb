package com.mitsinsar.cdb.agent.screenshot

import java.awt.Window
import java.awt.image.BufferedImage
import javax.swing.JComponent
import javax.swing.RootPaneContainer

internal class PaintCapture : WindowCapture {
    override fun capture(window: Window): BufferedImage? {
        val rootPane = (window as? RootPaneContainer)?.rootPane ?: return null
        val paneImage = paint(rootPane, scaleOf(window))
        if (isBlank(paneImage)) return null
        return placeInWindow(paneImage, rootPane, window)
    }

    private fun paint(
        component: JComponent,
        scale: Double,
    ): BufferedImage {
        val image = imageSizedFor(component, scale)
        val graphics = image.createGraphics()
        try {
            graphics.scale(scale, scale)
            component.printAll(graphics)
        } finally {
            graphics.dispose()
        }
        return image
    }
}
