package dev.cdb.cli.script

import dev.cdb.cli.step.LineWords
import dev.cdb.cli.step.SplitProblem
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

class ScriptFileTest {
    @TempDir
    lateinit var folder: Path

    @Test
    fun `reads one step per line with its line number`() {
        val read = splitScript(listOf("wait \"Sign in\"", "cdb tap Save"))

        val expected =
            listOf(
                ScriptStep(1, listOf("wait", "Sign in"), "wait \"Sign in\""),
                ScriptStep(2, listOf("tap", "Save"), "tap Save"),
            )
        assertEquals(ScriptRead.Read(expected), read)
    }

    @Test
    fun `skips blank and comment lines`() {
        val read = splitScript(listOf("# Sign in", "", "   ", "tap Save  # the toolbar one"))

        assertEquals(ScriptRead.Read(listOf(ScriptStep(4, listOf("tap", "Save"), "tap Save"))), read)
    }

    @Test
    fun `reports an unclosed quote with its line and column`() {
        val read = splitScript(listOf("tap Save", "", "", "wait \"Welcome"))

        val unsplittable = LineWords.Unsplittable(6, SplitProblem.UNCLOSED_DOUBLE_QUOTE, "\"")
        assertEquals(ScriptRead.Unsplittable(4, unsplittable), read)
    }

    @Test
    fun `reports a file with no steps`() {
        val read = splitScript(listOf("# nothing yet", ""))

        assertEquals(ScriptRead.Empty, read)
    }

    @Test
    fun `reports a file it cannot read`() {
        val read = readScript(folder.resolve("missing.cdb").toString())

        assertEquals(ScriptRead.Unreadable(ScriptRefusalText.NO_SUCH_FILE), read)
    }

    @Test
    fun `reads a file as utf-8`() {
        val script = folder.resolve("greeting.cdb")
        script.toFile().writeText("wait \"Grüße\"\n", Charsets.UTF_8)

        val read = readScript(script.toString())

        assertEquals(ScriptRead.Read(listOf(ScriptStep(1, listOf("wait", "Grüße"), "wait Grüße"))), read)
    }
}
