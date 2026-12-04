package com.mitsinsar.cdb.protocol.menu

import com.mitsinsar.cdb.protocol.DecodeResult
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.CommandResultCodec
import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.window.WindowInfo
import com.mitsinsar.cdb.protocol.window.WindowKind
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test

class MenuEntryCodecTest {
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

    private fun menuListWith(entry: MenuEntry) = CommandResult.MenuList(window, listOf(entry))

    @Test
    fun `reads an unknown entry kind as unknown`() {
        val line = CommandResultCodec.encode(menuListWith(sampleMenus.single())).replace("\"menu\"", "\"submenu\"")

        val decoded = (CommandResultCodec.decode(line) as DecodeResult.Decoded).value as CommandResult.MenuList

        assertEquals(MenuEntryKind.UNKNOWN, decoded.menus.single().kind)
    }

    @Test
    fun `leaves out the shortcut and the checked flag when an entry has none`() {
        val entry =
            MenuEntry("Open", MenuEntryKind.ITEM, null, isEnabled = true, isChecked = null, children = emptyList())

        val line = CommandResultCodec.encode(menuListWith(entry))

        assertFalse("shortcut" in line)
        assertFalse("isChecked" in line)
    }
}
