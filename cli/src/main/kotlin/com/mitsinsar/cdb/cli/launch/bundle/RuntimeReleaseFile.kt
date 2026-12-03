package com.mitsinsar.cdb.cli.launch.bundle

import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path

private const val RELEASE_FILE_NAME = "release"

internal fun readRelease(javaHome: Path): RuntimeRelease? {
    val release = javaHome.resolve(RELEASE_FILE_NAME)
    if (!Files.isRegularFile(release)) return null
    return try {
        parseRuntimeRelease(Files.readString(release))
    } catch (_: IOException) {
        null
    }
}
