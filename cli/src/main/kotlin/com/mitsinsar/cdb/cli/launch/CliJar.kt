package com.mitsinsar.cdb.cli.launch

import java.nio.file.Path

private object CliJarAnchor

internal fun ownCliJar(): Path? {
    val location =
        CliJarAnchor::class.java.protectionDomain
            ?.codeSource
            ?.location ?: return null
    return Path.of(location.toURI())
}
