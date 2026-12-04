@file:JvmName("CdbAppFileDialogs")

package com.mitsinsar.cdb.client

import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.WindowSelector
import com.mitsinsar.cdb.protocol.response.CommandResult
import java.nio.file.Path

/**
 * Answers the open native file dialog by choosing [paths], sent as absolute normalized paths.
 * On macOS the native panel stays on screen until the app quits; the library can keep driving the app.
 * @throws CdbException.Refused with `NotFound` when no file dialog is open, `Ambiguous` when several are open and no
 *   [window] is named, or `BadRequest` when a path is refused or the named window is not a file dialog.
 * @throws CdbException.Unreachable when the agent cannot be reached or does not answer in time.
 * @throws CdbException.UnexpectedResult when the agent answers with another kind of result.
 */
@JvmOverloads
fun CdbApp.chooseFile(
    paths: List<Path>,
    window: WindowSelector? = null,
): CommandResult.FileDialogChosen {
    val absolutePaths = paths.map { path -> path.toAbsolutePath().normalize().toString() }
    return sendExpecting<CommandResult.FileDialogChosen>(Command.DialogChoose(window, absolutePaths))
}

/**
 * Answers the open native file dialog by choosing [paths], sent as absolute normalized paths.
 * On macOS the native panel stays on screen until the app quits; the library can keep driving the app.
 * @throws CdbException.Refused with `NotFound` when no file dialog is open, `Ambiguous` when several are open, or
 *   `BadRequest` when a path is refused.
 * @throws CdbException.Unreachable when the agent cannot be reached or does not answer in time.
 * @throws CdbException.UnexpectedResult when the agent answers with another kind of result.
 */
fun CdbApp.chooseFile(vararg paths: Path): CommandResult.FileDialogChosen = chooseFile(paths.toList())

/**
 * Cancels the open native file dialog.
 * On macOS the native panel stays on screen until the app quits; the library can keep driving the app.
 * @throws CdbException.Refused with `NotFound` when no file dialog is open, `Ambiguous` when several are open and no
 *   [window] is named, or `BadRequest` when the named window is not a file dialog.
 * @throws CdbException.Unreachable when the agent cannot be reached or does not answer in time.
 * @throws CdbException.UnexpectedResult when the agent answers with another kind of result.
 */
@JvmOverloads
fun CdbApp.cancelFileDialog(window: WindowSelector? = null): CommandResult.FileDialogCancelled =
    sendExpecting<CommandResult.FileDialogCancelled>(Command.DialogCancel(window))
