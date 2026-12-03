package com.mitsinsar.cdb.cli.launch

import com.mitsinsar.cdb.cli.launch.gradle.GradleInitSettings
import com.mitsinsar.cdb.cli.launch.gradle.gradleInitScriptFile

private const val PROJECT_FOLDER_OPTION = "-p"
private const val INIT_SCRIPT_OPTION = "--init-script"
private const val TASK_NAMES_PROPERTY_OPTION = "-Pcdb.taskNames="
private const val ENABLED_PROPERTY_OPTION = "-Pcdb.enabled=true"
private const val TASK_PATH_SEPARATOR = ":"

internal fun gradleCommand(
    target: LaunchTarget.Gradle,
    options: LaunchOptions,
): List<String> =
    listOf(
        target.wrapper.toString(),
        PROJECT_FOLDER_OPTION,
        target.projectFolder.toString(),
        givenTaskText(target),
        INIT_SCRIPT_OPTION,
        gradleInitScriptFile(options.cdbHome, options.launchId).toString(),
        TASK_NAMES_PROPERTY_OPTION + target.task.name,
        ENABLED_PROPERTY_OPTION,
    ) + target.gradleArgs

internal fun gradleInitSettingsOf(
    target: LaunchTarget.Gradle,
    options: LaunchOptions,
): GradleInitSettings =
    GradleInitSettings(
        pluginJar = target.pluginJar,
        task = target.task,
        launchJvmArgs = options.jvmArgs + launchPropertiesOf(options),
        appArgs = target.appArgs,
        environment = environmentChanges(options),
    )

private fun givenTaskText(target: LaunchTarget.Gradle): String {
    val projectPath = target.task.projectPath ?: return target.task.name
    return projectPath.removeSuffix(TASK_PATH_SEPARATOR) + TASK_PATH_SEPARATOR + target.task.name
}
