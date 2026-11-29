package dev.cdb.cli

import dev.cdb.cli.text.quoted
import dev.cdb.protocol.request.TapTarget
import dev.cdb.protocol.request.TextMatch

internal object MissText {
    fun noWindowTitled(
        title: String,
        appName: String,
        closest: List<String>,
    ): String = "No window ${quoted(title)} in $appName.${closestSuffix(closest)}"

    fun noWindowAtIndex(
        index: Int,
        appName: String,
        closest: List<String>,
    ): String = "No window with index $index in $appName.${closestSuffix(closest)}"

    fun noWindowShowing(appName: String): String = "No window of $appName is showing."

    fun noElementMatches(
        appName: String,
        closest: List<String>,
    ): String = "No element matches in $appName.${closestSuffix(closest)}"

    fun noElementWithText(
        target: TapTarget.ByText,
        appName: String,
        closest: List<String>,
    ): String = "No element ${textSelector(target)} in $appName.${closestSuffix(closest)}"

    fun noElementTagged(
        tag: String,
        appName: String,
        closest: List<String>,
    ): String = "No element tagged ${quoted(tag)} in $appName.${closestSuffix(closest)}"

    fun severalElementsMatch(
        appName: String,
        matchSummaries: List<String>,
    ): String {
        val header = "${matchSummaries.size} elements match in $appName; use --index to pick one:"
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

private fun closestSuffix(closest: List<String>): String {
    if (closest.isEmpty()) return ""
    return " Closest: ${closest.joinToString(", ", transform = ::quoted)}"
}
