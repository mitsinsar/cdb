package dev.cdb.cli.check

import dev.cdb.protocol.tree.Point

internal data class PointSearch(
    val appLabel: String,
    val point: Point,
)
