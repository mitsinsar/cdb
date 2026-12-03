package com.mitsinsar.cdb.cli.launch

internal const val DOUBLE_QUOTE = '"'
private val WHITESPACE = Regex("\\s")

internal fun mergeJavaOptions(
    existing: String?,
    added: List<String>,
): String {
    val kept = existing?.trim().orEmpty()
    val appended = added.map(::quoteJavaOption)
    return (listOf(kept).filter(String::isNotEmpty) + appended).joinToString(" ")
}

private fun quoteJavaOption(option: String): String = if (WHITESPACE.containsMatchIn(option)) "\"$option\"" else option
