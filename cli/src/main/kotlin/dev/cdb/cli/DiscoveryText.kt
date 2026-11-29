package dev.cdb.cli

import dev.cdb.protocol.discovery.PortFileLocation
import java.nio.file.Path

internal object DiscoveryText {
    fun noAppRunning(cdbHome: Path): String =
        "No app with the cdb agent is running. Looked in ${PortFileLocation.appsDirectory(cdbHome)}. " +
            "Start the app with the cdb agent loaded, or set CDB_HOME if the agent uses another folder."

    fun cdbHomeUnreadable(
        cdbHome: Path,
        reason: String,
    ): String =
        "Could not read the apps folder in $cdbHome: $reason. Check that the folder exists and is readable by you."
}
