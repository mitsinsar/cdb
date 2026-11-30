package dev.cdb.cli

import dev.cdb.cli.text.targetText

internal object ScrollMissText {
    fun endOfScroll(
        miss: ScrollMiss,
        appLabel: String,
        closest: List<String>,
    ): String =
        "Scrolled to the end of ${scrolledText(miss)} without finding ${targetText(miss.target)} in $appLabel." +
            closestSuffix(closest)
}

private fun scrolledText(miss: ScrollMiss): String {
    val containerText = miss.container?.let { container -> "the element with ${targetText(container)}" } ?: "the window"
    val steps = miss.steps ?: return containerText
    return "$containerText in ${GestureText.steps(steps)}"
}
