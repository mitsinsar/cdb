package com.mitsinsar.cdb.cli

import com.github.ajalt.clikt.parameters.groups.OptionGroup
import com.github.ajalt.clikt.parameters.options.flag
import com.github.ajalt.clikt.parameters.options.option

internal const val APP_FLAG = "-a"
internal const val APP_LONG_FLAG = "--app"
internal const val JSON_FLAG = "--json"

internal class AppOptions(
    appHelp: String = CliText.APP_OPTION_HELP,
) : OptionGroup() {
    val app by option(APP_FLAG, APP_LONG_FLAG, help = appHelp)
    val json by option(JSON_FLAG, help = CliText.JSON_OPTION_HELP).flag()
}
