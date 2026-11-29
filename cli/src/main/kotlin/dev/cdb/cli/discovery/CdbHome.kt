package dev.cdb.cli.discovery

import dev.cdb.protocol.discovery.PortFileLocation
import java.nio.file.Path

private const val CDB_HOME_VARIABLE = "CDB_HOME"

object CdbHome {
    fun resolve(
        environment: Map<String, String> = System.getenv(),
        defaultHome: Path = PortFileLocation.defaultHome(),
    ): Path {
        val override = environment[CDB_HOME_VARIABLE]
        if (!override.isNullOrEmpty()) return Path.of(override)
        return defaultHome
    }
}
