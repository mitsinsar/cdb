package dev.cdb.cli.shell

import dev.cdb.cli.step.SplitProblem
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ShellInputTest {
    @Test
    fun `reads an empty line and a comment as blank`() {
        assertEquals(listOf(ShellInput.Blank, ShellInput.Blank), listOf("   ", "# later").map(::classifyLine))
    }

    @Test
    fun `reads exit with spaces around it`() {
        assertEquals(ShellInput.Exit, classifyLine("  exit  "))
    }

    @Test
    fun `reads help with and without a command`() {
        val inputs = listOf("help", "help tap", "help clipboard set").map(::classifyLine)

        val expected =
            listOf(
                ShellInput.Help(emptyList()),
                ShellInput.Help(listOf("tap")),
                ShellInput.Help(listOf("clipboard", "set")),
            )
        assertEquals(expected, inputs)
    }

    @Test
    fun `reads history`() {
        assertEquals(ShellInput.History, classifyLine("history"))
    }

    @Test
    fun `reads an exclamation mark and a number as a rerun`() {
        assertEquals(ShellInput.Rerun(3), classifyLine("!3"))
    }

    @Test
    fun `runs an exclamation mark without a number as a command`() {
        assertEquals(ShellInput.Run(listOf("!x")), classifyLine("!x"))
    }

    @Test
    fun `runs any other line as a command without a leading cdb`() {
        assertEquals(ShellInput.Run(listOf("tap", "Sign in")), classifyLine("cdb tap \"Sign in\""))
    }

    @Test
    fun `reports an unclosed quote with its column`() {
        assertEquals(ShellInput.Unsplittable(5, SplitProblem.UNCLOSED_DOUBLE_QUOTE), classifyLine("tap \"Sign in"))
    }
}
