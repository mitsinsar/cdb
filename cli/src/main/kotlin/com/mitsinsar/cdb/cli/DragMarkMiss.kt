package com.mitsinsar.cdb.cli

import com.mitsinsar.cdb.protocol.request.Command

internal data class DragMarkMiss(
    val drag: Command.Drag,
    val appLabel: String,
    val closest: List<String>,
)
