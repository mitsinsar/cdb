package dev.cdb.cli.restart

import dev.cdb.cli.environment.EnvironmentChoice
import dev.cdb.cli.environment.GivenEnvironment
import dev.cdb.cli.environment.chooseEnvironment
import dev.cdb.cli.launch.RequestedLaunch

internal fun restartEnvironment(
    recorded: RequestedLaunch,
    given: GivenEnvironment,
    osName: String,
): EnvironmentChoice {
    val environment = recorded.environment
    val merged =
        GivenEnvironment(
            locale = given.locale ?: environment.locale,
            timeZone = given.timeZone ?: environment.timeZone,
            scale = given.scale ?: environment.scale,
        )
    return chooseEnvironment(merged, recorded.jvmArgs, osName)
}
