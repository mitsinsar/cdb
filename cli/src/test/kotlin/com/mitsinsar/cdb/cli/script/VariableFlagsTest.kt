package com.mitsinsar.cdb.cli.script

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class VariableFlagsTest {
    @Test
    fun `reads a name and a value`() {
        val read = readVars(listOf("EMAIL=ada@example.com", "GREETING=a=b"))

        assertEquals(VarsRead.Read(mapOf("EMAIL" to "ada@example.com", "GREETING" to "a=b")), read)
    }

    @Test
    fun `reads an empty value`() {
        val read = readVars(listOf("EMAIL="))

        assertEquals(VarsRead.Read(mapOf("EMAIL" to "")), read)
    }

    @Test
    fun `refuses a var without an equals sign`() {
        val read = readVars(listOf("EMAIL"))

        val refusal = "--var needs NAME=VALUE, not \"EMAIL\". Write --var EMAIL= for an empty value."
        assertEquals(VarsRead.Refused(refusal), read)
    }

    @Test
    fun `refuses the same var twice`() {
        val read = readVars(listOf("EMAIL=a", "EMAIL=b"))

        assertEquals(VarsRead.Refused("--var EMAIL is given twice; give each name once."), read)
    }

    @Test
    fun `refuses a var whose name is not a variable name`() {
        val read = readVars(listOf("1x=y"))

        val refusal = "--var \"1x\" is not a variable name: use letters, digits and _ , not starting with a digit."
        assertEquals(VarsRead.Refused(refusal), read)
    }

    @Test
    fun `refuses a var with an empty name`() {
        val read = readVars(listOf("=x"))

        val refusal = "--var \"\" is not a variable name: use letters, digits and _ , not starting with a digit."
        assertEquals(VarsRead.Refused(refusal), read)
    }
}
