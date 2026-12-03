package com.mitsinsar.cdb.cli.script

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Test

class ScriptValuesTest {
    private val environment = mapOf("EMAIL" to "env@example.com", "PASSWORD" to "s3cret")

    @Test
    fun `prefers var over the environment`() {
        val values = chosen(ValueSources(mapOf("EMAIL" to "ada@example.com"), emptyList(), environment::get))

        val value = values.valueOf("EMAIL")

        assertEquals(ScriptValue.Plain("ada@example.com"), value)
    }

    @Test
    fun `reads a plain value from the environment`() {
        val values = chosen(ValueSources(emptyMap(), emptyList(), environment::get))

        val value = values.valueOf("PASSWORD")

        assertEquals(ScriptValue.Plain("s3cret"), value)
    }

    @Test
    fun `reads a secret from the environment`() {
        val values = chosen(ValueSources(emptyMap(), listOf("PASSWORD"), environment::get))

        val value = values.valueOf("PASSWORD")

        assertEquals(ScriptValue.Secret("s3cret"), value)
    }

    @Test
    fun `refuses a secret that is not set`() {
        val choice = chooseScriptValues(ValueSources(emptyMap(), listOf("TOKEN"), environment::get))

        val refusal = "--secret TOKEN needs the environment variable TOKEN, which is not set."
        assertEquals(ValuesChoice.Refused(refusal), choice)
    }

    @Test
    fun `refuses a name given as var and secret`() {
        val choice = chooseScriptValues(ValueSources(mapOf("PASSWORD" to "x"), listOf("PASSWORD"), environment::get))

        val refusal =
            "PASSWORD is given as both --var and --secret. A secret comes only from the environment, " +
                "so it never shows in the process list or the shell history."
        assertEquals(ValuesChoice.Refused(refusal), choice)
    }

    @Test
    fun `refuses a secret whose name is not a variable name`() {
        val choice = chooseScriptValues(ValueSources(emptyMap(), listOf("A B"), environment::get))

        val refusal = "--secret \"A B\" is not a variable name: use letters, digits and _ , not starting with a digit."
        assertEquals(ValuesChoice.Refused(refusal), choice)
    }

    @Test
    fun `refuses the same secret twice`() {
        val choice = chooseScriptValues(ValueSources(emptyMap(), listOf("PASSWORD", "PASSWORD"), environment::get))

        assertEquals(ValuesChoice.Refused("--secret PASSWORD is given twice; give each name once."), choice)
    }

    @Test
    fun `reads each secret from the environment once`() {
        val readNames = mutableListOf<String>()
        val countingEnvironment = { name: String -> environment[name].also { readNames += name } }

        chooseScriptValues(ValueSources(emptyMap(), listOf("PASSWORD"), countingEnvironment))

        assertEquals(listOf("PASSWORD"), readNames)
    }

    @Test
    fun `refuses a secret holding a control character without printing it`() {
        val environment = mapOf("PASSWORD" to "pa\tss")

        val choice = chooseScriptValues(ValueSources(emptyMap(), listOf("PASSWORD"), environment::get))

        val refusal =
            "--secret PASSWORD holds a tab, line break or other control character, which cdb cannot keep out of " +
                "everything it prints. Remove it from the environment variable PASSWORD."
        assertEquals(ValuesChoice.Refused(refusal), choice)
    }

    private fun chosen(sources: ValueSources): ScriptValues =
        assertInstanceOf(ValuesChoice.Chosen::class.java, chooseScriptValues(sources)).values
}
