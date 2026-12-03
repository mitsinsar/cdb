package com.mitsinsar.cdb.cli.launch

private const val NAME_JOINER = " and "

internal object LaunchTargetText {
    fun oneTarget(names: LaunchTargetNames): String =
        "Give exactly one of ${names.jar}, ${names.classpath} with ${names.main}, or ${names.command}."

    fun classpathWithMain(names: LaunchTargetNames): String =
        "${names.classpath} and ${names.main} go together; give both."

    fun argAndJavaNeedJar(names: LaunchTargetNames): String {
        val extras = listOfNotNull(names.args, names.java).joinToString(NAME_JOINER)
        return "Give $extras only with ${names.jar}, or with ${names.classpath} and ${names.main}."
    }
}
