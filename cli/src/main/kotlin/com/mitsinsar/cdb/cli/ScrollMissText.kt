package com.mitsinsar.cdb.cli

import com.mitsinsar.cdb.cli.text.markText
import com.mitsinsar.cdb.cli.text.targetText
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.response.AgentError

internal object ScrollMissText {
    fun endOfScroll(
        miss: ScrollMiss,
        appLabel: String,
        closest: List<String>,
    ): String =
        "Scrolled to the end of ${scrolledText(miss)} without finding ${targetText(miss.target)} in $appLabel." +
            closestSuffix(closest)

    fun scrollStopped(
        miss: ScrollMiss,
        appLabel: String,
        timeout: AgentError.Timeout,
    ): String =
        "Stopped scrolling ${scrolledText(miss)} in $appLabel: ${timeout.message}.${closestSuffix(timeout.closest)}"
}

private fun scrolledText(miss: ScrollMiss): String {
    val containerText = miss.container?.let(::containerText) ?: "the window"
    val steps = miss.steps ?: return containerText
    return "$containerText in ${GestureText.steps(steps)}"
}

private fun containerText(container: TapTarget): String {
    if (container is TapTarget.ByMark) return markText(container)
    return "the element with ${targetText(container)}"
}
