package com.mitsinsar.cdb.cli.window

import com.github.ajalt.clikt.core.ParameterHolder
import com.github.ajalt.clikt.parameters.options.NullableOption
import com.github.ajalt.clikt.parameters.options.convert
import com.github.ajalt.clikt.parameters.options.option
import com.mitsinsar.cdb.cli.CliText
import com.mitsinsar.cdb.protocol.request.WindowSelector

internal const val WINDOW_FLAG = "-w"

internal fun ParameterHolder.windowOption(
    help: String = CliText.WINDOW_OPTION_HELP,
): NullableOption<WindowSelector, WindowSelector> =
    option(WINDOW_FLAG, "--window", help = help).convert { text -> parseWindowSelector(text) }

internal fun parseWindowSelector(text: String): WindowSelector {
    val index = text.toIntOrNull() ?: return WindowSelector.ByTitle(text)
    return WindowSelector.ByIndex(index)
}
