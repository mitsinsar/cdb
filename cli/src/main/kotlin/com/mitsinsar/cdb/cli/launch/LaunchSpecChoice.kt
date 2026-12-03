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
        val warnings: List<String>,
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
): SpecChoice =
    when (val choice = chooseTarget(requested.target, names, context.workingDirectory)) {
        is TargetChoice.Chosen -> {
            refusedCopyWithoutBundle(requested, names)
                ?: refusedOwnRuntimeWithoutBundle(requested, names)
                ?: javaLaunchSpec(choice.target, requested, context)
        }

        is TargetChoice.GradleChosen -> {
            refusedAgentFlag(requested, names)
                ?: refusedCopyWithoutBundle(requested, names)
                ?: refusedOwnRuntimeWithoutBundle(requested, names)
                ?: gradleLaunchSpec(choice, requested, context)
        }

        is TargetChoice.BundleChosen -> {
            refusedOwnRuntimeFlag(requested, names)
                ?: refusedBundleInject(requested, names)
                ?: bundleLaunchSpec(choice, requested, context)
        }

        is TargetChoice.Invalid -> {
            SpecChoice.Invalid(choice.problem)
        }

        is TargetChoice.Refused -> {
            SpecChoice.Refused(choice.problem)
        }
    }

private fun refusedAgentFlag(
    requested: RequestedLaunch,
    names: LaunchTargetNames,
): SpecChoice.Invalid? =
    givenAgentFlag(requested)?.let { flag -> SpecChoice.Invalid(LaunchTargetText.notWithGradle(flag, names)) }

private fun javaLaunchSpec(
    target: LaunchTarget,
    requested: RequestedLaunch,
    context: LaunchContext,
): SpecChoice {
    val agentJar = requested.agent ?: context.bundledAgent ?: return SpecChoice.Refused(LaunchText.NO_AGENT)
    val options = launchOptions(requested, agentJar, context)
    val spec = withAbsolutePaths(LaunchSpec(target, options), context.workingDirectory)
    val problem = firstProblem(spec)
    if (problem != null) return SpecChoice.Refused(problem)
    return SpecChoice.Built(spec, warnings = emptyList())
}

internal fun firstProblem(spec: LaunchSpec): String? =
    packagedAppProblem(spec.target) ?: spec.options.agentJar?.let(::agentPathProblem) ?: javaOptionsProblem(spec)

internal fun appVariablesOf(
    requested: RequestedLaunch,
    context: LaunchContext,
): Map<String, String> = context.variables + requested.env - requested.unsetEnv.toSet()

internal fun launchOptions(
    requested: RequestedLaunch,
    agentJar: Path?,
    context: LaunchContext,
): LaunchOptions {
    val appVariables = appVariablesOf(requested, context)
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
