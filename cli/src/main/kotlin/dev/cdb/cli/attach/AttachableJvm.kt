package dev.cdb.cli.attach

import dev.cdb.protocol.discovery.appNameOf

internal data class AttachableJvm(
    val pid: Long,
    val name: String,
)

internal fun attachableJvmOf(
    pid: Long,
    displayName: String,
): AttachableJvm = AttachableJvm(pid, appNameOf(displayName))
