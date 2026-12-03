package com.mitsinsar.cdb.agent.tree

import com.mitsinsar.cdb.protocol.tree.NodeState
import javax.accessibility.AccessibleState
import javax.accessibility.AccessibleStateSet

private val nodeStateByAccessibleState =
    mapOf(
        AccessibleState.ENABLED to NodeState.ENABLED,
        AccessibleState.FOCUSED to NodeState.FOCUSED,
        AccessibleState.SELECTED to NodeState.SELECTED,
        AccessibleState.CHECKED to NodeState.CHECKED,
        AccessibleState.SHOWING to NodeState.SHOWING,
    )

internal fun nodeStatesOf(stateSet: AccessibleStateSet?): Set<NodeState> {
    if (stateSet == null) return emptySet()
    return nodeStateByAccessibleState.filterKeys(stateSet::contains).values.toSet()
}
