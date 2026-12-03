package com.mitsinsar.cdb.cli.inspect

import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.parameters.options.flag
import com.github.ajalt.clikt.parameters.options.option
import com.mitsinsar.cdb.cli.AppCommand
import com.mitsinsar.cdb.cli.CliText
import com.mitsinsar.cdb.cli.CommandFailure
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.dump.nodeLine
import com.mitsinsar.cdb.cli.monotonicMillis
import com.mitsinsar.cdb.cli.text.boundsText
import com.mitsinsar.cdb.cli.text.layerText
import com.mitsinsar.cdb.cli.window.windowOption
import com.mitsinsar.cdb.inspector.InspectorHandle
import com.mitsinsar.cdb.inspector.InspectorSession
import com.mitsinsar.cdb.inspector.InspectorSetup
import com.mitsinsar.cdb.inspector.InspectorStart
import com.mitsinsar.cdb.inspector.NodeWording
import com.mitsinsar.cdb.protocol.json.toJsonText

internal class InspectCommand(
    private val setup: InspectSetup,
) : AppCommand(name = "inspect") {
    private val window by windowOption(InspectText.WINDOW_OPTION_HELP)
    private val noOpen by option(NO_OPEN_FLAG, help = InspectText.NO_OPEN_OPTION_HELP).flag()

    override fun help(context: Context): String = InspectText.HELP

    override fun helpEpilog(context: Context): String = InspectText.EXAMPLE

    override fun run() {
        val ready = readyOrExit()
        startedOrExit(ready).use { inspector ->
            printAddress(InspectedAddress(inspector.url, inspector.port, ready.app))
            if (!noOpen) openBrowser(inspector.url)
            echo(InspectText.started(CliText.appLabel(ready.app.name, ready.app.pid)), err = true)
            setup.awaitStop()
        }
    }

    private fun readyOrExit(): InspectableApp.Ready =
        when (val inspectable = checkInspectable(setup.runner, options.app)) {
            is InspectableApp.Ready -> inspectable
            is InspectableApp.Refused -> exitWith(inspectable.failure)
        }

    private fun startedOrExit(ready: InspectableApp.Ready): InspectorHandle =
        when (val start = setup.start(inspectorSetupFor(ready))) {
            is InspectorStart.Started -> start.inspector
            is InspectorStart.Failed -> exitWith(serverFailure(start.reason))
        }

    private fun inspectorSetupFor(ready: InspectableApp.Ready): InspectorSetup =
        InspectorSetup(
            source = RunnerSnapshotSource(setup.runner, ready.pinnedQuery),
            wording = NodeWording(::nodeLine, ::boundsText, ::layerText),
            session = InspectorSession(ready.app.name, window),
            clock = ::monotonicMillis,
        )

    private fun printAddress(address: InspectedAddress) {
        if (options.json) {
            echo(InspectPrinter.json(address).toJsonText())
            return
        }
        echo(InspectPrinter.text(address))
    }

    private fun openBrowser(url: String) {
        val opened = setup.openBrowser(url)
        if (opened is BrowserOpen.Failed) echo(InspectText.browserFailed(opened.reason), err = true)
    }
}

private fun serverFailure(reason: String): CommandFailure =
    CommandFailure(ExitCode.AGENT_ERROR, InspectText.serverFailed(reason))
