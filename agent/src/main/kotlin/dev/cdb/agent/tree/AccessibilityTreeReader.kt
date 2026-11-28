package dev.cdb.agent.tree

import dev.cdb.protocol.request.WindowSelector
import dev.cdb.protocol.tree.Bounds
import dev.cdb.protocol.tree.UiNode
import dev.cdb.protocol.tree.WindowTree
import java.awt.IllegalComponentStateException
import java.awt.Point
import java.awt.Window
import java.util.Locale
import javax.accessibility.Accessible
import javax.accessibility.AccessibleContext
import javax.accessibility.AccessibleEditableText
import javax.accessibility.AccessibleRole

internal const val MAX_TREE_DEPTH = 200
private const val UNKNOWN_ROLE = "unknown"
private val emptyBounds = Bounds(x = 0.0, y = 0.0, width = 0.0, height = 0.0)

internal fun interface TreeReader {
    fun readWindows(selector: WindowSelector?): List<WindowTree>
}

internal fun interface TestTagReader {
    fun readTag(accessible: Accessible): String?
}

internal class AccessibilityTreeReader(
    private val tagReader: TestTagReader,
) : TreeReader {
    override fun readWindows(selector: WindowSelector?): List<WindowTree> {
        val showingWindows = indexShowingWindows(Window.getWindows().toList())
        return selectWindows(showingWindows, selector).mapNotNull(::readWindow)
    }

    private fun readWindow(window: IndexedValue<Window>): WindowTree? {
        val windowOrigin = locationOnScreenOf(window.value) ?: return null
        val scope = WalkScope(window.index, windowOrigin)
        val root = readNodeOrSkip(window.value, scope, depth = 0) ?: return null
        return WindowTree(window.index, titleOf(window.value), root)
    }

    private fun locationOnScreenOf(window: Window): Point? =
        try {
            window.locationOnScreen
        } catch (ignoredHiddenWindow: IllegalComponentStateException) {
            null
        }

    private fun readNodeOrSkip(
        accessible: Accessible,
        scope: WalkScope,
        depth: Int,
    ): UiNode? =
        try {
            readNode(accessible, scope, depth)
        } catch (ignoredUnreadableNode: RuntimeException) {
            null
        }

    private fun readNode(
        accessible: Accessible,
        scope: WalkScope,
        depth: Int,
    ): UiNode? {
        val context = accessible.accessibleContext ?: return null
        val role = context.accessibleRole
        return UiNode(
            role = role?.toDisplayString(Locale.ENGLISH) ?: UNKNOWN_ROLE,
            name = context.accessibleName,
            description = context.accessibleDescription,
            states = nodeStatesOf(context.accessibleStateSet),
            value = readValue(context, role),
            bounds = readBounds(context, scope.windowOrigin),
            testTag = tagReader.readTag(accessible),
            windowIndex = scope.windowIndex,
            children = readChildren(context, scope, depth + 1),
        )
    }

    private fun readChildren(
        context: AccessibleContext,
        scope: WalkScope,
        depth: Int,
    ): List<UiNode> {
        if (depth > MAX_TREE_DEPTH) return emptyList()
        return (0 until context.accessibleChildrenCount).mapNotNull { index ->
            context.getAccessibleChild(index)?.let { child -> readNodeOrSkip(child, scope, depth) }
        }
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

    private data class WalkScope(
        val windowIndex: Int,
        val windowOrigin: Point,
    )
}
