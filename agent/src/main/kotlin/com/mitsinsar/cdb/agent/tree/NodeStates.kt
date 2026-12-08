package com.mitsinsar.cdb.agent.tree

import com.mitsinsar.cdb.protocol.tree.NodeState
import java.awt.Component
import javax.accessibility.Accessible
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

private fun nodeStatesOf(stateSet: AccessibleStateSet?): Set<NodeState> {
    if (stateSet == null) return emptySet()
    return nodeStateByAccessibleState.filterKeys(stateSet::contains).values.toSet()
}

// The component Compose draws on holds keyboard focus whenever its window is active, whichever element Compose
// has focused. Its focus is not an element's focus, so it is left out; Compose's elements report their own.
internal fun componentStatesOf(
    accessible: Accessible,
    stateSet: AccessibleStateSet?,
): Set<NodeState> {
    val states = nodeStatesOf(stateSet)
    if (accessible !is Component || !isDrawnByCompose(accessible)) return states
    return states - NodeState.FOCUSED
}
