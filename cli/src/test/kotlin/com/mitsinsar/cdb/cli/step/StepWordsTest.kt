package com.mitsinsar.cdb.cli.step

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class StepWordsTest {
    @Test
    fun `splits words on spaces and tabs`() {
        val words = splitWords("tap  Save\t-a\t Notes")

        assertEquals(LineWords.Split(listOf("tap", "Save", "-a", "Notes")), words)
    }

    @Test
    fun `keeps spaces inside double quotes`() {
        val words = splitWords("tap \"Sign in\"")

        assertEquals(LineWords.Split(listOf("tap", "Sign in")), words)
    }

    @Test
    fun `keeps everything literal inside single quotes`() {
        val words = splitWords("type 'pa\$\$ \"w\\ord'")

        assertEquals(LineWords.Split(listOf("type", "pa\$\$ \"w\\ord")), words)
    }

    @Test
    fun `reads only escaped quotes and backslashes inside double quotes`() {
        val words = splitWords("type \"a\\\"b\\\\c\\n\"")

        assertEquals(LineWords.Split(listOf("type", "a\"b\\c\\n")), words)
    }

    @Test
    fun `escapes the next character outside quotes`() {
        val words = splitWords("tap Sign\\ in \\'x\\#")

        assertEquals(LineWords.Split(listOf("tap", "Sign in", "'x#")), words)
    }

    @Test
    fun `keeps an empty quoted word`() {
        val words = splitWords("type \"\" '' --clear")

        assertEquals(LineWords.Split(listOf("type", "", "", "--clear")), words)
    }

    @Test
    fun `joins quoted and plain parts into one word`() {
        val words = splitWords("type x --into=\"Search box\"")

        assertEquals(LineWords.Split(listOf("type", "x", "--into=Search box")), words)
    }

    @Test
    fun `skips a comment line`() {
        val words = splitWords("  # Sign in and check the greeting")

        assertEquals(LineWords.Split(emptyList()), words)
    }

    @Test
    fun `ends the line at a comment word`() {
        val words = splitWords("tap Save  # the toolbar one \"unclosed")

        assertEquals(LineWords.Split(listOf("tap", "Save")), words)
    }

    @Test
    fun `keeps a hash inside a word`() {
        val words = splitWords("tap C#")

        assertEquals(LineWords.Split(listOf("tap", "C#")), words)
    }

    @Test
    fun `drops a leading cdb word`() {
        val words = splitWords("cdb tap cdb")

        assertEquals(LineWords.Split(listOf("tap", "cdb")), words)
    }

    @Test
    fun `reports the column of an unclosed quote`() {
        val doubleQuoted = splitWords("wait \"Sign in")
        val singleQuoted = splitWords("type 'secret")

        assertEquals(LineWords.Unsplittable(6, SplitProblem.UNCLOSED_DOUBLE_QUOTE, "\""), doubleQuoted)
        assertEquals(LineWords.Unsplittable(6, SplitProblem.UNCLOSED_SINGLE_QUOTE, "'"), singleQuoted)
    }

    @Test
    fun `reports a trailing backslash`() {
        val words = splitWords("tap Save\\")

        assertEquals(LineWords.Unsplittable(9, SplitProblem.TRAILING_BACKSLASH, "\\"), words)
    }

    @Test
    fun `gives the shell a variable as written`() {
        val words = splitWords("type \"\${NAME}\" --into \${FIELD}")

        assertEquals(LineWords.Split(listOf("type", "\${NAME}", "--into", "\${FIELD}")), words)
    }

    @Test
    fun `returns no words for a blank line`() {
        val words = splitWords(" \t ")

        assertEquals(LineWords.Split(emptyList()), words)
    }

    @Test
    fun `describes an unclosed quote by its column`() {
        val text = StepText.unsplittable(LineWords.Unsplittable(12, SplitProblem.UNCLOSED_DOUBLE_QUOTE, "\""))

        assertEquals("the quote opened at column 12 is never closed", text)
    }

    @Test
    fun `describes a trailing backslash`() {
        val text = StepText.unsplittable(LineWords.Unsplittable(9, SplitProblem.TRAILING_BACKSLASH, "\\"))

        assertEquals("the line ends with a \\ that escapes nothing. Write \\\\ for a backslash", text)
    }
}
