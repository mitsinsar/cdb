package com.mitsinsar.cdb.cli.wait

import com.mitsinsar.cdb.cli.CliText
import com.mitsinsar.cdb.cli.CommandFailure
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.RunOutcome
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.response.AgentError

internal fun waitFailureOf(outcome: RunOutcome.Failed): CommandFailure {
    val refusal = outcome.refusal ?: return outcome.failure
    val wait = refusal.command as? Command.Wait ?: return outcome.failure
    val timeout = refusal.error as? AgentError.Timeout ?: return outcome.failure
    if (!timeout.isWaitExpired) return outcome.failure
    val appLabel = CliText.appLabel(refusal.app.name, refusal.app.pid)
    return CommandFailure(ExitCode.CHECK_FAILED, gaveUpText(wait, appLabel, timeout))
}
