package com.mitsinsar.cdb.client.discovery

import com.mitsinsar.cdb.client.InternalCdbApi
import com.mitsinsar.cdb.protocol.discovery.PortFile

@InternalCdbApi
sealed interface RunningApps {
    data class Listed(
        val apps: List<PortFile>,
        val removedCount: Int,
    ) : RunningApps

    data class Unreadable(
        val message: String,
    ) : RunningApps
}

@InternalCdbApi
fun readRunningApps(directory: AppDirectory): RunningApps =
    try {
        listedOf(directory.sweepApps())
    } catch (error: AppDirectoryException) {
        RunningApps.Unreadable(error.message)
    }

private fun listedOf(swept: SweptApps): RunningApps.Listed = RunningApps.Listed(swept.live, swept.removedCount)
