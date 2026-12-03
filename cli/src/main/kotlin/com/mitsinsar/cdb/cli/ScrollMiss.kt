package com.mitsinsar.cdb.cli

import com.mitsinsar.cdb.protocol.request.TapTarget

internal data class ScrollMiss(
    val target: TapTarget,
    val container: TapTarget?,
    val steps: Int?,
)
