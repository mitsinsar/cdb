package com.mitsinsar.cdb.cli.restart

import com.mitsinsar.cdb.cli.CommandFailure
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.environment.EnvironmentChoice
import com.mitsinsar.cdb.cli.environment.EnvironmentSettings
import com.mitsinsar.cdb.cli.launch.LAUNCH_FLAGS
import com.mitsinsar.cdb.cli.launch.LaunchContext
import com.mitsinsar.cdb.cli.launch.LaunchInputs
import com.mitsinsar.cdb.cli.launch.LaunchSpec
import com.mitsinsar.cdb.cli.launch.RebuiltLaunch
import com.mitsinsar.cdb.cli.launch.RequestedLaunch
import com.mitsinsar.cdb.cli.launch.SpecChoice
import com.mitsinsar.cdb.cli.launch.bundle.BundleLookup
import com.mitsinsar.cdb.cli.launch.bundleLookupOf
import com.mitsinsar.cdb.cli.launch.chooseLaunchSpec
import com.mitsinsar.cdb.cli.launch.launchInputsOf
import com.mitsinsar.cdb.cli.launch.resolvedBy
import com.mitsinsar.cdb.cli.launchrecord.LaunchRecord

internal sealed interface PreparedLaunch {
    data class Ready(
        val inputs: LaunchInputs,
        val spec: LaunchSpec,
        val warnings: List<String>,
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
    bundleGoneRefusal(record, context)?.let { refusal -> return refusal }
    return when (val choice = restartEnvironment(inputs.requested, settings.environment, context.osName)) {
        is EnvironmentChoice.Chosen -> specFor(withEnvironment(inputs, choice.settings), context)
        is EnvironmentChoice.Refused -> refused(choice.message)
    }
}

private fun bundleGoneRefusal(
    record: LaunchRecord,
    context: LaunchContext,
): PreparedLaunch? {
    val bundle = record.launch.bundle ?: return null
    if (bundleLookupOf(listOf(bundle), context.workingDirectory) !is BundleLookup.NotABundle) return null
    return refused(RestartRefusalText.bundleGone(bundle))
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
        is SpecChoice.Built -> PreparedLaunch.Ready(inputs.resolvedBy(choice.spec), choice.spec, choice.warnings)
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
