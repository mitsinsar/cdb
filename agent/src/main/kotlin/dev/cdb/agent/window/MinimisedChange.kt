package dev.cdb.agent.window

import dev.cdb.agent.edt.toOutcome
import dev.cdb.protocol.request.WindowChange
import dev.cdb.protocol.response.Response.Outcome

internal class MinimisedChange(
    private val setup: WindowCommandSetup,
    private val windowWait: WindowWait,
) {
    private val edtRunner = setup.edtRunner

    fun applyAndDescribe(
        window: WindowHandle,
        change: WindowChange,
        describe: () -> Outcome,
    ): Outcome =
        setup.settle
            .awaitAfter { edtRunner.run { watchAndApply(window, change) } }
            .toOutcome(edtRunner.timeoutMessage) { watch ->
                awaitReport(watch, isMinimisedAfter = change == WindowChange.Minimise, describe)
            }

    private fun awaitReport(
        watch: MinimisedWatch,
        isMinimisedAfter: Boolean,
        describe: () -> Outcome,
    ): Outcome {
        val report = windowWait.awaitUntil(WINDOW_STATE_WAIT_MS) { watch.hasReached(isMinimisedAfter) }
        watch.stop()
        return report.toOutcome(edtRunner.timeoutMessage) { describe() }
    }
}

private fun watchAndApply(
    window: WindowHandle,
    change: WindowChange,
): MinimisedWatch {
    val watch = window.watchMinimised()
    runCatching { applyEffect(window, change) }.onFailure { watch.stop() }.getOrThrow()
    return watch
}
