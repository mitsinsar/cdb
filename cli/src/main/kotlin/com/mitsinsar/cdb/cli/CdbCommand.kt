package com.mitsinsar.cdb.cli

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.core.context
import com.github.ajalt.clikt.core.findOrSetObject
import com.github.ajalt.clikt.parameters.groups.provideDelegate
import com.github.ajalt.clikt.parameters.options.versionOption

internal class CdbCommand : CliktCommand(name = "cdb") {
    // Clikt would read an argument starting with @ as a file of arguments, so "@team" could not be tapped or typed.
    init {
        context { readArgumentFile = null }
        versionOption(cliVersion(), names = setOf("--version"), message = { version -> CliText.versionLine(version) })
    }

    private val options by AppOptions()

    override fun help(context: Context): String = CliText.CDB_HELP

    override fun helpEpilog(context: Context): String = ExitCodeText.help()

    override fun run() {
        currentContext.findOrSetObject { options }
    }
}
