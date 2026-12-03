package com.mitsinsar.cdb.cli.step

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class LineSplitterTest {
    @Test
    fun `reads a variable in a plain word`() {
        val parts = splitLineParts("tap --tag=\${BUTTON}-1")

        val expected =
            listOf(
                listOf(WordPart.Text("tap")),
                listOf(WordPart.Text("--tag="), WordPart.Variable("BUTTON"), WordPart.Text("-1")),
            )
        assertEquals(LineParts.Split(expected), parts)
    }

    @Test
    fun `reads a variable inside double quotes`() {
        val parts = splitLineParts("wait \"Welcome, \${NAME}\"")

        val expected =
            listOf(
                listOf(WordPart.Text("wait")),
                listOf(WordPart.Text("Welcome, "), WordPart.Variable("NAME")),
            )
        assertEquals(LineParts.Split(expected), parts)
    }

    @Test
    fun `keeps a variable inside single quotes as text`() {
        val parts = splitLineParts("type '\${NAME}'")

        assertEquals(LineParts.Split(listOf(listOf(WordPart.Text("type")), listOf(WordPart.Text("\${NAME}")))), parts)
    }

    @Test
    fun `keeps a dollar without a brace as text`() {
        val parts = splitLineParts("type pa\$\$word")

        assertEquals(LineParts.Split(listOf(listOf(WordPart.Text("type")), listOf(WordPart.Text("pa\$\$word")))), parts)
    }

    @Test
    fun `reads an escaped dollar inside double quotes as text`() {
        val parts = splitLineParts("type \"\\\${NAME}\"")

        assertEquals(LineParts.Split(listOf(listOf(WordPart.Text("type")), listOf(WordPart.Text("\${NAME}")))), parts)
    }

    @Test
    fun `reads an escaped dollar outside quotes as text`() {
        val parts = splitLineParts("type \\\${NAME}")

        assertEquals(LineParts.Split(listOf(listOf(WordPart.Text("type")), listOf(WordPart.Text("\${NAME}")))), parts)
    }

    @Test
    fun `refuses an unclosed variable with its column`() {
        val parts = splitLineParts("type \${NAME --into Name")

        assertEquals(LineWords.Unsplittable(6, SplitProblem.UNCLOSED_VARIABLE, "\${"), parts)
    }

    @Test
    fun `refuses an unclosed variable inside double quotes when a brace follows the closing quote`() {
        val parts = splitLineParts("type \"cost \${\" --into \"{x}\"")

        assertEquals(LineWords.Unsplittable(12, SplitProblem.UNCLOSED_VARIABLE, "\${"), parts)
    }

    @Test
    fun `refuses a bad variable name with its column`() {
        val parts = splitLineParts("type \"a \${1x}\"")

        assertEquals(LineWords.Unsplittable(9, SplitProblem.BAD_VARIABLE_NAME, "\${1x}"), parts)
    }

    @Test
    fun `drops a leading cdb word from the parts`() {
        val parts = splitLineParts("cdb tap \${BUTTON}")

        assertEquals(LineParts.Split(listOf(listOf(WordPart.Text("tap")), listOf(WordPart.Variable("BUTTON")))), parts)
    }

    @Test
    fun `describes an unclosed variable`() {
        val text = StepText.unsplittable(LineWords.Unsplittable(12, SplitProblem.UNCLOSED_VARIABLE, "\${"))

        assertEquals("\${ is not closed; write \\\${ for a literal \${", text)
    }

    @Test
    fun `describes a bad variable name`() {
        val text = StepText.unsplittable(LineWords.Unsplittable(12, SplitProblem.BAD_VARIABLE_NAME, "\${1x}"))

        assertEquals("\${1x} is not a variable name: use letters, digits and _ , not starting with a digit", text)
    }
}
