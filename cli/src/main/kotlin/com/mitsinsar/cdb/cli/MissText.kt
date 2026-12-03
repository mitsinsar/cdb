package com.mitsinsar.cdb.cli

import com.mitsinsar.cdb.cli.text.markText
import com.mitsinsar.cdb.cli.text.quoted
import com.mitsinsar.cdb.cli.text.targetText
import com.mitsinsar.cdb.cli.text.textSelector
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.TapTarget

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

    fun noElementAtDragEnds(
        drag: Command.Drag,
        appLabel: String,
        closest: List<String>,
    ): String =
        "An end of the drag matches no element in $appLabel: " +
            "from ${targetText(drag.from)}, to ${targetText(drag.to)}.${closestSuffix(closest)}"

    fun markMoved(
        miss: MarkMiss,
        retake: String,
    ): String =
        "${markText(miss.target).replaceFirstChar(Char::uppercaseChar)} is no longer where the numbered " +
            "screenshot showed it in ${miss.appLabel}: the screen changed. ${nowThere(miss.closest)} " +
            "Take a new numbered screenshot: $retake"

    fun eitherName(
        first: String,
        second: String,
    ): String = "$first or $second"

    fun severalElementsMatch(
        appLabel: String,
        indexName: String,
        matchSummaries: List<String>,
    ): String {
        val header = "${matchSummaries.size} elements match in $appLabel; use $indexName to pick one:"
        return (listOf(header) + indexedLines(matchSummaries)).joinToString("\n")
    }
}

private fun indexedLines(summaries: List<String>): List<String> {
    val indexWidth = summaries.lastIndex.toString().length
    return summaries.mapIndexed { index, summary -> "  ${index.toString().padStart(indexWidth)}  $summary" }
}

internal fun nowThere(closest: List<String>): String {
    if (closest.isEmpty()) return "Nothing is there now."
    return "Now there: ${closest.joinToString(", ", transform = ::quoted)}."
}

internal fun closestSuffix(closest: List<String>): String {
    if (closest.isEmpty()) return ""
    return " Closest: ${closest.joinToString(", ", transform = ::quoted)}"
}
