package com.mitsinsar.cdb.protocol.response

import com.mitsinsar.cdb.protocol.DecodeResult
import com.mitsinsar.cdb.protocol.menu.sampleMenus
import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.window.WindowInfo
import com.mitsinsar.cdb.protocol.window.WindowKind
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

private val window =
    WindowInfo(
        index = 0,
        title = "Main",
        kind = WindowKind.FRAME,
        bounds = Bounds(0.0, 0.0, 800.0, 600.0),
        scale = 1.0,
        states = emptyList(),
        ownerIndex = null,
    )

class MenuResultCodecTest {
    private fun assertRoundTrips(result: CommandResult) {
        assertEquals(DecodeResult.Decoded(result), CommandResultCodec.decode(CommandResultCodec.encode(result)))
    }

    @Test
    fun `round trips a menu list with a nested tree`() {
        assertRoundTrips(CommandResult.MenuList(window, sampleMenus))
    }

    @Test
    fun `round trips a menu list with no menus`() {
        assertRoundTrips(CommandResult.MenuList(window, emptyList()))
    }

    @Test
    fun `round trips a menu invoked result`() {
        val item = sampleMenus.single().children.first()

        assertRoundTrips(CommandResult.MenuInvoked(window, listOf("View", "Work"), item))
    }
}
