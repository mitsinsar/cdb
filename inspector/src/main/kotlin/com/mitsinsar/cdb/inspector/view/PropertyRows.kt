package com.mitsinsar.cdb.inspector.view

import com.mitsinsar.cdb.inspector.NodeWording
import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.tree.NodeState
import com.mitsinsar.cdb.protocol.tree.UiNode

internal fun propertyRowsOf(
    node: UiNode,
    visible: Bounds?,
    wording: NodeWording,
): List<Pair<String, String>> =
    listOf(
        PropertyText.ROLE to node.role,
        PropertyText.NAME to node.name,
        PropertyText.DESCRIPTION to node.description,
        PropertyText.VALUE to node.value,
        PropertyText.TEST_TAG to node.testTag,
        PropertyText.STATES to statesText(node.states),
        PropertyText.BOUNDS to wording.bounds(node.bounds),
        PropertyText.VISIBLE_PART to visible?.let(wording.bounds),
        PropertyText.WINDOW to node.windowIndex.toString(),
        PropertyText.LAYER to node.layer?.let(wording.layer),
    ).mapNotNull { (label, value) -> value?.takeIf { text -> text.isNotEmpty() }?.let { text -> label to text } }

private fun statesText(states: Set<NodeState>): String =
    states.sorted().joinToString(" ") { state -> state.name.lowercase() }
