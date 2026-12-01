package dev.cdb.agent

import dev.cdb.agent.tree.patternTooExpensiveMessage
import dev.cdb.protocol.request.PatternTooExpensiveException
import dev.cdb.protocol.response.AgentError

internal fun agentErrorOf(error: Throwable): AgentError =
    when (error) {
        is PatternTooExpensiveException -> AgentError.BadRequest(patternTooExpensiveMessage(error.pattern))
        else -> internalErrorOf(error)
    }
