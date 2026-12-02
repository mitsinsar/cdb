package dev.cdb.protocol.response

import dev.cdb.protocol.tree.Bounds
import dev.cdb.protocol.window.WindowInfo
import dev.cdb.protocol.window.WindowKind
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class AgentErrorMessageTest {
    @Test
    fun `describes a missing element with its closest matches`() {
        val error = AgentError.NotFound(closest = listOf("Settings", "Set up"))

        assertEquals("No element matches. Closest: \"Settings\", \"Set up\"", error.describe())
    }

    @Test
    fun `describes an ambiguous window choice`() {
        val error = AgentError.Ambiguous(matches = emptyList(), windows = listOf(window(0), window(1)))

        assertEquals("2 windows match; name one by title or index", error.describe())
    }

    private fun window(index: Int): WindowInfo =
        WindowInfo(
            index = index,
            title = "Notes",
            kind = WindowKind.FRAME,
            bounds = Bounds(0.0, 0.0, 100.0, 100.0),
            scale = 1.0,
            states = emptyList(),
            ownerIndex = null,
        )
}
