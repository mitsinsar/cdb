package dev.cdb.cli.gesture

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.UsageError
import com.github.ajalt.clikt.parameters.groups.OptionGroup
import com.github.ajalt.clikt.parameters.options.flag
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.types.int
import com.github.ajalt.clikt.parameters.types.restrictTo
import dev.cdb.cli.GestureText
import dev.cdb.cli.selector.ElementSelector
import dev.cdb.cli.selector.SelectorText
import dev.cdb.protocol.request.TapTarget

internal class TapTargetOptions(
    verb: String,
) : OptionGroup() {
    private val isSubstringMatch by option(
        TAP_FLAGS.selector.contains,
        help = SelectorText.CONTAINS_OPTION_HELP,
    ).flag()
    private val tag by option(TAP_FLAGS.selector.tag, help = GestureText.tagHelp(verb))
    private val point by tapPointOption(TAP_FLAGS.at, GestureText.atHelp(verb))
    private val index by option(TAP_FLAGS.selector.index, help = SelectorText.INDEX_OPTION_HELP)
        .int()
        .restrictTo(min = 0)

    fun choice(text: String?): TapTargetChoice =
        chooseTapTarget(ElementSelector(text, isSubstringMatch, tag, index), point, TAP_FLAGS)
}

internal fun CliktCommand.tapTargetOrUsageError(choice: TapTargetChoice): TapTarget =
    when (choice) {
        is TapTargetChoice.Chosen -> choice.target
        is TapTargetChoice.Invalid -> throw UsageError(choice.problem).apply { context = currentContext }
    }
