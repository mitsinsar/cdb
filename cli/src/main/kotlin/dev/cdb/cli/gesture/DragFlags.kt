package dev.cdb.cli.gesture

import dev.cdb.cli.selector.SelectorNames
import dev.cdb.protocol.request.TapTarget

internal val DRAG_END_FLAGS =
    TapTargetNames(
        SelectorNames("--to", "--to-tag", "--to-contains", "--to-index", "--to-role", "--to-regex"),
        "--to-at",
    )

internal data class DragEndFlags(
    val element: TapTarget?,
    val point: TapTarget.At?,
)

internal fun chooseDragEnd(
    flags: DragEndFlags,
    names: TapTargetNames,
): TapTargetChoice {
    val end = listOfNotNull(flags.element, flags.point).singleOrNull()
    if (end == null) return TapTargetChoice.Invalid(TapTargetText.needsOneTarget(names))
    return TapTargetChoice.Chosen(end)
}
