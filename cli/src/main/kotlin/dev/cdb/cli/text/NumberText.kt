package dev.cdb.cli.text

import dev.cdb.protocol.tree.Bounds
import dev.cdb.protocol.tree.Point

internal fun numberText(value: Double): String {
    if (value == Math.rint(value)) return value.toLong().toString()
    return value.toString()
}

internal fun pointText(point: Point): String = "${numberText(point.x)},${numberText(point.y)}"

internal fun boundsText(bounds: Bounds): String = "${positionText(bounds)} ${sizeText(bounds)}"

internal fun positionText(bounds: Bounds): String = "${numberText(bounds.x)},${numberText(bounds.y)}"

internal fun sizeText(bounds: Bounds): String = "${numberText(bounds.width)}x${numberText(bounds.height)}"
