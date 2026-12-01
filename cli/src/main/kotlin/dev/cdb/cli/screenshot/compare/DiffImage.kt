package dev.cdb.cli.screenshot.compare

import dev.cdb.cli.screenshot.PixelImage
import kotlin.math.roundToInt

internal const val DIFF_CHANGED_COLOUR = 0xFFFF0000.toInt()
internal const val DIFF_MASKED_COLOUR = 0xFF808080.toInt()
private const val DIFF_FADE = 0.75
private const val OPAQUE = 0xFF000000.toInt()
private const val CHANNEL_MAX = 0xFF
private const val RED_SHIFT = 16
private const val GREEN_SHIFT = 8

internal fun diffImage(
    current: PixelImage,
    comparison: PixelComparison.Compared,
): PixelImage {
    val pixels =
        IntArray(current.argb.size) { index ->
            when {
                comparison.different[index] -> DIFF_CHANGED_COLOUR
                comparison.masked[index] -> DIFF_MASKED_COLOUR
                else -> fadedTowardWhite(current.argb[index])
            }
        }
    return PixelImage(current.width, current.height, pixels)
}

private fun fadedTowardWhite(argb: Int): Int {
    val red = fadedChannel(argb ushr RED_SHIFT)
    val green = fadedChannel(argb ushr GREEN_SHIFT)
    val blue = fadedChannel(argb)
    return OPAQUE or (red shl RED_SHIFT) or (green shl GREEN_SHIFT) or blue
}

private fun fadedChannel(shifted: Int): Int {
    val channel = shifted and CHANNEL_MAX
    return channel + ((CHANNEL_MAX - channel) * DIFF_FADE).roundToInt()
}
