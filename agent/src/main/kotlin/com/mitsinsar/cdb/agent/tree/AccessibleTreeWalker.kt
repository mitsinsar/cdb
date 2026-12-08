package com.mitsinsar.cdb.agent.tree

import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.tree.NodeLayer
import com.mitsinsar.cdb.protocol.tree.NodeState
import com.mitsinsar.cdb.protocol.tree.UiNode
import java.awt.Point
import javax.accessibility.Accessible
import javax.accessibility.AccessibleContext
import javax.accessibility.AccessibleEditableText
import javax.accessibility.AccessibleRole
import javax.swing.JMenuBar

internal const val MAX_TREE_DEPTH = 200
private val emptyBounds = Bounds(x = 0.0, y = 0.0, width = 0.0, height = 0.0)

internal data class WalkTarget(
    val root: Accessible,
    val windowIndex: Int,
    val windowOrigin: Point,
)

private data class WalkPosition(
    val target: WalkTarget,
    val depth: Int,
    val layer: NodeLayer?,
    val isInMenuBar: Boolean,
)

internal class AccessibleTreeWalker(
    private val semanticsReader: SemanticsReader,
    private val budget: WalkBudget,
) {
    private var isCutShort = false
    private var layerCount = 0
    private var hasSeenFocusAnnouncement = false

    val isComplete: Boolean get() = !isCutShort

    val isFocusBeingAnnounced: Boolean get() = hasSeenFocusAnnouncement

    fun walk(target: WalkTarget): UiNode? {
        layerCount = 0
        return readNodeOrSkip(
            target.root,
            WalkPosition(target, depth = 0, layer = null, isInMenuBar = false),
        )?.node?.let(::inDrawingOrder)
    }

    private fun readNodeOrSkip(
        accessible: Accessible,
        position: WalkPosition,
    ): ReadNode? =
        try {
            readNode(accessible, position)
        } catch (ignoredUnreadableNode: RuntimeException) {
            null
        }

    private fun readNode(
        accessible: Accessible,
        position: WalkPosition,
    ): ReadNode? {
        val context = accessible.accessibleContext ?: return null
        if (budget.isSpent()) {
            isCutShort = true
            return null
        }
        if (budget.hasVisited(context)) return null
        budget.markVisited(context)
        if (isAnnouncingFocus(accessible, context)) hasSeenFocusAnnouncement = true
        return readVisitedNode(accessible, context, position)
    }

    private fun readVisitedNode(
        accessible: Accessible,
        context: AccessibleContext,
        position: WalkPosition,
    ): ReadNode {
        val role = context.accessibleRole
        val semantics = semanticsReader.read(accessible)
        val semanticsRead = semantics as? NodeSemantics.Read
        val roleName = nodeRoleNameOf(roleNameOf(role), semanticsRead)
        val composeCheckStates = composeCheckStatesOf(semanticsRead)
        val layer = enterLayer(semantics, position.layer)
        val target = position.target
        val node =
            UiNode(
                role = roleName,
                name = nameOf(semantics, context.accessibleName, role),
                description = context.accessibleDescription,
                states =
                    withCheckStates(componentStatesOf(accessible, context.accessibleStateSet), composeCheckStates) +
                        menuBarStatesOf(position),
                value = readValue(context, role),
                bounds = readBounds(context, target.windowOrigin),
                testTag = semanticsRead?.testTag,
                windowIndex = target.windowIndex,
                children = readChildren(context, childPosition(accessible, position, layer)),
                layer = layer,
            )
        return ReadNode(node, hasComposeCheckState = composeCheckStates.isNotEmpty())
    }

    private fun childPosition(
        accessible: Accessible,
        position: WalkPosition,
        layer: NodeLayer?,
    ): WalkPosition {
        val isInMenuBar = position.isInMenuBar || accessible is JMenuBar
        return WalkPosition(position.target, position.depth + 1, layer, isInMenuBar)
    }

    private fun menuBarStatesOf(position: WalkPosition): Set<NodeState> {
        if (!position.isInMenuBar) return emptySet()
        return setOf(NodeState.IN_MENU_BAR)
    }

    private fun enterLayer(
        semantics: NodeSemantics,
        outer: NodeLayer?,
    ): NodeLayer? {
        val kind = (semantics as? NodeSemantics.Read)?.layerKind ?: return outer
        layerCount += 1
        return NodeLayer(layerCount, kind)
    }

    private fun readChildren(
        context: AccessibleContext,
        position: WalkPosition,
    ): List<UiNode> {
        if (position.depth > MAX_TREE_DEPTH) return emptyList()
        val childCount = context.accessibleChildrenCount
        val childReads =
            (0 until childCount)
                .asSequence()
                .takeWhile { !budget.isSpent() }
                .map { index -> context.getAccessibleChild(index) }
                .map { child -> child?.let { present -> readNodeOrSkip(present, position) } }
                .toList()
        if (childReads.size < childCount) isCutShort = true
        return withToggleLabels(childReads.filterNotNull())
    }

    private fun readValue(
        context: AccessibleContext,
        role: AccessibleRole?,
    ): String? {
        if (role == AccessibleRole.PASSWORD_TEXT) return MASKED_VALUE
        val numericValue = context.accessibleValue?.currentAccessibleValue
        if (numericValue != null) return numericValue.toString()
        val text = context.accessibleText as? AccessibleEditableText ?: return null
        return text.getTextRange(0, text.charCount)
    }

    private fun readBounds(
        context: AccessibleContext,
        windowOrigin: Point,
    ): Bounds {
        val component = context.accessibleComponent ?: return emptyBounds
        val location = readLocationOnScreen(component::getLocationOnScreen) ?: return emptyBounds
        val size = component.size ?: return emptyBounds
        return Bounds(
            x = (location.x - windowOrigin.x).toDouble(),
            y = (location.y - windowOrigin.y).toDouble(),
            width = size.width.toDouble(),
            height = size.height.toDouble(),
        )
    }
}
