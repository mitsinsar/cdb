package com.mitsinsar.cdb.agent.window

import com.mitsinsar.cdb.agent.edt.toOutcome
import com.mitsinsar.cdb.protocol.request.WindowChange
import com.mitsinsar.cdb.protocol.response.Response.Outcome

internal class MinimisedChange(
    private val setup: WindowCommandSetup,
    private val windowWait: WindowWait,
) {
    private val edtRunner = setup.edtRunner

    fun applyAndDescribe(
        window: WindowHandle,
        change: WindowChange,
        describe: () -> Outcome,
    ): Outcome {
        val request = MinimisedRequest(window, change, describe)
        return edtRunner.run { window.watchMinimised() }.toOutcome(edtRunner.timeoutMessage) { watch ->
            applyWhileWatching(request, watch)
        }
    }

    private fun applyWhileWatching(
        request: MinimisedRequest,
        watch: MinimisedWatch,
    ): Outcome =
        try {
            setup.settle
                .awaitAfter { edtRunner.run { applyEffect(request.window, request.change) } }
                .toOutcome(edtRunner.timeoutMessage) { awaitReport(request, watch) }
        } finally {
            watch.stop()
        }

    private fun awaitReport(
        request: MinimisedRequest,
        watch: MinimisedWatch,
    ): Outcome {
        val isMinimisedAfter = request.change == WindowChange.Minimise
        return windowWait
            .awaitUntil(WINDOW_STATE_WAIT_MS) { watch.hasReached(isMinimisedAfter) }
            .toOutcome(edtRunner.timeoutMessage) { request.describe() }
    }
}

private data class MinimisedRequest(
    val window: WindowHandle,
    val change: WindowChange,
    val describe: () -> Outcome,
)
