package dev.cdb.cli.dump

import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.tree.Bounds
import dev.cdb.protocol.tree.NodeState
import dev.cdb.protocol.tree.UiNode
import dev.cdb.protocol.tree.WindowTree

private const val INDENT = "  "
private const val ROOT_DEPTH = 1

internal fun printTree(result: CommandResult.TreeResult): String =
    buildList { result.windows.forEach { window -> addWindow(window) } }.joinToString("\n")

private fun MutableList<String>.addWindow(window: WindowTree) {
    add("window ${window.index} ${quoted(window.title)}")
    addNode(window.root, ROOT_DEPTH)
}

private fun MutableList<String>.addNode(
    node: UiNode,
    depth: Int,
) {
    add(INDENT.repeat(depth) + nodeLine(node))
    node.children.forEach { child -> addNode(child, depth + 1) }
}

private fun nodeLine(node: UiNode): String =
    listOfNotNull(
        nonEmpty(node.role),
        nonEmpty(node.name)?.let(::quoted),
        distinctDescription(node)?.let { description -> "desc=${quoted(description)}" },
        nonEmpty(node.value)?.let { value -> "value=${quoted(value)}" },
        nonEmpty(node.testTag)?.let { tag -> "[tag=${escapeLineBreaks(tag)}]" },
        boundsText(node.bounds),
        statesOf(node.states).ifEmpty { null },
    ).joinToString(" ")

private fun nonEmpty(text: String?): String? = text?.ifEmpty { null }

private fun distinctDescription(node: UiNode): String? =
    nonEmpty(node.description)?.takeIf { description -> description != node.name }

private fun boundsText(bounds: Bounds): String =
    "${numberText(bounds.x)},${numberText(bounds.y)} ${numberText(bounds.width)}x${numberText(bounds.height)}"

private fun numberText(value: Double): String {
    if (value == Math.rint(value)) return value.toLong().toString()
    return value.toString()
}

private fun statesOf(states: Set<NodeState>): String =
    states.sorted().joinToString(" ") { state -> state.name.lowercase() }
