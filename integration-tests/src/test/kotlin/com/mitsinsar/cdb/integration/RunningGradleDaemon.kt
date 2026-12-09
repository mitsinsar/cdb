package com.mitsinsar.cdb.integration

import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.TimeUnit

private const val GRADLE_PROPERTIES_FILE = "gradle.properties"
private const val DAEMON_HEAP = "-Xmx512m"
private const val DAEMON_ERROR_FILE = "daemon-error.log"
private const val WARM_UP_TIMEOUT_MS = 120_000L
private val warmUpTask = listOf("--offline", "help")
private val wrapperScript = if (System.getProperty("os.name").startsWith("Windows")) "gradlew.bat" else "gradlew"

// The project's own daemon JVM arguments keep Gradle from reusing a daemon of the person running the tests. Gradle
// keeps -D daemon arguments off the daemon's command line, so an -XX option naming the project marks the daemon,
// and the test stops only that one, where gradlew --stop would stop theirs too.
fun <T> withRunningGradleDaemon(
    project: Path,
    use: () -> T,
): T {
    val marker = "-XX:ErrorFile=${project.resolve(DAEMON_ERROR_FILE)}"
    Files.writeString(project.resolve(GRADLE_PROPERTIES_FILE), "org.gradle.jvmargs=$DAEMON_HEAP $marker\n")
    try {
        startGradleDaemon(project)
        return use()
    } finally {
        stopProcesses(processesMentioning(marker))
    }
}

private fun startGradleDaemon(project: Path) {
    val command = listOf(project.resolve(wrapperScript).toString(), "-p", project.toString()) + warmUpTask
    val builder = ProcessBuilder(command).redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.DISCARD)
    builder.environment()["JAVA_HOME"] = System.getProperty("java.home")
    val warmUp = builder.start()
    val hasExited = warmUp.waitFor(WARM_UP_TIMEOUT_MS, TimeUnit.MILLISECONDS)
    if (!hasExited) warmUp.destroyForcibly()
    check(hasExited && warmUp.exitValue() == 0) { "gradlew ${warmUpTask.joinToString(" ")} failed in $project" }
}
