package dev.cdb.cli.discovery

import dev.cdb.protocol.discovery.PortFile

internal data class LiveApp(
    val portFile: PortFile,
    val info: AppInfo,
)

internal sealed interface AppInfo {
    data class Known(
        val agentVersion: String,
        val windowCount: Int,
    ) : AppInfo

    data object Unknown : AppInfo
}
