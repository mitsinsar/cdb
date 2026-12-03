package com.mitsinsar.cdb.cli.restart

import com.github.ajalt.clikt.parameters.groups.OptionGroup
import com.github.ajalt.clikt.parameters.options.flag
import com.github.ajalt.clikt.parameters.options.option
import com.mitsinsar.cdb.cli.DurationText
import com.mitsinsar.cdb.cli.duration.durationOption
import com.mitsinsar.cdb.cli.duration.optionalDurationOption
import com.mitsinsar.cdb.cli.environment.GivenEnvironment
import com.mitsinsar.cdb.cli.kill.DEFAULT_KILL_TIMEOUT_MS
import com.mitsinsar.cdb.cli.launch.LAUNCH_FLAGS
import com.mitsinsar.cdb.cli.launch.LaunchTargetText
import com.mitsinsar.cdb.cli.launch.LaunchText
import com.mitsinsar.cdb.cli.launch.envOption

internal class RestartFlags : OptionGroup() {
    private val env by envOption(RestartText.ENV_HELP)
    private val stopTimeoutMs by durationOption(
        "--stop-timeout",
        RestartText.stopTimeoutHelp(DurationText.of(DEFAULT_KILL_TIMEOUT_MS), DurationText.CLI_FORMAT),
        DEFAULT_KILL_TIMEOUT_MS,
    )
    private val timeoutMs by optionalDurationOption(
        "--timeout",
        LaunchTargetText.timeoutHelp(DurationText.CLI_FORMAT, LAUNCH_FLAGS),
    )
    private val isKeptOnFailure by option("--keep-on-failure", help = LaunchText.KEEP_ON_FAILURE_HELP).flag()

    fun settings(environment: GivenEnvironment): RestartSettings =
        RestartSettings(env.toMap(), stopTimeoutMs, timeoutMs, isKeptOnFailure, environment, LAUNCH_FLAGS)
}
