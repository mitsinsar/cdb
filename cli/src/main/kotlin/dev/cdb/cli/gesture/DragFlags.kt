package dev.cdb.cli.gesture

import dev.cdb.cli.marks.TargetDraft
import dev.cdb.cli.selector.SelectorNames
import dev.cdb.protocol.request.TapTarget

internal const val TO_MARK_FLAG = "--to-mark"

internal val DRAG_END_FLAGS =
    TapTargetNames(
        SelectorNames("--to", "--to-tag", "--to-contains", "--to-index", "--to-role", "--to-regex"),
        "--to-at",
        TO_MARK_FLAG,
    )

internal data class DragEndFlags(
    val element: TargetDraft?,
    val point: TapTarget.At?,
    val mark: Int? = null,
)

internal fun chooseDragEnd(
    flags: DragEndFlags,
    names: TapTargetNames,
): TapDraftChoice {
    val marked = flags.mark?.let(TargetDraft::Numbered)
    val end = listOfNotNull(flags.element, flags.point?.let(TargetDraft::Given), marked).singleOrNull()
    if (end == null) return TapDraftChoice.Invalid(TapTargetText.needsOneTarget(names))
    return TapDraftChoice.Chosen(end)
}
