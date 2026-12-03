package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.protocol.request.KeyModifier
import com.mitsinsar.cdb.protocol.request.KeyName
import com.mitsinsar.cdb.protocol.request.KeyPress
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class TypedCharacterTest {
    @Test
    fun `types the lower case letter of a letter key`() {
        assertEquals('y', typedCharacterOf(KeyPress(KeyName.Y)))
    }

    @Test
    fun `types the upper case letter when shift is held`() {
        assertEquals('Y', typedCharacterOf(KeyPress(KeyName.Y, setOf(KeyModifier.SHIFT))))
    }

    @Test
    fun `types the digit of a digit key`() {
        assertEquals('7', typedCharacterOf(KeyPress(KeyName.DIGIT_7)))
    }

    @Test
    fun `types a space for the space key`() {
        assertEquals(' ', typedCharacterOf(KeyPress(KeyName.SPACE)))
    }

    @Test
    fun `types nothing for a digit when shift is held`() {
        assertNull(typedCharacterOf(KeyPress(KeyName.DIGIT_7, setOf(KeyModifier.SHIFT))))
    }

    @Test
    fun `types nothing while a shortcut modifier is held`() {
        val shortcuts =
            listOf(KeyModifier.CTRL, KeyModifier.META, KeyModifier.ALT).map { modifier ->
                KeyPress(KeyName.A, setOf(modifier))
            }

        val typed = shortcuts.map(::typedCharacterOf)

        assertEquals(listOf(null, null, null), typed)
    }

    @Test
    fun `types nothing for a key that prints no character`() {
        assertNull(typedCharacterOf(KeyPress(KeyName.ENTER)))
    }
}
