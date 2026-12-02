package dev.cdb.cli.launch

import dev.cdb.cli.launchrecord.LaunchRecordStore
import dev.cdb.client.connection.ClientResult
import dev.cdb.protocol.discovery.PortFile
import java.nio.file.Path

internal data class LaunchCommandSetup(
    val askInfo: (PortFile, Long) -> ClientResult,
    val environment: LaunchEnvironment,
    val records: LaunchRecordStore,
)

internal data class LaunchStorage(
    val cdbHome: Path,
    val records: LaunchRecordStore,
)
