package dev.cdb.cli.gesture

import dev.cdb.cli.marks.TargetDraft

internal data class DragEnds(
    val from: TargetDraft,
    val to: TargetDraft,
)
