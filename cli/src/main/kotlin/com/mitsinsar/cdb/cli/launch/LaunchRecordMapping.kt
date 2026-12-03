package com.mitsinsar.cdb.cli.launch

import com.mitsinsar.cdb.cli.environment.EnvironmentSettings
import com.mitsinsar.cdb.cli.launchrecord.LaunchRecord
import com.mitsinsar.cdb.cli.launchrecord.RecordedArguments
import java.nio.file.Path

internal fun recordedArgumentsOf(inputs: LaunchInputs): RecordedArguments {
    val requested = inputs.requested
    val target = requested.target
    val bundle = inputs.bundle
    return RecordedArguments(
        jar = target.jar?.toString(),
        classpath = target.classpath,
        main = target.main,
        args = target.args,
        java = target.java,
        command = target.command.takeIf { bundle == null }.orEmpty(),
        jvmArgs = requested.jvmArgs,
        envKeys = requested.env.keys.toList(),
        unsetEnv = requested.unsetEnv,
        cwd = requested.cwd?.toString(),
        givenName = requested.name,
        dataDir = requested.dataDir?.toString(),
        agent = requested.agent?.toString(),
        inject = requested.inject?.let(INJECT_NAMES::nameOf),
        until = UNTIL_NAMES.nameOf(inputs.until),
        log = inputs.log?.toString(),
        locale = requested.environment.locale,
        timeZone = requested.environment.timeZone,
        scale = requested.environment.scale,
        gradle = target.isGradle,
        task = target.task,
        gradleArgs = target.gradleArgs,
        bundle = bundle?.toString(),
        ownRuntime = requested.isOwnRuntime,
        copy = requested.isCopied,
    )
}

internal sealed interface RebuiltLaunch {
    data class Rebuilt(
        val inputs: LaunchInputs,
    ) : RebuiltLaunch

    data class Unreadable(
        val problem: String,
    ) : RebuiltLaunch
}

internal fun launchInputsOf(
    record: LaunchRecord,
    env: Map<String, String>,
): RebuiltLaunch {
    val launch = record.launch
    val inject = launch.inject?.let { stored -> INJECT_NAMES[stored] ?: return unknownValue("inject", stored) }
    val until = UNTIL_NAMES[launch.until] ?: return unknownValue("until", launch.until)
    val requested =
        RequestedLaunch(
            target = targetFlagsOf(launch),
            jvmArgs = launch.jvmArgs,
            env = env,
            unsetEnv = launch.unsetEnv,
            cwd = launch.cwd?.let(Path::of),
            name = launch.givenName,
            dataDir = launch.dataDir?.let(Path::of),
            agent = launch.agent?.let(Path::of),
            inject = inject,
            environment = EnvironmentSettings(launch.locale, launch.timeZone, launch.scale),
            isCopied = launch.copy,
            isOwnRuntime = launch.ownRuntime,
        )
    return RebuiltLaunch.Rebuilt(
        LaunchInputs(
            requested,
            Path.of(record.workingDirectory),
            until,
            launch.log?.let(Path::of),
            launch.bundle?.let(Path::of),
        ),
    )
}

private fun targetFlagsOf(launch: RecordedArguments): TargetFlags =
    TargetFlags(
        jar = launch.jar?.let(Path::of),
        classpath = launch.classpath,
        main = launch.main,
        args = launch.args,
        java = launch.java,
        command = launch.bundle?.let(::listOf) ?: launch.command,
        isGradle = launch.gradle,
        task = launch.task,
        gradleArgs = launch.gradleArgs,
    )

private fun unknownValue(
    field: String,
    value: String,
): RebuiltLaunch = RebuiltLaunch.Unreadable(LaunchText.unknownStoredValue(field, value))
