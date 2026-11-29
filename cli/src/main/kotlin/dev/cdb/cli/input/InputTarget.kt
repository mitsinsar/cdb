package dev.cdb.cli.input

import dev.cdb.cli.InputText
import dev.cdb.cli.selector.ElementSelector
import dev.cdb.protocol.request.TapTarget

internal data class TargetFlags(
    val textFlag: String,
    val tagFlag: String,
    val textHelp: String,
    val tagHelp: String,
)

internal val INTO_FLAGS =
    TargetFlags("--into", "--into-tag", InputText.INTO_OPTION_HELP, InputText.INTO_TAG_OPTION_HELP)
internal val ON_FLAGS = TargetFlags("--on", "--on-tag", InputText.ON_OPTION_HELP, InputText.ON_TAG_OPTION_HELP)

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
    flags: TargetFlags,
): InputTargetChoice {
    val hasTarget = selector.text != null || selector.tag != null
    if (selector.text != null && selector.tag != null) {
        return InputTargetChoice.Invalid(InputText.oneTargetAtMost(flags.textFlag, flags.tagFlag))
    }
    if (selector.isSubstringMatch && selector.text == null) {
        return InputTargetChoice.Invalid(InputText.containsNeedsText(flags.textFlag))
    }
    if (selector.index != null && !hasTarget) {
        return InputTargetChoice.Invalid(InputText.indexNeedsTarget(flags.textFlag, flags.tagFlag))
    }
    return InputTargetChoice.Chosen(selector.textTarget() ?: selector.tagTarget())
}
