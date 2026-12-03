package com.mitsinsar.cdb.agent.check

import com.mitsinsar.cdb.agent.edt.toOutcome
import com.mitsinsar.cdb.agent.server.ClientLink
import com.mitsinsar.cdb.agent.server.CommandHandler
import com.mitsinsar.cdb.agent.tree.EdtTreeReader
import com.mitsinsar.cdb.agent.tree.WindowRead
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response.Outcome

internal class AssertCommand(
    private val edtTreeReader: EdtTreeReader,
) : CommandHandler {
    override fun handle(
        command: Command,
        client: ClientLink,
    ): Outcome {
        val assertion = command as Command.Assert
        return edtTreeReader
            .read(assertion.window)
            .toOutcome(edtTreeReader.timeoutMessage) { windowRead -> answer(windowRead, assertion) }
    }

    private fun answer(
        windowRead: WindowRead,
        assertion: Command.Assert,
    ): Outcome =
        when (windowRead) {
            is WindowRead.Windows -> answerIn(windowRead, assertion)
            is WindowRead.NoWindowMatches -> missingWindow(windowRead, assertion.window)
        }

    private fun answerIn(
        windowRead: WindowRead.Windows,
        assertion: Command.Assert,
    ): Outcome {
        val isWholeTree = windowRead.isComplete && !windowRead.isFocusBeingAnnounced
        val request = CheckRequest(assertion.target, assertion.check)
        return when (val verdict = evaluateCheck(windowRead.windows, isWholeTree, request)) {
            is CheckVerdict.Passed -> Outcome.Success(CommandResult.Asserted(verdict.node))
            is CheckVerdict.Failed -> Outcome.Failure(AgentError.CheckFailed(assertion.check, verdict.node))
            is CheckVerdict.Ambiguous -> Outcome.Failure(AgentError.Ambiguous(verdict.matches))
            is CheckVerdict.NotFound -> missingElement(windowRead, verdict.closest)
            CheckVerdict.Incomplete -> missingElement(windowRead, emptyList())
        }
    }
}
