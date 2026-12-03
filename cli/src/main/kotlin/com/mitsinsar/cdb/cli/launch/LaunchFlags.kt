package com.mitsinsar.cdb.cli.launch

import com.github.ajalt.clikt.core.ParameterHolder
import com.github.ajalt.clikt.parameters.groups.OptionGroup
import com.github.ajalt.clikt.parameters.options.OptionWithValues
import com.github.ajalt.clikt.parameters.options.convert
import com.github.ajalt.clikt.parameters.options.default
import com.github.ajalt.clikt.parameters.options.flag
import com.github.ajalt.clikt.parameters.options.multiple
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.types.choice
import com.github.ajalt.clikt.parameters.types.path
import com.mitsinsar.cdb.cli.DurationText
import com.mitsinsar.cdb.cli.duration.optionalDurationOption
import com.mitsinsar.cdb.cli.environment.EnvironmentSettings
import com.mitsinsar.cdb.cli.environment.JVM_ARG_FLAG
import com.mitsinsar.cdb.cli.launch.bundle.OWN_RUNTIME_FLAG

internal const val ATTACH_FLAG = "--attach"
internal const val AGENT_FLAG = "--agent"
internal const val INJECT_FLAG = "--inject"
internal const val COPY_FLAG = "--copy"
internal const val DATA_DIR_FLAG = "--data-dir"
private const val ENV_SEPARATOR = '='
private const val ENV_METAVAR = "KEY=VALUE"

internal class LaunchFlags : OptionGroup() {
    val jar by option(LAUNCH_FLAGS.jar, help = LaunchText.JAR_HELP).path()
    val classpath by option(LAUNCH_FLAGS.classpath, "-cp", help = LaunchText.CLASSPATH_HELP)
    val main by option(LAUNCH_FLAGS.main, help = LaunchText.MAIN_HELP)
    val args by option(
        LAUNCH_FLAGS.args,
        help = repeatable(LaunchTargetText.argMeaning(LAUNCH_FLAGS)),
    ).multiple()
    val isGradle by option(LAUNCH_FLAGS.gradle, help = LaunchText.GRADLE_HELP).flag()
    val task by option(LAUNCH_FLAGS.task, help = LaunchTargetText.taskMeaning(LAUNCH_FLAGS))
    val gradleArgs by option(
        LAUNCH_FLAGS.gradleArgs,
        help = repeatable(LaunchTargetText.gradleArgMeaning(LAUNCH_FLAGS)),
    ).multiple()
    val java by option(JAVA_FLAG, help = LaunchText.JAVA_HELP)
    val jvmArgs by option(JVM_ARG_FLAG, help = LaunchText.JVM_ARG_HELP).multiple()
    val env by envOption(LaunchText.ENV_HELP)
    val unsetEnv by option("--unset-env", help = LaunchText.UNSET_ENV_HELP).multiple()
    val cwd by option("--cwd", help = LaunchText.CWD_HELP).path(mustExist = true, canBeFile = false)
    val name by option("--name", help = LaunchText.NAME_HELP)
    val dataDir by option(DATA_DIR_FLAG, help = LaunchText.DATA_DIR_HELP).path()
    val agent by option(AGENT_FLAG, help = LaunchText.AGENT_HELP).path(mustExist = true, canBeDir = false)
    val inject by option(INJECT_FLAG, help = LaunchText.INJECT_HELP)
        .choice(INJECT_NAMES)
    val until by option("--until", help = LaunchText.UNTIL_HELP)
        .choice(UNTIL_NAMES)
        .default(Until.WINDOW)
    val timeoutMs by optionalDurationOption(
        "--timeout",
        LaunchTargetText.timeoutHelp(DurationText.CLI_FORMAT, LAUNCH_FLAGS),
    )
    val isAttached by option(ATTACH_FLAG, help = LaunchText.ATTACH_HELP).flag()
    val log by option("--log", help = LaunchText.LOG_HELP).path()
    val isCopied by option(COPY_FLAG, help = LaunchText.COPY_HELP).flag()
    val isOwnRuntime by option(OWN_RUNTIME_FLAG, help = LaunchText.OWN_RUNTIME_HELP).flag()
    val isKeptOnFailure by option("--keep-on-failure", help = LaunchText.KEEP_ON_FAILURE_HELP).flag()

    fun settingsFor(target: LaunchTarget): LaunchSettings =
        LaunchSettings(until, timeoutMs ?: defaultLaunchTimeoutMs(target), isAttached, log, isKeptOnFailure)

    fun requested(
        command: List<String>,
        environment: EnvironmentSettings,
    ): RequestedLaunch =
        RequestedLaunch(
            target = TargetFlags(jar, classpath, main, args, java, command, isGradle, task, gradleArgs),
            jvmArgs = jvmArgs,
            env = env.toMap(),
            unsetEnv = unsetEnv,
            cwd = cwd,
            name = name,
            dataDir = dataDir,
            agent = agent,
            inject = inject,
            environment = environment,
            isCopied = isCopied,
            isOwnRuntime = isOwnRuntime,
        )
}

internal fun ParameterHolder.envOption(
    help: String,
): OptionWithValues<List<Pair<String, String>>, Pair<String, String>, Pair<String, String>> =
    option("--env", help = help, metavar = ENV_METAVAR)
        .convert { entry -> environmentEntry(entry) ?: fail(LaunchText.notKeyValue(entry)) }
        .multiple()

private fun environmentEntry(entry: String): Pair<String, String>? {
    val key = entry.substringBefore(ENV_SEPARATOR, missingDelimiterValue = "")
    if (key.isEmpty()) return null
    return key to entry.substringAfter(ENV_SEPARATOR)
}
