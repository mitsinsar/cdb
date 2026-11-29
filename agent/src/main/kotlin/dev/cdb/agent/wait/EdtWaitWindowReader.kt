package dev.cdb.agent.wait

import dev.cdb.agent.edt.EdtOutcome
import dev.cdb.agent.edt.EdtRun
import dev.cdb.agent.edt.EdtRunner
import dev.cdb.agent.internalErrorOf
import dev.cdb.agent.tree.TreeReader
import dev.cdb.agent.tree.indexShowingWindows
import dev.cdb.agent.tree.titleOf
import dev.cdb.protocol.request.WindowSelector
import dev.cdb.protocol.response.AgentError
import java.awt.Window

internal class EdtWaitWindowReader(
    private val edtRunner: EdtRunner,
    private val treeReader: TreeReader,
    private val nanoTime: () -> Long,
) : WaitWindowReader {
    override fun read(
        selector: WindowSelector?,
        policy: WalkPolicy,
    ): WindowCheck =
        when (val outcome = edtRunner.run { run -> readOnEdt(WindowCheckStep(selector, policy, run)) }) {
            is EdtOutcome.Done -> outcome.value
            EdtOutcome.TimedOut -> WindowCheck.Failed(AgentError.Timeout(edtRunner.timeoutMessage))
            is EdtOutcome.Failed -> WindowCheck.Failed(internalErrorOf(outcome.error))
        }

    private fun readOnEdt(step: WindowCheckStep): WindowCheck {
        val startNanos = nanoTime()
        val windows = showingWindows()
        if (step.policy == WalkPolicy.UnlessWindowsAre(windows)) return WindowCheck.Unchanged(nanoTime() - startNanos)
        val read = treeReader.readWindows(step.selector, step.run.deadlineNanos)
        return WindowCheck.Walked(windows, read, nanoTime() - startNanos)
    }

    private fun showingWindows(): List<ShowingWindow> =
        indexShowingWindows(Window.getWindows().toList()).map { window ->
            ShowingWindow(window.value, titleOf(window.value))
        }

    private class WindowCheckStep(
        val selector: WindowSelector?,
        val policy: WalkPolicy,
        val run: EdtRun,
    )
}
