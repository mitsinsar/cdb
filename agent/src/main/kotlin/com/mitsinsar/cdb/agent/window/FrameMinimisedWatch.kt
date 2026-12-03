package com.mitsinsar.cdb.agent.window

import java.awt.Frame
import java.awt.event.WindowEvent
import java.awt.event.WindowStateListener

// Frame.extendedState changes as soon as it is set, but macOS minimises and restores later, at the end of its
// animation, and then sets the state again. Only the state change the system reports says the window got there.
internal class FrameMinimisedWatch(
    wasMinimised: Boolean,
    private val stopWatching: (WindowStateListener) -> Unit,
) : MinimisedWatch,
    WindowStateListener {
    @Volatile
    private var reportedMinimised = wasMinimised

    override fun windowStateChanged(event: WindowEvent) = report(event.newState)

    fun report(extendedState: Int) {
        reportedMinimised = hasExtendedState(extendedState, Frame.ICONIFIED)
    }

    override fun hasReached(isMinimised: Boolean): Boolean = reportedMinimised == isMinimised

    override fun stop() = stopWatching(this)
}
