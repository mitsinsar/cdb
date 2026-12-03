package com.mitsinsar.cdb.cli.shell

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class ShellHistoryTest {
    @Test
    fun `numbers entries from one`() {
        val history = ShellHistory().add(listOf("tap", "Save")).add(listOf("wait", "Saved"))

        assertEquals(listOf("  1  tap Save", "  2  wait Saved"), history.lines())
    }

    @Test
    fun `aligns numbers past nine`() {
        val history = (1..10).fold(ShellHistory()) { kept, number -> kept.add(listOf("tap", "Item $number")) }

        assertEquals("  9   tap \"Item 9\"", history.lines()[8])
        assertEquals("  10  tap \"Item 10\"", history.lines()[9])
    }

    @Test
    fun `hides typed text in its lines`() {
        val history = ShellHistory().add(listOf("type", "zebra-secret-42", "--into", "Password"))

        assertEquals(listOf("  1  type (text hidden)"), history.lines())
    }

    @Test
    fun `shows none of an unusable line's words`() {
        val history = ShellHistory().addUnusable(listOf("typ", "zebra-secret-42"))

        assertEquals(listOf("  1  unusable line (hidden)"), history.lines())
    }

    @Test
    fun `finds an entry by number`() {
        val history = ShellHistory().add(listOf("tap", "Save")).add(listOf("type", "secret"))

        assertEquals(HistoryEntry(listOf("type", "secret"), "type (text hidden)"), history.entry("2"))
    }

    @Test
    fun `finds nothing past the end`() {
        val history = ShellHistory().add(listOf("tap", "Save"))

        assertNull(history.entry("2"))
        assertNull(history.entry("0"))
    }
}
