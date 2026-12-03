package com.mitsinsar.cdb.cli.launch

import java.nio.file.Path

internal data class LaunchInputs(
    val requested: RequestedLaunch,
    val workingDirectory: Path,
    val until: Until,
    val log: Path?,
    val bundle: Path? = null,
)

internal fun LaunchInputs.resolvedBy(spec: LaunchSpec): LaunchInputs {
    val target = spec.target as? LaunchTarget.Bundle ?: return this
    return copy(bundle = target.bundle.root)
}
