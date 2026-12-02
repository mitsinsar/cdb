@file:JvmName("CdbAppWaits")

package dev.cdb.client

import dev.cdb.client.wait.DEFAULT_WAIT_POLL_MS
import dev.cdb.client.wait.DEFAULT_WAIT_QUIET_FOR_MS
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.TapTarget
import dev.cdb.protocol.request.WaitCondition
import dev.cdb.protocol.request.WindowSelector
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.WaitOutcome
import dev.cdb.protocol.tree.UiNode
import java.time.Duration

/** Returns the element once one matches [target]. Refused with `Timeout` when none does within [timeout]. */
@JvmOverloads
fun CdbApp.waitFor(
    target: TapTarget,
    timeout: Duration = CdbApp.DEFAULT_WAIT_TIMEOUT,
    window: WindowSelector? = null,
): UiNode {
    val command = waitCommand(WaitCondition.Appears(target), timeout, window)
    val waited = sendExpecting<CommandResult.Waited>(command)
    val found = waited.outcome as? WaitOutcome.Found ?: throw unexpectedResult(portFile, command, waited)
    return found.node
}

/** Returns once nothing matches [target]. Refused with `Timeout` when something still does after [timeout]. */
@JvmOverloads
fun CdbApp.waitUntilGone(
    target: TapTarget,
    timeout: Duration = CdbApp.DEFAULT_WAIT_TIMEOUT,
    window: WindowSelector? = null,
) {
    sendExpecting<CommandResult.Waited>(waitCommand(WaitCondition.Gone(target), timeout, window))
}

/** Returns once the app's UI stops changing. Refused with `Timeout` when it still changes after [timeout]. */
@JvmOverloads
fun CdbApp.waitUntilIdle(timeout: Duration = CdbApp.DEFAULT_WAIT_TIMEOUT) {
    sendExpecting<CommandResult.Waited>(waitCommand(WaitCondition.Idle, timeout, window = null))
}

private fun waitCommand(
    condition: WaitCondition,
    timeout: Duration,
    window: WindowSelector?,
): Command.Wait = Command.Wait(condition, window, timeout.toMillis(), DEFAULT_WAIT_POLL_MS, DEFAULT_WAIT_QUIET_FOR_MS)
