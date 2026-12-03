package com.mitsinsar.cdb.cli.record

import com.mitsinsar.cdb.cli.screenshot.readPng
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.IOException
import kotlin.math.max
import kotlin.math.roundToInt

internal fun gifFrameOf(
    png: ByteArray,
    scale: Double,
    canvas: CanvasSize?,
): BufferedImage {
    val source = readPng(png) ?: throw IOException(RecordText.FRAME_NOT_PNG)
    val logical = CanvasSize(logicalLength(source.width, scale), logicalLength(source.height, scale))
    val size = canvas ?: logical
    val frame = BufferedImage(size.width, size.height, BufferedImage.TYPE_INT_RGB)
    val graphics = frame.createGraphics()
    try {
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR)
        graphics.drawImage(source, 0, 0, logical.width, logical.height, null)
    } finally {
        graphics.dispose()
    }
    return frame
}

internal data class CanvasSize(
    val width: Int,
    val height: Int,
)

private fun logicalLength(
    pixels: Int,
    scale: Double,
): Int = max(1, (pixels / scale).roundToInt())
