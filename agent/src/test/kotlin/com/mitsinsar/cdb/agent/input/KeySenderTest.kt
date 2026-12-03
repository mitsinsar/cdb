package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.protocol.request.KeyModifier
import com.mitsinsar.cdb.protocol.request.KeyName
import com.mitsinsar.cdb.protocol.request.KeyPress
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.awt.Component
import java.awt.event.KeyEvent

private val selectAll = KeyPress(KeyName.A, setOf(KeyModifier.META))

class KeySenderTest {
    private val component = object : Component() {}
    private val postedEvents = mutableListOf<KeyEvent>()

    @Test
    fun `releases every pressed key when posting fails`() {
        val sender = KeySender(postingThatRefuses(KeyEvent.VK_K), selectAll)

        assertThrows<IllegalStateException> {
            sender.press(component, KeyPress(KeyName.K, setOf(KeyModifier.CTRL, KeyModifier.SHIFT)))
        }

        val expected =
            listOf(
                PostedKey(KeyEvent.KEY_PRESSED, KeyEvent.VK_SHIFT),
                PostedKey(KeyEvent.KEY_PRESSED, KeyEvent.VK_CONTROL),
                PostedKey(KeyEvent.KEY_RELEASED, KeyEvent.VK_CONTROL),
                PostedKey(KeyEvent.KEY_RELEASED, KeyEvent.VK_SHIFT),
            )
        assertEquals(expected, postedKeys())
    }

    @Test
    fun `holds every modifier while the key is pressed`() {
        val sender = KeySender(postedEvents::add, selectAll)

        sender.press(component, KeyPress(KeyName.K, setOf(KeyModifier.META, KeyModifier.SHIFT)))

        val keyPressed =
            postedEvents.single { event ->
                event.id == KeyEvent.KEY_PRESSED &&
                    event.keyCode == KeyEvent.VK_K
            }
        assertEquals(KeyEvent.META_DOWN_MASK or KeyEvent.SHIFT_DOWN_MASK, keyPressed.modifiersEx)
    }

    @Test
    fun `types each character as a typed event`() {
        val sender = KeySender(postedEvents::add, selectAll)

        sender.typeText(component, "hé")

        val typed = postedEvents.filter { event -> event.id == KeyEvent.KEY_TYPED }.map { event -> event.keyChar }
        assertEquals(listOf('h', 'é'), typed)
    }

    @Test
    fun `types a supplementary character as its two utf-16 units`() {
        val sender = KeySender(postedEvents::add, selectAll)

        sender.typeText(component, "😀")

        assertEquals(listOf('\uD83D', '\uDE00'), postedEvents.map { event -> event.keyChar })
    }

    @Test
    fun `presses enter for a newline`() {
        val sender = KeySender(postedEvents::add, selectAll)

        sender.typeText(component, "\n")

        val expected =
            listOf(
                PostedKey(KeyEvent.KEY_PRESSED, KeyEvent.VK_ENTER),
                PostedKey(KeyEvent.KEY_RELEASED, KeyEvent.VK_ENTER),
            )
        assertEquals(expected, postedKeys())
    }

    @Test
    fun `presses the select all chord it was given`() {
        val sender = KeySender(postedEvents::add, selectAll)

        sender.selectAll(component)

        val pressedKeys = postedKeys().filter { key -> key.eventId == KeyEvent.KEY_PRESSED }.map { key -> key.keyCode }
        assertEquals(listOf(KeyEvent.VK_META, KeyEvent.VK_A), pressedKeys)
    }

    @Test
    fun `types the character of a printable key between its press and release`() {
        val sender = KeySender(postedEvents::add, selectAll)

        sender.press(component, KeyPress(KeyName.Y, setOf(KeyModifier.SHIFT)))

        val mainKeyEvents = postedEvents.filter { event -> event.keyCode != KeyEvent.VK_SHIFT }
        val expected =
            listOf(
                SentEvent(KeyEvent.KEY_PRESSED, KeyEvent.CHAR_UNDEFINED),
                SentEvent(KeyEvent.KEY_TYPED, 'Y'),
                SentEvent(KeyEvent.KEY_RELEASED, KeyEvent.CHAR_UNDEFINED),
            )
        assertEquals(expected, mainKeyEvents.map { event -> SentEvent(event.id, event.keyChar) })
    }

    @Test
    fun `types nothing for a shortcut`() {
        val sender = KeySender(postedEvents::add, selectAll)

        sender.press(component, KeyPress(KeyName.Y, setOf(KeyModifier.CTRL)))

        assertEquals(emptyList<KeyEvent>(), postedEvents.filter { event -> event.id == KeyEvent.KEY_TYPED })
    }

    private fun postingThatRefuses(refusedKeyCode: Int): (KeyEvent) -> Unit =
        { event ->
            check(!(event.id == KeyEvent.KEY_PRESSED && event.keyCode == refusedKeyCode)) { "Refused the key press" }
            postedEvents.add(event)
        }

    private fun postedKeys(): List<PostedKey> = postedEvents.map { event -> PostedKey(event.id, event.keyCode) }

    private data class PostedKey(
        val eventId: Int,
        val keyCode: Int,
    )

    private data class SentEvent(
        val eventId: Int,
        val keyChar: Char,
    )
}
