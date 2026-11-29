package dev.cdb.cli

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.core.findOrSetObject
import com.github.ajalt.clikt.parameters.groups.provideDelegate

internal class CdbCommand : CliktCommand(name = "cdb") {
    private val options by AppOptions()

    override fun help(context: Context): String = CliText.CDB_HELP

    override fun helpEpilog(context: Context): String = ExitCodeText.help()

    override fun run() {
        currentContext.findOrSetObject { options }
    }
}
