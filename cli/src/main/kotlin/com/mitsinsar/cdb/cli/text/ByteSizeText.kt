package com.mitsinsar.cdb.cli.text

import java.util.Locale
import kotlin.math.pow

private const val BYTES_PER_KIBIBYTE = 1_024.0
private const val BYTE_UNIT = "B"
private const val SCALED_FORMAT = "%.1f %s"
private val BINARY_UNITS = listOf("KiB", "MiB", "GiB")

internal fun byteSizeText(bytes: Long): String {
    if (bytes < BYTES_PER_KIBIBYTE) return "$bytes $BYTE_UNIT"
    val unitIndex = BINARY_UNITS.indices.last { index -> bytes >= unitSize(index) }
    return String.format(Locale.ROOT, SCALED_FORMAT, bytes / unitSize(unitIndex), BINARY_UNITS[unitIndex])
}

private fun unitSize(unitIndex: Int): Double = BYTES_PER_KIBIBYTE.pow(unitIndex + 1)
