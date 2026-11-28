package dev.cdb.agent.tree

import dev.cdb.protocol.request.WindowSelector
import dev.cdb.protocol.tree.WindowTree
import java.awt.IllegalComponentStateException
import java.awt.Point
import java.awt.Window
import javax.accessibility.Accessible

internal fun interface TreeReader {
    fun readWindows(selector: WindowSelector?): List<WindowTree>
}

internal fun interface TestTagReader {
    fun readTag(accessible: Accessible): String?
}

internal class AccessibilityTreeReader(
    private val tagReader: TestTagReader,
    private val walkLimits: WalkLimits,
) : TreeReader {
    override fun readWindows(selector: WindowSelector?): List<WindowTree> {
        val walker = AccessibleTreeWalker(tagReader, WalkBudget.start(walkLimits))
        val showingWindows = indexShowingWindows(Window.getWindows().toList())
        return selectWindows(showingWindows, selector).mapNotNull { window -> readWindow(window, walker) }
    }

    private fun readWindow(
        window: IndexedValue<Window>,
        walker: AccessibleTreeWalker,
    ): WindowTree? {
        val windowOrigin = locationOnScreenOf(window.value) ?: return null
        val root = walker.walk(WalkTarget(window.value, window.index, windowOrigin)) ?: return null
        return WindowTree(window.index, titleOf(window.value), root)
    }

    private fun locationOnScreenOf(window: Window): Point? =
        try {
            window.locationOnScreen
        } catch (ignoredHiddenWindow: IllegalComponentStateException) {
            null
        }
}
