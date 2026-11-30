package dev.cdb.cli.input

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.UsageError
import com.github.ajalt.clikt.parameters.groups.OptionGroup
import com.github.ajalt.clikt.parameters.options.flag
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.types.int
import com.github.ajalt.clikt.parameters.types.restrictTo
import dev.cdb.cli.selector.ElementSelector
import dev.cdb.cli.selector.SelectorText
import dev.cdb.cli.selector.regexOption
import dev.cdb.cli.selector.roleOption
import dev.cdb.protocol.request.TapTarget

internal class InputTargetOptions(
    private val flags: TargetFlags,
) : OptionGroup() {
    private val text by option(flags.names.text, help = flags.textHelp)
    private val isSubstringMatch by option(flags.names.contains, help = SelectorText.CONTAINS_OPTION_HELP).flag()
    private val isRegex by regexOption(flags.names.regex)
    private val tag by option(flags.names.tag, help = flags.tagHelp)
    private val role by roleOption(flags.names.role)
    private val index by option(flags.names.index, help = flags.indexHelp).int().restrictTo(min = 0)

    fun choice(): InputTargetChoice =
        chooseInputTarget(ElementSelector(text, isSubstringMatch, isRegex, tag, role, index), flags.names)
}

internal fun CliktCommand.targetOrUsageError(choice: InputTargetChoice): TapTarget? =
    when (choice) {
        is InputTargetChoice.Chosen -> choice.target
        is InputTargetChoice.Invalid -> throw UsageError(choice.problem).apply { context = currentContext }
    }
