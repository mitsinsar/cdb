package com.mitsinsar.cdb.cli.gesture

import com.mitsinsar.cdb.cli.ScrollToText
import com.mitsinsar.cdb.cli.marks.TargetDraft
import com.mitsinsar.cdb.protocol.request.SCROLL_TO_DEFAULT_MAX_STEPS

internal data class ScrollToRequest(
    val target: TargetDraft,
    val container: TargetDraft?,
    val flags: ScrollFlags,
)

internal sealed interface ScrollToChoice {
    data class Chosen(
        val target: TargetDraft,
        val maxSteps: Int,
    ) : ScrollToChoice

    data class Invalid(
        val problem: String,
    ) : ScrollToChoice
}

internal fun chooseScrollTo(
    request: ScrollToRequest,
    names: ScrollFlagNames,
): ScrollToChoice {
    conflictWithTo(request, names)?.let { other ->
        return ScrollToChoice.Invalid(ScrollToText.conflict(names.to.text, other))
    }
    return ScrollToChoice.Chosen(request.target, request.flags.limits.maxSteps ?: SCROLL_TO_DEFAULT_MAX_STEPS)
}

private fun conflictWithTo(
    request: ScrollToRequest,
    names: ScrollFlagNames,
): String? {
    val flags = request.flags
    return when {
        flags.direction != null -> names.direction
        flags.until != null -> names.until.text
        request.container != null -> names.container.text
        flags.limits.steps != null -> names.steps
        flags.limits.timeoutMs != null -> names.timeout
        else -> null
    }
}
