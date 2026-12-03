package com.mitsinsar.cdb.protocol.discovery

import java.nio.file.Path

private const val HOME_DIRECTORY_NAME = ".cdb"
private const val APPS_DIRECTORY_NAME = "apps"
private const val PORT_FILE_EXTENSION = ".json"
private const val USER_HOME_PROPERTY = "user.home"

object PortFileLocation {
    fun defaultHome(userHome: String = System.getProperty(USER_HOME_PROPERTY)): Path =
        Path.of(userHome, HOME_DIRECTORY_NAME)

    fun appsDirectory(cdbHome: Path): Path = cdbHome.resolve(APPS_DIRECTORY_NAME)

    fun pathFor(
        cdbHome: Path,
        pid: Long,
    ): Path = appsDirectory(cdbHome).resolve("$pid$PORT_FILE_EXTENSION")

    fun isPortFile(path: Path): Boolean = path.fileName.toString().endsWith(PORT_FILE_EXTENSION)
}
