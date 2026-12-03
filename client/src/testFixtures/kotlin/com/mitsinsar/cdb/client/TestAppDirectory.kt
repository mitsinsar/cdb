package com.mitsinsar.cdb.client

import com.mitsinsar.cdb.client.discovery.AppDirectory
import java.nio.file.Path

val ignoreWarning: (String) -> Unit = {}

fun allAliveAppDirectory(home: Path): AppDirectory = AppDirectory(home, isAlive = { true }, warn = ignoreWarning)
