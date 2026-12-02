package dev.cdb.cli.wait

import dev.cdb.cli.CliText
import dev.cdb.cli.CommandFailure
import dev.cdb.cli.ExitCode
import dev.cdb.cli.RunOutcome
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.response.AgentError

internal fun waitFailureOf(outcome: RunOutcome.Failed): CommandFailure {
    val refusal = outcome.refusal ?: return outcome.failure
    val wait = refusal.command as? Command.Wait ?: return outcome.failure
    val timeout = refusal.error as? AgentError.Timeout ?: return outcome.failure
    if (!timeout.isWaitExpired) return outcome.failure
    val appLabel = CliText.appLabel(refusal.app.name, refusal.app.pid)
    return CommandFailure(ExitCode.CHECK_FAILED, gaveUpText(wait, appLabel, timeout))
}
