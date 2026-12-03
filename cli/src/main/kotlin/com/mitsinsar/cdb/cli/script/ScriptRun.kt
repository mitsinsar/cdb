package com.mitsinsar.cdb.cli.script

import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.step.StepEcho
import com.mitsinsar.cdb.cli.step.StepOutcome
import com.mitsinsar.cdb.cli.step.StepRequest
import com.mitsinsar.cdb.cli.step.StepRunner

internal data class RanStep(
    val step: ScriptStep,
    val outcome: StepOutcome,
)

internal data class RunResult(
    val stepCount: Int,
    val ran: List<RanStep>,
    val exitCode: Int,
    val durationMs: Long,
)

internal data class ScriptRunMode(
    val app: String?,
    val isJson: Boolean,
    val newEcho: () -> StepEcho,
    val beforeStep: (ScriptStep) -> Unit,
)

internal class ScriptRun(
    private val runner: StepRunner,
    private val clock: () -> Long,
) {
    fun run(
        steps: List<ScriptStep>,
        mode: ScriptRunMode,
    ): RunResult {
        val startMs = clock()
        val ran = mutableListOf<RanStep>()
        for (step in steps) {
            mode.beforeStep(step)
            val outcome = runner.run(StepRequest(step.words, mode.app, mode.isJson), mode.newEcho())
            ran += RanStep(step, outcome)
            if (outcome.exitCode != ExitCode.DONE.value) break
        }
        val exitCode = ran.lastOrNull()?.outcome?.exitCode ?: ExitCode.DONE.value
        return RunResult(steps.size, ran.toList(), exitCode, clock() - startMs)
    }
}
