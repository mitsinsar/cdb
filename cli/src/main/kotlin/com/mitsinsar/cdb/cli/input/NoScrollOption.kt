package com.mitsinsar.cdb.cli.input

import com.github.ajalt.clikt.core.ParameterHolder
import com.github.ajalt.clikt.parameters.options.OptionDelegate
import com.github.ajalt.clikt.parameters.options.flag
import com.github.ajalt.clikt.parameters.options.option
import com.mitsinsar.cdb.cli.ScrollIntoViewText

internal const val NO_SCROLL_FLAG = "--no-scroll"

internal fun ParameterHolder.noScrollOption(): OptionDelegate<Boolean> =
    option(NO_SCROLL_FLAG, help = ScrollIntoViewText.NO_SCROLL_HELP).flag()
