package dev.cdb.cli.gesture

import dev.cdb.cli.selector.CONTAINS_FLAG
import dev.cdb.cli.selector.ElementSelector
import dev.cdb.cli.selector.INDEX_FLAG
import dev.cdb.cli.selector.REGEX_FLAG
import dev.cdb.cli.selector.ROLE_FLAG
import dev.cdb.cli.selector.SelectorNames
import dev.cdb.cli.selector.TEXT_ARGUMENT
import dev.cdb.cli.selector.selectorProblem
import dev.cdb.protocol.request.TapTarget

internal const val MARK_FLAG = "--mark"

internal data class TapTargetNames(
    val selector: SelectorNames,
    val at: String,
    val mark: String? = null,
)

internal val TAP_FLAGS =
    TapTargetNames(
        SelectorNames(TEXT_ARGUMENT, "--tag", CONTAINS_FLAG, INDEX_FLAG, ROLE_FLAG, REGEX_FLAG),
        "--at",
        MARK_FLAG,
    )

internal sealed interface TapTargetChoice {
    data class Chosen(
        val target: TapTarget,
    ) : TapTargetChoice

    data class Invalid(
        val problem: String,
    ) : TapTargetChoice
}

internal fun chooseTapTarget(
    selector: ElementSelector,
    point: TapTarget.At?,
    names: TapTargetNames,
): TapTargetChoice {
    val targets = listOfNotNull(selector.textTarget(), selector.tagTarget(), selector.roleTarget(), point)
    val target = targets.singleOrNull() ?: return TapTargetChoice.Invalid(TapTargetText.needsOneTarget(names))
    selectorProblem(selector, names.selector)?.let { problem -> return TapTargetChoice.Invalid(problem) }
    if (selector.index != null && target is TapTarget.At) {
        return TapTargetChoice.Invalid(TapTargetText.indexNeedsAnElement(names))
    }
    return TapTargetChoice.Chosen(target)
}
