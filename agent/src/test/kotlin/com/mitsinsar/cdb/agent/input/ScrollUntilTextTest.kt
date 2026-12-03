package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.TextMatch
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

private val rowTarget = TapTarget.ByText("Row 40", TextMatch.EXACT, index = null)

class ScrollUntilTextTest {
    @Test
    fun `says step in the singular after one step`() {
        val message = notFoundAfterStepsMessage(1, rowTarget)

        assertEquals("Scrolled 1 step without finding \"Row 40\"", message)
    }

    @Test
    fun `says steps in the plural after several steps`() {
        val message = notFoundAfterStepsMessage(2, rowTarget)

        assertEquals("Scrolled 2 steps without finding \"Row 40\"", message)
    }
}
