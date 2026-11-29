package dev.cdb.cli.launch

import java.nio.file.Path

internal data class LaunchContext(
    val variables: Map<String, String>,
    val bundledAgent: Path?,
    val launchId: String,
    val cdbHome: Path,
    val workingDirectory: Path,
)

internal sealed interface SpecChoice {
    data class Built(
        val spec: LaunchSpec,
    ) : SpecChoice

    data class Invalid(
        val problem: String,
    ) : SpecChoice

    data class Refused(
        val problem: String,
    ) : SpecChoice
}

internal fun chooseLaunchSpec(
    flags: LaunchFlags,
    command: List<String>,
    context: LaunchContext,
): SpecChoice {
    val targetFlags = TargetFlags(flags.jar, flags.classpath, flags.main, flags.args, flags.java, command)
    val target =
        when (val choice = chooseTarget(targetFlags, LAUNCH_FLAGS)) {
            is TargetChoice.Chosen -> choice.target
            is TargetChoice.Invalid -> return SpecChoice.Invalid(choice.problem)
        }
    val agentJar = flags.agent ?: context.bundledAgent ?: return SpecChoice.Refused(LaunchText.NO_AGENT)
    val spec = withAbsolutePaths(LaunchSpec(target, launchOptions(flags, agentJar, context)), context.workingDirectory)
    val problem = firstProblem(spec)
    if (problem != null) return SpecChoice.Refused(problem)
    return SpecChoice.Built(spec)
}

private fun firstProblem(spec: LaunchSpec): String? =
    packagedAppProblem(spec.target) ?: agentPathProblem(spec.options.agentJar) ?: javaOptionsProblem(spec)

private fun launchOptions(
    flags: LaunchFlags,
    agentJar: Path,
    context: LaunchContext,
): LaunchOptions {
    val env = flags.env.toMap()
    val appVariables = context.variables + env - flags.unsetEnv.toSet()
    return LaunchOptions(
        java = flags.java ?: defaultJava(appVariables),
        jvmArgs = flags.jvmArgs,
        env = env,
        unsetEnv = flags.unsetEnv,
        existingJavaOptions = appVariables[JAVA_OPTIONS_VARIABLE],
        cwd = flags.cwd,
        name = flags.name,
        dataDir = flags.dataDir,
        agentJar = agentJar,
        inject = flags.inject,
        launchId = context.launchId,
        cdbHome = context.cdbHome,
    )
}
