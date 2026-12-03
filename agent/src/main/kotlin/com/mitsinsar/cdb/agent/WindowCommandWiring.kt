package com.mitsinsar.cdb.agent

import com.mitsinsar.cdb.agent.edt.EdtRunner
import com.mitsinsar.cdb.agent.window.RecompositionSettle
import com.mitsinsar.cdb.agent.window.WindowCommandSetup
import com.mitsinsar.cdb.agent.window.WindowWaitClock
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
