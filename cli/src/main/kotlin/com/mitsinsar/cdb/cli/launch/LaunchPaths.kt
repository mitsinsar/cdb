package com.mitsinsar.cdb.cli.launch

import java.io.File
import java.nio.file.Path

internal fun withAbsolutePaths(
    spec: LaunchSpec,
    workingDirectory: Path,
): LaunchSpec {
    val options = spec.options
    val absoluteOptions =
        options.copy(
            agentJar = options.agentJar?.let(workingDirectory::resolve),
            dataDir = options.dataDir?.let(workingDirectory::resolve),
        )
    return LaunchSpec(absoluteTarget(spec.target, workingDirectory), absoluteOptions)
}

private fun absoluteTarget(
    target: LaunchTarget,
    workingDirectory: Path,
): LaunchTarget =
    when (target) {
        is LaunchTarget.Jar -> target.copy(path = workingDirectory.resolve(target.path))
        is LaunchTarget.MainClass -> target.copy(classpath = absoluteClasspath(target.classpath, workingDirectory))
        is LaunchTarget.Command, is LaunchTarget.Gradle, is LaunchTarget.Bundle -> target
    }

// Entries go through java.io.File rather than Path because a classpath wildcard such as lib/* is not a valid Path
// on Windows.
private fun absoluteClasspath(
    classpath: String,
    workingDirectory: Path,
): String =
    classpath
        .split(File.pathSeparator)
        .joinToString(File.pathSeparator) { entry -> absoluteEntry(entry, workingDirectory) }

private fun absoluteEntry(
    entry: String,
    workingDirectory: Path,
): String {
    val file = File(entry)
    if (file.isAbsolute) return entry
    return File(workingDirectory.toFile(), entry).path
}
