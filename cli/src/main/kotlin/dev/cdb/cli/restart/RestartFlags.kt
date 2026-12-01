package dev.cdb.cli.restart

import com.github.ajalt.clikt.parameters.groups.OptionGroup
import com.github.ajalt.clikt.parameters.options.flag
import com.github.ajalt.clikt.parameters.options.option
import dev.cdb.cli.DurationText
import dev.cdb.cli.duration.durationOption
import dev.cdb.cli.environment.GivenEnvironment
import dev.cdb.cli.kill.DEFAULT_KILL_TIMEOUT_MS
import dev.cdb.cli.launch.DEFAULT_LAUNCH_TIMEOUT_MS
import dev.cdb.cli.launch.LaunchText
import dev.cdb.cli.launch.envOption

internal class RestartFlags : OptionGroup() {
    private val env by envOption(RestartText.ENV_HELP)
    private val stopTimeoutMs by durationOption(
        "--stop-timeout",
        RestartText.stopTimeoutHelp(DurationText.of(DEFAULT_KILL_TIMEOUT_MS), DurationText.CLI_FORMAT),
        DEFAULT_KILL_TIMEOUT_MS,
    )
    private val timeoutMs by durationOption(
        "--timeout",
        LaunchText.timeoutHelp(DEFAULT_LAUNCH_TIMEOUT_MS, DurationText.CLI_FORMAT),
        DEFAULT_LAUNCH_TIMEOUT_MS,
    )
    private val isKeptOnFailure by option("--keep-on-failure", help = LaunchText.KEEP_ON_FAILURE_HELP).flag()

    fun settings(environment: GivenEnvironment): RestartSettings =
        RestartSettings(env.toMap(), stopTimeoutMs, timeoutMs, isKeptOnFailure, environment)
}
