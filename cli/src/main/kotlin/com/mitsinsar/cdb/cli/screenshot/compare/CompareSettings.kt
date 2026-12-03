package com.mitsinsar.cdb.cli.screenshot.compare

import com.mitsinsar.cdb.protocol.tree.Bounds
import java.nio.file.Path

internal const val DEFAULT_COMPARE_THRESHOLD = 8
internal const val DEFAULT_COMPARE_TOLERANCE = 0.0
internal const val DIFF_FILE_SUFFIX = "-diff"

internal data class CompareSettings(
    val baseline: Path,
    val diff: Path?,
    val threshold: Int,
    val tolerance: Double,
    val masks: List<Bounds>,
    val maskTags: List<String>,
    val names: CompareOptionNames,
)
