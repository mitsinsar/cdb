package dev.cdb.cli

import com.github.ajalt.clikt.parameters.groups.OptionGroup
import com.github.ajalt.clikt.parameters.options.flag
import com.github.ajalt.clikt.parameters.options.option

internal class AppOptions : OptionGroup() {
    val app by option("-a", "--app", help = CliText.APP_OPTION_HELP)
    val json by option("--json", help = CliText.JSON_OPTION_HELP).flag()
}
