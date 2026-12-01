package dev.cdb.agent

import dev.cdb.agent.edt.EdtRunner
import dev.cdb.agent.input.RecompositionWait
import dev.cdb.agent.wait.ComposeRecomposers
import dev.cdb.agent.wait.ComposeWindowClassLoader
import java.util.concurrent.TimeUnit

internal class RecompositionSources(
    edtRunner: EdtRunner,
) {
    val recomposers: Lazy<ComposeRecomposers> = lazy { ComposeRecomposers(ComposeWindowClassLoader(edtRunner)::find) }
    val recompositionWait: Lazy<RecompositionWait> =
        lazy { RecompositionWait(recomposers.value, System::nanoTime, TimeUnit.NANOSECONDS::sleep) }
}
