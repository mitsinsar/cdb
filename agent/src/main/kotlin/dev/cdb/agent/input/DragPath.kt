package dev.cdb.agent.input

import java.awt.Point
import kotlin.math.roundToInt

internal fun dragPath(
    from: Point,
    to: Point,
    steps: Int,
): List<Point> = (1..steps).map { step -> pointAlong(from, to, step.toDouble() / steps) }

private fun pointAlong(
    from: Point,
    to: Point,
    fraction: Double,
): Point =
    Point(
        from.x + ((to.x - from.x) * fraction).roundToInt(),
        from.y + ((to.y - from.y) * fraction).roundToInt(),
    )
