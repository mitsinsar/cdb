package com.mitsinsar.cdb.agent.window

import com.mitsinsar.cdb.protocol.request.WindowChange
import com.mitsinsar.cdb.protocol.response.WindowRefusal
import com.mitsinsar.cdb.protocol.window.WindowKind
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class WindowChangeRuleTest {
    @Test
    fun `lets any window move resize and close`() {
        val popup = FakeWindowHandle(FakeWindowState(kind = WindowKind.WINDOW, isFocusable = false))
        val changes = listOf(WindowChange.Move(0, 0), WindowChange.Resize(1, 1), WindowChange.Close(timeoutMs = 0))

        val refusals = changes.map { change -> refusalFor(change, popup) }

        assertEquals(listOf(null, null, null), refusals)
    }

    @Test
    fun `refuses to minimise a dialog`() {
        val dialog = FakeWindowHandle(FakeWindowState(kind = WindowKind.DIALOG))

        val refusal = refusalFor(WindowChange.Minimise, dialog)

        assertEquals(WindowRefusal.NOT_A_FRAME, refusal)
    }

    @Test
    fun `refuses to minimise when the toolkit cannot`() {
        val frame = FakeWindowHandle(FakeWindowState(canMinimise = false))

        val refusal = refusalFor(WindowChange.Minimise, frame)

        assertEquals(WindowRefusal.STATE_NOT_SUPPORTED, refusal)
    }

    @Test
    fun `refuses to restore a popup`() {
        val popup = FakeWindowHandle(FakeWindowState(kind = WindowKind.WINDOW))

        val refusal = refusalFor(WindowChange.Restore, popup)

        assertEquals(WindowRefusal.NOT_A_FRAME, refusal)
    }

    @Test
    fun `refuses to focus a window that cannot take focus`() {
        val popup = FakeWindowHandle(FakeWindowState(kind = WindowKind.WINDOW, isFocusable = false))

        val refusal = refusalFor(WindowChange.Focus, popup)

        assertEquals(WindowRefusal.NOT_FOCUSABLE, refusal)
    }
}
