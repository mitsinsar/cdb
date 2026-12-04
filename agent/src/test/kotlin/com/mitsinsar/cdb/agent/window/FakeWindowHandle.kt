package com.mitsinsar.cdb.agent.window

import com.mitsinsar.cdb.agent.filedialog.FileDialogAnswer
import com.mitsinsar.cdb.agent.filedialog.FilesUpdate
import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.window.FileDialogInfo
import com.mitsinsar.cdb.protocol.window.WindowKind
import java.awt.Frame
import javax.swing.JMenuBar

internal data class FakeWindowState(
    val title: String = "cdb sample",
    val kind: WindowKind = WindowKind.FRAME,
    val bounds: Bounds = Bounds(x = -20_000.0, y = -20_000.0, width = 900.0, height = 400.0),
    val scale: Double = 2.0,
    val extendedState: Int = Frame.NORMAL,
    val isFocused: Boolean = false,
    val isResizable: Boolean = false,
    val isModal: Boolean = false,
    val isFocusable: Boolean = true,
    val canMinimise: Boolean = true,
    val isShowing: Boolean = true,
    val takesFocusWhenAsked: Boolean = true,
    val closesWhenAsked: Boolean = true,
    val reportsMinimisedChange: Boolean = true,
    val checksBeforeMinimisedReport: Int = 0,
    val failsToMinimise: Boolean = false,
    val fileDialog: FileDialogInfo? = null,
    val menuBar: JMenuBar? = null,
)

internal class FakeWindowHandle(
    var state: FakeWindowState = FakeWindowState(),
    override val owner: WindowHandle? = null,
) : WindowHandle {
    val calls = mutableListOf<String>()
    val minimisedWatches = mutableListOf<FakeMinimisedWatch>()
    val fileDialogAnswers = mutableListOf<FileDialogAnswer>()

    override val title: String get() = state.title
    override val kind: WindowKind get() = state.kind
    override val bounds: Bounds get() = state.bounds
    override val scale: Double get() = state.scale
    override val isMinimised: Boolean get() = hasExtendedState(state.extendedState, Frame.ICONIFIED)
    override val isMaximised: Boolean get() = hasExtendedState(state.extendedState, Frame.MAXIMIZED_BOTH)
    override val isFocused: Boolean get() = state.isFocused
    override val isResizable: Boolean get() = state.isResizable
    override val isModal: Boolean get() = state.isModal
    override val isFocusable: Boolean get() = state.isFocusable
    override val canMinimise: Boolean get() = state.canMinimise
    override val isShowing: Boolean get() = state.isShowing
    override val fileDialog: FileDialogInfo? get() = state.fileDialog
    override val menuBar: JMenuBar? get() = state.menuBar

    override fun moveTo(
        x: Int,
        y: Int,
    ) {
        calls += "moveTo"
        state = state.copy(bounds = state.bounds.copy(x = x.toDouble(), y = y.toDouble()))
    }

    override fun resizeTo(
        width: Int,
        height: Int,
    ) {
        calls += "resizeTo"
        state = state.copy(bounds = state.bounds.copy(width = width.toDouble(), height = height.toDouble()))
    }

    override fun watchMinimised(): MinimisedWatch = FakeMinimisedWatch(this).also { watch -> minimisedWatches += watch }

    override fun minimise() {
        calls += "minimise"
        check(!state.failsToMinimise) { "The fake frame failed to minimise." }
        state = state.copy(extendedState = minimisedState(state.extendedState))
    }

    override fun restore() {
        calls += "restore"
        state = state.copy(extendedState = Frame.NORMAL)
    }

    override fun bringToFrontAndFocus() {
        calls += "bringToFrontAndFocus"
        state = state.copy(extendedState = unminimisedState(state.extendedState), isFocused = state.takesFocusWhenAsked)
    }

    override fun askToClose() {
        calls += "askToClose"
        state = state.copy(isShowing = !state.closesWhenAsked)
    }

    override fun answerFileDialog(answer: FileDialogAnswer): FilesUpdate {
        fileDialogAnswers += answer
        state = state.copy(isShowing = false)
        return FilesUpdate.SET
    }
}
