package com.mitsinsar.cdb.client

import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.client.connection.readTimeoutOf
import com.mitsinsar.cdb.client.discovery.AppDirectory
import com.mitsinsar.cdb.client.discovery.DiscoveryText
import com.mitsinsar.cdb.client.discovery.RunningApps
import com.mitsinsar.cdb.client.discovery.readRunningApps
import com.mitsinsar.cdb.client.selection.AppSelection
import com.mitsinsar.cdb.client.selection.selectApp
import com.mitsinsar.cdb.protocol.discovery.PortFile
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.response.CommandResult

internal data class ConnectTiming(
    val clock: () -> Long,
    val pause: (Long) -> Unit,
)

internal class Connector(
    private val directory: AppDirectory,
    private val send: (PortFile, Command, Long) -> ClientResult,
    timing: ConnectTiming,
) {
    private val clock = timing.clock
    private val pause = timing.pause

    fun connect(
        app: String?,
        timeoutMs: Long,
    ): CdbApp {
        val portFile = awaitApp(app, timeoutMs)
        return CdbApp(portFile, agentVersionOf(portFile), send)
    }

    private fun awaitApp(
        app: String?,
        timeoutMs: Long,
    ): PortFile {
        val startMs = clock()
        var lookup = lookUp(app)
        while (lookup is AppLookup.Missing && clock() - startMs < timeoutMs) {
            pause(CONNECT_POLL_MS)
            lookup = lookUp(app)
        }
        return when (lookup) {
            is AppLookup.Found -> lookup.app
            is AppLookup.Missing -> throw CdbException.NoApp(lookup.reason)
        }
    }

    private fun lookUp(app: String?): AppLookup =
        when (val running = readRunningApps(directory)) {
            is RunningApps.Listed -> lookupOf(selectApp(running.apps, app))
            is RunningApps.Unreadable -> AppLookup.Missing(running.message)
        }

    private fun lookupOf(selection: AppSelection): AppLookup =
        when (selection) {
            is AppSelection.Selected -> AppLookup.Found(selection.app)
            is AppSelection.NotSelected -> AppLookup.Missing(reasonOf(selection))
        }

    private fun reasonOf(selection: AppSelection.NotSelected): String =
        when (selection) {
            AppSelection.NoneRunning -> DiscoveryText.noAppRunning(directory.home)
            is AppSelection.NoMatch -> ClientText.noMatchingApp(selection.query, labelsOf(selection.running))
            is AppSelection.SeveralRunning -> ClientText.severalApps(labelsOf(selection.running))
        }

    private fun agentVersionOf(app: PortFile): String {
        val answer = commandResultOf(app, Command.Info, send(app, Command.Info, readTimeoutOf(Command.Info)))
        if (answer !is CommandResult.InfoResult) throw unexpectedResult(app, Command.Info, answer)
        return answer.agentVersion
    }
}

private sealed interface AppLookup {
    data class Found(
        val app: PortFile,
    ) : AppLookup

    data class Missing(
        val reason: String,
    ) : AppLookup
}

private fun labelsOf(apps: List<PortFile>): List<String> = apps.map(::labelOf)
