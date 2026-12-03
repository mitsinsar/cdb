package com.mitsinsar.cdb.cli

import com.mitsinsar.cdb.protocol.request.TapTarget

internal data class MarkMiss(
    val target: TapTarget.ByMark,
    val appLabel: String,
    val closest: List<String>,
)
