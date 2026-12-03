package com.mitsinsar.cdb.cli

import com.mitsinsar.cdb.cli.text.targetText

internal object DragMarkMissText {
    fun bothEndsMoved(
        miss: DragMarkMiss,
        retake: String,
    ): String =
        "An end of the drag is no longer where the numbered screenshot showed it in ${miss.appLabel}: " +
            "the screen changed. ${endsText(miss).replaceFirstChar(Char::uppercaseChar)}. ${nowThere(miss.closest)} " +
            "Take a new numbered screenshot: $retake"

    fun oneEndMissing(
        miss: DragMarkMiss,
        retake: String,
    ): String {
        val ends = endsText(miss)
        return "An end of the drag matches no element in ${miss.appLabel}: $ends.${closestSentence(miss.closest)} " +
            "If the screen changed, take a new numbered screenshot: $retake"
    }

    private fun endsText(miss: DragMarkMiss): String =
        "from ${targetText(miss.drag.from)}, to ${targetText(miss.drag.to)}"

    private fun closestSentence(closest: List<String>): String {
        if (closest.isEmpty()) return ""
        return "${closestSuffix(closest)}."
    }
}
