package com.mitsinsar.cdb.client

import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult

/** Thrown by [Cdb] and [CdbApp] when an app cannot be found, reached or driven; [message] names the app. */
sealed class CdbException(
    message: String,
) : RuntimeException(message) {
    /** No app matched, or several did. */
    class NoApp(
        message: String,
    ) : CdbException(message)

    /** The app's agent could not be reached or did not answer. */
    class Unreachable(
        message: String,
    ) : CdbException(message)

    /** The agent refused the command; [error] says why, for example [AgentError.NotFound] with the closest matches. */
    class Refused(
        val error: AgentError,
        message: String,
    ) : CdbException(message)

    /** The agent answered with a result of another kind than the command asks for. */
    class UnexpectedResult(
        val result: CommandResult,
        message: String,
    ) : CdbException(message)
}
