@file:JvmName("CdbAppReading")

package com.mitsinsar.cdb.client

import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.ElementCheck
import com.mitsinsar.cdb.protocol.request.StateSelection
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.WindowSelector
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.AppState
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.MissingSubject
import com.mitsinsar.cdb.protocol.response.Response
import com.mitsinsar.cdb.protocol.tree.UiNode
import com.mitsinsar.cdb.protocol.tree.WindowTree
import com.mitsinsar.cdb.protocol.window.WindowInfo
import java.util.Base64

/**
 * Returns the UI tree of [window], or of every window.
 * @throws CdbException.Refused with `NotFound` when [window] matches none.
 * @throws CdbException.Unreachable when the agent cannot be reached or does not answer in time.
 * @throws CdbException.UnexpectedResult when the agent answers with another kind of result.
 */
@JvmOverloads
fun CdbApp.dump(window: WindowSelector? = null): List<WindowTree> =
    sendExpecting<CommandResult.TreeResult>(Command.Dump(window)).windows

/**
 * Returns the elements matching [target], or an empty list when none does.
 * @throws CdbException.Refused with `NotFound` when [window] matches none.
 * @throws CdbException.Unreachable when the agent cannot be reached or does not answer in time.
 * @throws CdbException.UnexpectedResult when the agent answers with another kind of result.
 */
@JvmOverloads
fun CdbApp.find(
    target: TapTarget,
    window: WindowSelector? = null,
): List<UiNode> {
    val command = Command.Find(target, window)
    val answer = answerTo(command)
    if (isNoElementMatching(answer)) return emptyList()
    return expectedResultOf<CommandResult.Matches>(command, answer).nodes
}

private fun isNoElementMatching(answer: ClientResult): Boolean {
    val failure = (answer as? ClientResult.Answered)?.outcome as? Response.Outcome.Failure ?: return false
    val error = failure.error as? AgentError.NotFound ?: return false
    return error.subject == MissingSubject.ELEMENT
}

/**
 * Returns the element matching [target].
 * @throws CdbException.Refused with `NotFound`, `Ambiguous`, or `CheckFailed` on [check].
 * @throws CdbException.Unreachable when the agent cannot be reached or does not answer in time.
 * @throws CdbException.UnexpectedResult when the agent answers with another kind of result.
 */
@JvmOverloads
fun CdbApp.assertElement(
    target: TapTarget,
    check: ElementCheck = ElementCheck.Exists,
    window: WindowSelector? = null,
): UiNode? = sendExpecting<CommandResult.Asserted>(Command.Assert(target, check, window)).node

/**
 * Returns a PNG of [window], or of the app's only window.
 * @throws CdbException.Refused with `NotFound` or `Ambiguous`.
 * @throws CdbException.Unreachable when the agent cannot be reached or does not answer in time.
 * @throws CdbException.UnexpectedResult when the agent answers with another kind of result.
 */
@JvmOverloads
fun CdbApp.screenshot(window: WindowSelector? = null): ByteArray {
    val screenshot = sendExpecting<CommandResult.ScreenshotResult>(Command.Screenshot(window))
    return Base64.getDecoder().decode(screenshot.pngBase64)
}

/**
 * Returns the app's open windows.
 * @throws CdbException.Refused when the agent refuses to list them.
 * @throws CdbException.Unreachable when the agent cannot be reached or does not answer in time.
 * @throws CdbException.UnexpectedResult when the agent answers with another kind of result.
 */
fun CdbApp.windows(): List<WindowInfo> = sendExpecting<CommandResult.WindowList>(Command.ListWindows).windows

/**
 * Returns every state the app registers with cdb-hooks, in registration order. A state whose reader failed is an
 * [AppState.Failed]; an app without cdb-hooks answers an empty list.
 * @throws CdbException.Refused with `Timeout` when the app's UI thread does not answer, `Internal` when the agent
 *   cannot read cdb-hooks, or `BadRequest` when the agent is older than this library.
 * @throws CdbException.Unreachable when the agent cannot be reached or does not answer in time.
 * @throws CdbException.UnexpectedResult when the agent answers with another kind of result.
 */
fun CdbApp.readStates(): List<AppState> =
    sendExpecting<CommandResult.States>(Command.ReadState(StateSelection.All)).states

/**
 * Returns the state the app registers as [name], or an [AppState.Failed] when its reader failed.
 * @throws CdbException.Refused with `NotFound` when no state has that name, `Timeout` when the app's UI thread does
 *   not answer, `Internal` when the agent cannot read cdb-hooks, or `BadRequest` when the agent is older than this
 *   library.
 * @throws CdbException.Unreachable when the agent cannot be reached or does not answer in time.
 * @throws CdbException.UnexpectedResult when the agent answers with another kind of result, or not with one state.
 */
fun CdbApp.readState(name: String): AppState {
    val command = Command.ReadState(StateSelection.Named(name))
    val result = sendExpecting<CommandResult.States>(command)
    return result.states.singleOrNull() ?: throw unexpectedResult(portFile, command, result)
}

/**
 * Returns the routes the app registers with cdb-hooks and whether it handles links.
 * @throws CdbException.Refused with `Timeout` when the app's UI thread does not answer, `Internal` when the agent
 *   cannot read cdb-hooks, or `BadRequest` when the agent is older than this library.
 * @throws CdbException.Unreachable when the agent cannot be reached or does not answer in time.
 * @throws CdbException.UnexpectedResult when the agent answers with another kind of result.
 */
fun CdbApp.routes(): CommandResult.Routes = sendExpecting<CommandResult.Routes>(Command.ListRoutes)
