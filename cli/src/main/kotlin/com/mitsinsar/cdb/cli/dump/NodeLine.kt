package com.mitsinsar.cdb.cli.dump

import com.mitsinsar.cdb.cli.text.boundsText
import com.mitsinsar.cdb.cli.text.bracketedLayerText
import com.mitsinsar.cdb.cli.text.escaped
import com.mitsinsar.cdb.cli.text.quoted
import com.mitsinsar.cdb.protocol.tree.NodeState
import com.mitsinsar.cdb.protocol.tree.UiNode
import com.mitsinsar.cdb.protocol.tree.WindowTree

private const val IN_MENU_BAR_WORD = "in menu bar"

internal fun windowLabel(index: Int): String = "window $index"

internal fun windowHeader(window: WindowTree): String = "${windowLabel(window.index)} ${quoted(window.title)}"

internal fun nodeLine(node: UiNode): String =
    listOfNotNull(
        nonEmpty(node.role),
        nonEmpty(node.name)?.let(::quoted),
        distinctDescription(node)?.let { description -> "desc=${quoted(description)}" },
        nonEmpty(node.value)?.let { value -> "value=${quoted(value)}" },
        nonEmpty(node.testTag)?.let { tag -> "[tag=${escaped(tag)}]" },
        node.layer?.let(::bracketedLayerText),
        boundsText(node.bounds),
        statesOf(node.states).ifEmpty { null },
    ).joinToString(" ")

private fun nonEmpty(text: String?): String? = text?.ifEmpty { null }

private fun distinctDescription(node: UiNode): String? =
    nonEmpty(node.description)?.takeIf { description -> description != node.name }

private fun statesOf(states: Set<NodeState>): String = states.sorted().joinToString(" ", transform = ::stateWord)

private fun stateWord(state: NodeState): String =
    when (state) {
        NodeState.IN_MENU_BAR -> IN_MENU_BAR_WORD
        else -> state.name.lowercase()
    }
