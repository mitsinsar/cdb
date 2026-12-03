package com.mitsinsar.cdb.agent

import com.mitsinsar.cdb.agent.edt.EdtRunner
import com.mitsinsar.cdb.agent.input.RecompositionWait
import com.mitsinsar.cdb.agent.wait.ComposeRecomposers
import com.mitsinsar.cdb.agent.wait.ComposeWindowClassLoader
import java.util.concurrent.TimeUnit

internal class RecompositionSources(
    edtRunner: EdtRunner,
) {
    val recomposers: Lazy<ComposeRecomposers> = lazy { ComposeRecomposers(ComposeWindowClassLoader(edtRunner)::find) }
    val recompositionWait: Lazy<RecompositionWait> =
        lazy { RecompositionWait(recomposers.value, System::nanoTime, TimeUnit.NANOSECONDS::sleep) }
}
