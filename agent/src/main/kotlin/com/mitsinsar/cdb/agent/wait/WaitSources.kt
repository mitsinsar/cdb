package com.mitsinsar.cdb.agent.wait

internal class WaitSources(
    val windowReader: WaitWindowReader,
    val recomposerState: RecomposerState,
    val clock: WaitClock,
)
