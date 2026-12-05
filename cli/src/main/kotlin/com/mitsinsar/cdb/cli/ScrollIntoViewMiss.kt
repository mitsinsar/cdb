package com.mitsinsar.cdb.cli

import com.mitsinsar.cdb.cli.text.quoted
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.MissingSubject

internal fun describeStillScrolledOut(
    command: Command,
    error: AgentError.NotFound,
): String = ScrollIntoViewText.stillScrolledOut(scrolledOutSubject(command), error.steps)

private fun scrolledOutSubject(command: Command): String =
    when (val target = command.elementTarget()) {
        is TapTarget.ByText -> quoted(target.text)
        is TapTarget.ByTag -> quoted(target.tag)
        else -> ScrollIntoViewText.UNNAMED_ELEMENT
    }

internal fun withLazyListHint(
    miss: String,
    refusal: NotFoundRefusal,
    flagNames: FlagNames,
): String {
    if (refusal.error.subject != MissingSubject.ELEMENT) return miss
    val target = (refusal.command as? Command.ScrollTo)?.target as? TapTarget.ByText ?: return miss
    return "$miss\n${ScrollIntoViewText.lazyListHint(flagNames.scrollUntil, target.text)}"
}
