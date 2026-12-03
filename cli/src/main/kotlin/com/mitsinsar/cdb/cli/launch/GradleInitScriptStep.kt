package com.mitsinsar.cdb.cli.launch

import com.mitsinsar.cdb.cli.launch.gradle.GradleLaunchText
import com.mitsinsar.cdb.cli.launch.gradle.gradleInitScriptFile
import com.mitsinsar.cdb.cli.launch.gradle.writeGradleInitScript
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path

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

internal fun initScriptOf(spec: LaunchSpec): Path? {
    if (spec.target !is LaunchTarget.Gradle) return null
    return gradleInitScriptFile(spec.options.cdbHome, spec.options.launchId)
}

// Failing to delete the script must not hide how the launch ended; the script is owner-only.
internal fun deleteInitScript(scriptFile: Path) {
    try {
        Files.deleteIfExists(scriptFile)
    } catch (_: IOException) {
    }
}
