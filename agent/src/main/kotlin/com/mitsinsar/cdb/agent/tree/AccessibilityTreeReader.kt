package com.mitsinsar.cdb.agent.tree

import com.mitsinsar.cdb.agent.filedialog.fileDialogTree
import com.mitsinsar.cdb.agent.filedialog.isFileDialog
import com.mitsinsar.cdb.protocol.request.WindowSelector
import com.mitsinsar.cdb.protocol.tree.WindowTree
import java.awt.Window

internal fun interface TreeReader {
    fun readWindows(
        selector: WindowSelector?,
        answerDeadlineNanos: Long,
    ): WindowRead
}

internal class AccessibilityTreeReader(
    private val semanticsReader: SemanticsReader,
    private val nanoTime: () -> Long,
) : TreeReader {
    override fun readWindows(
        selector: WindowSelector?,
        answerDeadlineNanos: Long,
    ): WindowRead {
        val showingWindows = indexShowingWindows(Window.getWindows().toList())
        return when (val selection = selectWindows(showingWindows, selector)) {
            is WindowSelection.Selected -> readSelected(selection.windows, answerDeadlineNanos)
            is WindowSelection.NoMatch -> WindowRead.NoWindowMatches(selection.showingTitles)
        }
    }

    private fun readSelected(
        windows: List<IndexedValue<Window>>,
        answerDeadlineNanos: Long,
    ): WindowRead.Windows {
        val walker = AccessibleTreeWalker(semanticsReader, WalkBudget.endingBefore(answerDeadlineNanos, nanoTime))
        val trees = windows.mapNotNull { window -> readWindow(window, walker) }
        return WindowRead.Windows(
            trees,
            hasTestTags = !semanticsReader.isSemanticsUnavailable,
            isComplete = walker.isComplete,
            isFocusBeingAnnounced = walker.isFocusBeingAnnounced,
        )
    }

    private fun readWindow(
        window: IndexedValue<Window>,
        walker: AccessibleTreeWalker,
    ): WindowTree? {
        if (isFileDialog(window.value)) return fileDialogTree(window.index, titleOf(window.value))
        val windowOrigin = readLocationOnScreen(window.value::getLocationOnScreen) ?: return null
        val root = walker.walk(WalkTarget(window.value, window.index, windowOrigin)) ?: return null
        return WindowTree(window.index, titleOf(window.value), withRowsOutsideScrollPanesNotShowing(root))
    }
}
