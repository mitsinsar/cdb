package dev.cdb.cli.dump

import dev.cdb.cli.text.escaped
import dev.cdb.cli.text.numberText
import dev.cdb.cli.text.quoted
import dev.cdb.protocol.tree.Bounds
import dev.cdb.protocol.tree.NodeState
import dev.cdb.protocol.tree.UiNode
import dev.cdb.protocol.tree.WindowTree

internal fun windowLabel(index: Int): String = "window $index"

internal fun windowHeader(window: WindowTree): String = "${windowLabel(window.index)} ${quoted(window.title)}"

internal fun nodeLine(node: UiNode): String =
    listOfNotNull(
        nonEmpty(node.role),
        nonEmpty(node.name)?.let(::quoted),
        distinctDescription(node)?.let { description -> "desc=${quoted(description)}" },
        nonEmpty(node.value)?.let { value -> "value=${quoted(value)}" },
        nonEmpty(node.testTag)?.let { tag -> "[tag=${escaped(tag)}]" },
        boundsText(node.bounds),
        statesOf(node.states).ifEmpty { null },
    ).joinToString(" ")

private fun nonEmpty(text: String?): String? = text?.ifEmpty { null }

private fun distinctDescription(node: UiNode): String? =
    nonEmpty(node.description)?.takeIf { description -> description != node.name }

private fun boundsText(bounds: Bounds): String =
    "${numberText(bounds.x)},${numberText(bounds.y)} ${numberText(bounds.width)}x${numberText(bounds.height)}"

private fun statesOf(states: Set<NodeState>): String =
    states.sorted().joinToString(" ") { state -> state.name.lowercase() }
