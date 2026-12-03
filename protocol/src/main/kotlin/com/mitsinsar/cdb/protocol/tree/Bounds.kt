package com.mitsinsar.cdb.protocol.tree

import kotlin.math.max
import kotlin.math.min

data class Bounds(
    val x: Double,
    val y: Double,
    val width: Double,
    val height: Double,
) {
    val center: Point get() = Point(x + width / 2, y + height / 2)

    fun intersection(other: Bounds): Bounds {
        val left = max(x, other.x)
        val top = max(y, other.y)
        val right = min(x + width, other.x + other.width)
        val bottom = min(y + height, other.y + other.height)
        return Bounds(left, top, max(0.0, right - left), max(0.0, bottom - top))
    }

    operator fun contains(point: Point): Boolean = point.x in x..(x + width) && point.y in y..(y + height)
}

data class Point(
    val x: Double,
    val y: Double,
)
