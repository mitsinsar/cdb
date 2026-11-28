package dev.cdb.protocol.tree

data class Bounds(
    val x: Double,
    val y: Double,
    val width: Double,
    val height: Double,
) {
    val center: Point get() = Point(x + width / 2, y + height / 2)
}

data class Point(
    val x: Double,
    val y: Double,
)
