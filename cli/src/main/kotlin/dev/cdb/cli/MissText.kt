package dev.cdb.cli

import dev.cdb.cli.text.quoted
import dev.cdb.protocol.request.TapTarget
import dev.cdb.protocol.request.TextMatch

internal object MissText {
    fun noWindowTitled(
        title: String,
        appLabel: String,
        closest: List<String>,
    ): String = "No window ${quoted(title)} in $appLabel.${closestSuffix(closest)}"

    fun noWindowAtIndex(
        index: Int,
        appLabel: String,
        closest: List<String>,
    ): String = "No window with index $index in $appLabel.${closestSuffix(closest)}"

    fun noWindowShowing(appLabel: String): String = "No window of $appLabel is showing."

    fun noElementMatches(
        appLabel: String,
        closest: List<String>,
    ): String = "No element matches in $appLabel.${closestSuffix(closest)}"

    fun noElementWithText(
        target: TapTarget.ByText,
        appLabel: String,
        closest: List<String>,
    ): String = "No element ${textSelector(target)} in $appLabel.${closestSuffix(closest)}"

    fun noElementTagged(
        tag: String,
        appLabel: String,
        closest: List<String>,
    ): String = "No element tagged ${quoted(tag)} in $appLabel.${closestSuffix(closest)}"

    fun severalElementsMatch(
        appLabel: String,
        matchSummaries: List<String>,
    ): String {
        val header = "${matchSummaries.size} elements match in $appLabel; use --index to pick one:"
        return (listOf(header) + indexedLines(matchSummaries)).joinToString("\n")
    }
}

private fun textSelector(target: TapTarget.ByText): String =
    when (target.match) {
        TextMatch.EXACT -> quoted(target.text)
        TextMatch.CONTAINS -> "containing ${quoted(target.text)}"
    }

private fun indexedLines(summaries: List<String>): List<String> {
    val indexWidth = summaries.lastIndex.toString().length
    return summaries.mapIndexed { index, summary -> "  ${index.toString().padStart(indexWidth)}  $summary" }
}

internal fun closestSuffix(closest: List<String>): String {
    if (closest.isEmpty()) return ""
    return " Closest: ${closest.joinToString(", ", transform = ::quoted)}"
}
