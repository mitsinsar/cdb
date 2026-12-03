package com.mitsinsar.cdb.cli.check

import com.mitsinsar.cdb.protocol.tree.Point

internal data class PointSearch(
    val appLabel: String,
    val point: Point,
)
