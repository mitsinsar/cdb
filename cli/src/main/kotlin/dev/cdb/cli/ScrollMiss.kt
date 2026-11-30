package dev.cdb.cli

import dev.cdb.protocol.request.TapTarget

internal data class ScrollMiss(
    val target: TapTarget,
    val container: TapTarget?,
    val steps: Int?,
)
