package com.mitsinsar.cdb.agent.screenshot

import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Test
import java.awt.image.BufferedImage

class SkikoFailureTest {
    @Test
    fun `gives no image when the skiko snapshot throws an exception`() {
        val image = nullOnSkikoFailure<BufferedImage> { throw IllegalStateException("surface is gone") }

        assertNull(image)
    }

    @Test
    fun `gives no image when skiko is missing`() {
        val image = nullOnSkikoFailure<BufferedImage> { throw NoClassDefFoundError("org/jetbrains/skiko/SkiaLayer") }

        assertNull(image)
    }

    @Test
    fun `gives the snapshot when it succeeds`() {
        val snapshot = BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB)

        assertSame(snapshot, nullOnSkikoFailure { snapshot })
    }
}
