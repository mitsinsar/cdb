package com.mitsinsar.cdb.cli.gesture

import com.mitsinsar.cdb.cli.marks.TargetDraft

internal data class DragEnds(
    val from: TargetDraft,
    val to: TargetDraft,
)
