package com.mitsinsar.cdb.agent

import com.mitsinsar.cdb.agent.tree.patternTooExpensiveMessage
import com.mitsinsar.cdb.protocol.request.PatternTooExpensiveException
import com.mitsinsar.cdb.protocol.response.AgentError

internal fun agentErrorOf(error: Throwable): AgentError =
    when (error) {
        is PatternTooExpensiveException -> AgentError.BadRequest(patternTooExpensiveMessage(error.pattern))
        else -> internalErrorOf(error)
    }
