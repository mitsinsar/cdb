package com.mitsinsar.cdb.cli.script

import com.mitsinsar.cdb.cli.step.LineWords
import com.mitsinsar.cdb.cli.step.SplitProblem
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

class ScriptFileTest {
    @TempDir
    lateinit var folder: Path

    @Test
    fun `reads one step per line with its line number`() {
        val read = splitScript(listOf("wait \"Sign in\"", "cdb tap Save"), NO_SCRIPT_VALUES)

        val expected =
            listOf(
                ScriptStep(1, listOf("wait", "Sign in"), "wait \"Sign in\""),
                ScriptStep(2, listOf("tap", "Save"), "tap Save"),
            )
        assertEquals(ScriptRead.Read(expected), read)
    }

    @Test
    fun `skips blank and comment lines`() {
        val read = splitScript(listOf("# Sign in", "", "   ", "tap Save  # the toolbar one"), NO_SCRIPT_VALUES)

        assertEquals(ScriptRead.Read(listOf(ScriptStep(4, listOf("tap", "Save"), "tap Save"))), read)
    }

    @Test
    fun `reports an unclosed quote with its line and column`() {
        val read = splitScript(listOf("tap Save", "", "", "wait \"Welcome"), NO_SCRIPT_VALUES)

        val unsplittable = LineWords.Unsplittable(6, SplitProblem.UNCLOSED_DOUBLE_QUOTE, "\"")
        assertEquals(ScriptRead.Unsplittable(4, unsplittable), read)
    }

    @Test
    fun `expands variables and keeps a secret as its name in the label`() {
        val values = ScriptValues(mapOf("BUTTON" to "Sign in"), mapOf("PASSWORD" to "s3cret"), { null })

        val read = splitScript(listOf("tap \${BUTTON} --contains", "click \${PASSWORD}"), values)

        val expected =
            listOf(
                ScriptStep(1, listOf("tap", "Sign in", "--contains"), "tap \"Sign in\" --contains"),
                ScriptStep(2, listOf("click", "s3cret"), "click \${PASSWORD}"),
            )
        assertEquals(ScriptRead.Read(expected), read)
    }

    @Test
    fun `reports a missing variable with its line`() {
        val read = splitScript(listOf("tap Save", "tap \${EMAIL}"), NO_SCRIPT_VALUES)

        assertEquals(ScriptRead.Missing(2, "EMAIL"), read)
    }

    @Test
    fun `reports a file with no steps`() {
        val read = splitScript(listOf("# nothing yet", ""), NO_SCRIPT_VALUES)

        assertEquals(ScriptRead.Empty, read)
    }

    @Test
    fun `reports a file it cannot read`() {
        val read = readScript(folder.resolve("missing.cdb").toString(), NO_SCRIPT_VALUES)

        assertEquals(ScriptRead.Unreadable(ScriptRefusalText.NO_SUCH_FILE), read)
    }

    @Test
    fun `reads a file as utf-8`() {
        val script = folder.resolve("greeting.cdb")
        script.toFile().writeText("wait \"Grüße\"\n", Charsets.UTF_8)

        val read = readScript(script.toString(), NO_SCRIPT_VALUES)

        assertEquals(ScriptRead.Read(listOf(ScriptStep(1, listOf("wait", "Grüße"), "wait Grüße"))), read)
    }
}
