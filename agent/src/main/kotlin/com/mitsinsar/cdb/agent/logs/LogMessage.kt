package com.mitsinsar.cdb.agent.logs

internal const val LOG_MESSAGE_MAX_CHARS = LOG_LINE_MAX_BYTES

internal fun cappedMessage(message: String): String = message.take(LOG_MESSAGE_MAX_CHARS)
