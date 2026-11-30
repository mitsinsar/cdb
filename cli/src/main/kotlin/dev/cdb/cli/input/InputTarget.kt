package dev.cdb.cli.input

import dev.cdb.cli.InputText
import dev.cdb.cli.selector.CONTAINS_FLAG
import dev.cdb.cli.selector.ElementSelector
import dev.cdb.cli.selector.INDEX_FLAG
import dev.cdb.cli.selector.SelectorNames
import dev.cdb.cli.selector.SelectorText
import dev.cdb.protocol.request.TapTarget

internal data class TargetFlags(
    val names: SelectorNames,
    val textHelp: String,
    val tagHelp: String,
    val indexHelp: String,
)

internal val INTO_FLAGS =
    TargetFlags(
        SelectorNames("--into", "--into-tag", CONTAINS_FLAG, INDEX_FLAG),
        InputText.INTO_OPTION_HELP,
        InputText.INTO_TAG_OPTION_HELP,
        SelectorText.INDEX_OPTION_HELP,
    )
internal val ON_FLAGS =
    TargetFlags(
        SelectorNames("--on", "--on-tag", CONTAINS_FLAG, INDEX_FLAG),
        InputText.ON_OPTION_HELP,
        InputText.ON_TAG_OPTION_HELP,
        SelectorText.INDEX_OPTION_HELP,
    )

internal sealed interface InputTargetChoice {
    data class Chosen(
        val target: TapTarget?,
    ) : InputTargetChoice

    data class Invalid(
        val problem: String,
    ) : InputTargetChoice
}

internal fun chooseInputTarget(
    selector: ElementSelector,
    names: SelectorNames,
): InputTargetChoice {
    val hasTarget = selector.text != null || selector.tag != null
    if (selector.text != null && selector.tag != null) {
        return InputTargetChoice.Invalid(InputText.oneTargetAtMost(names))
    }
    if (selector.isSubstringMatch && selector.text == null) {
        return InputTargetChoice.Invalid(InputText.containsNeedsText(names))
    }
    if (selector.index != null && !hasTarget) {
        return InputTargetChoice.Invalid(InputText.indexNeedsTarget(names))
    }
    return InputTargetChoice.Chosen(selector.textTarget() ?: selector.tagTarget())
}
