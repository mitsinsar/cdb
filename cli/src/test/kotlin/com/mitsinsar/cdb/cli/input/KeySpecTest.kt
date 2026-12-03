package com.mitsinsar.cdb.cli.input

import com.mitsinsar.cdb.protocol.request.KeyModifier
import com.mitsinsar.cdb.protocol.request.KeyName
import com.mitsinsar.cdb.protocol.request.KeyPress
import com.mitsinsar.cdb.protocol.request.wireText
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class KeySpecTest {
    @Test
    fun `parses a key with modifiers in any case`() {
        val parse = parseKeySpec("Ctrl+SHIFT+k")

        assertEquals(KeySpecParse.Parsed(KeyPress(KeyName.K, setOf(KeyModifier.CTRL, KeyModifier.SHIFT))), parse)
    }

    @Test
    fun `accepts cmd option control and esc aliases`() {
        val parse = parseKeySpec("cmd+option+control+esc")

        val expected = KeyPress(KeyName.ESCAPE, setOf(KeyModifier.META, KeyModifier.ALT, KeyModifier.CTRL))
        assertEquals(KeySpecParse.Parsed(expected), parse)
    }

    @Test
    fun `accepts command opt and return aliases`() {
        val parse = parseKeySpec("command+opt+return")

        assertEquals(KeySpecParse.Parsed(KeyPress(KeyName.ENTER, setOf(KeyModifier.META, KeyModifier.ALT))), parse)
    }

    @Test
    fun `parses a digit by its wire name`() {
        val parse = parseKeySpec("alt+7")

        assertEquals(KeySpecParse.Parsed(KeyPress(KeyName.DIGIT_7, setOf(KeyModifier.ALT))), parse)
    }

    @Test
    fun `rejects an unknown key name listing the valid names`() {
        val parse = parseKeySpec("entr")

        val reason = (parse as KeySpecParse.Invalid).reason
        assertTrue(reason.startsWith("\"entr\" is not a key."), "Reason: $reason")
        assertTrue(reason.contains(KeyName.entries.joinToString(", ") { key -> key.wireText() }), "Reason: $reason")
        assertTrue(reason.contains("return, esc"), "Reason: $reason")
    }

    @Test
    fun `rejects an unknown modifier listing the valid modifiers`() {
        val parse = parseKeySpec("hyper+a")

        val reason = (parse as KeySpecParse.Invalid).reason
        assertTrue(reason.startsWith("\"hyper\" is not a modifier."), "Reason: $reason")
        assertTrue(reason.contains("shift, ctrl, alt, meta, cmd, command, option, opt, control"), "Reason: $reason")
    }

    @Test
    fun `rejects a spec with a trailing plus`() {
        val parse = parseKeySpec("cmd+")

        val reason = (parse as KeySpecParse.Invalid).reason
        assertTrue(reason.startsWith("\"cmd+\" has an empty part."), "Reason: $reason")
    }

    @Test
    fun `rejects an empty spec`() {
        val parse = parseKeySpec("")

        assertTrue(parse is KeySpecParse.Invalid, "Parse: $parse")
    }
}
