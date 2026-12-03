package com.mitsinsar.cdb.cli.launch

import java.nio.file.Path

internal data class LaunchContext(
    val variables: Map<String, String>,
    val bundledAgent: Path?,
    val bundledPlugin: Path?,
    val launchId: String,
    val cdbHome: Path,
    val workingDirectory: Path,
    val osName: String,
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
    requested: RequestedLaunch,
    context: LaunchContext,
    names: LaunchTargetNames,
): SpecChoice {
    val target =
        when (val choice = chooseTarget(requested.target, names)) {
            is TargetChoice.Chosen -> choice.target
            is TargetChoice.Invalid -> return SpecChoice.Invalid(choice.problem)
        }
    val agentJar = requested.agent ?: context.bundledAgent ?: return SpecChoice.Refused(LaunchText.NO_AGENT)
    val options = launchOptions(requested, agentJar, context)
    val spec = withAbsolutePaths(LaunchSpec(target, options), context.workingDirectory)
    val problem = firstProblem(spec)
    if (problem != null) return SpecChoice.Refused(problem)
    return SpecChoice.Built(spec)
}

private fun firstProblem(spec: LaunchSpec): String? =
    packagedAppProblem(spec.target) ?: agentPathProblem(spec.options.agentJar) ?: javaOptionsProblem(spec)

private fun launchOptions(
    requested: RequestedLaunch,
    agentJar: Path,
    context: LaunchContext,
): LaunchOptions {
    val appVariables = context.variables + requested.env - requested.unsetEnv.toSet()
    return LaunchOptions(
        java = requested.target.java ?: defaultJava(appVariables),
        jvmArgs = requested.jvmArgs,
        env = requested.env,
        unsetEnv = requested.unsetEnv,
        existingJavaOptions = appVariables[JAVA_OPTIONS_VARIABLE],
        cwd = requested.cwd,
        name = requested.name,
        dataDir = requested.dataDir,
        agentJar = agentJar,
        inject = requested.inject,
        launchId = context.launchId,
        cdbHome = context.cdbHome,
        environment = requested.environment,
    )
}
