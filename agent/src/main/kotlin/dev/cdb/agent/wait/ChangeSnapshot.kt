package dev.cdb.agent.wait

import dev.cdb.protocol.tree.NodeState
import dev.cdb.protocol.tree.UiNode

internal data class ChangeSnapshot(
    val name: String?,
    val value: String?,
    val states: Set<NodeState>,
)

internal fun changeSnapshotOf(node: UiNode): ChangeSnapshot = ChangeSnapshot(node.name, node.value, node.states)
