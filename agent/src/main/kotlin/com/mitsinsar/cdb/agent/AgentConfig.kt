package com.mitsinsar.cdb.agent

import com.mitsinsar.cdb.protocol.DecodeResult
import com.mitsinsar.cdb.protocol.discovery.AgentArguments
import com.mitsinsar.cdb.protocol.discovery.AgentArgumentsCodec
import com.mitsinsar.cdb.protocol.discovery.AgentProperties
import com.mitsinsar.cdb.protocol.discovery.PortFileLocation
import com.mitsinsar.cdb.protocol.discovery.appNameOf
import java.nio.file.Path

private const val JAVA_COMMAND_PROPERTY = "sun.java.command"
private const val FALLBACK_AGENT_VERSION = "dev"

internal data class AgentConfig(
    val cdbHome: Path,
    val appName: String,
    val agentVersion: String,
    val launchId: String?,
    val isAttached: Boolean,
) {
    companion object {
        fun fromSystemProperties(): AgentConfig =
            AgentConfig(
                cdbHome = readCdbHome(),
                appName = readAppName(),
                agentVersion = readAgentVersion(),
                launchId = System.getProperty(AgentProperties.LAUNCH_ID),
                isAttached = false,
            )

        fun fromAgentArguments(arguments: String?): AgentConfig {
            val decoded = AgentArgumentsCodec.decode(arguments)
            require(decoded is DecodeResult.Decoded) {
                "unreadable agent arguments: ${(decoded as DecodeResult.Rejected).reason}"
            }
            return configFromArguments(decoded.value, System::getProperty, systemDefaults())
        }

        private fun systemDefaults(): ConfigDefaults =
            ConfigDefaults(
                cdbHome = PortFileLocation.defaultHome(),
                javaCommand = System.getProperty(JAVA_COMMAND_PROPERTY),
                agentVersion = readAgentVersion(),
            )

        private fun readAgentVersion(): String =
            CdbAgent::class.java.`package`?.implementationVersion ?: FALLBACK_AGENT_VERSION

        private fun readAppName(): String =
            System.getProperty(AgentProperties.NAME) ?: appNameOf(System.getProperty(JAVA_COMMAND_PROPERTY))

        private fun readCdbHome(): Path {
            val override = System.getProperty(AgentProperties.HOME)
            if (override != null) return Path.of(override)
            return PortFileLocation.defaultHome()
        }
    }
}

internal data class ConfigDefaults(
    val cdbHome: Path,
    val javaCommand: String?,
    val agentVersion: String,
)

internal fun configFromArguments(
    arguments: AgentArguments,
    properties: (String) -> String?,
    defaults: ConfigDefaults,
): AgentConfig {
    val home = arguments.cdbHome ?: properties(AgentProperties.HOME)
    val name = arguments.name ?: properties(AgentProperties.NAME)
    val launchId = arguments.launchId ?: properties(AgentProperties.LAUNCH_ID)
    return AgentConfig(
        cdbHome = home?.let(Path::of) ?: defaults.cdbHome,
        appName = name ?: appNameOf(defaults.javaCommand),
        agentVersion = defaults.agentVersion,
        launchId = launchId,
        isAttached = true,
    )
}
