package com.mitsinsar.cdb.agent.window

import com.mitsinsar.cdb.agent.filedialog.FileDialogAnswer
import com.mitsinsar.cdb.agent.filedialog.FileDialogFiles
import com.mitsinsar.cdb.agent.filedialog.FilesUpdate
import com.mitsinsar.cdb.agent.filedialog.answerFileDialog
import com.mitsinsar.cdb.agent.filedialog.fileDialogFactsOf
import com.mitsinsar.cdb.agent.screenshot.scaleOf
import com.mitsinsar.cdb.agent.tree.indexShowingWindows
import com.mitsinsar.cdb.agent.tree.titleOf
import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.window.FileDialogInfo
import com.mitsinsar.cdb.protocol.window.WindowKind
import java.awt.AWTEvent
import java.awt.Dialog
import java.awt.FileDialog
import java.awt.Frame
import java.awt.Toolkit
import java.awt.Window
import java.awt.event.WindowEvent
import javax.swing.JMenuBar
import javax.swing.RootPaneContainer

internal class AwtWindowHandle(
    private val window: Window,
    private val post: (AWTEvent) -> Unit,
    private val fileDialogFiles: FileDialogFiles,
) : WindowHandle {
    override val title: String get() = titleOf(window)

    override val kind: WindowKind
        get() =
            when (window) {
                is Dialog -> WindowKind.DIALOG
                is Frame -> WindowKind.FRAME
                else -> WindowKind.WINDOW
            }

    override val bounds: Bounds
        get() = Bounds(window.x.toDouble(), window.y.toDouble(), window.width.toDouble(), window.height.toDouble())

    override val scale: Double get() = scaleOf(window)
    override val isMinimised: Boolean get() = window.hasFrameState(Frame.ICONIFIED)
    override val isMaximised: Boolean get() = window.hasFrameState(Frame.MAXIMIZED_BOTH)
    override val isFocused: Boolean get() = window.isFocused

    override val isResizable: Boolean
        get() =
            when (window) {
                is Frame -> window.isResizable
                is Dialog -> window.isResizable
                else -> false
            }

    override val isModal: Boolean get() = (window as? Dialog)?.isModal ?: false
    override val isFocusable: Boolean get() = (window is Frame || window is Dialog) && window.focusableWindowState
    override val canMinimise: Boolean
        get() = window is Frame && Toolkit.getDefaultToolkit().isFrameStateSupported(Frame.ICONIFIED)
    override val isShowing: Boolean get() = window.isShowing
    override val owner: WindowHandle?
        get() = window.owner?.let { owner -> AwtWindowHandle(owner, post, fileDialogFiles) }
    override val fileDialog: FileDialogInfo? get() = (window as? FileDialog)?.let(::fileDialogFactsOf)
    override val menuBar: JMenuBar? get() = (window as? RootPaneContainer)?.rootPane?.jMenuBar

    override fun moveTo(
        x: Int,
        y: Int,
    ) = window.setLocation(x, y)

    override fun resizeTo(
        width: Int,
        height: Int,
    ) = window.setSize(width, height)

    override fun watchMinimised(): MinimisedWatch {
        val frame = window as? Frame
        val watch = FrameMinimisedWatch(isMinimised) { listener -> frame?.removeWindowStateListener(listener) }
        frame?.addWindowStateListener(watch)
        return watch
    }

    override fun minimise() {
        val frame = window as? Frame ?: return
        frame.extendedState = minimisedState(frame.extendedState)
    }

    override fun restore() {
        (window as? Frame)?.extendedState = Frame.NORMAL
    }

    override fun bringToFrontAndFocus() {
        if (isMinimised) window.leaveMinimised()
        requestAppForeground()
        window.toFront()
        window.requestFocus()
    }

    // Posted rather than dispatched, as the close button's event is, so a "Save changes?" the app shows does not block
    // the command, and the app decides whether the window closes. The window is never disposed here.
    override fun askToClose() = post(WindowEvent(window, WindowEvent.WINDOW_CLOSING))

    override fun answerFileDialog(answer: FileDialogAnswer): FilesUpdate {
        val dialog = window as? FileDialog ?: return FilesUpdate.NOT_SET
        return answerFileDialog(dialog, answer, fileDialogFiles)
    }

    override fun equals(other: Any?): Boolean = other is AwtWindowHandle && other.window === window

    override fun hashCode(): Int = System.identityHashCode(window)
}

private fun Window.leaveMinimised() {
    val frame = this as? Frame ?: return
    frame.extendedState = unminimisedState(frame.extendedState)
}

private fun Window.hasFrameState(state: Int): Boolean {
    val frame = this as? Frame ?: return false
    return hasExtendedState(frame.extendedState, state)
}

internal fun showingWindowHandles(
    post: (AWTEvent) -> Unit,
    fileDialogFiles: FileDialogFiles,
): List<WindowHandle> =
    indexShowingWindows(Window.getWindows().toList()).map { window ->
        AwtWindowHandle(window.value, post, fileDialogFiles)
    }
