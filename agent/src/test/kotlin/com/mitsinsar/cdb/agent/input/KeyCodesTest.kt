package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.protocol.request.KeyModifier
import com.mitsinsar.cdb.protocol.request.KeyName
import com.mitsinsar.cdb.protocol.request.KeyPress
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class KeyCodesTest {
    @Test
    fun `maps every key name to an awt key code`() {
        val keyCodes = KeyName.entries.map(::keyCodeOf)

        assertEquals(KeyName.entries.size, keyCodes.toSet().size)
    }

    @Test
    fun `uses meta for select all on mac and ctrl elsewhere`() {
        val chords = listOf("Mac OS X", "Linux", "Windows 11").map(::selectAllChord)

        val expected =
            listOf(
                KeyPress(KeyName.A, setOf(KeyModifier.META)),
                KeyPress(KeyName.A, setOf(KeyModifier.CTRL)),
                KeyPress(KeyName.A, setOf(KeyModifier.CTRL)),
            )
        assertEquals(expected, chords)
    }

    @Test
    fun `uses meta for paste on mac and ctrl elsewhere`() {
        val chords = listOf("Mac OS X", "Linux", "Windows 11").map(::pasteChord)

        val expected =
            listOf(
                KeyPress(KeyName.V, setOf(KeyModifier.META)),
                KeyPress(KeyName.V, setOf(KeyModifier.CTRL)),
                KeyPress(KeyName.V, setOf(KeyModifier.CTRL)),
            )
        assertEquals(expected, chords)
    }
}
