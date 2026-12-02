@file:JvmName("CdbAppReading")

package dev.cdb.client

import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.ElementCheck
import dev.cdb.protocol.request.TapTarget
import dev.cdb.protocol.request.WindowSelector
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.tree.UiNode
import dev.cdb.protocol.tree.WindowTree
import dev.cdb.protocol.window.WindowInfo
import java.util.Base64

/** Returns the UI tree of [window], or of every window. Refused with `NotFound` when [window] matches none. */
@JvmOverloads
fun CdbApp.dump(window: WindowSelector? = null): List<WindowTree> =
    sendExpecting<CommandResult.TreeResult>(Command.Dump(window)).windows

/** Returns the elements matching [target], or an empty list when none does. */
@JvmOverloads
fun CdbApp.find(
    target: TapTarget,
    window: WindowSelector? = null,
): List<UiNode> = sendExpecting<CommandResult.Matches>(Command.Find(target, window)).nodes

/** Returns the element matching [target]. Refused with `NotFound`, `Ambiguous`, or `CheckFailed` on [check]. */
@JvmOverloads
fun CdbApp.assertElement(
    target: TapTarget,
    check: ElementCheck = ElementCheck.Exists,
    window: WindowSelector? = null,
): UiNode? = sendExpecting<CommandResult.Asserted>(Command.Assert(target, check, window)).node

/** Returns a PNG of [window], or of the app's only window. Refused with `NotFound` or `Ambiguous`. */
@JvmOverloads
fun CdbApp.screenshot(window: WindowSelector? = null): ByteArray {
    val screenshot = sendExpecting<CommandResult.ScreenshotResult>(Command.Screenshot(window))
    return Base64.getDecoder().decode(screenshot.pngBase64)
}

/** Returns the app's open windows. */
fun CdbApp.windows(): List<WindowInfo> = sendExpecting<CommandResult.WindowList>(Command.ListWindows).windows
