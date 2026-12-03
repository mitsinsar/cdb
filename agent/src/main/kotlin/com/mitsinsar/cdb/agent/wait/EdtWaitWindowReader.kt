package com.mitsinsar.cdb.agent.wait

import com.mitsinsar.cdb.agent.agentErrorOf
import com.mitsinsar.cdb.agent.edt.EdtOutcome
import com.mitsinsar.cdb.agent.edt.EdtRun
import com.mitsinsar.cdb.agent.edt.EdtRunner
import com.mitsinsar.cdb.agent.tree.TreeReader
import com.mitsinsar.cdb.agent.tree.indexShowingWindows
import com.mitsinsar.cdb.agent.tree.titleOf
import com.mitsinsar.cdb.protocol.request.WindowSelector
import com.mitsinsar.cdb.protocol.response.AgentError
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
            is EdtOutcome.Failed -> WindowCheck.Failed(agentErrorOf(outcome.error))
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
