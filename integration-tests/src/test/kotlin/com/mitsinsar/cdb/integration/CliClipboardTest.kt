package com.mitsinsar.cdb.integration

import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.TestInstance
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.awt.Toolkit
import java.nio.file.Path

private const val CLIPBOARD_TEXT = "cdb-cli-clipboard"
private const val CLIPBOARD_BEFORE_PASTE = "before"
private const val PASTED_TEXT = "hello"

@TouchesClipboard
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class CliClipboardTest {
    private val developerClipboard = DeveloperClipboard(Toolkit.getDefaultToolkit().systemClipboard)

    @BeforeAll
    fun saveDeveloperClipboard() {
        developerClipboard.save()
    }

    @AfterAll
    fun restoreDeveloperClipboard() {
        developerClipboard.restore()
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `reads back the text it set through the cli`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val (written, read) =
            withSearchField(sample, cdbHome) {
                runCli(cdbHome, listOf("clipboard", "set", CLIPBOARD_TEXT)) to
                    runCli(cdbHome, listOf("clipboard", "get"))
            }

        assertEquals(0, written.statusCode, "Stderr: ${written.stderr}")
        assertEquals("Set the clipboard (17 characters)\n", written.stdout)
        assertEquals(0, read.statusCode, "Stderr: ${read.stderr}")
        assertEquals(CLIPBOARD_TEXT, read.stdout)
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `pastes into the search field, asserts its value and restores the clipboard`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val results =
            withSearchField(sample, cdbHome) { app ->
                runCli(cdbHome, listOf("clipboard", "set", CLIPBOARD_BEFORE_PASTE))
                val pasted = runCli(cdbHome, listOf("paste", PASTED_TEXT, "--into", SEARCH_FIELD_NAME))
                awaitFieldValue(app, SEARCH_FIELD_NAME, PASTED_TEXT)
                val asserted = runCli(cdbHome, listOf("assert", SEARCH_FIELD_NAME, "--value", PASTED_TEXT))
                Triple(pasted, asserted, runCli(cdbHome, listOf("clipboard", "get")))
            }

        val (pasted, asserted, clipboard) = results
        assertEquals(0, pasted.statusCode, "Stderr: ${pasted.stderr}")
        assertEquals("Pasted 5 characters into text \"$SEARCH_FIELD_NAME\"\n", pasted.stdout)
        assertEquals(0, asserted.statusCode, "Stderr: ${asserted.stderr}")
        assertEquals(CLIPBOARD_BEFORE_PASTE, clipboard.stdout)
    }
}
