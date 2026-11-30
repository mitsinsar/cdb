package dev.cdb.integration

import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.TapTarget
import dev.cdb.protocol.response.CommandResult
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.MethodOrderer
import org.junit.jupiter.api.TestInstance
import org.junit.jupiter.api.TestMethodOrder
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.awt.datatransfer.Transferable
import java.nio.file.Path

private const val STALE_TEXT = "cdb-stale"
private const val WRITTEN_TEXT = "cdb-check"
private const val COPY_TIMEOUT_MS = 5_000L
private const val CLIPBOARD_BEFORE_PASTE = "before"
private const val PASTED_TEXT = "hello"

@TouchesClipboard
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.MethodName::class)
class ClipboardTest {
    private var savedContents: Transferable = StringSelection("")

    @BeforeAll
    fun saveDeveloperClipboard() {
        savedContents = savedCopyOf(Toolkit.getDefaultToolkit().systemClipboard.getContents(null))
    }

    @AfterAll
    fun restoreDeveloperClipboard() {
        Toolkit.getDefaultToolkit().systemClipboard.setContents(savedContents, null)
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `reads what the app copied`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val copied =
            SampleAppProcess.start(sample, cdbHome).use { app ->
                awaitNamedNode(app, COPY_LINK_TEXT)
                app.client.send(Command.ClipboardSet(STALE_TEXT))
                app.client.send(Command.Tap(byText(COPY_LINK_TEXT), window = null))
                awaitClipboardText(app, COPIED_LINK)
            }

        assertEquals(COPIED_LINK, copied)
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `writes text the app can read`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val result =
            SampleAppProcess.start(sample, cdbHome).use { app ->
                awaitNamedNode(app, COPY_LINK_TEXT)
                val written = successOf(app.client.send(Command.ClipboardSet(WRITTEN_TEXT)))
                assertEquals(CommandResult.ClipboardWritten, written)
                successOf(app.client.send(Command.ClipboardGet))
            }

        assertEquals(CommandResult.ClipboardText(WRITTEN_TEXT), result)
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `pastes into the search field and restores the clipboard`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val (value, clipboard) =
            withSearchField(sample, cdbHome) { app ->
                app.client.send(Command.ClipboardSet(CLIPBOARD_BEFORE_PASTE))
                val pasted = app.client.send(pasteInto(byText(SEARCH_FIELD_NAME)))
                assertInstanceOf(CommandResult.Pasted::class.java, successOf(pasted), "Paste answered $pasted")
                awaitFieldValue(app, SEARCH_FIELD_NAME, PASTED_TEXT) to successOf(app.client.send(Command.ClipboardGet))
            }

        assertEquals(PASTED_TEXT, value)
        assertEquals(CommandResult.ClipboardText(CLIPBOARD_BEFORE_PASTE), clipboard)
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `pastes into the focused element without a target`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val value =
            withSearchField(sample, cdbHome) { app ->
                app.client.send(tapText(SEARCH_FIELD_NAME))
                app.client.send(pasteInto(target = null))
                awaitFieldValue(app, SEARCH_FIELD_NAME, PASTED_TEXT)
            }

        assertEquals(PASTED_TEXT, value)
    }

    private fun pasteInto(target: TapTarget?): Command.Paste =
        Command.Paste(PASTED_TEXT, target, window = null, restore = true)

    private fun awaitClipboardText(
        app: SampleAppProcess,
        expected: String,
    ): String? {
        var lastText: String? = null
        awaitCondition(COPY_TIMEOUT_MS) {
            lastText = (successOf(app.client.send(Command.ClipboardGet)) as? CommandResult.ClipboardText)?.text
            lastText == expected
        }
        return lastText
    }
}
