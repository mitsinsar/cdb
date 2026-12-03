package com.mitsinsar.cdb.cli.screenshot

import com.mitsinsar.cdb.protocol.tree.Bounds
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

internal data class PixelBox(
    val x: Int,
    val y: Int,
    val width: Int,
    val height: Int,
) {
    val right: Int get() = x + width
    val bottom: Int get() = y + height

    fun clippedTo(
        imageWidth: Int,
        imageHeight: Int,
    ): PixelBox? {
        val left = max(x, 0)
        val top = max(y, 0)
        val clippedRight = min(right, imageWidth)
        val clippedBottom = min(bottom, imageHeight)
        if (clippedRight <= left || clippedBottom <= top) return null
        return PixelBox(left, top, clippedRight - left, clippedBottom - top)
    }

    fun overlaps(other: PixelBox): Boolean = x < other.right && other.x < right && y < other.bottom && other.y < bottom
}

internal fun pixelBoxOf(
    bounds: Bounds,
    scale: Double,
): PixelBox {
    val left = floor(bounds.x * scale).toInt()
    val top = floor(bounds.y * scale).toInt()
    val right = ceil((bounds.x + bounds.width) * scale).toInt()
    val bottom = ceil((bounds.y + bounds.height) * scale).toInt()
    return PixelBox(left, top, right - left, bottom - top)
}
