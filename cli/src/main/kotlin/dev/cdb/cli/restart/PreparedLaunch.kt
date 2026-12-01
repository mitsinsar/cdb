package dev.cdb.cli.restart

import dev.cdb.cli.CommandFailure
import dev.cdb.cli.ExitCode
import dev.cdb.cli.environment.EnvironmentChoice
import dev.cdb.cli.environment.EnvironmentSettings
import dev.cdb.cli.launch.LAUNCH_FLAGS
import dev.cdb.cli.launch.LaunchContext
import dev.cdb.cli.launch.LaunchInputs
import dev.cdb.cli.launch.LaunchSpec
import dev.cdb.cli.launch.RebuiltLaunch
import dev.cdb.cli.launch.RequestedLaunch
import dev.cdb.cli.launch.SpecChoice
import dev.cdb.cli.launch.chooseLaunchSpec
import dev.cdb.cli.launch.launchInputsOf
import dev.cdb.cli.launchrecord.LaunchRecord

internal sealed interface PreparedLaunch {
    data class Ready(
        val inputs: LaunchInputs,
        val spec: LaunchSpec,
    ) : PreparedLaunch

    data class Refused(
        val failure: CommandFailure,
    ) : PreparedLaunch
}

internal fun prepareLaunch(
    record: LaunchRecord,
    settings: RestartSettings,
    context: LaunchContext,
): PreparedLaunch {
    val env =
        when (val check = checkEnv(record, settings.env)) {
            is EnvCheck.Covered -> check.env
            is EnvCheck.Missing -> return refused(RestartRefusalText.envMissing(record.name, check.keys))
            is EnvCheck.Unexpected -> return refused(RestartRefusalText.envUnexpected(check.keys, record.name))
        }
    val inputs =
        when (val rebuilt = launchInputsOf(record, env)) {
            is RebuiltLaunch.Rebuilt -> rebuilt.inputs
            is RebuiltLaunch.Unreadable -> return refused(rebuilt.problem)
        }
    return when (val choice = restartEnvironment(inputs.requested, settings.environment, context.osName)) {
        is EnvironmentChoice.Chosen -> specFor(withEnvironment(inputs, choice.settings), context)
        is EnvironmentChoice.Refused -> refused(choice.message)
    }
}

private fun withEnvironment(
    inputs: LaunchInputs,
    environment: EnvironmentSettings,
): LaunchInputs = inputs.copy(requested = inputs.requested.copy(environment = environment))

private fun specFor(
    inputs: LaunchInputs,
    context: LaunchContext,
): PreparedLaunch =
    when (val choice = chooseLaunchSpec(replayed(inputs), context, LAUNCH_FLAGS)) {
        is SpecChoice.Built -> PreparedLaunch.Ready(inputs, choice.spec)
        is SpecChoice.Invalid -> refused(choice.problem)
        is SpecChoice.Refused -> refused(choice.problem)
    }

// The first launch ran its app in the directory cdb launch ran in, so the replay does too.
private fun replayed(inputs: LaunchInputs): RequestedLaunch {
    val requested = inputs.requested
    val cwd = requested.cwd?.let(inputs.workingDirectory::resolve) ?: inputs.workingDirectory
    return requested.copy(cwd = cwd)
}

private fun refused(problem: String): PreparedLaunch =
    PreparedLaunch.Refused(CommandFailure(ExitCode.BAD_USAGE, problem))
