package com.mitsinsar.cdb.cli.gesture

import com.mitsinsar.cdb.cli.dump.sampleNode
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.TextMatch
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class GesturePrinterTest {
    @Test
    fun `says double-tapped and the element`() {
        val target = TapTarget.ByText("Settings", TextMatch.EXACT, index = null)

        val text = gestureText(DOUBLE_TAP_KIND.verb, sampleNode(name = "Settings"), target)

        assertEquals("Double-tapped push button \"Settings\" at 60.25,40", text)
    }

    @Test
    fun `says hovered over a point`() {
        val text = gestureText(HOVER_KIND.verb, node = null, target = TapTarget.At(x = 12.0, y = 30.5))

        assertEquals("Hovered over 12,30.5", text)
    }

    @Test
    fun `keeps the tap wording`() {
        val target = TapTarget.At(x = 12.0, y = 30.5)

        val text = gestureText(TAP_KIND.verb, node = null, target = target)

        assertEquals("Tapped at 12,30.5", text)
    }
}
