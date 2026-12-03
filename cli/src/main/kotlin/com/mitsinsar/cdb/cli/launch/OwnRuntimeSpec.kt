package com.mitsinsar.cdb.cli.launch

import com.mitsinsar.cdb.cli.launch.bundle.OwnRuntimeText
import com.mitsinsar.cdb.cli.launch.bundle.lacksInstrument

internal fun refusedOwnRuntimeFlag(
    requested: RequestedLaunch,
    names: LaunchTargetNames,
): SpecChoice.Invalid? {
    if (!requested.isOwnRuntime) return null
    val flag = givenJvmOnlyFlag(requested, names) ?: return null
    return SpecChoice.Invalid(OwnRuntimeText.notWithOwnRuntime(flag, names.ownRuntime))
}

internal fun refusedOwnRuntimeWithoutBundle(
    requested: RequestedLaunch,
    names: LaunchTargetNames,
): SpecChoice.Invalid? {
    if (!requested.isOwnRuntime) return null
    return SpecChoice.Invalid(OwnRuntimeText.needsBundle(names.ownRuntime))
}

internal fun checkedRuntime(
    spec: LaunchSpec,
    target: LaunchTarget.Bundle,
    ownRuntimeName: String,
): SpecChoice {
    if (!lacksInstrument(target.runtime)) return SpecChoice.Built(spec, warnings = emptyList())
    return SpecChoice.Refused(OwnRuntimeText.noInstrument(target.bundle.name, ownRuntimeName))
}

private fun givenJvmOnlyFlag(
    requested: RequestedLaunch,
    names: LaunchTargetNames,
): String? {
    val environment = requested.environment
    return listOfNotNull(
        names.java.takeIf { requested.target.java != null },
        names.copy.takeIf { requested.isCopied },
        names.jvmArg.takeIf { requested.jvmArgs.isNotEmpty() },
        names.dataDir.takeIf { requested.dataDir != null },
        names.inject.takeIf { requested.inject != null },
        names.environment.locale.takeIf { environment.locale != null },
        names.environment.timeZone.takeIf { environment.timeZone != null },
        names.environment.scale.takeIf { environment.scale != null },
    ).firstOrNull()
}
