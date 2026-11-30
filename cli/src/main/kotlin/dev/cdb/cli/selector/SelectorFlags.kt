package dev.cdb.cli.selector

import com.github.ajalt.clikt.core.ParameterHolder
import com.github.ajalt.clikt.parameters.options.OptionDelegate
import com.github.ajalt.clikt.parameters.options.flag
import com.github.ajalt.clikt.parameters.options.option

internal fun ParameterHolder.roleOption(name: String): OptionDelegate<String?> =
    option(name, help = SelectorText.ROLE_OPTION_HELP)

internal fun ParameterHolder.regexOption(name: String): OptionDelegate<Boolean> =
    option(name, help = SelectorText.REGEX_OPTION_HELP).flag()
