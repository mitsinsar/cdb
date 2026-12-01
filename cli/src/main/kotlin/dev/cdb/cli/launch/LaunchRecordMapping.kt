package dev.cdb.cli.launch

import dev.cdb.cli.launchrecord.LaunchRecord
import dev.cdb.cli.launchrecord.RecordedArguments
import java.nio.file.Path

internal fun recordedArgumentsOf(inputs: LaunchInputs): RecordedArguments {
    val requested = inputs.requested
    val target = requested.target
    return RecordedArguments(
        jar = target.jar?.toString(),
        classpath = target.classpath,
        main = target.main,
        args = target.args,
        java = target.java,
        command = target.command,
        jvmArgs = requested.jvmArgs,
        envKeys = requested.env.keys.toList(),
        unsetEnv = requested.unsetEnv,
        cwd = requested.cwd?.toString(),
        givenName = requested.name,
        dataDir = requested.dataDir?.toString(),
        agent = requested.agent?.toString(),
        inject = requested.inject?.let(::wireNameOf),
        until = wireNameOf(inputs.until),
        log = inputs.log?.toString(),
    )
}

internal fun launchInputsOf(
    record: LaunchRecord,
    env: Map<String, String>,
): LaunchInputs {
    val launch = record.launch
    val target =
        TargetFlags(launch.jar?.let(Path::of), launch.classpath, launch.main, launch.args, launch.java, launch.command)
    val requested =
        RequestedLaunch(
            target = target,
            jvmArgs = launch.jvmArgs,
            env = env,
            unsetEnv = launch.unsetEnv,
            cwd = launch.cwd?.let(Path::of),
            name = launch.givenName,
            dataDir = launch.dataDir?.let(Path::of),
            agent = launch.agent?.let(Path::of),
            inject = Inject.entries.firstOrNull { inject -> wireNameOf(inject) == launch.inject },
        )
    val until = Until.entries.firstOrNull { option -> wireNameOf(option) == launch.until } ?: Until.WINDOW
    return LaunchInputs(requested, Path.of(record.workingDirectory), until, launch.log?.let(Path::of))
}

private fun wireNameOf(option: Enum<*>): String = option.name.lowercase()
