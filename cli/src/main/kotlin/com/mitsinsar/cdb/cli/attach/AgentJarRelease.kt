package com.mitsinsar.cdb.cli.attach

import java.io.IOException
import java.nio.file.Path
import java.util.jar.JarFile

private const val AGENT_CLASS_ENTRY = "com/mitsinsar/cdb/agent/CdbAgent.class"
private const val CLASS_FILE_HEADER_BYTES = 8

internal fun agentJarRelease(agentJar: Path): Int? =
    try {
        JarFile(agentJar.toFile()).use { jar -> javaReleaseOfClassFile(headerOf(jar)) }
    } catch (ignoredUnreadable: IOException) {
        null
    }

private fun headerOf(jar: JarFile): ByteArray {
    val entry = jar.getJarEntry(AGENT_CLASS_ENTRY) ?: return ByteArray(0)
    return jar.getInputStream(entry).use { stream -> stream.readNBytes(CLASS_FILE_HEADER_BYTES) }
}
