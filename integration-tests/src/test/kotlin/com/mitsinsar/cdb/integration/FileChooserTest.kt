@file:OptIn(InternalCdbApi::class)

package com.mitsinsar.cdb.integration

import com.mitsinsar.cdb.client.InternalCdbApi
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.TextMatch
import com.mitsinsar.cdb.protocol.request.WaitCondition
import com.mitsinsar.cdb.protocol.request.WindowSelector
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.WaitOutcome
import com.mitsinsar.cdb.protocol.tree.NodeState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.nio.file.Files
import java.nio.file.Path

private const val FILE_CHOOSER_PROPERTY = "cdb.sample.fileChooser"
private const val FILE_CHOOSER_FOLDER_PROPERTY = "cdb.sample.fileChooserFolder"
private const val FILE_CHOOSER_SAVE_PROPERTY = "cdb.sample.fileChooserSave"
private const val SAVE_BUTTON = "Save"
private const val TYPED_FILE_NAME = "typed.txt"
private const val ANSWER_LINE_START = "cdb-sample: file chooser answered"
private const val OPEN_BUTTON = "Open"
private const val CANCEL_BUTTON = "Cancel"
private const val CHOOSER_FOLDER_NAME = "chooser"
private const val CHOSEN_FILE_NAME = "chosen.txt"
private const val TEXT_ROLE = "text"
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
            withFileChooser(ChooserLaunch(sample, cdbHome)) { app ->
                awaitElement(app, CHOSEN_FILE_NAME)
                assertTapped(app.client.send(tapText(CHOSEN_FILE_NAME, fileChooser)))
                assertTapped(app.client.send(tapText(OPEN_BUTTON, fileChooser)))
                app.awaitOutputLine(ANSWER_LINE_START)
            }

        assertAnsweredFile(chosenFile, answer)
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `cancels a swing file chooser with tap`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        chooserFolderIn(cdbHome)

        val answer =
            withFileChooser(ChooserLaunch(sample, cdbHome)) { app ->
                awaitElement(app, CANCEL_BUTTON)
                assertTapped(app.client.send(tapText(CANCEL_BUTTON, fileChooser)))
                app.awaitOutputLine(ANSWER_LINE_START)
            }

        assertEquals("$ANSWER_LINE_START cancelled", answer)
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `saves under a name typed into a swing file chooser`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val folder = chooserFolderIn(cdbHome)

        val answer =
            withFileChooser(ChooserLaunch(sample, cdbHome, isSaveDialog = true)) { app ->
                awaitElement(app, SAVE_BUTTON)
                val typed = app.client.send(Command.Type(TYPED_FILE_NAME, nameField(app), fileChooser, clear = true))
                assertTrue(successOf(typed) is CommandResult.Typed, "Type answered $typed")
                assertTapped(app.client.send(tapText(SAVE_BUTTON, fileChooser)))
                app.awaitOutputLine(ANSWER_LINE_START)
            }

        assertAnsweredFile(folder.resolve(TYPED_FILE_NAME), answer)
    }

    private fun nameField(app: SampleAppProcess): TapTarget {
        val chooser = successOf(app.client.send(Command.Dump(window = fileChooser))) as? CommandResult.TreeResult
        val chooserNodes = chooser?.windows.orEmpty().flatMap { window -> flattenNodes(window.root) }
        val field = chooserNodes.first { node -> node.role == TEXT_ROLE && NodeState.SHOWING in node.states }
        val sameName = chooserNodes.filter { node -> node.name == field.name }
        return TapTarget.ByText(field.name.orEmpty(), TextMatch.EXACT, index = sameName.indexOf(field))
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

    // Windows may name the temporary folder by its short name (RUNNER~1) on one side and its long name on the other.
    private fun assertAnsweredFile(
        expected: Path,
        answer: String?,
    ) {
        val answered = Path.of(answer.orEmpty().removePrefix("$ANSWER_LINE_START "))
        assertEquals(
            expected.parent.toRealPath().resolve(expected.fileName),
            answered.parent.toRealPath().resolve(answered.fileName),
        )
    }

    private fun chooserFolderIn(cdbHome: Path): Path = Files.createDirectories(cdbHome.resolve(CHOOSER_FOLDER_NAME))

    private fun <T> withFileChooser(
        launch: ChooserLaunch,
        action: (SampleAppProcess) -> T,
    ): T {
        val options = SampleAppOptions(systemProperties = chooserPropertiesOf(launch))
        return SampleAppProcess.start(launch.sample, launch.cdbHome, options).use { app ->
            app.awaitReady()
            awaitWindowLines(launch.cdbHome, count = 2)
            action(app)
        }
    }

    private fun chooserPropertiesOf(launch: ChooserLaunch): Map<String, String> =
        mapOf(
            FILE_CHOOSER_PROPERTY to "true",
            FILE_CHOOSER_FOLDER_PROPERTY to launch.cdbHome.resolve(CHOOSER_FOLDER_NAME).toString(),
            FILE_CHOOSER_SAVE_PROPERTY to launch.isSaveDialog.toString(),
        )
}

private data class ChooserLaunch(
    val sample: SampleAppBuild,
    val cdbHome: Path,
    val isSaveDialog: Boolean = false,
)
