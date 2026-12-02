package dev.cdb.client.connection

import dev.cdb.client.InternalCdbApi

@InternalCdbApi
object ConnectionText {
    const val CONNECTION_CLOSED = "the agent closed the connection"

    fun invalidResponse(reason: String): String = "the agent sent a response that could not be read: $reason"

    fun unexpectedResponseId(
        expected: Long,
        actual: Long,
    ): String = "the agent answered request $actual instead of request $expected"

    fun connectionFailed(reason: String): String = "could not talk to the agent: $reason"
}
