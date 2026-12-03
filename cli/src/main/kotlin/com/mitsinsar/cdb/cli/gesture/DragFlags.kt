package com.mitsinsar.cdb.cli.gesture

import com.mitsinsar.cdb.cli.marks.TargetDraft
import com.mitsinsar.cdb.cli.selector.SelectorNames
import com.mitsinsar.cdb.protocol.request.TapTarget

internal const val TO_MARK_FLAG = "--to-mark"
internal const val VIA_FLAG = "--via"
internal const val DRAG_STEPS_FLAG = "--steps"

internal val DRAG_END_FLAGS =
    TapTargetNames(
        SelectorNames("--to", "--to-tag", "--to-contains", "--to-index", "--to-role", "--to-regex"),
        "--to-at",
        TO_MARK_FLAG,
    )

internal data class DragEndFlags(
    val element: TargetDraft?,
    val point: TapTarget.At?,
)

internal fun chooseDragEnd(
    flags: DragEndFlags,
    names: TapTargetNames,
): TapDraftChoice {
    val end = listOfNotNull(flags.element, flags.point?.let(TargetDraft::Given)).singleOrNull()
    if (end == null) return TapDraftChoice.Invalid(TapTargetText.needsOneTarget(names))
    return TapDraftChoice.Chosen(end)
}
