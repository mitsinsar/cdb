package com.mitsinsar.cdb.cli.screenshot.compare

import com.mitsinsar.cdb.cli.screenshot.PixelBox
import com.mitsinsar.cdb.cli.screenshot.PixelImage
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

private const val BLACK = 0xFF000000.toInt()
private const val WHITE = 0xFFFFFFFF.toInt()

class DiffImageTest {
    private val baseline = PixelImage(2, 1, intArrayOf(BLACK, BLACK))

    @Test
    fun `paints different pixels red`() {
        val current = PixelImage(2, 1, intArrayOf(WHITE, BLACK))

        val diff = diffImage(current, compared(current))

        assertEquals(0xFFFF0000.toInt(), diff.argb[0])
    }

    @Test
    fun `paints masked pixels grey`() {
        val current = PixelImage(2, 1, intArrayOf(WHITE, BLACK))

        val diff = diffImage(current, compared(current, listOf(PixelBox(x = 0, y = 0, width = 1, height = 1))))

        assertEquals(0xFF808080.toInt(), diff.argb[0])
    }

    @Test
    fun `fades unchanged pixels toward white`() {
        val current = PixelImage(2, 1, intArrayOf(WHITE, BLACK))

        val diff = diffImage(current, compared(current))

        assertEquals(0xFFBFBFBF.toInt(), diff.argb[1])
    }

    private fun compared(
        current: PixelImage,
        masks: List<PixelBox> = emptyList(),
    ): PixelComparison.Compared =
        comparePixels(ImagePair(baseline, current), masks, DEFAULT_COMPARE_THRESHOLD) as PixelComparison.Compared
}
