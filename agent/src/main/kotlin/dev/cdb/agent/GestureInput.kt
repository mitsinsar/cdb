package dev.cdb.agent

import dev.cdb.agent.input.EdtTargetPointer
import dev.cdb.agent.input.PointerEvents
import dev.cdb.agent.input.RecompositionWait
import dev.cdb.agent.tree.EdtTreeReader

internal data class GestureInput(
    val edtTargetPointer: Lazy<EdtTargetPointer>,
    val pointerEvents: Lazy<PointerEvents>,
    val recompositionWait: Lazy<RecompositionWait>,
    val edtTreeReader: Lazy<EdtTreeReader>,
)
