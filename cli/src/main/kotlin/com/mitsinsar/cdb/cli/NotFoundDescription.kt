package com.mitsinsar.cdb.cli

import com.mitsinsar.cdb.cli.dialog.FileDialogText
import com.mitsinsar.cdb.protocol.discovery.PortFile
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.WindowSelector
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.MissingSubject
import com.mitsinsar.cdb.protocol.response.NotFoundReason

internal fun describeNotFound(
    refusal: NotFoundRefusal,
    flagNames: FlagNames,
): String {
    val (app, command, error) = refusal
    if (error.reason == NotFoundReason.END_OF_SCROLL && command is Command.ScrollUntil) {
        val miss = ScrollMiss(command.target, command.container, error.steps)
        return ScrollMissText.endOfScroll(miss, labelOf(app), error.closest)
    }
    return describeMissing(refusal, flagNames)
}

private fun describeMissing(
    refusal: NotFoundRefusal,
    flagNames: FlagNames,
): String =
    when (refusal.error.subject) {
        MissingSubject.WINDOW -> {
            describeMissingWindow(refusal.app, refusal.command.windowSelector(), refusal.error.closest)
        }

        MissingSubject.FILE_DIALOG -> {
            FileDialogText.noFileDialog(labelOf(refusal.app), refusal.error.closest)
        }

        MissingSubject.ELEMENT -> {
            describeMissingElement(refusal, flagNames)
        }

        MissingSubject.STATE -> {
            describeMissingState(refusal)
        }

        MissingSubject.ROUTE -> {
            describeMissingRoute(refusal)
        }

        MissingSubject.LINK_HANDLER -> {
            describeMissingLinkHandler(refusal)
        }
    }

private fun describeMissingElement(
    refusal: NotFoundRefusal,
    flagNames: FlagNames,
): String = withFileDialogHint(describeMissedTarget(refusal, flagNames), refusal.error, flagNames)

private fun withFileDialogHint(
    miss: String,
    error: AgentError.NotFound,
    flagNames: FlagNames,
): String {
    if (error.reason != NotFoundReason.IN_FILE_DIALOG) return miss
    return "$miss\n${flagNames.fileDialog.untitledHint()}"
}

private fun describeMissedTarget(
    refusal: NotFoundRefusal,
    flagNames: FlagNames,
): String {
    val (app, command, error) = refusal
    val closest = error.closest
    if (command is Command.Drag) return describeMissedDrag(command, refusal, flagNames)
    if (command.sendsToFocusedElement()) return FocusMissText.noFocusedElement(labelOf(app))
    return when (val target = command.elementTarget()) {
        is TapTarget.ByText -> MissText.noElementWithText(target, labelOf(app), closest)
        is TapTarget.ByTag -> MissText.noElementTagged(target.tag, labelOf(app), closest)
        is TapTarget.ByMark -> MissText.markMoved(MarkMiss(target, labelOf(app), closest), flagNames.retakeMarks)
        is TapTarget.ByRole, is TapTarget.At, null -> MissText.noElementMatches(labelOf(app), closest)
    }
}

private fun Command.sendsToFocusedElement(): Boolean {
    val takesKeys = this is Command.Key || this is Command.Type || this is Command.Paste
    return takesKeys && elementTarget() == null
}

private fun describeMissedDrag(
    drag: Command.Drag,
    refusal: NotFoundRefusal,
    flagNames: FlagNames,
): String {
    val miss = DragMarkMiss(drag, labelOf(refusal.app), refusal.error.closest)
    val numberedEndCount = listOf(drag.from, drag.to).count { end -> end is TapTarget.ByMark }
    return when (numberedEndCount) {
        0 -> MissText.noElementAtDragEnds(drag, miss.appLabel, miss.closest)
        1 -> DragMarkMissText.oneEndMissing(miss, flagNames.retakeMarks)
        else -> DragMarkMissText.bothEndsMoved(miss, flagNames.retakeMarks)
    }
}

private fun describeMissingWindow(
    app: PortFile,
    window: WindowSelector?,
    closest: List<String>,
): String =
    when (window) {
        is WindowSelector.ByTitle -> MissText.noWindowTitled(window.title, labelOf(app), closest)
        is WindowSelector.ByIndex -> MissText.noWindowAtIndex(window.index, labelOf(app), closest)
        null -> MissText.noWindowShowing(labelOf(app))
    }
