package com.mitsinsar.cdb.cli.gesture

import com.mitsinsar.cdb.cli.GestureText
import com.mitsinsar.cdb.cli.ScrollIntoViewText
import com.mitsinsar.cdb.cli.ScrollText
import com.mitsinsar.cdb.cli.text.quoted
import com.mitsinsar.cdb.cli.text.roleAndName
import com.mitsinsar.cdb.cli.text.summarize
import com.mitsinsar.cdb.protocol.request.ScrollDirection
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.tree.UiNode

internal fun scrolledText(
    result: CommandResult.Scrolled,
    direction: ScrollDirection,
): String {
    val scrolled = ScrollText.scrolled(scrollDirectionName(direction), GestureText.steps(result.steps))
    val containerText = result.container?.let(::containerTextOf) ?: return scrolled
    return ScrollText.scrolledIn(scrolled, containerText)
}

internal fun scrolledToText(result: CommandResult.ScrolledTo): String {
    val nodeText = roleAndName(result.node).ifEmpty { summarize(result.node) }
    return ScrollText.scrolledTo(nodeText, GestureText.steps(result.steps))
}

internal fun scrolledIntoViewText(result: CommandResult.ScrolledTo): String {
    val nodeText =
        result.node.name
            ?.ifEmpty { null }
            ?.let(::quoted) ?: summarize(result.node)
    if (result.steps == 0) return ScrollIntoViewText.alreadyInView(nodeText)
    return ScrollIntoViewText.scrolledIntoView(nodeText, GestureText.steps(result.steps))
}

private fun containerTextOf(container: UiNode): String? {
    val role = container.role.ifEmpty { null }
    val quotedLabel = labelOf(container)?.let(::quoted)
    val words = listOfNotNull(role, quotedLabel)
    if (words.isEmpty()) return null
    return words.joinToString(" ")
}

private fun labelOf(container: UiNode): String? {
    val name = container.name?.ifEmpty { null }
    return name ?: container.testTag?.ifEmpty { null }
}
