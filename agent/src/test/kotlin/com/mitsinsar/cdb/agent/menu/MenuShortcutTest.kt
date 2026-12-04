package com.mitsinsar.cdb.agent.menu

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.awt.event.InputEvent
import java.awt.event.KeyEvent

class MenuShortcutTest {
    @Test
    fun `writes meta+3 for command 3`() {
        val text = shortcutText(KeyEvent.VK_3, InputEvent.META_DOWN_MASK)

        assertEquals("meta+3", text)
        assertTrue(isRoutableShortcut(KeyEvent.VK_3))
    }

    @Test
    fun `writes meta+comma for command comma and marks it not routable`() {
        val text = shortcutText(KeyEvent.VK_COMMA, InputEvent.META_DOWN_MASK)

        assertEquals("meta+comma", text)
        assertFalse(isRoutableShortcut(KeyEvent.VK_COMMA))
    }

    @Test
    fun `orders modifiers as key specs do`() {
        val modifiers =
            InputEvent.META_DOWN_MASK or InputEvent.ALT_DOWN_MASK or
                InputEvent.CTRL_DOWN_MASK or InputEvent.SHIFT_DOWN_MASK

        assertEquals("shift+ctrl+alt+meta+n", shortcutText(KeyEvent.VK_N, modifiers))
    }

    @Test
    fun `writes a bare key when no modifier is held`() {
        assertEquals("f5", shortcutText(KeyEvent.VK_F5, 0))
    }
}
