package com.mitsinsar.cdb.cli.launch

import com.mitsinsar.cdb.cli.launchrecord.LaunchRecordStore
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.protocol.discovery.PortFile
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
