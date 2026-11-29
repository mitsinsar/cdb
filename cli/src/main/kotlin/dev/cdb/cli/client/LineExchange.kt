package dev.cdb.cli.client

internal interface LineExchange : AutoCloseable {
    fun exchange(
        requestLine: String,
        readTimeoutMs: Long,
    ): String?
}
