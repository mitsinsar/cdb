package dev.cdb.agent

import dev.cdb.protocol.discovery.PortFileLocation
import java.nio.file.Path

private const val CDB_HOME_PROPERTY = "cdb.home"
private const val APP_NAME_PROPERTY = "cdb.name"
private const val LAUNCH_ID_PROPERTY = "cdb.launchId"
private const val JAVA_COMMAND_PROPERTY = "sun.java.command"
private const val FALLBACK_APP_NAME = "java"
private const val FALLBACK_AGENT_VERSION = "dev"
private const val JAR_EXTENSION = ".jar"

internal data class AgentConfig(
    val cdbHome: Path,
    val appName: String,
    val agentVersion: String,
    val launchId: String?,
) {
    companion object {
        fun fromSystemProperties(): AgentConfig =
            AgentConfig(
                cdbHome = readCdbHome(),
                appName = System.getProperty(APP_NAME_PROPERTY) ?: appNameOf(System.getProperty(JAVA_COMMAND_PROPERTY)),
                agentVersion = CdbAgent::class.java.`package`?.implementationVersion ?: FALLBACK_AGENT_VERSION,
                launchId = System.getProperty(LAUNCH_ID_PROPERTY),
            )

        private fun readCdbHome(): Path {
            val override = System.getProperty(CDB_HOME_PROPERTY)
            if (override != null) return Path.of(override)
            return PortFileLocation.defaultHome()
        }
    }
}

internal fun appNameOf(javaCommand: String?): String {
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
