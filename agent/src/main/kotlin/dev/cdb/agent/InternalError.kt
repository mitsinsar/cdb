package dev.cdb.agent

import dev.cdb.protocol.response.AgentError

internal fun internalErrorOf(error: Throwable): AgentError.Internal = AgentError.Internal(throwableText(error))
