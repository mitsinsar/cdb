package dev.cdb.agent

import dev.cdb.protocol.discovery.AgentProperties
import dev.cdb.protocol.discovery.PortFileLocation
import dev.cdb.protocol.discovery.appNameOf
import java.nio.file.Path

private const val JAVA_COMMAND_PROPERTY = "sun.java.command"
private const val FALLBACK_AGENT_VERSION = "dev"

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
                appName = readAppName(),
                agentVersion = CdbAgent::class.java.`package`?.implementationVersion ?: FALLBACK_AGENT_VERSION,
                launchId = System.getProperty(AgentProperties.LAUNCH_ID),
            )

        private fun readAppName(): String =
            System.getProperty(AgentProperties.NAME) ?: appNameOf(System.getProperty(JAVA_COMMAND_PROPERTY))

        private fun readCdbHome(): Path {
            val override = System.getProperty(AgentProperties.HOME)
            if (override != null) return Path.of(override)
            return PortFileLocation.defaultHome()
        }
    }
}
