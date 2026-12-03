@file:OptIn(InternalCdbApi::class)

package com.mitsinsar.cdb.integration

import com.mitsinsar.cdb.client.InternalCdbApi
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.TextMatch
import com.mitsinsar.cdb.protocol.request.WaitCondition
import com.mitsinsar.cdb.protocol.request.WindowSelector
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response
import com.mitsinsar.cdb.protocol.response.WaitOutcome

const val WAIT_TIMEOUT_MS = 5_000L
private const val WAIT_POLL_MS = 100L
private const val WAIT_QUIET_FOR_MS = 300L

data class WaitOptions(
    val window: WindowSelector? = null,
    val timeoutMs: Long = WAIT_TIMEOUT_MS,
)

fun waitFor(
    condition: WaitCondition,
    options: WaitOptions = WaitOptions(),
): Command.Wait = Command.Wait(condition, options.window, options.timeoutMs, WAIT_POLL_MS, WAIT_QUIET_FOR_MS)

fun byText(text: String): TapTarget = TapTarget.ByText(text, TextMatch.EXACT, index = null)

fun tapText(
    text: String,
    window: WindowSelector? = null,
): Command.Tap = Command.Tap(byText(text), window)

fun waitedOf(result: ClientResult): WaitOutcome? {
    val outcome = (result as? ClientResult.Answered)?.outcome as? Response.Outcome.Success
    return (outcome?.result as? CommandResult.Waited)?.outcome
}

fun errorOf(result: ClientResult): AgentError? {
    val outcome = (result as? ClientResult.Answered)?.outcome as? Response.Outcome.Failure
    return outcome?.error
}
