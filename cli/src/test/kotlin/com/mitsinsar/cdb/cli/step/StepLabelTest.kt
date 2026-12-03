package com.mitsinsar.cdb.cli.step

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class StepLabelTest {
    @Test
    fun `joins plain words`() {
        val label = stepLabel(listOf("tap", "Save", "-a", "Notes"))

        assertEquals("tap Save -a Notes", label)
    }

    @Test
    fun `quotes a word with spaces`() {
        val label = stepLabel(listOf("wait", "Sign in", "--timeout", "15s"))

        assertEquals("wait \"Sign in\" --timeout 15s", label)
    }

    @Test
    fun `quotes an empty word`() {
        val label = stepLabel(listOf("find", ""))

        assertEquals("find \"\"", label)
    }

    @Test
    fun `escapes quotes and backslashes in a quoted word`() {
        val label = stepLabel(listOf("tap", "say \"hi\"", "C:\\dir"))

        assertEquals("tap \"say \\\"hi\\\"\" \"C:\\\\dir\"", label)
    }

    @Test
    fun `round trips through splitting`() {
        val lines =
            listOf(
                listOf("tap", "Sign in"),
                listOf("wait", "it's", "a\tb", "#tag", "C#", ""),
                listOf("find", "\"quoted\"", "back\\slash", "--into=Search box"),
            )

        val splitAgain = lines.map { words -> splitWords(stepLabel(words)) }

        assertEquals(lines.map { words -> LineWords.Split(words) }, splitAgain)
    }

    @Test
    fun `hides the text of type`() {
        val label = stepLabel(listOf("type", "pa\$\$word", "--into", "Password"))

        assertEquals("type (text hidden)", label)
    }

    @Test
    fun `hides the text of paste`() {
        val label = stepLabel(listOf("paste", "secret"))

        assertEquals("paste (text hidden)", label)
    }

    @Test
    fun `hides the text of clipboard set`() {
        val label = stepLabel(listOf("clipboard", "set", "secret"))

        assertEquals("clipboard set (text hidden)", label)
    }

    @Test
    fun `hides the text when root options come first`() {
        val label = stepLabel(listOf("-a", "Demo", "--json", "type", "secret"))

        assertEquals("type (text hidden)", label)
    }

    @Test
    fun `shows clipboard get in full`() {
        val label = stepLabel(listOf("clipboard", "get", "--json"))

        assertEquals("clipboard get --json", label)
    }
}
