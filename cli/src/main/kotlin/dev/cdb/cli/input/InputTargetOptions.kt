package dev.cdb.cli.input

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.UsageError
import com.github.ajalt.clikt.parameters.groups.OptionGroup
import com.github.ajalt.clikt.parameters.options.flag
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.types.int
import com.github.ajalt.clikt.parameters.types.restrictTo
import dev.cdb.cli.InputText
import dev.cdb.cli.selector.ElementSelector
import dev.cdb.cli.selector.SelectorText
import dev.cdb.protocol.request.TapTarget

internal class InputTargetOptions(
    private val flags: TargetFlags,
) : OptionGroup() {
    private val text by option(flags.textFlag, help = flags.textHelp)
    private val isSubstringMatch by option("--contains", help = SelectorText.CONTAINS_OPTION_HELP).flag()
    private val tag by option(flags.tagFlag, help = flags.tagHelp)
    private val index by option("--index", help = InputText.INDEX_OPTION_HELP).int().restrictTo(min = 0)

    fun choice(): InputTargetChoice = chooseInputTarget(ElementSelector(text, isSubstringMatch, tag, index), flags)
}

internal fun CliktCommand.targetOrUsageError(choice: InputTargetChoice): TapTarget? =
    when (choice) {
        is InputTargetChoice.Chosen -> choice.target
        is InputTargetChoice.Invalid -> throw UsageError(choice.problem).apply { context = currentContext }
    }
