package dev.cdb.agent.tree

import dev.cdb.protocol.request.TapTarget
import dev.cdb.protocol.request.TextMatch
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class NodeMatcherTest {
    private val windows =
        listOf(
            windowOf(
                namedNode("Settings"),
                namedNode("Set up"),
                namedNode("Increment"),
                namedNode("Logo").copy(testTag = "logo"),
            ),
        )

    @Test
    fun `does not match a substring with exact text`() {
        val matches = findMatches(windows, TapTarget.ByText("Set", TextMatch.EXACT, index = null))

        assertEquals(emptyList<String>(), matches.map { node -> node.name })
    }

    @Test
    fun `matches substrings with contains`() {
        val matches = findMatches(windows, TapTarget.ByText("Set", TextMatch.CONTAINS, index = null))

        assertEquals(listOf("Settings", "Set up"), matches.map { node -> node.name })
    }

    @Test
    fun `matches the whole name exactly`() {
        val matches = findMatches(windows, TapTarget.ByText("Increment", TextMatch.EXACT, index = null))

        assertEquals(listOf("Increment"), matches.map { node -> node.name })
    }

    @Test
    fun `matches by test tag`() {
        val matches = findMatches(windows, TapTarget.ByTag("logo", index = null))

        assertEquals(listOf("Logo"), matches.map { node -> node.name })
    }

    @Test
    fun `finds nothing for window coordinates`() {
        val matches = findMatches(windows, TapTarget.At(x = 1.0, y = 1.0))

        assertEquals(emptyList<String>(), matches.map { node -> node.name })
    }
}
