package com.mitsinsar.cdb.protocol.request

sealed interface OpenTarget {
    data class Route(
        val name: String,
        val parameters: Map<String, String>,
    ) : OpenTarget

    data class Link(
        val link: String,
    ) : OpenTarget
}
