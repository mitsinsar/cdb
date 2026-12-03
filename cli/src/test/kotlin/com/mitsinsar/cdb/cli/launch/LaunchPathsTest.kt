package com.mitsinsar.cdb.cli.launch

import com.mitsinsar.cdb.cli.environment.EnvironmentSettings
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.io.File
import java.nio.file.Path

class LaunchPathsTest {
    private val workingDirectory = Path.of("/work").toAbsolutePath()

    @Test
    fun `resolves a relative jar against cdb's working directory`() {
        val spec = specOf(LaunchTarget.Jar(Path.of("build/MyApp.jar"), listOf("--flag")))

        val resolved = withAbsolutePaths(spec, workingDirectory)

        assertEquals(LaunchTarget.Jar(workingDirectory.resolve("build/MyApp.jar"), listOf("--flag")), resolved.target)
    }

    @Test
    fun `resolves each relative classpath entry against cdb's working directory`() {
        val absoluteEntry = Path.of("/opt/lib.jar").toAbsolutePath().toString()
        val classpath = listOf("lib/*", absoluteEntry).joinToString(File.pathSeparator)
        val spec = specOf(LaunchTarget.MainClass(classpath, "com.example.MainKt", emptyList()))

        val resolved = withAbsolutePaths(spec, workingDirectory)

        val expected = listOf(File(workingDirectory.toFile(), "lib/*").path, absoluteEntry)
        assertEquals(expected.joinToString(File.pathSeparator), (resolved.target as LaunchTarget.MainClass).classpath)
    }

    @Test
    fun `leaves the words of a command as given`() {
        val target = LaunchTarget.Command(listOf("./bin/MyApp", "--flag"))

        val resolved = withAbsolutePaths(specOf(target), workingDirectory)

        assertEquals(target, resolved.target)
    }

    @Test
    fun `resolves a relative agent jar and data dir against cdb's working directory`() {
        val options = optionsOf(Path.of("agent/cdb-agent.jar")).copy(dataDir = Path.of("data"))

        val resolved = withAbsolutePaths(LaunchSpec(LaunchTarget.Command(listOf("./run")), options), workingDirectory)

        assertEquals(workingDirectory.resolve("agent/cdb-agent.jar"), resolved.options.agentJar)
        assertEquals(workingDirectory.resolve("data"), resolved.options.dataDir)
    }

    @Test
    fun `passes the resolved agent jar to the jvm`() {
        val options = optionsOf(Path.of("cdb-agent.jar"))
        val spec = LaunchSpec(LaunchTarget.Jar(Path.of("MyApp.jar"), emptyList()), options)

        val built = buildProcess(withAbsolutePaths(spec, workingDirectory))

        assertEquals("-javaagent:${workingDirectory.resolve("cdb-agent.jar")}", built.command[1])
    }

    private fun specOf(target: LaunchTarget): LaunchSpec = LaunchSpec(target, optionsOf(Path.of("/cdb-agent.jar")))

    private fun optionsOf(agentJar: Path): LaunchOptions =
        LaunchOptions(
            java = "java",
            jvmArgs = emptyList(),
            env = emptyMap(),
            unsetEnv = emptyList(),
            existingJavaOptions = null,
            cwd = Path.of("/elsewhere"),
            name = null,
            dataDir = null,
            agentJar = agentJar,
            inject = null,
            launchId = "abc123",
            cdbHome = Path.of("/home/me/.cdb"),
            environment = EnvironmentSettings.NONE,
        )
}
