package dev.cdb.cli.attach

import dev.cdb.protocol.discovery.PortFile

internal data class AttachTarget(
    val pid: Long,
    val label: String,
    val existingAgent: PortFile?,
)

internal data class AttachRun(
    val target: AttachTarget,
    val spec: AttachSpec,
    val deadlineMs: Long,
)
