package com.mitsinsar.cdb.cli.gesture

import com.mitsinsar.cdb.cli.dump.sampleNode
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.TextMatch
import com.mitsinsar.cdb.protocol.response.CommandResult
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

private val settingsTarget = TapTarget.ByText("Settings", TextMatch.EXACT, index = null)

class TapWordingTest {
    @Test
    fun `prints the role, name and centre of the tapped node`() {
        val tapped = CommandResult.Tapped(sampleNode(name = "Settings"))

        val text = gestureText(TAP_KIND.verb, tapped.node, settingsTarget)

        assertEquals("Tapped push button \"Settings\" at 60.25,40", text)
    }

    @Test
    fun `prints only the tapped node when it has children`() {
        val tapped = CommandResult.Tapped(sampleNode(name = "Settings", children = listOf(sampleNode(name = "Inner"))))

        val text = gestureText(TAP_KIND.verb, tapped.node, settingsTarget)

        assertEquals("Tapped push button \"Settings\" at 60.25,40", text)
    }

    @Test
    fun `leaves out the name when the tapped node has none`() {
        val tapped = CommandResult.Tapped(sampleNode(name = null))

        val text = gestureText(TAP_KIND.verb, tapped.node, TapTarget.ByTag("settings", index = null))

        assertEquals("Tapped push button at 60.25,40", text)
    }

    @Test
    fun `prints the point when coordinates were tapped`() {
        val tapped = CommandResult.Tapped(node = null)

        val text = gestureText(TAP_KIND.verb, tapped.node, TapTarget.At(x = 12.0, y = 30.5))

        assertEquals("Tapped at 12,30.5", text)
    }
}
