package dev.cdb.cli

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.main
import com.github.ajalt.clikt.core.subcommands
import dev.cdb.cli.client.sendOnce
import dev.cdb.cli.devices.DevicesCommand
import dev.cdb.cli.devices.probeApp
import dev.cdb.cli.discovery.AppDirectory
import dev.cdb.cli.discovery.CdbHome
import dev.cdb.cli.discovery.isProcessAlive
import dev.cdb.cli.dump.DumpCommand

fun main(arguments: Array<String>) {
    cdbCommand(AppDirectory(CdbHome.resolve(), ::isProcessAlive)).main(arguments)
}

fun cdbCommand(directory: AppDirectory): CliktCommand =
    CdbCommand().subcommands(
        DevicesCommand(directory, ::probeApp),
        DumpCommand(CommandRunner(directory, ::sendOnce)),
    )
