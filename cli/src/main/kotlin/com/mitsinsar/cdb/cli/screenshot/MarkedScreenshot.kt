package com.mitsinsar.cdb.cli.screenshot

import com.mitsinsar.cdb.cli.CliText
import com.mitsinsar.cdb.cli.CommandFailure
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.marks.MARKS_MAX
import com.mitsinsar.cdb.cli.marks.MarkChoice
import com.mitsinsar.cdb.cli.marks.MarkStore
import com.mitsinsar.cdb.cli.marks.MarkText
import com.mitsinsar.cdb.cli.marks.chooseMarks
import com.mitsinsar.cdb.cli.screenshot.annotate.MarkDrawing
import com.mitsinsar.cdb.cli.screenshot.annotate.drawMarks
import com.mitsinsar.cdb.protocol.discovery.PortFile
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.tree.WindowTree
import java.io.IOException

internal fun markScreenshot(
    app: PortFile,
    result: CommandResult.ScreenshotResult,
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
    val partialNote = MarkText.PARTIAL_TREE.takeUnless { result.isTreeComplete }
    return MarkedShot.Drawn(
        drawn,
        NumberedWindow(tree.index, choice),
        notesOf(app.name, tree, choice) + listOfNotNull(partialNote),
    )
}

internal fun saveMarks(
    app: PortFile,
    numbered: NumberedWindow,
    store: MarkStore,
): String? =
    try {
        store.save(app, numbered.choice.toMarkSet(numbered.index))
        null
    } catch (error: IOException) {
        forgetAfterFailedSave(app, store, reasonOf(error))
    }

private fun forgetAfterFailedSave(
    app: PortFile,
    store: MarkStore,
    saveReason: String,
): String {
    val appLabel = CliText.appLabel(app.name, app.pid)
    return try {
        store.forget(app)
        MarkText.unsaved(appLabel, saveReason)
    } catch (error: IOException) {
        MarkText.unsavedAndStale(appLabel, saveReason, reasonOf(error))
    }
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

private fun noFont(reason: String): CommandFailure = CommandFailure(ExitCode.BAD_USAGE, MarkText.noFont(reason))
