package com.mitsinsar.cdb.agent.wait

import com.mitsinsar.cdb.protocol.tree.NodeState
import com.mitsinsar.cdb.protocol.tree.UiNode

internal data class ChangeSnapshot(
    val name: String?,
    val value: String?,
    val states: Set<NodeState>,
)

internal fun changeSnapshotOf(node: UiNode): ChangeSnapshot = ChangeSnapshot(node.name, node.value, node.states)
