package com.mitsinsar.cdb.client.connection

import com.mitsinsar.cdb.client.InternalCdbApi

@InternalCdbApi
object ConnectionText {
    const val CONNECTION_CLOSED = "the agent closed the connection"
    const val AGENT_BUSY = "the agent stayed busy with other connections until the timeout"

    fun invalidResponse(reason: String): String = "the agent sent a response that could not be read: $reason"

    fun unexpectedResponseId(
        expected: Long,
        actual: Long,
    ): String = "the agent answered request $actual instead of request $expected"

    fun connectionFailed(reason: String): String = "could not talk to the agent: $reason"
}
