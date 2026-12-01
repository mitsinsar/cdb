package dev.cdb.agent

import dev.cdb.agent.edt.EdtRunner
import dev.cdb.agent.window.RecompositionSettle
import dev.cdb.agent.window.WindowCommandSetup
import dev.cdb.agent.window.WindowWaitClock
import java.awt.AWTEvent
import java.awt.Toolkit
import java.util.concurrent.TimeUnit

internal fun windowCommandSetup(
    edtRunner: EdtRunner,
    recomposition: RecompositionSources,
): WindowCommandSetup =
    WindowCommandSetup(
        edtRunner,
        RecompositionSettle(recomposition.recompositionWait),
        WindowWaitClock(System::nanoTime, TimeUnit.MILLISECONDS::sleep),
        ::postToEventQueue,
    )

private fun postToEventQueue(event: AWTEvent) = Toolkit.getDefaultToolkit().systemEventQueue.postEvent(event)
