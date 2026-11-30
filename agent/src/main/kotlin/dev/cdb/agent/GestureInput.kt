package dev.cdb.agent

import dev.cdb.agent.input.EdtTargetPointer
import dev.cdb.agent.input.PointerEvents
import dev.cdb.agent.input.RecompositionWait

internal data class GestureInput(
    val edtTargetPointer: Lazy<EdtTargetPointer>,
    val pointerEvents: Lazy<PointerEvents>,
    val recompositionWait: Lazy<RecompositionWait>,
)
