package com.mitsinsar.cdb.cli.screenshot.compare

import com.mitsinsar.cdb.cli.screenshot.PixelBox
import com.mitsinsar.cdb.cli.screenshot.PixelImage
import java.util.BitSet
import kotlin.math.abs

internal const val CHANNEL_MAX = 0xFF
private const val CHANNEL_COUNT = 4
private const val BITS_PER_CHANNEL = 8
private val channelShifts = (0 until CHANNEL_COUNT).map { channel -> channel * BITS_PER_CHANNEL }

internal data class ImagePair(
    val baseline: PixelImage,
    val current: PixelImage,
)

internal sealed interface PixelComparison {
    data class SizeMismatch(
        val baselineWidth: Int,
        val baselineHeight: Int,
    ) : PixelComparison

    data class Compared(
        val comparedPixels: Int,
        val maskedPixels: Int,
        val differentPixels: Int,
        val different: BitSet,
        val masked: BitSet,
    ) : PixelComparison {
        val differentRatio: Double
            get() = if (comparedPixels == 0) 0.0 else differentPixels.toDouble() / comparedPixels

        fun matches(tolerance: Double): Boolean = differentRatio <= tolerance
    }
}

internal fun comparePixels(
    images: ImagePair,
    masks: List<PixelBox>,
    threshold: Int,
): PixelComparison {
    val (baseline, current) = images
    if (baseline.width != current.width || baseline.height != current.height) {
        return PixelComparison.SizeMismatch(baseline.width, baseline.height)
    }
    val masked = maskedPixelsOf(masks, current.width, current.height)
    val different = differentPixelsOf(images, masked, threshold)
    val maskedCount = masked.cardinality()
    return PixelComparison.Compared(
        comparedPixels = current.argb.size - maskedCount,
        maskedPixels = maskedCount,
        differentPixels = different.cardinality(),
        different = different,
        masked = masked,
    )
}

private fun maskedPixelsOf(
    masks: List<PixelBox>,
    width: Int,
    height: Int,
): BitSet {
    val masked = BitSet(width * height)
    masks.mapNotNull { box -> box.clippedTo(width, height) }.forEach { box -> markRows(masked, box, width) }
    return masked
}

private fun markRows(
    bits: BitSet,
    box: PixelBox,
    width: Int,
) {
    for (row in box.y until box.bottom) {
        bits.set(row * width + box.x, row * width + box.right)
    }
}

private fun differentPixelsOf(
    images: ImagePair,
    masked: BitSet,
    threshold: Int,
): BitSet {
    val (baseline, current) = images
    val different = BitSet(current.argb.size)
    for (index in current.argb.indices) {
        if (!masked[index] && isDifferent(baseline.argb[index], current.argb[index], threshold)) different.set(index)
    }
    return different
}

private fun isDifferent(
    first: Int,
    second: Int,
    threshold: Int,
): Boolean = channelShifts.any { shift -> abs(channelOf(first, shift) - channelOf(second, shift)) > threshold }

private fun channelOf(
    argb: Int,
    shift: Int,
): Int = (argb ushr shift) and CHANNEL_MAX
