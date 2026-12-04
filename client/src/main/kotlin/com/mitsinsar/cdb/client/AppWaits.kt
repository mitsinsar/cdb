@file:JvmName("CdbAppWaits")

package com.mitsinsar.cdb.client

import com.mitsinsar.cdb.client.wait.DEFAULT_WAIT_QUIET_FOR_MS
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.DEFAULT_WAIT_POLL_MS
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.WaitCondition
import com.mitsinsar.cdb.protocol.request.WindowSelector
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.WaitOutcome
import com.mitsinsar.cdb.protocol.tree.UiNode
import java.time.Duration

/**
 * Returns the element once one matches [target].
 * @throws CdbException.Refused with `Timeout` when none does within [timeout].
 * @throws CdbException.Unreachable when the agent cannot be reached or does not answer in time.
 * @throws CdbException.UnexpectedResult when the agent answers with another kind of result.
 */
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

/**
 * Returns once nothing matches [target].
 * @throws CdbException.Refused with `Timeout` when something still does after [timeout].
 * @throws CdbException.Unreachable when the agent cannot be reached or does not answer in time.
 * @throws CdbException.UnexpectedResult when the agent answers with another kind of result.
 */
@JvmOverloads
fun CdbApp.waitUntilGone(
    target: TapTarget,
    timeout: Duration = CdbApp.DEFAULT_WAIT_TIMEOUT,
    window: WindowSelector? = null,
) {
    sendExpecting<CommandResult.Waited>(waitCommand(WaitCondition.Gone(target), timeout, window))
}

/**
 * Returns once the app's UI stops changing.
 * @throws CdbException.Refused with `Timeout` when it still changes after [timeout].
 * @throws CdbException.Unreachable when the agent cannot be reached or does not answer in time.
 * @throws CdbException.UnexpectedResult when the agent answers with another kind of result.
 */
@JvmOverloads
fun CdbApp.waitUntilIdle(timeout: Duration = CdbApp.DEFAULT_WAIT_TIMEOUT) {
    sendExpecting<CommandResult.Waited>(waitCommand(WaitCondition.Idle, timeout, window = null))
}

private fun waitCommand(
    condition: WaitCondition,
    timeout: Duration,
    window: WindowSelector?,
): Command.Wait = Command.Wait(condition, window, timeout.toMillis(), DEFAULT_WAIT_POLL_MS, DEFAULT_WAIT_QUIET_FOR_MS)
