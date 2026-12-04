@file:OptIn(InternalCdbApi::class)

package com.mitsinsar.cdb.integration

import com.mitsinsar.cdb.client.InternalCdbApi
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.WindowSelector
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.window.FileDialogMode
import com.mitsinsar.cdb.protocol.window.WindowInfo
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assertions.fail
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.io.File
import java.nio.file.Files
import java.nio.file.Path

private const val FILE_DIALOG_PROPERTY = "cdb.sample.fileDialog"
private const val OPEN_REQUEST = "open"
private const val OPEN_MANY_REQUEST = "openMany"
private const val OPEN_TITLE = "Open sample"
private const val OPEN_MANY_TITLE = "Open several"
private const val ANSWER_LINE_START = "cdb-sample: file dialog answered"
private const val CANCELLED_ANSWER = "$ANSWER_LINE_START directory=null file=null files=null"
private const val FIRST_FILE_NAME = "first.txt"
private const val SECOND_FILE_NAME = "second.txt"
private const val TYPED_TEXT = "hello"
private const val FILE_DIALOG_TIMEOUT_MS = 10_000L

@ShowsNativePanel
class FileDialogTest {
    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `lists the open dialog as a file dialog`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val window = withFileDialog(FileDialogRun(sample, cdbHome, OPEN_REQUEST, OPEN_TITLE)) { _, window -> window }

        assertEquals(FileDialogMode.OPEN, window.fileDialog?.mode, "Window: $window")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `marks the file dialog in a dump`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val result =
            withFileDialog(FileDialogRun(sample, cdbHome, OPEN_REQUEST, OPEN_TITLE)) { app, _ ->
                successOf(app.client.send(Command.Dump(WindowSelector.ByTitle(OPEN_TITLE))))
            }

        val trees = (result as? CommandResult.TreeResult)?.windows.orEmpty()
        assertEquals(listOf(true), trees.map { tree -> tree.isFileDialog }, "Result: $result")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `hands the chosen file to the app`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val file = Files.createFile(cdbHome.resolve(FIRST_FILE_NAME))

        val (result, answer) =
            withFileDialog(FileDialogRun(sample, cdbHome, OPEN_REQUEST, OPEN_TITLE)) { app, _ ->
                val result = app.client.send(Command.DialogChoose(window = null, listOf(file.toString())))
                result to app.awaitOutputLine(ANSWER_LINE_START)
            }

        val expected = "$ANSWER_LINE_START directory=${directoryOf(file)} file=$FIRST_FILE_NAME files=$file"
        assertEquals(expected, answer, "Choose answered $result")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `hands every chosen file to the app through getFiles`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val files = listOf(FIRST_FILE_NAME, SECOND_FILE_NAME).map { name -> Files.createFile(cdbHome.resolve(name)) }

        val (result, answer) =
            withFileDialog(FileDialogRun(sample, cdbHome, OPEN_MANY_REQUEST, OPEN_MANY_TITLE)) { app, _ ->
                val result = app.client.send(Command.DialogChoose(window = null, files.map(Path::toString)))
                result to app.awaitOutputLine(ANSWER_LINE_START)
            }

        assertEquals(true, (successOf(result) as? CommandResult.FileDialogChosen)?.areFilesSet, "Result: $result")
        assertTrue(answer.orEmpty().endsWith(" files=${files.joinToString(",")}"), "Answer: $answer")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `hands a cancel to the app`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val (result, answer) =
            withFileDialog(FileDialogRun(sample, cdbHome, OPEN_REQUEST, OPEN_TITLE)) { app, _ ->
                val result = app.client.send(Command.DialogCancel(window = null))
                result to app.awaitOutputLine(ANSWER_LINE_START)
            }

        assertEquals(CANCELLED_ANSWER, answer, "Cancel answered $result")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `keeps typing into the app after answering`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val file = Files.createFile(cdbHome.resolve(FIRST_FILE_NAME))

        val typing =
            withFileDialog(FileDialogRun(sample, cdbHome, OPEN_REQUEST, OPEN_TITLE)) { app, _ ->
                val chosen = app.client.send(Command.DialogChoose(window = null, listOf(file.toString())))
                app.awaitOutputLine(ANSWER_LINE_START)
                val typed = app.client.send(typeInto(TYPED_TEXT, byText(SEARCH_FIELD_NAME)))
                TypingAfterAnswer(chosen, typed, awaitFieldValue(app, SEARCH_FIELD_NAME, TYPED_TEXT))
            }

        assertEquals(TYPED_TEXT, typing.value, "Choose answered ${typing.chosen}; type answered ${typing.typed}")
    }

    private data class FileDialogRun(
        val sample: SampleAppBuild,
        val cdbHome: Path,
        val request: String,
        val title: String,
    )

    private data class TypingAfterAnswer(
        val chosen: ClientResult,
        val typed: ClientResult,
        val value: String?,
    )

    private fun <T> withFileDialog(
        run: FileDialogRun,
        action: (SampleAppProcess, WindowInfo) -> T,
    ): T {
        val options = SampleAppOptions(systemProperties = mapOf(FILE_DIALOG_PROPERTY to run.request))
        return SampleAppProcess.start(run.sample, run.cdbHome, options).use { app ->
            app.awaitReady()
            action(app, awaitFileDialog(app, run.title))
        }
    }

    private fun awaitFileDialog(
        app: SampleAppProcess,
        title: String,
    ): WindowInfo {
        val dialog =
            awaitValue(FILE_DIALOG_TIMEOUT_MS) {
                listWindows(app).firstOrNull { window -> window.title == title && window.fileDialog != null }
            }
        return dialog
            ?: fail("No file dialog \"$title\" listed within $FILE_DIALOG_TIMEOUT_MS ms; windows: ${listWindows(app)}")
    }

    private fun listWindows(app: SampleAppProcess): List<WindowInfo> =
        (successOf(app.client.send(Command.ListWindows)) as? CommandResult.WindowList)?.windows.orEmpty()

    private fun directoryOf(file: Path): String = file.parent.toString() + File.separator
}
