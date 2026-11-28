package dev.cdb.cli.client

internal fun fakeExchange(reply: (String) -> String?): LineExchange =
    object : LineExchange {
        override fun exchange(requestLine: String): String? = reply(requestLine)

        override fun close() = Unit
    }
