package dev.cdb.agent.window

import dev.cdb.protocol.tree.Bounds
import dev.cdb.protocol.window.WindowKind

internal data class FakeWindowState(
    val title: String = "cdb sample",
    val kind: WindowKind = WindowKind.FRAME,
    val bounds: Bounds = Bounds(x = -20_000.0, y = -20_000.0, width = 900.0, height = 400.0),
    val scale: Double = 2.0,
    val isMinimised: Boolean = false,
    val isMaximised: Boolean = false,
    val isFocused: Boolean = false,
    val isResizable: Boolean = false,
    val isModal: Boolean = false,
    val isFocusable: Boolean = true,
    val canMinimise: Boolean = true,
    val isShowing: Boolean = true,
    val takesFocusWhenAsked: Boolean = true,
    val closesWhenAsked: Boolean = true,
)

internal class FakeWindowHandle(
    var state: FakeWindowState = FakeWindowState(),
    override val owner: WindowHandle? = null,
) : WindowHandle {
    val calls = mutableListOf<String>()

    override val title: String get() = state.title
    override val kind: WindowKind get() = state.kind
    override val bounds: Bounds get() = state.bounds
    override val scale: Double get() = state.scale
    override val isMinimised: Boolean get() = state.isMinimised
    override val isMaximised: Boolean get() = state.isMaximised
    override val isFocused: Boolean get() = state.isFocused
    override val isResizable: Boolean get() = state.isResizable
    override val isModal: Boolean get() = state.isModal
    override val isFocusable: Boolean get() = state.isFocusable
    override val canMinimise: Boolean get() = state.canMinimise
    override val isShowing: Boolean get() = state.isShowing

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

    override fun minimise() {
        calls += "minimise"
        state = state.copy(isMinimised = true)
    }

    override fun restore() {
        calls += "restore"
        state = state.copy(isMinimised = false, isMaximised = false)
    }

    override fun bringToFrontAndFocus() {
        calls += "bringToFrontAndFocus"
        state = state.copy(isMinimised = false, isFocused = state.takesFocusWhenAsked)
    }

    override fun askToClose() {
        calls += "askToClose"
        state = state.copy(isShowing = !state.closesWhenAsked)
    }
}
