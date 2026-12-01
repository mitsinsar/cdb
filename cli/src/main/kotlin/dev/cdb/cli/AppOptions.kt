package dev.cdb.cli

import com.github.ajalt.clikt.parameters.groups.OptionGroup
import com.github.ajalt.clikt.parameters.options.flag
import com.github.ajalt.clikt.parameters.options.option

internal class AppOptions(
    appHelp: String = CliText.APP_OPTION_HELP,
) : OptionGroup() {
    val app by option("-a", "--app", help = appHelp)
    val json by option("--json", help = CliText.JSON_OPTION_HELP).flag()
}
