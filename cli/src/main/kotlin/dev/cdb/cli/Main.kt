package dev.cdb.cli

import com.github.ajalt.clikt.core.main
import com.github.ajalt.clikt.core.subcommands
import dev.cdb.cli.devices.DevicesCommand
import dev.cdb.cli.devices.probeApp
import dev.cdb.cli.discovery.AppDirectory
import dev.cdb.cli.discovery.CdbHome
import dev.cdb.cli.discovery.isProcessAlive

fun main(arguments: Array<String>) {
    val directory = AppDirectory(CdbHome.resolve(), ::isProcessAlive)
    CdbCommand().subcommands(DevicesCommand(directory, ::probeApp)).main(arguments)
}
