package com.mitsinsar.cdb.client.discovery

import com.mitsinsar.cdb.client.InternalCdbApi
import com.mitsinsar.cdb.protocol.discovery.CDB_HOME_VARIABLE
import com.mitsinsar.cdb.protocol.discovery.PortFileLocation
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
