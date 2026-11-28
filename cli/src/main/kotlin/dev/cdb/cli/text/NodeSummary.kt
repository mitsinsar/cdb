package dev.cdb.cli.text

import dev.cdb.protocol.tree.UiNode

internal fun summarize(node: UiNode): String =
    listOfNotNull(
        node.role.ifEmpty { null },
        node.name?.ifEmpty { null }?.let(::quoted),
        "at ${pointText(node.bounds.center)}",
    ).joinToString(" ")
