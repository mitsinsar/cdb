package dev.cdb.cli

import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.response.MissingSubject

internal fun isMissingWindow(outcome: RunOutcome.Failed): Boolean {
    val error = outcome.refusal?.error
    return error is AgentError.NotFound && error.subject == MissingSubject.WINDOW
}
