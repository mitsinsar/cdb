package com.mitsinsar.cdb.client.connection

internal fun fakeExchange(reply: (String) -> String?): LineExchange = timedFakeExchange { line, _ -> reply(line) }

internal fun timedFakeExchange(reply: (String, Long) -> String?): LineExchange =
    object : LineExchange {
        override fun exchange(
            requestLine: String,
            readTimeoutMs: Long,
        ): String? = reply(requestLine, readTimeoutMs)

        override fun close() = Unit
    }
