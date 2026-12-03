package com.mitsinsar.cdb.cli.launch

import com.mitsinsar.cdb.cli.DurationText

private const val NAME_JOINER = " and "

internal object LaunchTargetText {
    fun oneTarget(names: LaunchTargetNames): String =
        "Give exactly one of ${names.jar}, ${names.classpath} with ${names.main}, ${names.gradle}, or ${names.command}."

    fun classpathWithMain(names: LaunchTargetNames): String =
        "${names.classpath} and ${names.main} go together; give both."

    fun argAndJavaNeedJar(names: LaunchTargetNames): String {
        val extras = listOfNotNull(names.args, names.java).joinToString(NAME_JOINER)
        return "Give $extras only with ${names.jar}, or with ${names.classpath} and ${names.main}."
    }

    fun timeoutHelp(
        defaultMillis: Long,
        gradleMillis: Long,
        format: String,
    ): String = "${LaunchText.timeoutHelp(defaultMillis, format)} With --gradle: ${DurationText.of(gradleMillis)}."

    fun needsGradle(
        flag: String,
        names: LaunchTargetNames,
    ): String = "Give $flag only with ${names.gradle}."

    fun notWithGradle(
        flag: String,
        names: LaunchTargetNames,
    ): String =
        "${names.gradle} cannot be combined with $flag: Gradle starts the build's own task, " +
            "with the build's Java and the agent from cdb's bundled Gradle plugin."

    fun invalidTask(
        problem: String,
        names: LaunchTargetNames,
    ): String = "${names.task}: $problem"
}
