package com.mitsinsar.cdb.cli.launch

import com.mitsinsar.cdb.cli.launch.gradle.GradleLaunchText
import com.mitsinsar.cdb.cli.launch.gradle.findGradleWrapper
import com.mitsinsar.cdb.cli.launch.gradle.gradleWrapperName
import java.nio.file.Path

internal fun givenAgentFlag(requested: RequestedLaunch): String? {
    if (requested.agent != null) return AGENT_FLAG
    if (requested.inject != null) return INJECT_FLAG
    return null
}

internal fun gradleLaunchSpec(
    choice: TargetChoice.GradleChosen,
    requested: RequestedLaunch,
    context: LaunchContext,
): SpecChoice {
    val pluginJar = context.bundledPlugin ?: return SpecChoice.Refused(GradleLaunchText.NO_PLUGIN)
    val projectFolder = projectFolderOf(requested, context)
    val wrapperName = gradleWrapperName(context.osName)
    val wrapper =
        findGradleWrapper(projectFolder, wrapperName)
            ?: return SpecChoice.Refused(GradleLaunchText.noWrapper(wrapperName, projectFolder.toString()))
    val target = LaunchTarget.Gradle(wrapper, pluginJar, projectFolder, choice.task, choice.gradleArgs, choice.appArgs)
    val options = launchOptions(requested, agentJar = null, context).copy(cwd = projectFolder)
    val spec = withAbsolutePaths(LaunchSpec(target, options), context.workingDirectory)
    return SpecChoice.Built(spec, warnings = emptyList())
}

private fun projectFolderOf(
    requested: RequestedLaunch,
    context: LaunchContext,
): Path {
    val cwd = requested.cwd ?: return context.workingDirectory
    return context.workingDirectory.resolve(cwd).normalize()
}
