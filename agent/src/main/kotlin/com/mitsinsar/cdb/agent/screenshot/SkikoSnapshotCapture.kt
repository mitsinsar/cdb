package com.mitsinsar.cdb.agent.screenshot

import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.ColorType
import org.jetbrains.skia.ImageInfo
import org.jetbrains.skiko.SkiaLayer
import java.awt.Component
import java.awt.Container
import java.awt.Window
import java.awt.image.BufferedImage
import java.nio.ByteBuffer
import java.nio.ByteOrder

internal class SkikoSnapshotCapture : WindowCapture {
    override fun capture(window: Window): BufferedImage? = nullOnSkikoFailure { SkiaLayerSnapshot.capture(window) }
}

internal inline fun <T> nullOnSkikoFailure(snapshot: () -> T?): T? =
    try {
        snapshot()
    } catch (ignoredFailedSnapshot: Exception) {
        null
    } catch (ignoredMissingSkiko: LinkageError) {
        null
    }

// Skiko API: SkiaLayer.screenshot() and Bitmap.readPixels(ImageInfo, Int, Int, Int), checked against Skiko 0.144.6
// (Compose Desktop 1.11.0) and 0.150.2 (Compose Desktop 1.12.2). Only members whose JVM signatures use JDK and
// Skiko types are called, because the agent's relocated Kotlin types would not match Skiko's. Every Skiko reference
// stays in this object, so a missing Skiko fails inside nullOnSkikoFailure and not when the agent's own classes
// load, and an exception thrown by Skiko leads to the next capture method. BGRA_8888 bytes read little-endian are
// ARGB ints.
private object SkiaLayerSnapshot {
    fun capture(window: Window): BufferedImage? {
        val layer = findSkiaLayer(window) ?: return null
        val layerImage = snapshotOf(layer) ?: return null
        if (isBlank(layerImage)) return null
        return placeInWindow(layerImage, layer, window)
    }

    private fun findSkiaLayer(component: Component): SkiaLayer? {
        if (component is SkiaLayer) return component
        if (component !is Container) return null
        return component.components.firstNotNullOfOrNull(::findSkiaLayer)
    }

    private fun snapshotOf(layer: SkiaLayer): BufferedImage? {
        val bitmap = layer.screenshot() ?: return null
        return bitmap.use { imageOf(bitmap) }
    }

    private fun imageOf(bitmap: Bitmap): BufferedImage? {
        val pixelInfo = ImageInfo(bitmap.width, bitmap.height, ColorType.BGRA_8888, ColorAlphaType.UNPREMUL)
        val pixelBytes = bitmap.readPixels(pixelInfo, bitmap.width * Int.SIZE_BYTES, 0, 0) ?: return null
        val argbPixels = IntArray(bitmap.width * bitmap.height)
        ByteBuffer
            .wrap(pixelBytes)
            .order(ByteOrder.LITTLE_ENDIAN)
            .asIntBuffer()
            .get(argbPixels)
        val image = BufferedImage(bitmap.width, bitmap.height, BufferedImage.TYPE_INT_ARGB)
        image.setRGB(0, 0, bitmap.width, bitmap.height, argbPixels, 0, bitmap.width)
        return image
    }
}
