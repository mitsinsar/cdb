package com.mitsinsar.cdb.cli.input

import com.mitsinsar.cdb.cli.InputText
import com.mitsinsar.cdb.cli.PasteText
import com.mitsinsar.cdb.cli.selector.CONTAINS_FLAG
import com.mitsinsar.cdb.cli.selector.ElementSelector
import com.mitsinsar.cdb.cli.selector.INDEX_FLAG
import com.mitsinsar.cdb.cli.selector.REGEX_FLAG
import com.mitsinsar.cdb.cli.selector.ROLE_FLAG
import com.mitsinsar.cdb.cli.selector.SelectorNames
import com.mitsinsar.cdb.cli.selector.SelectorText
import com.mitsinsar.cdb.cli.selector.selectorProblem
import com.mitsinsar.cdb.protocol.request.TapTarget

internal data class TargetFlags(
    val names: SelectorNames,
    val textHelp: String,
    val tagHelp: String,
    val indexHelp: String,
    val mark: String,
    val markHelp: String,
) {
    val targetNames: InputTargetNames
        get() = InputTargetNames(names, mark)
}

internal val INTO_FLAGS =
    TargetFlags(
        SelectorNames("--into", "--into-tag", CONTAINS_FLAG, INDEX_FLAG, ROLE_FLAG, REGEX_FLAG),
        InputText.intoHelp(CONTAINS_FLAG),
        InputText.INTO_TAG_OPTION_HELP,
        SelectorText.INDEX_OPTION_HELP,
        "--into-mark",
        InputText.INTO_MARK_OPTION_HELP,
    )
internal val PASTE_FLAGS =
    INTO_FLAGS.copy(
        textHelp = PasteText.intoHelp(CONTAINS_FLAG),
        tagHelp = PasteText.INTO_TAG_OPTION_HELP,
        markHelp = PasteText.INTO_MARK_OPTION_HELP,
    )
internal val ON_FLAGS =
    TargetFlags(
        SelectorNames("--on", "--on-tag", CONTAINS_FLAG, INDEX_FLAG, ROLE_FLAG, REGEX_FLAG),
        InputText.onHelp(CONTAINS_FLAG),
        InputText.ON_TAG_OPTION_HELP,
        SelectorText.INDEX_OPTION_HELP,
        "--on-mark",
        InputText.ON_MARK_OPTION_HELP,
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
    if (selector.text != null && selector.tag != null) {
        return InputTargetChoice.Invalid(InputText.oneTargetAtMost(names))
    }
    selectorProblem(selector, names)?.let { problem -> return InputTargetChoice.Invalid(problem) }
    val target = selector.textTarget() ?: selector.tagTarget() ?: selector.roleTarget()
    if (selector.index != null && target == null) {
        return InputTargetChoice.Invalid(InputText.indexNeedsTarget(names))
    }
    return InputTargetChoice.Chosen(target)
}
