package com.mitsinsar.cdb.cli.open

import com.mitsinsar.cdb.protocol.request.OpenTarget

internal sealed interface OpenParse {
    data object ListAll : OpenParse

    data class Route(
        val target: OpenTarget.Route,
    ) : OpenParse

    data class Link(
        val target: OpenTarget.Link,
    ) : OpenParse

    data class Invalid(
        val message: String,
    ) : OpenParse
}
