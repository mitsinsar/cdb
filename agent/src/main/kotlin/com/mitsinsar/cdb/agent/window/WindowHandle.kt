package com.mitsinsar.cdb.agent.window

import com.mitsinsar.cdb.agent.filedialog.FileDialogAnswer
import com.mitsinsar.cdb.agent.filedialog.FilesUpdate
import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.window.FileDialogInfo
import com.mitsinsar.cdb.protocol.window.WindowKind
import javax.swing.JMenuBar

internal interface WindowHandle {
    val title: String
    val kind: WindowKind
    val bounds: Bounds
    val scale: Double
    val isMinimised: Boolean
    val isMaximised: Boolean
    val isFocused: Boolean
    val isResizable: Boolean
    val isModal: Boolean
    val isFocusable: Boolean
    val canMinimise: Boolean
    val isShowing: Boolean
    val owner: WindowHandle?
    val fileDialog: FileDialogInfo?
    val menuBar: JMenuBar?

    fun moveTo(
        x: Int,
        y: Int,
    )

    fun resizeTo(
        width: Int,
        height: Int,
    )

    fun watchMinimised(): MinimisedWatch

    fun minimise()

    fun restore()

    fun bringToFrontAndFocus()

    fun askToClose()

    fun answerFileDialog(answer: FileDialogAnswer): FilesUpdate
}
