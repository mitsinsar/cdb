package dev.cdb.cli

import dev.cdb.protocol.request.Command

internal data class DragMarkMiss(
    val drag: Command.Drag,
    val appLabel: String,
    val closest: List<String>,
)
