package dev.cdb.cli.restart

import dev.cdb.cli.environment.EnvironmentChoice
import dev.cdb.cli.environment.EnvironmentText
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
        given.copy(
            locale = given.locale ?: environment.locale,
            timeZone = given.timeZone ?: environment.timeZone,
            scale = given.scale ?: environment.scale,
        )
    val choice = chooseEnvironment(merged, recorded.jvmArgs, osName)
    if (choice !is EnvironmentChoice.GivenTwice) return choice
    return choice.copy(message = "${choice.message} ${EnvironmentText(given.names).relaunchToChange(choice.jvmArg)}")
}
