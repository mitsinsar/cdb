package dev.cdb.cli.selector

internal const val CONTAINS_FLAG = "--contains"
internal const val INDEX_FLAG = "--index"

internal data class SelectorNames(
    val text: String,
    val tag: String,
    val contains: String,
    val index: String,
)
