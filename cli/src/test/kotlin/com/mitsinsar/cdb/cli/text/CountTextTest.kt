package com.mitsinsar.cdb.cli.text

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class CountTextTest {
    @Test
    fun `uses the singular for one and the plural otherwise`() {
        val texts = listOf(0, 1, 2).map { count -> countText(count, "step", "steps") }

        assertEquals(listOf("0 steps", "1 step", "2 steps"), texts)
    }
}
