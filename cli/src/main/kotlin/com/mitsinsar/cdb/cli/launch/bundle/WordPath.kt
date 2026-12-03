package com.mitsinsar.cdb.cli.launch.bundle

import java.nio.file.InvalidPathException
import java.nio.file.Path

internal fun pathOfWord(word: String): Path? =
    try {
        Path.of(word)
    } catch (_: InvalidPathException) {
        null
    }
