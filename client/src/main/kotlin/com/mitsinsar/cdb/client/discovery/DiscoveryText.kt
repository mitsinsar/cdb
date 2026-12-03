package com.mitsinsar.cdb.client.discovery

import com.mitsinsar.cdb.client.InternalCdbApi
import com.mitsinsar.cdb.protocol.discovery.PortFileLocation
import java.nio.file.Path

@InternalCdbApi
object DiscoveryText {
    fun noAppRunning(cdbHome: Path): String =
        "No app with the cdb agent is running. Looked in ${PortFileLocation.appsDirectory(cdbHome)}. " +
            "Start the app with the cdb agent loaded, or set CDB_HOME if the agent uses another folder."

    fun undecodablePortFile(
        path: Path,
        reason: String,
    ): String =
        "Warning: skipped the port file $path, which could not be read: $reason. " +
            "A newer cdb agent may have written it; use a cdb that matches the agent."

    fun cdbHomeUnreadable(
        cdbHome: Path,
        reason: String,
    ): String =
        "Could not read the apps folder in $cdbHome: $reason. Check that the folder exists and is readable by you."
}
