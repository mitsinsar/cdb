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
    val label = container.name?.ifEmpty { null } ?: container.testTag?.ifEmpty { null }
    return listOfNotNull(container.role.ifEmpty { null }, label?.let(::quoted)).joinToString(" ").ifEmpty { null }
}
