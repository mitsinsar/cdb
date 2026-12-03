package com.mitsinsar.cdb.cli.screenshot.compare

import com.mitsinsar.cdb.cli.screenshot.PixelBox
import com.mitsinsar.cdb.cli.screenshot.PixelImage
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

private const val BLACK = 0xFF000000.toInt()

class PixelComparisonTest {
    @Test
    fun `matches identical images`() {
        val comparison = compared(imageOf(BLACK, BLACK, BLACK, BLACK), imageOf(BLACK, BLACK, BLACK, BLACK))

        assertEquals(0, comparison.differentPixels)
        assertTrue(comparison.matches(DEFAULT_COMPARE_TOLERANCE))
    }

    @Test
    fun `counts a pixel over the threshold`() {
        val comparison = compared(imageOf(BLACK, BLACK, BLACK, BLACK), imageOf(BLACK, 0xFF090000.toInt(), BLACK, BLACK))

        assertEquals(1, comparison.differentPixels)
        assertTrue(comparison.different[1])
    }

    @Test
    fun `ignores a difference at the threshold`() {
        val comparison = compared(imageOf(BLACK, BLACK, BLACK, BLACK), imageOf(BLACK, 0xFF000800.toInt(), BLACK, BLACK))

        assertEquals(0, comparison.differentPixels)
    }

    @Test
    fun `compares the alpha channel`() {
        val comparison = compared(imageOf(BLACK, BLACK, BLACK, BLACK), imageOf(BLACK, BLACK, 0x00000000, BLACK))

        assertEquals(1, comparison.differentPixels)
        assertTrue(comparison.different[2])
    }

    @Test
    fun `skips masked pixels`() {
        val white = 0xFFFFFFFF.toInt()

        val comparison =
            compared(
                imageOf(BLACK, BLACK, BLACK, BLACK),
                imageOf(white, BLACK, white, BLACK),
                masks = listOf(PixelBox(x = 0, y = 0, width = 1, height = 2)),
            )

        assertEquals(0, comparison.differentPixels)
        assertEquals(2, comparison.maskedPixels)
        assertEquals(2, comparison.comparedPixels)
        assertTrue(comparison.masked[0] && comparison.masked[2])
    }

    @Test
    fun `clips a mask partly outside the image`() {
        val comparison =
            compared(
                imageOf(BLACK, BLACK, BLACK, BLACK),
                imageOf(BLACK, BLACK, BLACK, BLACK),
                masks = listOf(PixelBox(x = 1, y = -3, width = 10, height = 4)),
            )

        assertEquals(1, comparison.maskedPixels)
        assertTrue(comparison.masked[1])
    }

    @Test
    fun `matches when every pixel is masked`() {
        val white = 0xFFFFFFFF.toInt()

        val comparison =
            compared(
                imageOf(BLACK, BLACK, BLACK, BLACK),
                imageOf(white, white, white, white),
                masks = listOf(PixelBox(x = 0, y = 0, width = 2, height = 2)),
            )

        assertEquals(0, comparison.comparedPixels)
        assertTrue(comparison.matches(DEFAULT_COMPARE_TOLERANCE))
    }

    @Test
    fun `reports a size mismatch`() {
        val wide = PixelImage(4, 1, IntArray(4) { BLACK })
        val images = ImagePair(wide, imageOf(BLACK, BLACK, BLACK, BLACK))

        val comparison = comparePixels(images, emptyList(), DEFAULT_COMPARE_THRESHOLD)

        assertEquals(PixelComparison.SizeMismatch(baselineWidth = 4, baselineHeight = 1), comparison)
    }

    @Test
    fun `matches within the tolerance`() {
        val white = 0xFFFFFFFF.toInt()

        val comparison = compared(imageOf(BLACK, BLACK, BLACK, BLACK), imageOf(white, BLACK, BLACK, BLACK))

        assertTrue(comparison.matches(tolerance = 0.25))
    }

    @Test
    fun `differs just over the tolerance`() {
        val white = 0xFFFFFFFF.toInt()

        val comparison = compared(imageOf(BLACK, BLACK, BLACK, BLACK), imageOf(white, BLACK, BLACK, BLACK))

        assertFalse(comparison.matches(tolerance = 0.24))
    }

    private fun imageOf(vararg argb: Int): PixelImage = PixelImage(2, 2, argb)

    private fun compared(
        baseline: PixelImage,
        current: PixelImage,
        masks: List<PixelBox> = emptyList(),
    ): PixelComparison.Compared =
        comparePixels(ImagePair(baseline, current), masks, DEFAULT_COMPARE_THRESHOLD) as PixelComparison.Compared
}
