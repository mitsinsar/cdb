package com.mitsinsar.cdb.cli.launch

import com.mitsinsar.cdb.cli.launch.bundle.BundleJavaCheck
import com.mitsinsar.cdb.cli.launch.bundle.BundleJavaVersions
import com.mitsinsar.cdb.cli.launch.bundle.BundleText
import com.mitsinsar.cdb.cli.launch.bundle.LaunchConfigParse
import com.mitsinsar.cdb.cli.launch.bundle.checkBundleJava
import com.mitsinsar.cdb.cli.launch.bundle.readLaunchConfig
import com.mitsinsar.cdb.cli.launch.bundle.readRuntimeRelease

internal fun refusedBundleInject(requested: RequestedLaunch): SpecChoice.Invalid? {
    if (requested.inject == null) return null
    return SpecChoice.Invalid(BundleText.notWithBundle(INJECT_FLAG))
}

internal fun bundleLaunchSpec(
    choice: TargetChoice.BundleChosen,
    requested: RequestedLaunch,
    context: LaunchContext,
): SpecChoice {
    val agentJar = requested.agent ?: context.bundledAgent ?: return SpecChoice.Refused(LaunchText.NO_AGENT)
    val config =
        when (val parsed = readLaunchConfig(choice.bundle)) {
            is LaunchConfigParse.Parsed -> parsed.config
            is LaunchConfigParse.Invalid -> return SpecChoice.Refused(parsed.problem)
        }
    val runtime = readRuntimeRelease(choice.bundle)
    val target = LaunchTarget.Bundle(choice.bundle, config, runtime, BundleMode.JDK, choice.appArgs)
    val options = launchOptions(requested, agentJar, context).copy(name = requested.name ?: choice.bundle.name)
    val spec = withAbsolutePaths(LaunchSpec(target, options), context.workingDirectory)
    val problem = firstProblem(spec)
    if (problem != null) return SpecChoice.Refused(problem)
    return checkedJava(spec, target, context)
}

private fun checkedJava(
    spec: LaunchSpec,
    target: LaunchTarget.Bundle,
    context: LaunchContext,
): SpecChoice {
    val java = spec.options.java
    val versions =
        BundleJavaVersions(
            target.bundle.name,
            target.runtime?.javaMajor,
            java,
            readJdkJavaMajor(java, context.variables),
        )
    return when (val check = checkBundleJava(versions, JAVA_FLAG)) {
        BundleJavaCheck.Fits -> SpecChoice.Built(spec, warnings = emptyList())
        is BundleJavaCheck.Unchecked -> SpecChoice.Built(spec, listOf(check.warning))
        is BundleJavaCheck.TooOld -> SpecChoice.Refused(check.problem)
    }
}
