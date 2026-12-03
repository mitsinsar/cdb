package com.mitsinsar.cdb.agent.screenshot

import java.awt.image.BufferedImage

internal fun isBlank(image: BufferedImage): Boolean {
    val firstPixel = image.getRGB(0, 0)
    return (0 until image.height).all { row -> isRowFilledWith(image, row, firstPixel) }
}

private fun isRowFilledWith(
    image: BufferedImage,
    row: Int,
    pixel: Int,
): Boolean = (0 until image.width).all { column -> image.getRGB(column, row) == pixel }
