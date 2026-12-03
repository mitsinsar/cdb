package com.mitsinsar.cdb.client.connection

internal interface LineExchange : AutoCloseable {
    fun exchange(
        requestLine: String,
        readTimeoutMs: Long,
    ): String?
}
