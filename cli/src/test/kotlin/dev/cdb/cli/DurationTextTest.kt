package dev.cdb.cli

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class DurationTextTest {
    @Test
    fun `writes elapsed time in seconds with one decimal`() {
        val texts = listOf(0L, 340L, 6_400L, 15_012L).map(DurationText::elapsed)

        assertEquals(listOf("0.0s", "0.3s", "6.4s", "15.0s"), texts)
    }
}
