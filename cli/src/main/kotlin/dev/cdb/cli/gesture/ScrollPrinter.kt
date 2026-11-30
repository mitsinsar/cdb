package dev.cdb.cli.gesture

import dev.cdb.cli.GestureText
import dev.cdb.cli.ScrollText
import dev.cdb.cli.text.quoted
import dev.cdb.cli.text.roleAndName
import dev.cdb.cli.text.summarize
import dev.cdb.protocol.request.ScrollDirection
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.tree.UiNode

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
