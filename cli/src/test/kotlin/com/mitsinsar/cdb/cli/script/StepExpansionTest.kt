package com.mitsinsar.cdb.cli.script

import com.mitsinsar.cdb.cli.step.WordPart
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Test

private val TAP = WordPart.Text("tap")
private val BUTTON = WordPart.Variable("BUTTON")
private val PASSWORD = WordPart.Variable("PASSWORD")

class StepExpansionTest {
    private val values = ScriptValues(mapOf("BUTTON" to "Sign in"), mapOf("PASSWORD" to "s3cret"), { null })

    @Test
    fun `expands plain and secret variables`() {
        val parts = listOf(listOf(TAP), listOf(BUTTON, PASSWORD))

        val expansion = expandStep(parts, values)

        val words = assertInstanceOf(StepExpansion.Expanded::class.java, expansion).words
        assertEquals(listOf("tap", "Sign ins3cret"), words)
    }

    @Test
    fun `keeps secrets as names in the label`() {
        val parts = listOf(listOf(TAP), listOf(BUTTON, PASSWORD))

        val expansion = expandStep(parts, values)

        val labelWords = assertInstanceOf(StepExpansion.Expanded::class.java, expansion).labelWords
        assertEquals(listOf("tap", "Sign in\${PASSWORD}"), labelWords)
    }

    @Test
    fun `reports the first missing variable`() {
        val parts = listOf(listOf(WordPart.Variable("EMAIL")), listOf(WordPart.Variable("NAME")))

        val expansion = expandStep(parts, values)

        assertEquals(StepExpansion.Missing("EMAIL"), expansion)
    }
}
