package com.mitsinsar.cdb.cli.launch

import com.mitsinsar.cdb.cli.launch.gradle.GradleLaunchText
import com.mitsinsar.cdb.cli.launch.gradle.gradleInitScriptFile
import com.mitsinsar.cdb.cli.launch.gradle.writeGradleInitScript
import java.io.IOException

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
