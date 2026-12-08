package com.mitsinsar.cdb.agent

import com.mitsinsar.cdb.agent.input.FocusOwner
import com.mitsinsar.cdb.agent.input.FocusSources
import com.mitsinsar.cdb.agent.input.InViewPointer
import com.mitsinsar.cdb.agent.input.SettledClick
import com.mitsinsar.cdb.agent.input.TargetWait
import com.mitsinsar.cdb.agent.tree.TreeReader
import java.util.concurrent.TimeUnit

internal fun systemTargetWait(): TargetWait = TargetWait(System::nanoTime, TimeUnit.NANOSECONDS::sleep)

internal fun focusOwnerOf(
    sources: ContentSources,
    treeReader: TreeReader,
    inViewPointer: InViewPointer,
): FocusOwner {
    val targetWait = systemTargetWait()
    val settledClick = SettledClick(inViewPointer, sources.recomposition.recompositionWait.value, targetWait)
    return FocusOwner(FocusSources(sources.edtRunner, treeReader, targetWait), settledClick)
}
