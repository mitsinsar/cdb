package com.mitsinsar.cdb.cli.restart

import com.mitsinsar.cdb.cli.launchrecord.LaunchRecord

internal sealed interface EnvCheck {
    data class Covered(
        val env: Map<String, String>,
    ) : EnvCheck

    data class Missing(
        val keys: List<String>,
    ) : EnvCheck

    data class Unexpected(
        val keys: List<String>,
    ) : EnvCheck
}

internal fun checkEnv(
    record: LaunchRecord,
    given: Map<String, String>,
): EnvCheck {
    val recordedKeys = record.launch.envKeys
    val missing = recordedKeys.filter { key -> key !in given }
    if (missing.isNotEmpty()) return EnvCheck.Missing(missing)
    val unexpected = given.keys.filter { key -> key !in recordedKeys }
    if (unexpected.isNotEmpty()) return EnvCheck.Unexpected(unexpected)
    return EnvCheck.Covered(given)
}
