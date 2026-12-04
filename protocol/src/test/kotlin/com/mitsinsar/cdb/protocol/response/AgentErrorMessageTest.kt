package com.mitsinsar.cdb.protocol.response

import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.window.WindowInfo
import com.mitsinsar.cdb.protocol.window.WindowKind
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

    @Test
    fun `describes a route handler that threw`() {
        val error = AgentError.HookFailed(FailedHook.Route("settings"), "java.lang.IllegalStateException: no tab")

        assertEquals("The handler of route settings threw java.lang.IllegalStateException: no tab", error.describe())
    }

    @Test
    fun `describes a link handler that threw`() {
        val error = AgentError.HookFailed(FailedHook.Link("cdbsample://dialog"), "java.lang.Error: no")

        assertEquals("The link handler threw java.lang.Error: no while opening cdbsample://dialog", error.describe())
    }

    @Test
    fun `describes a missing link handler in words`() {
        val error = AgentError.NotFound(closest = emptyList(), subject = MissingSubject.LINK_HANDLER)

        assertEquals("No link handler is registered", error.describe())
    }

    @Test
    fun `describes a missing state with its closest names`() {
        val error = AgentError.NotFound(closest = listOf("counter"), subject = MissingSubject.STATE)

        assertEquals("No state matches. Closest: \"counter\"", error.describe())
    }

    @Test
    fun `describes a missing menu bar entry with its closest names`() {
        val error = AgentError.NotFound(closest = listOf("Work"), subject = MissingSubject.MENU)

        assertEquals("No menu bar entry matches. Closest: \"Work\"", error.describe())
    }
}
