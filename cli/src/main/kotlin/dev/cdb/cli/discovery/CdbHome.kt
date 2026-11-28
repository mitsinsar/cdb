package dev.cdb.cli.discovery

import java.nio.file.Path

private const val CDB_HOME_VARIABLE = "CDB_HOME"
private const val USER_HOME_PROPERTY = "user.home"
private const val DEFAULT_CDB_HOME_DIRECTORY = ".cdb"

object CdbHome {
    fun resolve(
        environment: Map<String, String> = System.getenv(),
        userHome: String = System.getProperty(USER_HOME_PROPERTY),
    ): Path {
        val override = environment[CDB_HOME_VARIABLE]
        if (!override.isNullOrEmpty()) return Path.of(override)
        return Path.of(userHome, DEFAULT_CDB_HOME_DIRECTORY)
    }
}
