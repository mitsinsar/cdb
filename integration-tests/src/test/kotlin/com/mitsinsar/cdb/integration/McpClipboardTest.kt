package com.mitsinsar.cdb.integration

import com.mitsinsar.cdb.protocol.json.JsonBoolean
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.TestInstance
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.awt.Toolkit
import java.nio.file.Path

private const val CLIPBOARD_TEXT = "cdb-mcp-clipboard"
private const val CLIPBOARD_BEFORE_PASTE = "before"
private const val PASTED_TEXT = "hello"

@TouchesClipboard
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class McpClipboardTest {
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
    fun `sets and reads the clipboard over mcp`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val (written, read) =
            withSearchField(sample, cdbHome) {
                McpProcess.start(cdbHome).use { mcp ->
                    mcp.request("initialize", INITIALIZE_PARAMS)
                    succeeded(mcp.callTool("clipboard-set", """{"text":"$CLIPBOARD_TEXT"}""")) to
                        succeeded(mcp.callTool("clipboard-get"))
                }
            }

        assertEquals("Set the clipboard (17 characters)", textOf(written))
        assertEquals(CLIPBOARD_TEXT, textOf(read))
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `pastes into the search field over mcp and restores the clipboard`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val (pasted, clipboard) =
            withSearchField(sample, cdbHome) { app ->
                McpProcess.start(cdbHome).use { mcp ->
                    mcp.request("initialize", INITIALIZE_PARAMS)
                    succeeded(mcp.callTool("clipboard-set", """{"text":"$CLIPBOARD_BEFORE_PASTE"}"""))
                    val pasted = mcp.callTool("paste", """{"text":"$PASTED_TEXT","into":"$SEARCH_FIELD_NAME"}""")
                    awaitFieldValue(app, SEARCH_FIELD_NAME, PASTED_TEXT)
                    pasted to mcp.callTool("clipboard-get")
                }
            }

        assertEquals("Pasted 5 characters into text \"$SEARCH_FIELD_NAME\"", textOf(succeeded(pasted)))
        assertEquals(CLIPBOARD_BEFORE_PASTE, textOf(succeeded(clipboard)))
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `answers an error result when the element to paste into is missing`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val missing =
            withSearchField(sample, cdbHome) {
                McpProcess.start(cdbHome).use { mcp ->
                    mcp.request("initialize", INITIALIZE_PARAMS)
                    mcp.callTool("paste", """{"text":"$PASTED_TEXT","into":"No such element"}""")
                }
            }

        assertEquals(JsonBoolean(true), missing.fields["isError"], "Result: $missing")
    }
}
