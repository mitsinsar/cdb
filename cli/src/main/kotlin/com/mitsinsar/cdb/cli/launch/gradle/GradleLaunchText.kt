package com.mitsinsar.cdb.cli.launch.gradle

internal object GradleLaunchText {
    const val PROJECT_PLACEHOLDER = "<project>"

    fun noJavaExecTask(taskName: String): String =
        "cdb launch --gradle: no JavaExec task named $taskName. " +
            "Give the exact task name or path, such as run or :desktopApp:run."

    fun pluginDoesNotListTask(taskName: String): String =
        "cdb launch --gradle: $PROJECT_PLACEHOLDER applies the cdb plugin, " +
            "but its cdb { taskNames } does not list $taskName. Add it there."
}
