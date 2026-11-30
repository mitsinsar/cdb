package dev.cdb.integration

import dev.cdb.protocol.request.Command
import dev.cdb.protocol.response.CommandResult
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.MethodOrderer
import org.junit.jupiter.api.TestInstance
import org.junit.jupiter.api.TestMethodOrder
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.awt.Toolkit
import java.awt.datatransfer.Transferable
import java.nio.file.Path

private const val STALE_TEXT = "cdb-stale"
private const val WRITTEN_TEXT = "cdb-check"
private const val COPY_TIMEOUT_MS = 5_000L

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.MethodName::class)
class ClipboardTest {
    private var savedContents: Transferable? = null

    @BeforeAll
    fun saveDeveloperClipboard() {
        savedContents = Toolkit.getDefaultToolkit().systemClipboard.getContents(null)
    }

    @AfterAll
    fun restoreDeveloperClipboard() {
        savedContents?.let { contents -> Toolkit.getDefaultToolkit().systemClipboard.setContents(contents, null) }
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
