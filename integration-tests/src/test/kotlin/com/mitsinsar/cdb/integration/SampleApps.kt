package com.mitsinsar.cdb.integration

import java.io.File
import java.nio.file.Path

private const val SAMPLE_APPS_PROPERTY = "cdb.sampleApps"
private const val ENTRY_SEPARATOR = ","
private const val VERSION_SEPARATOR = "="

private const val SAMPLE_JAR_PREFIX = "sample-app-"
private const val START_SCRIPT_NAME = "sample-app"
private const val WINDOWS_START_SCRIPT_NAME = "sample-app.bat"
private const val START_SCRIPT_FOLDER = "bin"

private val startScriptName = if (isWindowsHost) WINDOWS_START_SCRIPT_NAME else START_SCRIPT_NAME

const val SAMPLE_APPS_SOURCE = "com.mitsinsar.cdb.integration.SampleAppsKt#availableSampleApps"
const val LAYER_TYPE_SAMPLE_APPS_SOURCE = "com.mitsinsar.cdb.integration.SampleAppsKt#layerTypeSampleApps"
private const val NO_LAYER_TYPES_PREFIX = "1.5."

data class SampleAppBuild(
    val composeVersion: String,
    val classpath: String,
) {
    val appJar: Path
        get() =
            classpath
                .split(File.pathSeparator)
                .map { entry -> Path.of(entry) }
                .first { jar -> jar.fileName.toString().startsWith(SAMPLE_JAR_PREFIX) }

    val startScript: Path
        get() = appJar.parent.resolveSibling(START_SCRIPT_FOLDER).resolve(startScriptName)

    override fun toString(): String = "Compose $composeVersion"
}

fun availableSampleApps(): List<SampleAppBuild> {
    val entries =
        checkNotNull(System.getProperty(SAMPLE_APPS_PROPERTY)) { "System property $SAMPLE_APPS_PROPERTY is not set" }
    return entries.split(ENTRY_SEPARATOR).map(::parseSampleApp)
}

fun layerTypeSampleApps(): List<SampleAppBuild> =
    availableSampleApps().filterNot { sample -> sample.composeVersion.startsWith(NO_LAYER_TYPES_PREFIX) }

private fun parseSampleApp(entry: String): SampleAppBuild {
    val composeVersion = entry.substringBefore(VERSION_SEPARATOR)
    val classpath = entry.substringAfter(VERSION_SEPARATOR, missingDelimiterValue = "")
    check(classpath.isNotEmpty()) {
        "Sample app entry \"$entry\" has no classpath; expected <composeVersion>=<classpath>"
    }
    return SampleAppBuild(composeVersion, classpath)
}
