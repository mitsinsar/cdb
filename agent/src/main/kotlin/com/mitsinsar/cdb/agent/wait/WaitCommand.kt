package com.mitsinsar.cdb.agent.wait

import com.mitsinsar.cdb.agent.agentErrorOf
import com.mitsinsar.cdb.agent.server.ClientLink
import com.mitsinsar.cdb.agent.server.CommandHandler
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.Response.Outcome

internal const val WAIT_CANCELLED_MESSAGE = "The client disconnected before the wait ended"

internal class WaitCommand(
    private val slots: WaitSlots,
    private val loop: WaitLoop,
    private val checkers: WaitCheckerFactory,
) : CommandHandler {
    override fun handle(
        command: Command,
        client: ClientLink,
    ): Outcome {
        val wait = command as Command.Wait
        return when (val read = readWaitRequest(wait)) {
            is WaitRequestRead.Invalid -> Outcome.Failure(AgentError.BadRequest(read.message))
            is WaitRequestRead.Valid -> slots.runInSlot { runWait(read.request, checkers.create(wait), client) }
        }
    }

    private fun runWait(
        request: WaitRequest,
        checker: WaitChecker,
        client: ClientLink,
    ): Outcome =
        when (val result = loop.run(request, { checkSafely(checker) }, client::hasDisconnected)) {
            is WaitResult.Answered -> result.outcome
            WaitResult.Cancelled -> Outcome.Failure(AgentError.Timeout(WAIT_CANCELLED_MESSAGE))
        }

    private fun checkSafely(checker: WaitChecker): WaitCheck =
        runCatching { checker.check() }.getOrElse { error -> WaitCheck.Failed(agentErrorOf(error)) }
}
