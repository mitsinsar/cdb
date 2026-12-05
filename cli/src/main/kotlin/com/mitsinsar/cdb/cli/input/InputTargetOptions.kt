package com.mitsinsar.cdb.cli.input

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.UsageError
import com.github.ajalt.clikt.parameters.groups.OptionGroup
import com.github.ajalt.clikt.parameters.options.flag
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.types.int
import com.github.ajalt.clikt.parameters.types.restrictTo
import com.mitsinsar.cdb.cli.marks.TargetDraft
import com.mitsinsar.cdb.cli.selector.ElementSelector
import com.mitsinsar.cdb.cli.selector.SelectorText
import com.mitsinsar.cdb.cli.selector.markOption
import com.mitsinsar.cdb.cli.selector.regexOption
import com.mitsinsar.cdb.cli.selector.roleOption
import com.mitsinsar.cdb.protocol.request.TapTarget

internal class InputTargetOptions(
    private val flags: TargetFlags,
) : OptionGroup() {
    private val text by option(flags.names.text, help = flags.textHelp)
    private val isSubstringMatch by option(flags.names.contains, help = SelectorText.CONTAINS_OPTION_HELP).flag()
    private val isRegex by regexOption(flags.names.regex)
    private val tag by option(flags.names.tag, help = flags.tagHelp)
    private val role by roleOption(flags.names.role)
    private val index by option(flags.names.index, help = flags.indexHelp).int().restrictTo(min = 0)
    private val mark by markOption(flags.mark, flags.markHelp)

    fun givenFlagName(): String? =
        listOfNotNull(
            flags.names.text.takeIf { text != null },
            flags.names.contains.takeIf { isSubstringMatch },
            flags.names.regex.takeIf { isRegex },
            flags.names.tag.takeIf { tag != null },
            flags.names.role.takeIf { role != null },
            flags.names.index.takeIf { index != null },
            flags.mark.takeIf { mark != null },
        ).firstOrNull()

    fun choice(): InputDraftChoice {
        val selector = ElementSelector(text, isSubstringMatch, isRegex, tag, role, index)
        return chooseInputDraft(InputTargetInput(selector, mark), flags.targetNames)
    }
}

internal fun CliktCommand.targetOrUsageError(choice: InputTargetChoice): TapTarget? =
    when (choice) {
        is InputTargetChoice.Chosen -> choice.target
        is InputTargetChoice.Invalid -> throw UsageError(choice.problem).apply { context = currentContext }
    }

internal fun CliktCommand.draftOrUsageError(choice: InputDraftChoice): TargetDraft? =
    when (choice) {
        is InputDraftChoice.Chosen -> choice.target
        is InputDraftChoice.Invalid -> throw UsageError(choice.problem).apply { context = currentContext }
    }
