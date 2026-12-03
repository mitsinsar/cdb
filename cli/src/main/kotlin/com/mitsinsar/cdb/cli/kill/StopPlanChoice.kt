package com.mitsinsar.cdb.cli.kill

import com.mitsinsar.cdb.cli.KillRefusalText
import com.mitsinsar.cdb.cli.stop.StopMode
import com.mitsinsar.cdb.cli.stop.StopPlan

internal data class KillNames(
    val app: String,
    val all: String,
    val timeout: String,
    val force: String,
    val noForce: String,
)

internal val KILL_FLAGS = KillNames("-a", "--all", "--timeout", "--force", "--no-force")

internal data class KillFlags(
    val app: String?,
    val isAll: Boolean,
    val givenTimeoutMs: Long?,
    val isForced: Boolean,
    val isNeverForced: Boolean,
)

internal sealed interface StopPlanChoice {
    data class Chosen(
        val plan: StopPlan,
    ) : StopPlanChoice

    data class Invalid(
        val problem: String,
    ) : StopPlanChoice
}

internal fun chooseStopPlan(
    flags: KillFlags,
    names: KillNames,
): StopPlanChoice {
    val problem = combinationProblem(flags, names)
    if (problem != null) return StopPlanChoice.Invalid(problem)
    return StopPlanChoice.Chosen(StopPlan(stopModeOf(flags), flags.givenTimeoutMs ?: DEFAULT_KILL_TIMEOUT_MS))
}

private fun combinationProblem(
    flags: KillFlags,
    names: KillNames,
): String? =
    when {
        flags.isForced && flags.isNeverForced -> KillRefusalText.forceWithNoForce(names)
        flags.isForced && flags.givenTimeoutMs != null -> KillRefusalText.forceWithTimeout(names)
        flags.isAll && flags.app != null -> KillRefusalText.allWithApp(names)
        else -> null
    }

private fun stopModeOf(flags: KillFlags): StopMode {
    if (flags.isForced) return StopMode.FORCED_ONLY
    if (flags.isNeverForced) return StopMode.GRACEFUL_ONLY
    return StopMode.GRACEFUL_THEN_FORCED
}
