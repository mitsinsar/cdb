package com.mitsinsar.cdb.cli.shell

import com.mitsinsar.cdb.cli.step.stepLabel
import com.mitsinsar.cdb.cli.text.alignedLines

private const val LINE_INDENT = "  "

internal data class HistoryEntry(
    val words: List<String>,
    val label: String,
)

internal class ShellHistory private constructor(
    private val entries: List<HistoryEntry>,
) {
    constructor() : this(emptyList())

    val size: Int get() = entries.size

    fun add(words: List<String>): ShellHistory = ShellHistory(entries + HistoryEntry(words, stepLabel(words)))

    fun addUnusable(words: List<String>): ShellHistory =
        ShellHistory(entries + HistoryEntry(words, ShellText.UNUSABLE_LINE_LABEL))

    fun entry(lineNumber: String): HistoryEntry? {
        val number = lineNumber.toIntOrNull() ?: return null
        return entries.getOrNull(number - 1)
    }

    fun lines(): List<String> {
        val rows = entries.mapIndexed { index, entry -> listOf((index + 1).toString(), entry.label) }
        return alignedLines(rows).map { line -> LINE_INDENT + line }
    }
}
