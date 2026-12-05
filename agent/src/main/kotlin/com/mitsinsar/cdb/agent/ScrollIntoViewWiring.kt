package com.mitsinsar.cdb.agent

import com.mitsinsar.cdb.agent.input.EdtPaneAim
import com.mitsinsar.cdb.agent.input.PointerEvents
import com.mitsinsar.cdb.agent.input.RecompositionWait
import com.mitsinsar.cdb.agent.input.ScrollIntoView
import com.mitsinsar.cdb.agent.input.WheelSteps
import com.mitsinsar.cdb.agent.input.osName
import com.mitsinsar.cdb.agent.input.wheelRotationPerStep
import com.mitsinsar.cdb.agent.tree.EdtTreeReader
import com.mitsinsar.cdb.agent.tree.findShowingWindow

internal fun systemWheelSteps(
    pointerEvents: PointerEvents,
    recompositionWait: RecompositionWait,
): WheelSteps = WheelSteps(pointerEvents, recompositionWait, wheelRotationPerStep(osName()))

internal fun scrollIntoViewOf(
    sources: ContentSources,
    edtTreeReader: EdtTreeReader,
    pointerEvents: PointerEvents,
): ScrollIntoView {
    val paneAim = EdtPaneAim(sources.edtRunner, pointerEvents, ::findShowingWindow)
    val wheelSteps = systemWheelSteps(pointerEvents, sources.recomposition.recompositionWait.value)
    return ScrollIntoView(edtTreeReader, paneAim, wheelSteps)
}
