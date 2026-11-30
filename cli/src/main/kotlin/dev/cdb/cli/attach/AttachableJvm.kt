package dev.cdb.cli.attach

import dev.cdb.cli.CliText
import dev.cdb.protocol.discovery.appNameOf

internal data class AttachableJvm(
    val pid: Long,
    val name: String,
)

internal fun attachableJvmOf(
    pid: Long,
    displayName: String,
): AttachableJvm = AttachableJvm(pid, appNameOf(displayName))

internal fun jvmLabelsOf(jvms: List<AttachableJvm>): List<String> =
    jvms.map { jvm -> CliText.appLabel(jvm.name, jvm.pid) }
