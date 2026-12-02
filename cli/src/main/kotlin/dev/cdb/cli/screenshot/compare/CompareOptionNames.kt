package dev.cdb.cli.screenshot.compare

import dev.cdb.cli.text.ValueExample

internal data class CompareOptionNames(
    val output: String,
    val saveBaseline: String,
    val example: ValueExample,
    val diff: String,
    val threshold: String,
    val tolerance: String,
    val mask: String,
    val maskTag: String,
)
