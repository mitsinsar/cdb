@file:OptIn(InternalCdbApi::class)

package com.mitsinsar.cdb.integration

import com.mitsinsar.cdb.client.InternalCdbApi
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.protocol.request.WaitCondition
import com.mitsinsar.cdb.protocol.request.WindowSelector
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.WaitOutcome
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.nio.file.Files
import java.nio.file.Path

private const val FILE_CHOOSER_PROPERTY = "cdb.sample.fileChooser"
private const val FILE_CHOOSER_FOLDER_PROPERTY = "cdb.sample.fileChooserFolder"
private const val ANSWER_LINE_START = "cdb-sample: file chooser answered"
private const val OPEN_BUTTON = "Open"
private const val CANCEL_BUTTON = "Cancel"
private const val CHOOSER_FOLDER_NAME = "chooser"
private const val CHOSEN_FILE_NAME = "chosen.txt"
private val fileChooser = WindowSelector.ByTitle("Choose sample")

class FileChooserTest {
    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `chooses a file in a swing file chooser by tapping its row`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val chosenFile = Files.createFile(chooserFolderIn(cdbHome).resolve(CHOSEN_FILE_NAME))

        val answer =
            withFileChooser(sample, cdbHome) { app ->
                awaitElement(app, CHOSEN_FILE_NAME)
                assertTapped(app.client.send(tapText(CHOSEN_FILE_NAME, fileChooser)))
                assertTapped(app.client.send(tapText(OPEN_BUTTON, fileChooser)))
                app.awaitOutputLine(ANSWER_LINE_START)
            }

        assertEquals("$ANSWER_LINE_START $chosenFile", answer)
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `cancels a swing file chooser with tap`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        chooserFolderIn(cdbHome)

        val answer =
            withFileChooser(sample, cdbHome) { app ->
                awaitElement(app, CANCEL_BUTTON)
                assertTapped(app.client.send(tapText(CANCEL_BUTTON, fileChooser)))
                app.awaitOutputLine(ANSWER_LINE_START)
            }

        assertEquals("$ANSWER_LINE_START cancelled", answer)
    }

    private fun awaitElement(
        app: SampleAppProcess,
        name: String,
    ) {
        val result = app.client.send(waitFor(WaitCondition.Appears(byText(name)), WaitOptions(window = fileChooser)))
        assertTrue(waitedOf(result) is WaitOutcome.Found, "Waiting for \"$name\" answered $result")
    }

    private fun assertTapped(result: ClientResult) {
        assertTrue(successOf(result) is CommandResult.Tapped, "Tap answered $result")
    }

    private fun chooserFolderIn(cdbHome: Path): Path = Files.createDirectories(cdbHome.resolve(CHOOSER_FOLDER_NAME))

    private fun <T> withFileChooser(
        sample: SampleAppBuild,
        cdbHome: Path,
        action: (SampleAppProcess) -> T,
    ): T {
        val properties =
            mapOf(
                FILE_CHOOSER_PROPERTY to "true",
                FILE_CHOOSER_FOLDER_PROPERTY to cdbHome.resolve(CHOOSER_FOLDER_NAME).toString(),
            )
        return SampleAppProcess.start(sample, cdbHome, SampleAppOptions(systemProperties = properties)).use { app ->
            app.awaitReady()
            awaitWindowLines(cdbHome, count = 2)
            action(app)
        }
    }
}
