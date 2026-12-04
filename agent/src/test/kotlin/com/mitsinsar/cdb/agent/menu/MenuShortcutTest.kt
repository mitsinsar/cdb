package com.mitsinsar.cdb.agent.menu

import com.mitsinsar.cdb.protocol.request.KeyModifier
import com.mitsinsar.cdb.protocol.request.KeyName
import com.mitsinsar.cdb.protocol.request.KeyPress
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.awt.event.InputEvent
import java.awt.event.KeyEvent

class MenuShortcutTest {
    @Test
    fun `writes meta+3 for command 3`() {
        val text = shortcutText(KeyEvent.VK_3, InputEvent.META_DOWN_MASK)

        assertEquals("meta+3", text)
    }

    @Test
    fun `writes meta+comma for command comma`() {
        val text = shortcutText(KeyEvent.VK_COMMA, InputEvent.META_DOWN_MASK)

        assertEquals("meta+comma", text)
    }

    @Test
    fun `reads command 3 as a key press cdb can send`() {
        val keyPress = shortcutKeyPress(KeyEvent.VK_3, InputEvent.META_DOWN_MASK)

        assertEquals(KeyPress(KeyName.DIGIT_3, setOf(KeyModifier.META)), keyPress)
    }

    @Test
    fun `reads no key press for command comma`() {
        val keyPress = shortcutKeyPress(KeyEvent.VK_COMMA, InputEvent.META_DOWN_MASK)

        assertNull(keyPress)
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
