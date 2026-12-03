@file:JvmName("CdbAppActions")

package com.mitsinsar.cdb.client

import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.KeyPress
import com.mitsinsar.cdb.protocol.request.OpenTarget
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.WindowSelector
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.tree.UiNode
import java.net.URI

/**
 * Taps the element whose text is exactly [text] and returns it.
 * @throws CdbException.Refused with `NotFound`, or `Ambiguous` when several match.
 * @throws CdbException.Unreachable when the agent cannot be reached or does not answer in time.
 * @throws CdbException.UnexpectedResult when the agent answers with another kind of result.
 */
fun CdbApp.tap(text: String): UiNode? = tap(Select.text(text))

/**
 * Taps the element matching [target] and returns it, or null when [target] is a point in the window.
 * @throws CdbException.Refused with `NotFound`, or `Ambiguous` when several match.
 * @throws CdbException.Unreachable when the agent cannot be reached or does not answer in time.
 * @throws CdbException.UnexpectedResult when the agent answers with another kind of result.
 */
@JvmOverloads
fun CdbApp.tap(
    target: TapTarget,
    window: WindowSelector? = null,
): UiNode? = sendExpecting<CommandResult.Tapped>(Command.Tap(target, window)).node

/**
 * Types [text] into [into], or into the focused element, and returns the characters typed.
 * @throws CdbException.Refused with `NotFound`.
 * @throws CdbException.Unreachable when the agent cannot be reached or does not answer in time.
 * @throws CdbException.UnexpectedResult when the agent answers with another kind of result.
 */
@JvmOverloads
fun CdbApp.type(
    text: String,
    into: TapTarget? = null,
    window: WindowSelector? = null,
): Int = sendExpecting<CommandResult.Typed>(Command.Type(text, into, window)).characterCount

/**
 * Clears [field], or the focused element, without typing.
 * @throws CdbException.Refused with `NotFound`.
 * @throws CdbException.Unreachable when the agent cannot be reached or does not answer in time.
 * @throws CdbException.UnexpectedResult when the agent answers with another kind of result.
 */
@JvmOverloads
fun CdbApp.clear(
    field: TapTarget? = null,
    window: WindowSelector? = null,
) {
    sendExpecting<CommandResult.Typed>(Command.Type("", field, window, clear = true))
}

/**
 * Presses [keys] in order on the focused element.
 * @throws CdbException.Refused when the agent refuses the keys.
 * @throws CdbException.Unreachable when the agent cannot be reached or does not answer in time.
 * @throws CdbException.UnexpectedResult when the agent answers with another kind of result.
 */
fun CdbApp.key(vararg keys: KeyPress) {
    sendExpecting<CommandResult.Pressed>(Command.Key(keys.toList(), target = null, window = null))
}

/**
 * Asks the app's windows to close and returns how many were asked. It does not wait for the app to exit.
 * @throws CdbException.Refused when the agent refuses to quit.
 * @throws CdbException.Unreachable when the agent cannot be reached or does not answer in time.
 * @throws CdbException.UnexpectedResult when the agent answers with another kind of result.
 */
fun CdbApp.quit(): Int = sendExpecting<CommandResult.QuitRequested>(Command.Quit).closedWindows

/**
 * Opens the route the app registers as [route], with [parameters], and waits for the app to recompose.
 * @throws CdbException.Refused with `NotFound` when no route has that name, `HookFailed` when its handler threw,
 *   `Timeout` when the handler or the app's UI thread is too slow, `Internal` when the agent cannot read cdb-hooks, or
 *   `BadRequest` when the agent is older than this library.
 * @throws CdbException.Unreachable when the agent cannot be reached or does not answer in time.
 * @throws CdbException.UnexpectedResult when the agent answers with another kind of result.
 */
@JvmOverloads
fun CdbApp.open(
    route: String,
    parameters: Map<String, String> = emptyMap(),
) {
    sendExpecting<CommandResult.Opened>(Command.Open(OpenTarget.Route(route, parameters)))
}

/**
 * Gives [link] to the app's link handler and waits for the app to recompose.
 * @throws CdbException.Refused with `NotFound` when the app has no link handler, `HookFailed` when it threw,
 *   `Timeout` when the handler or the app's UI thread is too slow, `Internal` when the agent cannot read cdb-hooks, or
 *   `BadRequest` when the agent is older than this library.
 * @throws CdbException.Unreachable when the agent cannot be reached or does not answer in time.
 * @throws CdbException.UnexpectedResult when the agent answers with another kind of result.
 */
fun CdbApp.openLink(link: URI) {
    sendExpecting<CommandResult.Opened>(Command.Open(OpenTarget.Link(link.toString())))
}
