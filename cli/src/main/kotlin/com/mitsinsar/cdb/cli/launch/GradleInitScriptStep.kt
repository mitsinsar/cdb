package com.mitsinsar.cdb.cli.launch

import com.mitsinsar.cdb.cli.launch.gradle.GradleLaunchText
import com.mitsinsar.cdb.cli.launch.gradle.gradleInitScriptFile
import com.mitsinsar.cdb.cli.launch.gradle.writeGradleInitScript
import java.io.IOException
import java.nio.file.Files

internal fun writeInitScriptFor(spec: LaunchSpec): String? {
    val target = spec.target as? LaunchTarget.Gradle ?: return null
    val scriptFile = gradleInitScriptFile(spec.options.cdbHome, spec.options.launchId)
    return try {
        writeGradleInitScript(scriptFile, gradleInitSettingsOf(target, spec.options))
        null
    } catch (error: IOException) {
        GradleLaunchText.couldNotWriteInitScript(scriptFile.toString(), reasonOf(error))
    }
}

// A script left behind is harmless, so failing to delete it must not hide why the launch did not start.
internal fun deleteInitScriptFor(spec: LaunchSpec) {
    if (spec.target !is LaunchTarget.Gradle) return
    runCatching { Files.deleteIfExists(gradleInitScriptFile(spec.options.cdbHome, spec.options.launchId)) }
}
