package com.mitsinsar.cdb.cli.selector

internal const val TEXT_ARGUMENT = "a text"
internal const val CONTAINS_FLAG = "--contains"
internal const val INDEX_FLAG = "--index"
internal const val ROLE_FLAG = "--role"
internal const val REGEX_FLAG = "--regex"

internal data class SelectorNames(
    val text: String,
    val tag: String,
    val contains: String,
    val index: String,
    val role: String,
    val regex: String,
)
