package com.mitsinsar.cdb.cli.attach

import com.mitsinsar.cdb.cli.CliText
import com.mitsinsar.cdb.protocol.discovery.appNameOf

internal data class AttachableJvm(
    val pid: Long,
    val name: String,
    val javaCommand: String,
)

internal fun attachableJvmOf(
    pid: Long,
    displayName: String,
): AttachableJvm = AttachableJvm(pid, appNameOf(displayName), displayName)

internal fun jvmLabelsOf(jvms: List<AttachableJvm>): List<String> =
    jvms.map { jvm -> CliText.appLabel(jvm.name, jvm.pid) }
