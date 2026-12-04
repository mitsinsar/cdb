package com.mitsinsar.cdb.cli.window

import com.mitsinsar.cdb.cli.AppAnswer
import com.mitsinsar.cdb.cli.CommandFailure
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.dialog.FileDialogNames
import com.mitsinsar.cdb.cli.text.positionText
import com.mitsinsar.cdb.cli.text.sizeText
import com.mitsinsar.cdb.cli.unexpectedResult
import com.mitsinsar.cdb.protocol.discovery.PortFile
import com.mitsinsar.cdb.protocol.request.WindowChange
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.WindowResult
import com.mitsinsar.cdb.protocol.window.WindowInfo

internal sealed interface WindowChangeOutcome {
    data class Changed(
        val app: PortFile,
        val window: WindowInfo,
        val text: String,
    ) : WindowChangeOutcome

    data class NotAsAsked(
        val app: PortFile,
        val window: WindowInfo,
        val message: String,
    ) : WindowChangeOutcome

    data class Failed(
        val failure: CommandFailure,
    ) : WindowChangeOutcome
}

internal fun windowChangeOutcomeOf(
    answer: AppAnswer<WindowResult>,
    change: WindowChange,
    dialogNames: FileDialogNames,
): WindowChangeOutcome =
    when (val result = answer.result) {
        is CommandResult.WindowChanged -> {
            checkedOutcome(answer.app, change, result.window)
        }

        is CommandResult.WindowRefused -> {
            WindowChangeOutcome.Failed(
                refusedFailure(result, change, RefusedApp(answer.app, dialogNames)),
            )
        }

        else -> {
            WindowChangeOutcome.Failed(unexpectedResult(answer.app))
        }
    }

private fun checkedOutcome(
    app: PortFile,
    change: WindowChange,
    window: WindowInfo,
): WindowChangeOutcome =
    when (val check = checkWindowChange(change, window, app)) {
        ChangeCheck.Done -> WindowChangeOutcome.Changed(app, window, changedText(change, window, app))
        is ChangeCheck.NotAsAsked -> WindowChangeOutcome.NotAsAsked(app, window, check.message)
    }

private fun changedText(
    change: WindowChange,
    window: WindowInfo,
    app: PortFile,
): String {
    val subject = windowSubject(window, app)
    return when (change) {
        is WindowChange.Move -> WindowChangeText.moved(subject, positionText(window.bounds))
        is WindowChange.Resize -> WindowChangeText.resized(subject, sizeText(window.bounds))
        WindowChange.Minimise -> WindowChangeText.minimised(subject)
        WindowChange.Restore -> WindowChangeText.restored(subject)
        WindowChange.Focus -> WindowChangeText.focused(subject)
        is WindowChange.Close -> WindowCloseText.closed(subject)
    }
}

internal fun refusedFailure(
    refused: CommandResult.WindowRefused,
    change: WindowChange,
    refusedApp: RefusedApp,
): CommandFailure = CommandFailure(ExitCode.BAD_USAGE, WindowRefusalText.refusal(refused, change, refusedApp))
