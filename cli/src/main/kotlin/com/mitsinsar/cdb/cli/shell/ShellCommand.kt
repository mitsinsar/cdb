package com.mitsinsar.cdb.cli.shell

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.Context
import com.mitsinsar.cdb.cli.AppCommand
import com.mitsinsar.cdb.cli.step.echoThrough
import com.mitsinsar.cdb.client.discovery.AppDirectory
import com.mitsinsar.cdb.client.discovery.readRunningApps

internal data class ShellSetup(
    val stepTree: () -> CliktCommand,
    val lines: LineSource,
    val isTerminal: Boolean,
    val clock: () -> Long,
)

internal class ShellCommand(
    private val directory: AppDirectory,
    private val setup: ShellSetup,
) : AppCommand(name = "shell") {
    override fun help(context: Context): String = ShellText.HELP

    override fun helpEpilog(context: Context): String = ShellText.EXAMPLE

    override fun run() {
        val app = chosenAppOrExit()
        if (!app.isRunning) echo(ShellText.notRunningYet(app.query), err = true)
        echo(ShellText.start(app.query), err = true)
        ShellSession(sessionSetup(app.query)).run()
    }

    private fun chosenAppOrExit(): ShellAppChoice.Chosen =
        when (val choice = chooseShellApp(readRunningApps(directory), options.app, directory.home)) {
            is ShellAppChoice.Chosen -> choice
            is ShellAppChoice.Failed -> exitWith(choice.failure)
        }

    private fun sessionSetup(app: String): ShellSessionSetup =
        ShellSessionSetup(
            app = app,
            isJson = options.json,
            isTerminal = setup.isTerminal,
            lines = setup.lines,
            echo = echoThrough(this),
            stepTree = setup.stepTree,
            clock = setup.clock,
        )
}
