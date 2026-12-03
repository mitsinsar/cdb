package com.mitsinsar.cdb.protocol.tree

import kotlin.math.abs

const val MARK_BOUNDS_TOLERANCE = 1.0

fun isSamePlace(
    first: Bounds,
    second: Bounds,
): Boolean =
    isWithinTolerance(first.x, second.x) &&
        isWithinTolerance(first.y, second.y) &&
        isWithinTolerance(first.width, second.width) &&
        isWithinTolerance(first.height, second.height)

private fun isWithinTolerance(
    first: Double,
    second: Double,
): Boolean = abs(first - second) <= MARK_BOUNDS_TOLERANCE
