package dev.cdb.agent.tree

import dev.cdb.protocol.tree.Bounds
import dev.cdb.protocol.tree.UiNode
import java.awt.Point
import java.util.Locale
import javax.accessibility.Accessible
import javax.accessibility.AccessibleContext
import javax.accessibility.AccessibleEditableText
import javax.accessibility.AccessibleRole

internal const val MAX_TREE_DEPTH = 200
private const val UNKNOWN_ROLE = "unknown"
private val emptyBounds = Bounds(x = 0.0, y = 0.0, width = 0.0, height = 0.0)

internal data class WalkTarget(
    val root: Accessible,
    val windowIndex: Int,
    val windowOrigin: Point,
)

internal class AccessibleTreeWalker(
    private val tagReader: TestTagReader,
    private val budget: WalkBudget,
) {
    fun walk(target: WalkTarget): UiNode? = readNodeOrSkip(target.root, target, depth = 0)

    private fun readNodeOrSkip(
        accessible: Accessible,
        target: WalkTarget,
        depth: Int,
    ): UiNode? =
        try {
            readNode(accessible, target, depth)
        } catch (ignoredUnreadableNode: RuntimeException) {
            null
        }

    private fun readNode(
        accessible: Accessible,
        target: WalkTarget,
        depth: Int,
    ): UiNode? {
        val context = accessible.accessibleContext ?: return null
        if (!budget.canVisit(context)) return null
        budget.markVisited(context)
        val role = context.accessibleRole
        return UiNode(
            role = role?.toDisplayString(Locale.ENGLISH) ?: UNKNOWN_ROLE,
            name = context.accessibleName,
            description = context.accessibleDescription,
            states = nodeStatesOf(context.accessibleStateSet),
            value = readValue(context, role),
            bounds = readBounds(context, target.windowOrigin),
            testTag = tagReader.readTag(accessible),
            windowIndex = target.windowIndex,
            children = readChildren(context, target, depth + 1),
        )
    }

    private fun readChildren(
        context: AccessibleContext,
        target: WalkTarget,
        depth: Int,
    ): List<UiNode> {
        if (depth > MAX_TREE_DEPTH) return emptyList()
        return (0 until context.accessibleChildrenCount)
            .asSequence()
            .takeWhile { !budget.isSpent() }
            .mapNotNull { index -> context.getAccessibleChild(index) }
            .mapNotNull { child -> readNodeOrSkip(child, target, depth) }
            .toList()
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
        val location = component.locationOnScreen ?: return emptyBounds
        val size = component.size ?: return emptyBounds
        return Bounds(
            x = (location.x - windowOrigin.x).toDouble(),
            y = (location.y - windowOrigin.y).toDouble(),
            width = size.width.toDouble(),
            height = size.height.toDouble(),
        )
    }
}
