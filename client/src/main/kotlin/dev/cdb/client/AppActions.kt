@file:JvmName("CdbAppActions")

package dev.cdb.client

import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.KeyPress
import dev.cdb.protocol.request.TapTarget
import dev.cdb.protocol.request.WindowSelector
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.tree.UiNode

/** Taps the element whose text is exactly [text]. Refused with `NotFound`, or `Ambiguous` when several match. */
fun CdbApp.tap(text: String): UiNode? = tap(Select.text(text))

/** Taps the element matching [target]. Refused with `NotFound`, or `Ambiguous` when several match. */
@JvmOverloads
fun CdbApp.tap(
    target: TapTarget,
    window: WindowSelector? = null,
): UiNode? = sendExpecting<CommandResult.Tapped>(Command.Tap(target, window)).node

/** Types [text] into [into], or into the focused element, and returns the characters typed. Refused with `NotFound`. */
@JvmOverloads
fun CdbApp.type(
    text: String,
    into: TapTarget? = null,
    window: WindowSelector? = null,
): Int = sendExpecting<CommandResult.Typed>(Command.Type(text, into, window)).characterCount

/** Clears [field], or the focused element, without typing. Refused with `NotFound`. */
@JvmOverloads
fun CdbApp.clear(
    field: TapTarget? = null,
    window: WindowSelector? = null,
) {
    sendExpecting<CommandResult.Typed>(Command.Type("", field, window, clear = true))
}

/** Presses [keys] in order on the focused element. */
fun CdbApp.key(vararg keys: KeyPress) {
    sendExpecting<CommandResult.Pressed>(Command.Key(keys.toList(), target = null, window = null))
}

/** Asks the app's windows to close and returns how many were asked. It does not wait for the app to exit. */
fun CdbApp.quit(): Int = sendExpecting<CommandResult.QuitRequested>(Command.Quit).closedWindows
