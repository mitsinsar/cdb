package com.mitsinsar.cdb.agent

import com.mitsinsar.cdb.agent.input.EdtTargetPointer
import com.mitsinsar.cdb.agent.input.InViewPointer
import com.mitsinsar.cdb.agent.input.PointerEvents
import com.mitsinsar.cdb.agent.input.RecompositionWait
import com.mitsinsar.cdb.agent.input.ScrollIntoView
import com.mitsinsar.cdb.agent.tree.EdtTreeReader

internal data class GestureInput(
    val edtTargetPointer: Lazy<EdtTargetPointer>,
    val pointerEvents: Lazy<PointerEvents>,
    val recompositionWait: Lazy<RecompositionWait>,
    val edtTreeReader: Lazy<EdtTreeReader>,
    val scrollIntoView: Lazy<ScrollIntoView>,
    val inViewPointer: Lazy<InViewPointer>,
)
