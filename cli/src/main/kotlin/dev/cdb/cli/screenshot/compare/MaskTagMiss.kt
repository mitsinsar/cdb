package dev.cdb.cli.screenshot.compare

internal data class MaskTagMiss(
    val windowIndex: Int,
    val appName: String,
    val tag: String,
)
