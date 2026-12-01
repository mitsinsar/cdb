package dev.cdb.cli.screenshot

import dev.cdb.cli.CliText
import dev.cdb.cli.CommandFailure
import dev.cdb.cli.ExitCode
import dev.cdb.cli.ScreenshotText
import dev.cdb.cli.marks.MARKS_MAX
import dev.cdb.cli.marks.MarkChoice
import dev.cdb.cli.marks.MarkSet
import dev.cdb.cli.marks.MarkStore
import dev.cdb.cli.marks.MarkText
import dev.cdb.cli.marks.chooseMarks
import dev.cdb.cli.screenshot.annotate.MarkDrawing
import dev.cdb.cli.screenshot.annotate.drawMarks
import dev.cdb.protocol.discovery.PortFile
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.tree.WindowTree
import java.io.IOException

internal fun markScreenshot(
    app: PortFile,
    result: CommandResult.ScreenshotResult,
    store: MarkStore,
): MarkedShot {
    val png = decodePng(result.pngBase64) ?: return MarkedShot.Failed(invalidImage(app))
    val image = readPng(png) ?: return MarkedShot.Failed(notPng(app))
    val tree = result.tree ?: return MarkedShot.Failed(missingTree(app))
    val choice = chooseMarks(tree)
    val drawn =
        when (val drawing = drawMarks(image, choice.nodes, result.scale)) {
            is MarkDrawing.NoFont -> return MarkedShot.Failed(noFont(drawing.reason))
            is MarkDrawing.Drawn -> drawing.png
        }
    val saveProblem = saveProblemOf(app, store, choice.toMarkSet(tree.index))
    val partialNote = MarkText.PARTIAL_TREE.takeUnless { result.isTreeComplete }
    return MarkedShot.Drawn(
        drawn,
        NumberedWindow(tree.index, choice),
        notesOf(app.name, tree, choice) + listOfNotNull(partialNote, saveProblem),
    )
}

private fun saveProblemOf(
    app: PortFile,
    store: MarkStore,
    marks: MarkSet,
): String? =
    try {
        store.save(app, marks)
        null
    } catch (error: IOException) {
        MarkText.unsaved(CliText.appLabel(app.name, app.pid), error.message ?: error.javaClass.simpleName)
    }

private fun notesOf(
    appName: String,
    tree: WindowTree,
    choice: MarkChoice,
): List<String> =
    listOfNotNull(
        MarkText.nothingToNumber(tree.index, appName).takeIf { choice.nodes.isEmpty() },
        MarkText.capped(MARKS_MAX, choice.unnumberedCount).takeIf { choice.unnumberedCount > 0 },
    )

private fun notPng(app: PortFile): CommandFailure =
    CommandFailure(ExitCode.AGENT_ERROR, ScreenshotText.notPng(CliText.appLabel(app.name, app.pid)))

private fun missingTree(app: PortFile): CommandFailure =
    CommandFailure(ExitCode.AGENT_ERROR, ScreenshotText.missingTree(CliText.appLabel(app.name, app.pid)))

private fun noFont(reason: String): CommandFailure = CommandFailure(ExitCode.BAD_USAGE, MarkText.noFont(reason))
