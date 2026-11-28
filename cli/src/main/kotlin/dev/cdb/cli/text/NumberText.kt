package dev.cdb.cli.text

import dev.cdb.protocol.tree.Point

internal fun numberText(value: Double): String {
    if (value == Math.rint(value)) return value.toLong().toString()
    return value.toString()
}

internal fun pointText(point: Point): String = "${numberText(point.x)},${numberText(point.y)}"
