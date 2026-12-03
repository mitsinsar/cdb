package com.mitsinsar.cdb.agent.input

import java.awt.Point
import kotlin.math.floor
import kotlin.math.roundToInt

private const val FEWEST_SEGMENT_STEPS = 1

internal fun pathThrough(
    points: List<Point>,
    steps: Int,
): List<Point> {
    val segments = points.zipWithNext()
    val shares = stepSharesOf(segments.map { (from, to) -> from.distance(to) }, steps)
    return segments.zip(shares).flatMap { (segment, share) -> straightPath(segment.first, segment.second, share) }
}

private fun stepSharesOf(
    lengths: List<Double>,
    steps: Int,
): List<Int> {
    val spareSteps = steps - lengths.size * FEWEST_SEGMENT_STEPS
    val quotas = quotasOf(lengths, spareSteps)
    val floors = quotas.map { quota -> floor(quota).toInt() }
    val leftOver = spareSteps - floors.sum()
    val roundedUp = largestRemainders(quotas, leftOver)
    return floors.mapIndexed { index, share ->
        val roundingStep = if (index in roundedUp) 1 else 0
        FEWEST_SEGMENT_STEPS + share + roundingStep
    }
}

private fun largestRemainders(
    quotas: List<Double>,
    count: Int,
): Set<Int> =
    quotas.indices
        .sortedByDescending { index -> quotas[index] - floor(quotas[index]) }
        .take(count)
        .toSet()

private fun quotasOf(
    lengths: List<Double>,
    spareSteps: Int,
): List<Double> {
    val totalLength = lengths.sum()
    if (totalLength == 0.0) return lengths.map { spareSteps.toDouble() / lengths.size }
    return lengths.map { length -> spareSteps * length / totalLength }
}

private fun straightPath(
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
