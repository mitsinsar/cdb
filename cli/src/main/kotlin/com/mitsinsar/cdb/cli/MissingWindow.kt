package com.mitsinsar.cdb.cli

import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.MissingSubject

internal fun isMissingWindow(outcome: RunOutcome.Failed): Boolean {
    val error = outcome.refusal?.error
    return error is AgentError.NotFound && error.subject == MissingSubject.WINDOW
}
