package dev.cdb.cli

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.core.findOrSetObject
import com.github.ajalt.clikt.parameters.options.flag
import com.github.ajalt.clikt.parameters.options.option

internal data class GlobalOptions(
    val app: String?,
    val json: Boolean,
)

internal class CdbCommand : CliktCommand(name = "cdb") {
    private val app by option("-a", "--app", help = CliText.APP_OPTION_HELP)
    private val json by option("--json", help = CliText.JSON_OPTION_HELP).flag()

    override fun help(context: Context): String = CliText.CDB_HELP

    override fun run() {
        currentContext.findOrSetObject { GlobalOptions(app, json) }
    }
}
