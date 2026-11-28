package dev.cdb.cli.discovery

import dev.cdb.cli.CommandFailure
import dev.cdb.cli.ExitCode
import dev.cdb.protocol.discovery.PortFile

internal sealed interface RunningApps {
    data class Listed(
        val apps: List<PortFile>,
    ) : RunningApps

    data class Unreadable(
        val failure: CommandFailure,
    ) : RunningApps
}

internal fun readRunningApps(directory: AppDirectory): RunningApps =
    try {
        RunningApps.Listed(directory.readLiveApps())
    } catch (error: AppDirectoryException) {
        RunningApps.Unreadable(CommandFailure(ExitCode.NO_APP, error.message))
    }
