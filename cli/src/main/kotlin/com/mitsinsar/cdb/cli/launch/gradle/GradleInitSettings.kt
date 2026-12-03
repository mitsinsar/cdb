package com.mitsinsar.cdb.cli.launch.gradle

import java.nio.file.Path

internal data class GradleInitSettings(
    val pluginJar: Path,
    val task: GradleTask,
    val launchJvmArgs: List<String>,
    val appArgs: List<String>,
    val environment: Map<String, String?>,
)
