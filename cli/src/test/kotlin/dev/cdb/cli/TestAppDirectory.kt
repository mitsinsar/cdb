package dev.cdb.cli

import dev.cdb.cli.discovery.AppDirectory
import java.nio.file.Path

internal val ignoreWarning: (String) -> Unit = {}

internal fun allAliveAppDirectory(home: Path): AppDirectory =
    AppDirectory(home, isAlive = { true }, warn = ignoreWarning)
