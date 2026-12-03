package com.mitsinsar.cdb.cli.launch

import com.mitsinsar.cdb.cli.launch.bundle.AppBundle
import com.mitsinsar.cdb.cli.launch.bundle.BundleCopy
import com.mitsinsar.cdb.cli.launch.bundle.BundleCopyText
import com.mitsinsar.cdb.cli.launch.bundle.BundleJavaCheck
import com.mitsinsar.cdb.cli.launch.bundle.BundleJavaVersions
import com.mitsinsar.cdb.cli.launch.bundle.BundleText
import com.mitsinsar.cdb.cli.launch.bundle.JavaSetting
import com.mitsinsar.cdb.cli.launch.bundle.LaunchConfigParse
import com.mitsinsar.cdb.cli.launch.bundle.bundleCopyOf
import com.mitsinsar.cdb.cli.launch.bundle.checkBundleJava
import com.mitsinsar.cdb.cli.launch.bundle.readLaunchConfig
import com.mitsinsar.cdb.cli.launch.bundle.readRuntimeRelease
import com.mitsinsar.cdb.cli.launch.bundle.runningFrom

internal fun refusedBundleInject(
    requested: RequestedLaunch,
    names: LaunchTargetNames,
): SpecChoice.Invalid? {
    if (requested.inject == null) return null
    val inject = names.inject ?: return null
    return SpecChoice.Invalid(BundleText.notWithBundle(inject))
}

internal fun bundleLaunchSpec(
    choice: TargetChoice.BundleChosen,
    requested: RequestedLaunch,
    context: LaunchContext,
): SpecChoice {
    val agentJar = requested.agent ?: context.bundledAgent ?: return SpecChoice.Refused(LaunchText.NO_AGENT)
    val copy = copyRequestedOf(choice.bundle, requested, context)
    val config =
        when (val parsed = readLaunchConfig(copy?.let(choice.bundle::runningFrom) ?: choice.bundle)) {
            is LaunchConfigParse.Parsed -> parsed.config
            is LaunchConfigParse.Invalid -> return SpecChoice.Refused(parsed.problem)
        }
    val runtime = readRuntimeRelease(choice.bundle)
    val target = LaunchTarget.Bundle(choice.bundle, config, runtime, bundleModeOf(requested), choice.appArgs, copy)
    val options = launchOptions(requested, agentJar, context).copy(name = requested.name ?: choice.bundle.name)
    val spec = withAbsolutePaths(LaunchSpec(target, options), context.workingDirectory)
    val problem = firstProblem(spec)
    if (problem != null) return SpecChoice.Refused(problem)
    return when (target.mode) {
        BundleMode.JDK -> checkedJava(BuiltBundle(spec, target, choice.javaSetting, appVariablesOf(requested, context)))
        BundleMode.OWN_RUNTIME -> checkedRuntime(spec, target, choice.ownRuntimeName)
    }
}

private fun bundleModeOf(requested: RequestedLaunch): BundleMode {
    if (requested.isOwnRuntime) return BundleMode.OWN_RUNTIME
    return BundleMode.JDK
}

private fun copyRequestedOf(
    bundle: AppBundle,
    requested: RequestedLaunch,
    context: LaunchContext,
): BundleCopy? {
    if (!requested.isCopied) return null
    return bundleCopyOf(bundle, context.cdbHome, context.launchId)
}

internal fun refusedCopyWithoutBundle(
    requested: RequestedLaunch,
    names: LaunchTargetNames,
): SpecChoice.Invalid? {
    if (!requested.isCopied) return null
    return SpecChoice.Invalid(BundleCopyText.needsBundle(names.copy))
}

private data class BuiltBundle(
    val spec: LaunchSpec,
    val target: LaunchTarget.Bundle,
    val javaSetting: JavaSetting,
    val variables: Map<String, String>,
)

private fun checkedJava(built: BuiltBundle): SpecChoice {
    val spec = built.spec
    val java = spec.options.java
    val versions =
        BundleJavaVersions(
            built.target.bundle.name,
            built.target.runtime?.javaMajor,
            java,
            readJdkJavaMajor(java, built.variables),
        )
    return when (val check = checkBundleJava(versions, built.javaSetting)) {
        BundleJavaCheck.Fits -> SpecChoice.Built(spec, warnings = emptyList())
        is BundleJavaCheck.Unchecked -> SpecChoice.Built(spec, listOf(check.warning))
        is BundleJavaCheck.TooOld -> SpecChoice.Refused(check.problem)
    }
}
