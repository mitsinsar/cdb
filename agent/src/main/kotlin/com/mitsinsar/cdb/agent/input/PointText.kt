package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.protocol.tree.Point

internal fun pointText(point: Point): String = "${coordinateText(point.x)},${coordinateText(point.y)}"

internal fun outsideWindowMessage(
    pointName: String,
    point: Point,
    windowTitle: String,
): String = "$pointName ${pointText(point)} is outside the window \"$windowTitle\""

private fun coordinateText(coordinate: Double): String {
    val whole = coordinate.toLong()
    if (whole.toDouble() == coordinate) return whole.toString()
    return coordinate.toString()
}
