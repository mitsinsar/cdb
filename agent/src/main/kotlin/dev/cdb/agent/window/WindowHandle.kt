package dev.cdb.agent.window

import dev.cdb.protocol.tree.Bounds
import dev.cdb.protocol.window.WindowKind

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
}
