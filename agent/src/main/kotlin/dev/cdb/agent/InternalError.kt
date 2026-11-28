package dev.cdb.agent

import dev.cdb.protocol.response.AgentError

internal fun internalErrorOf(error: Throwable): AgentError.Internal {
    val className = error.javaClass.name
    val message = error.message ?: return AgentError.Internal(className)
    return AgentError.Internal("$className: $message")
}
