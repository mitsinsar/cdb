package dev.cdb.cli

import dev.cdb.cli.gesture.DRAG_END_FLAGS
import dev.cdb.cli.gesture.SCROLL_FLAGS
import dev.cdb.cli.gesture.TAP_FLAGS
import dev.cdb.protocol.request.Command

internal data class IndexNames(
    val element: String,
    val container: String,
    val dragTo: String,
)

internal val INDEX_FLAGS =
    IndexNames(
        element = TAP_FLAGS.selector.index,
        container = SCROLL_FLAGS.container.index,
        dragTo = DRAG_END_FLAGS.selector.index,
    )

internal fun indexNameFor(
    command: Command,
    names: IndexNames,
): String =
    when (command) {
        is Command.Scroll, is Command.ScrollUntil -> names.container
        is Command.Drag -> MissText.eitherName(names.element, names.dragTo)
        else -> names.element
    }
