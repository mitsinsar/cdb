package com.mitsinsar.cdb.agent.tree

import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.isMarkedElement
import com.mitsinsar.cdb.protocol.tree.NodeState
import com.mitsinsar.cdb.protocol.tree.UiNode
import com.mitsinsar.cdb.protocol.tree.WindowTree

internal fun findMatches(
    windows: List<WindowTree>,
    target: TapTarget,
): List<UiNode> = matchesAmong(showingNodes(windows), target)

internal fun findMatchesUnder(
    root: UiNode,
    target: TapTarget,
): List<UiNode> = matchesAmong(flatten(root).filter(::isShowing), target)

internal fun findHiddenMenuBarMatches(
    windows: List<WindowTree>,
    target: TapTarget,
): List<UiNode> = matchesAmong(allNodes(windows).filter(::isHiddenMenuBarNode), target)

internal fun showingNodes(windows: List<WindowTree>): List<UiNode> = allNodes(windows).filter(::isShowing)

internal fun allNodes(windows: List<WindowTree>): List<UiNode> = windows.flatMap { window -> flatten(window.root) }

internal fun flatten(node: UiNode): List<UiNode> = listOf(node) + node.children.flatMap(::flatten)

private fun isShowing(node: UiNode): Boolean = NodeState.SHOWING in node.states

private fun isHiddenMenuBarNode(node: UiNode): Boolean = NodeState.IN_MENU_BAR in node.states && !isShowing(node)

internal fun matchesAmong(
    nodes: List<UiNode>,
    target: TapTarget,
): List<UiNode> =
    when (target) {
        is TapTarget.ByText -> {
            val hasText = textMatcherOf(target.text, target.match)
            nodes.filter { node -> hasText(node.name) && hasRole(node, target.role) }
        }

        is TapTarget.ByTag -> {
            nodes.filter { node -> node.testTag == target.tag && hasRole(node, target.role) }
        }

        is TapTarget.ByRole -> {
            nodes.filter { node -> hasRole(node, target.role) }
        }

        is TapTarget.At -> {
            emptyList()
        }

        is TapTarget.ByMark -> {
            nodes.filter { node -> isMarkedElement(node, target.element) }
        }
    }

private fun hasRole(
    node: UiNode,
    role: String?,
): Boolean = role == null || node.role.equals(role, ignoreCase = true)
