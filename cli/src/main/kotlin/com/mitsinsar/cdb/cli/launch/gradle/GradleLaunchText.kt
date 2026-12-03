package com.mitsinsar.cdb.cli.launch.gradle

private const val TASK_EXAMPLES = "such as run or :desktopApp:run"

internal object GradleLaunchText {
    const val PROJECT_PLACEHOLDER = "<project>"
    const val NO_PLUGIN =
        "No Gradle plugin jar found next to this cdb, so cdb launch --gradle cannot load the agent. Reinstall cdb."

    fun noJavaExecTask(taskName: String): String =
        "cdb launch --gradle: no JavaExec task named $taskName. " +
            "Give the exact task name or path, $TASK_EXAMPLES."

    fun pluginDoesNotListTask(taskName: String): String =
        "cdb launch --gradle: $PROJECT_PLACEHOLDER applies the cdb plugin, " +
            "but its cdb { taskNames } does not list $taskName. Add it there."

    fun notOneTask(text: String): String = "\"$text\" is not a task name or path. Give one, $TASK_EXAMPLES."

    fun taskList(text: String): String = "\"$text\" is a list of tasks. Give one task name or path, $TASK_EXAMPLES."

    fun relativeTaskPath(text: String): String =
        "\"$text\" is a relative task path. Start it with a colon, as in :$text."

    fun couldNotWriteInitScript(
        scriptFile: String,
        reason: String,
    ): String = "Could not write the Gradle init script $scriptFile: $reason"

    fun noWrapper(
        wrapperName: String,
        folder: String,
    ): String =
        "No $wrapperName in $folder or above it. " +
            "Run cdb launch --gradle in your Gradle project, or give the project with --cwd."
}
