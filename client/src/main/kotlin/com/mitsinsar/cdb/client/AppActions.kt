@file:JvmName("CdbAppActions")

package com.mitsinsar.cdb.client

import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.DEFAULT_TARGET_WAIT_MS
import com.mitsinsar.cdb.protocol.request.KeyPress
import com.mitsinsar.cdb.protocol.request.OpenTarget
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.WindowSelector
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.tree.UiNode
import java.net.URI

/**
 * Taps the element whose text is exactly [text] and returns it.
 * Waits up to [targetWaitMs] for an element that is not there yet (0 fails at once). An older agent ignores the wait.
 * @throws CdbException.Refused with `NotFound` once the wait is over, or `Ambiguous` when several match.
 * @throws CdbException.Unreachable when the agent cannot be reached or does not answer in time.
 * @throws CdbException.UnexpectedResult when the agent answers with another kind of result.
 */
@JvmOverloads
fun CdbApp.tap(
    text: String,
    targetWaitMs: Long = DEFAULT_TARGET_WAIT_MS,
): UiNode? = tap(Select.text(text), targetWaitMs = targetWaitMs)

/**
 * Taps the element matching [target] and returns it, or null when [target] is a point in the window.
 * Waits up to [targetWaitMs] for an element that is not there yet (0 fails at once). An older agent ignores the wait.
 * @throws CdbException.Refused with `NotFound` once the wait is over, or `Ambiguous` when several match.
 * @throws CdbException.Unreachable when the agent cannot be reached or does not answer in time.
 * @throws CdbException.UnexpectedResult when the agent answers with another kind of result.
 */
@JvmOverloads
fun CdbApp.tap(
    target: TapTarget,
    window: WindowSelector? = null,
    targetWaitMs: Long = DEFAULT_TARGET_WAIT_MS,
): UiNode? = sendExpecting<CommandResult.Tapped>(Command.Tap(target, window, targetWaitMs)).node

/**
 * Scrolls the nearest scroll pane around the element matching [target] until the element is fully inside it, and
 * returns the element with the wheel steps taken (0 when it was already in view). The other actions do this by
 * themselves for a scrolled-out element; use this to bring it into view without acting on it.
 * Waits up to 2 seconds for an element that is not there yet. An element that is not in the tree at all, as in a lazy
 * list far from the viewport, cannot be reached this way.
 * @throws CdbException.Refused with `NotFound` when no element matches or it stays scrolled out after 50 steps (its
 *   `reason` is `STILL_SCROLLED_OUT`), `Ambiguous` when several match, or `BadRequest` when the agent is older than
 *   this library.
 * @throws CdbException.Unreachable when the agent cannot be reached or does not answer in time.
 * @throws CdbException.UnexpectedResult when the agent answers with another kind of result.
 */
@JvmOverloads
fun CdbApp.scrollTo(
    target: TapTarget,
    window: WindowSelector? = null,
): CommandResult.ScrolledTo = sendExpecting<CommandResult.ScrolledTo>(Command.ScrollTo(target, window))

/**
 * Types [text] into [into], or into the focused element, and returns the characters typed.
 * Waits up to 2 seconds for [into] when it is not there yet. An older agent ignores the wait.
 * @throws CdbException.Refused with `NotFound` once the wait is over.
 * @throws CdbException.Unreachable when the agent cannot be reached or does not answer in time.
 * @throws CdbException.UnexpectedResult when the agent answers with another kind of result.
 */
@JvmOverloads
fun CdbApp.type(
    text: String,
    into: TapTarget? = null,
    window: WindowSelector? = null,
): Int {
    val type = Command.Type(text, into, window, targetWaitMs = DEFAULT_TARGET_WAIT_MS)
    return sendExpecting<CommandResult.Typed>(type).characterCount
}

/**
 * Clears [field], or the focused element, without typing.
 * Waits up to [targetWaitMs] for an element that is not there yet (0 fails at once). An older agent ignores the wait.
 * @throws CdbException.Refused with `NotFound` once the wait is over.
 * @throws CdbException.Unreachable when the agent cannot be reached or does not answer in time.
 * @throws CdbException.UnexpectedResult when the agent answers with another kind of result.
 */
@JvmOverloads
fun CdbApp.clear(
    field: TapTarget? = null,
    window: WindowSelector? = null,
    targetWaitMs: Long = DEFAULT_TARGET_WAIT_MS,
) {
    sendExpecting<CommandResult.Typed>(Command.Type("", field, window, clear = true, targetWaitMs = targetWaitMs))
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
