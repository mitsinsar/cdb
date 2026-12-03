package com.mitsinsar.cdb.cli.launch.gradle

internal fun groovyLiteral(text: String): String {
    val escaped =
        text
            .replace("\\", "\\\\")
            .replace("'", "\\'")
            .replace("\n", "\\n")
            .replace("\r", "\\r")
    return "'$escaped'"
}
