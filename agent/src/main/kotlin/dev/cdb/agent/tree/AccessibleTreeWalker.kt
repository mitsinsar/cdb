package dev.cdb.agent.tree

import dev.cdb.protocol.tree.Bounds
import dev.cdb.protocol.tree.UiNode
import java.awt.Point
import javax.accessibility.Accessible
import javax.accessibility.AccessibleContext
import javax.accessibility.AccessibleEditableText
import javax.accessibility.AccessibleRole

internal const val MAX_TREE_DEPTH = 200
private val emptyBounds = Bounds(x = 0.0, y = 0.0, width = 0.0, height = 0.0)

internal data class WalkTarget(
    val root: Accessible,
    val windowIndex: Int,
    val windowOrigin: Point,
)

internal class AccessibleTreeWalker(
    private val semanticsReader: SemanticsReader,
    private val budget: WalkBudget,
) {
    private var isCutShort = false
    private var hasSeenFocusAnnouncement = false

    val isComplete: Boolean get() = !isCutShort

    val isFocusBeingAnnounced: Boolean get() = hasSeenFocusAnnouncement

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
        if (budget.isSpent()) {
            isCutShort = true
            return null
        }
        if (budget.hasVisited(context)) return null
        budget.markVisited(context)
        if (isAnnouncingFocus(accessible, context)) hasSeenFocusAnnouncement = true
        val role = context.accessibleRole
        val semantics = semanticsReader.read(accessible)
        return UiNode(
            role = roleNameOf(role),
            name = nameOf(semantics, context.accessibleName, role),
            description = context.accessibleDescription,
            states = nodeStatesOf(context.accessibleStateSet),
            value = readValue(context, role),
            bounds = readBounds(context, target.windowOrigin),
            testTag = (semantics as? NodeSemantics.Read)?.testTag,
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
        val childCount = context.accessibleChildrenCount
        val childReads =
            (0 until childCount)
                .asSequence()
                .takeWhile { !budget.isSpent() }
                .map { index -> context.getAccessibleChild(index) }
                .map { child -> child?.let { present -> readNodeOrSkip(present, target, depth) } }
                .toList()
        if (childReads.size < childCount) isCutShort = true
        return childReads.filterNotNull()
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
