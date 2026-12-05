package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.tree.NodeChoice
import com.mitsinsar.cdb.agent.tree.allNodes
import com.mitsinsar.cdb.agent.tree.chooseNode
import com.mitsinsar.cdb.agent.tree.indexOf
import com.mitsinsar.cdb.agent.tree.matchesAmong
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.tree.NodeState
import com.mitsinsar.cdb.protocol.tree.WindowTree

internal fun chooseScrolledOut(
    windows: List<WindowTree>,
    target: TapTarget,
): NodeChoice {
    val scrolledOutNodes = allNodes(windows).filter { node -> NodeState.SCROLLED_OUT in node.states }
    return chooseNode(matchesAmong(scrolledOutNodes, target), indexOf(target))
}
