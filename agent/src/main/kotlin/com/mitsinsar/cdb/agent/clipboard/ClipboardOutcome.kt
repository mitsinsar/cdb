package com.mitsinsar.cdb.agent.clipboard

import com.mitsinsar.cdb.agent.internalErrorOf
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response.Outcome

internal fun <T> ClipboardCall<T>.toOutcome(
    access: ClipboardAccess,
    result: (T) -> CommandResult,
): Outcome =
    when (this) {
        is ClipboardCall.Done -> Outcome.Success(result(value))
        ClipboardCall.TimedOut -> Outcome.Failure(AgentError.Timeout(access.timeoutMessage))
        is ClipboardCall.Failed -> Outcome.Failure(internalErrorOf(error))
    }

// A failed write's message may quote the text being written, so only the error's class is reported.
internal fun clipboardWriteFailed(error: Throwable): AgentError =
    AgentError.Internal("Putting the text on the clipboard failed: ${error.javaClass.name}")
