package com.mitsinsar.cdb.cli.shell

import com.mitsinsar.cdb.cli.step.LineWords
import com.mitsinsar.cdb.cli.step.SplitProblem
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ShellInputTest {
    @Test
    fun `reads an empty line and a comment as blank`() {
        assertEquals(listOf(ShellAction.Blank, ShellAction.Blank), listOf("   ", "# later").map(::classifyLine))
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
                ShellAction.Help(emptyList()),
                ShellAction.Help(listOf("tap")),
                ShellAction.Help(listOf("clipboard", "set")),
            )
        assertEquals(expected, inputs)
    }

    @Test
    fun `reads history`() {
        assertEquals(ShellAction.History, classifyLine("history"))
    }

    @Test
    fun `reads an exclamation mark and a number as a rerun`() {
        assertEquals(ShellAction.Rerun("3"), classifyLine("!3"))
    }

    @Test
    fun `runs an exclamation mark without a number as a command`() {
        assertEquals(ShellAction.Run(listOf("!x")), classifyLine("!x"))
    }

    @Test
    fun `runs any other line as a command without a leading cdb`() {
        assertEquals(ShellAction.Run(listOf("tap", "Sign in")), classifyLine("cdb tap \"Sign in\""))
    }

    @Test
    fun `reports an unclosed quote with its column`() {
        val unsplittable = LineWords.Unsplittable(5, SplitProblem.UNCLOSED_DOUBLE_QUOTE, "\"")

        assertEquals(ShellAction.Unsplittable(unsplittable), classifyLine("tap \"Sign in"))
    }
}
