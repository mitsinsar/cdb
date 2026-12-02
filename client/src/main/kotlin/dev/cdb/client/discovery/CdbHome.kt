package dev.cdb.client.discovery

import dev.cdb.client.InternalCdbApi
import dev.cdb.protocol.discovery.CDB_HOME_VARIABLE
import dev.cdb.protocol.discovery.PortFileLocation
import java.nio.file.Path

@InternalCdbApi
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
