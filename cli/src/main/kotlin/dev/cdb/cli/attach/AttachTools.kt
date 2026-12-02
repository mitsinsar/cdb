package dev.cdb.cli.attach

import dev.cdb.client.connection.ClientResult
import dev.cdb.protocol.discovery.PortFile

internal data class AttachEnvironment(
    val ownPid: Long,
    val user: String,
    val clock: () -> Long,
    val pause: (Long) -> Unit,
)

internal data class AttachTools(
    val jvmAttach: JvmAttach,
    val lookUpProcess: (Long) -> ProcessLookup,
    val askInfo: (PortFile, Long) -> ClientResult,
    val environment: AttachEnvironment,
)
