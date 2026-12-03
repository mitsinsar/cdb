package com.mitsinsar.cdb.cli.launch

import com.mitsinsar.cdb.cli.environment.JVM_ARG_FLAG
import com.mitsinsar.cdb.cli.environment.LOCALE_FLAG
import com.mitsinsar.cdb.cli.environment.SCALE_FLAG
import com.mitsinsar.cdb.cli.environment.TIME_ZONE_FLAG
import com.mitsinsar.cdb.cli.launch.bundle.OwnRuntimeText
import com.mitsinsar.cdb.cli.launch.bundle.lacksInstrument

internal fun refusedOwnRuntimeFlag(
    requested: RequestedLaunch,
    names: LaunchTargetNames,
): SpecChoice.Invalid? {
    if (!requested.isOwnRuntime) return null
    val flag = givenJvmOnlyFlag(requested, names) ?: return null
    return SpecChoice.Invalid(OwnRuntimeText.notWithOwnRuntime(flag))
}

internal fun refusedOwnRuntimeWithoutBundle(requested: RequestedLaunch): SpecChoice.Invalid? {
    if (!requested.isOwnRuntime) return null
    return SpecChoice.Invalid(OwnRuntimeText.NEEDS_BUNDLE)
}

internal fun checkedRuntime(
    spec: LaunchSpec,
    target: LaunchTarget.Bundle,
): SpecChoice {
    if (lacksInstrument(target.runtime)) return SpecChoice.Refused(OwnRuntimeText.noInstrument(target.bundle.name))
    return SpecChoice.Built(spec, warnings = emptyList())
}

private fun givenJvmOnlyFlag(
    requested: RequestedLaunch,
    names: LaunchTargetNames,
): String? {
    val environment = requested.environment
    return listOfNotNull(
        names.java.takeIf { requested.target.java != null },
        COPY_FLAG.takeIf { requested.isCopied },
        JVM_ARG_FLAG.takeIf { requested.jvmArgs.isNotEmpty() },
        DATA_DIR_FLAG.takeIf { requested.dataDir != null },
        INJECT_FLAG.takeIf { requested.inject != null },
        LOCALE_FLAG.takeIf { environment.locale != null },
        TIME_ZONE_FLAG.takeIf { environment.timeZone != null },
        SCALE_FLAG.takeIf { environment.scale != null },
    ).firstOrNull()
}
