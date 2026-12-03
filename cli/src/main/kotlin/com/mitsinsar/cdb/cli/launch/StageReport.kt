package com.mitsinsar.cdb.cli.launch

import java.nio.file.Path

internal data class StageReport(
    val stage: LaunchStage,
    val target: LaunchTarget,
    val logFile: Path?,
)

internal fun stageMessage(report: StageReport): String {
    val isGradleBuilding = report.target is LaunchTarget.Gradle && report.stage == LaunchStage.PROCESS_STARTED
    if (isGradleBuilding) return LaunchOutcomeText.buildingWithGradle(report.logFile?.toString())
    return LaunchOutcomeText.waitingFor(report.stage)
}
