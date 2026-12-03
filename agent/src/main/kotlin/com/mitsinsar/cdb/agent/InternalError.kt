package com.mitsinsar.cdb.agent

import com.mitsinsar.cdb.protocol.response.AgentError

internal fun internalErrorOf(error: Throwable): AgentError.Internal = AgentError.Internal(throwableText(error))
