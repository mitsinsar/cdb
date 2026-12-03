package com.mitsinsar.cdb.protocol.discovery

private const val FALLBACK_APP_NAME = "java"
private const val JAR_EXTENSION = ".jar"

fun appNameOf(javaCommand: String?): String {
    val launched = javaCommand?.trim()?.substringBefore(' ').orEmpty()
    if (launched.isEmpty()) return FALLBACK_APP_NAME
    if (launched.endsWith(JAR_EXTENSION)) return jarBaseName(launched)
    return launched.substringAfterLast('.')
}

private fun jarBaseName(jarPath: String): String =
    jarPath
        .substringAfterLast('/')
        .substringAfterLast('\\')
        .removeSuffix(JAR_EXTENSION)
