package dev.cdb.agent.check

import dev.cdb.agent.edt.toOutcome
import dev.cdb.agent.server.ClientLink
import dev.cdb.agent.server.CommandHandler
import dev.cdb.agent.tree.EdtTreeReader
import dev.cdb.agent.tree.WindowRead
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.Response.Outcome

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
