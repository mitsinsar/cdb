package com.mitsinsar.cdb.cli.kill

import com.mitsinsar.cdb.cli.stop.StopMode
import com.mitsinsar.cdb.cli.stop.StopPlan

// On Windows no process can be asked to quit, so asking first and forcing later is forcing at once there.
internal fun planFor(
    processes: List<ProcessHandle>,
    plan: StopPlan,
): StopPlan {
    if (plan.mode != StopMode.GRACEFUL_THEN_FORCED) return plan
    if (processes.isEmpty() || processes.any(ProcessHandle::supportsNormalTermination)) return plan
    return plan.copy(mode = StopMode.FORCED_ONLY)
}
