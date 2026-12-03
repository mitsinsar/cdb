package com.mitsinsar.cdb.client.discovery

import com.mitsinsar.cdb.client.InternalCdbApi
import com.mitsinsar.cdb.protocol.discovery.PortFile

@InternalCdbApi
sealed interface RunningApps {
    data class Listed(
        val apps: List<PortFile>,
    ) : RunningApps

    data class Unreadable(
        val message: String,
    ) : RunningApps
}

@InternalCdbApi
fun readRunningApps(directory: AppDirectory): RunningApps =
    try {
        RunningApps.Listed(directory.readLiveApps())
    } catch (error: AppDirectoryException) {
        RunningApps.Unreadable(error.message)
    }
