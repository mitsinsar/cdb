package com.mitsinsar.cdb.agent.window

internal class FakeMinimisedWatch(
    private val window: FakeWindowHandle,
) : MinimisedWatch {
    var isStopped = false
        private set
    private var checks = 0

    override fun hasReached(isMinimised: Boolean): Boolean {
        checks += 1
        val hasReported = window.state.reportsMinimisedChange && checks > window.state.checksBeforeMinimisedReport
        return hasReported && window.isMinimised == isMinimised
    }

    override fun stop() {
        isStopped = true
    }
}
