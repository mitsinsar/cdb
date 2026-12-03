package com.mitsinsar.cdb.cli.selector

import com.github.ajalt.clikt.core.ParameterHolder
import com.github.ajalt.clikt.parameters.options.OptionDelegate
import com.github.ajalt.clikt.parameters.options.flag
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.types.int
import com.github.ajalt.clikt.parameters.types.restrictTo
import com.mitsinsar.cdb.protocol.request.FIRST_MARK_NUMBER

internal fun ParameterHolder.roleOption(name: String): OptionDelegate<String?> =
    option(name, help = SelectorText.ROLE_OPTION_HELP)

internal fun ParameterHolder.regexOption(name: String): OptionDelegate<Boolean> =
    option(name, help = SelectorText.REGEX_OPTION_HELP).flag()

internal fun ParameterHolder.containsOption(name: String): OptionDelegate<Boolean> =
    option(name, help = SelectorText.CONTAINS_OPTION_HELP).flag()

internal fun ParameterHolder.tagOption(
    name: String,
    help: String,
): OptionDelegate<String?> = option(name, help = help)

internal fun ParameterHolder.indexOption(
    name: String,
    help: String,
): OptionDelegate<Int?> = option(name, help = help).int().restrictTo(min = 0)

internal fun ParameterHolder.markOption(
    name: String,
    help: String,
): OptionDelegate<Int?> = option(name, help = help).int().restrictTo(min = FIRST_MARK_NUMBER)
