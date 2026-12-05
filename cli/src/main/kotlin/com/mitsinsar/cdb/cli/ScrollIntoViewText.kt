package com.mitsinsar.cdb.cli

import com.mitsinsar.cdb.cli.text.quoted

internal object ScrollIntoViewText {
    const val UNNAMED_ELEMENT = "An element"
    const val NO_SCROLL_HELP = "Do not scroll a scrolled-out element into view first; act on it where it is."

    fun withScrolledSteps(
        text: String,
        scrolledSteps: Int,
    ): String {
        if (scrolledSteps <= 0) return text
        return "$text after scrolling ${GestureText.steps(scrolledSteps)}"
    }

    fun scrolledIntoView(
        nodeText: String,
        stepsText: String,
    ): String = "Scrolled $nodeText into view ($stepsText)"

    fun alreadyInView(nodeText: String): String = "$nodeText was already in view"

    fun stillScrolledOut(
        subject: String,
        steps: Int?,
    ): String {
        val attempt = steps?.let(GestureText::steps) ?: "scrolling"
        return "$subject is scrolled out and $attempt did not bring it into view"
    }

    fun lazyListHint(
        scrollUntilName: String,
        text: String,
    ): String = "If it is in a lazy list, try $scrollUntilName ${quoted(text)}"

    fun onlyScrolledOutHint(
        count: Int,
        scrollToName: String,
        text: String,
    ): String = "${scrolledOutCount(count)} scrolled out of view; bring one in with $scrollToName ${quoted(text)}"

    private fun scrolledOutCount(count: Int): String = if (count == 1) "1 match is" else "$count matches are"
}
