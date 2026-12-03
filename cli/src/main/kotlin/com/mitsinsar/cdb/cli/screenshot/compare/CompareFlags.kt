package com.mitsinsar.cdb.cli.screenshot.compare

import com.mitsinsar.cdb.protocol.tree.Bounds

private const val PERCENT = 100.0
private const val MASK_SEPARATOR = ","
private const val MASK_PART_COUNT = 4
private const val X_PART = 0
private const val Y_PART = 1
private const val WIDTH_PART = 2
private const val HEIGHT_PART = 3
private val percentagePattern = Regex("""(\d+(?:\.\d+)?)%""")
private val maskPartPattern = Regex("""\d+(?:\.\d+)?""")

internal fun parseTolerance(text: String): Double? {
    val match = percentagePattern.matchEntire(text) ?: return null
    return toleranceOfPercent(match.groupValues[1].toDouble())
}

internal fun toleranceOfPercent(percent: Double): Double? {
    if (percent !in 0.0..PERCENT) return null
    return percent / PERCENT
}

internal fun parseMask(text: String): Bounds? {
    val parts = text.split(MASK_SEPARATOR)
    if (parts.size != MASK_PART_COUNT) return null
    if (!parts.all { part -> maskPartPattern.matches(part) }) return null
    val numbers = parts.map(String::toDouble)
    val bounds = Bounds(numbers[X_PART], numbers[Y_PART], numbers[WIDTH_PART], numbers[HEIGHT_PART])
    if (bounds.width <= 0.0 || bounds.height <= 0.0) return null
    return bounds
}
