package com.mitsinsar.cdb.protocol.response

sealed interface FailedHook {
    data class Route(
        val name: String,
    ) : FailedHook

    data class Link(
        val link: String,
    ) : FailedHook
}
