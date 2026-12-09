package com.mitsinsar.cdb.cli.launch

import com.mitsinsar.cdb.cli.environment.EnvironmentSettings
import com.mitsinsar.cdb.cli.launch.bundle.AppBundle
import com.mitsinsar.cdb.cli.launch.bundle.BundleFolders
import com.mitsinsar.cdb.cli.launch.bundle.LaunchConfig
import com.mitsinsar.cdb.cli.launch.gradle.GradleInitSettings
import com.mitsinsar.cdb.cli.launch.gradle.GradleTask
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File
import java.nio.file.Path

class LaunchCommandBuilderTest {
    private val agentJar = Path.of("/opt/cdb/agent/cdb-agent.jar")
    private val agentOption = "-javaagent:$agentJar"
    private val launchIdOption = "-Dcdb.launchId=abc123"
    private val cdbHome = Path.of("/home/me/.cdb")
    private val homeOption = "-Dcdb.home=$cdbHome"
    private val dataDir = Path.of("/data")
    private val bundleRoot = Path.of("/apps/My App.app")
    private val bundleApp = bundleRoot.resolve("Contents/app")

    @Test
    fun `builds a jar launch with the agent and launch id before -jar`() {
        val target = LaunchTarget.Jar(Path.of("MyApp.jar"), listOf("--flag"))
        val spec = specOf(target, baseOptions.copy(jvmArgs = listOf("-Xmx2g")))

        val built = buildProcess(spec)

        val expected = listOf("java", "-Xmx2g", agentOption, launchIdOption, homeOption, "-jar", "MyApp.jar", "--flag")
        assertEquals(expected, built.command)
    }

    @Test
    fun `builds a main class launch with the name and data dir`() {
        val spec =
            specOf(
                LaunchTarget.MainClass("lib/*", "com.example.MainKt", listOf("one")),
                baseOptions.copy(name = "My App", dataDir = dataDir),
            )

        val built = buildProcess(spec)

        val expected =
            listOf(
                "java",
                agentOption,
                launchIdOption,
                homeOption,
                "-Dcdb.name=My App",
                "-Dcdb.dataDir=$dataDir",
                "-cp",
                "lib/*",
                "com.example.MainKt",
                "one",
            )
        assertEquals(expected, built.command)
    }

    @Test
    fun `inserts the agent after java in a command line`() {
        val spec = specOf(LaunchTarget.Command(listOf("/usr/bin/java", "-Xmx2g", "-cp", "app.jar", "Main")))

        val built = buildProcess(spec)

        val expected =
            listOf("/usr/bin/java", agentOption, launchIdOption, homeOption, "-Xmx2g", "-cp", "app.jar", "Main")
        assertEquals(expected, built.command)
        assertNull(built.environment["JDK_JAVA_OPTIONS"])
    }

    @Test
    fun `uses jdk java options for a start script`() {
        val spec = specOf(LaunchTarget.Command(listOf("./bin/MyApp", "--flag")))

        val built = buildProcess(spec)

        assertEquals(listOf("./bin/MyApp", "--flag"), built.command)
        assertEquals("$agentOption $launchIdOption $homeOption", built.environment["JDK_JAVA_OPTIONS"])
    }

    @Test
    fun `appends to existing jdk java options`() {
        val spec = specOf(LaunchTarget.Command(listOf("./bin/MyApp")), baseOptions.copy(existingJavaOptions = "-Xmx2g"))

        val built = buildProcess(spec)

        assertEquals("-Xmx2g $agentOption $launchIdOption $homeOption", built.environment["JDK_JAVA_OPTIONS"])
    }

    @Test
    fun `inserts jvm args before the agent options after java in a command line`() {
        val spec =
            specOf(LaunchTarget.Command(listOf("java", "-jar", "a.jar")), baseOptions.copy(jvmArgs = listOf("-Xmx2g")))

        val built = buildProcess(spec)

        val expected = listOf("java", "-Xmx2g", agentOption, launchIdOption, homeOption, "-jar", "a.jar")
        assertEquals(expected, built.command)
    }

    @Test
    fun `puts jvm args in jdk java options after the existing value and before the agent options`() {
        val options = baseOptions.copy(jvmArgs = listOf("-Xmx2g"), existingJavaOptions = "-Xss1m")
        val spec = specOf(LaunchTarget.Command(listOf("./bin/MyApp")), options)

        val built = buildProcess(spec)

        assertEquals("-Xss1m -Xmx2g $agentOption $launchIdOption $homeOption", built.environment["JDK_JAVA_OPTIONS"])
    }

    @Test
    fun `quotes an agent path with spaces`() {
        val spacedAgent = Path.of("/opt/my cdb/cdb-agent.jar")
        val options = baseOptions.copy(agentJar = spacedAgent)
        val jarBuilt = buildProcess(specOf(LaunchTarget.Jar(Path.of("a.jar"), emptyList()), options))
        val scriptBuilt = buildProcess(specOf(LaunchTarget.Command(listOf("./run")), options))

        assertEquals("-javaagent:$spacedAgent", jarBuilt.command[1])
        assertEquals(
            "\"-javaagent:$spacedAgent\" $launchIdOption $homeOption",
            scriptBuilt.environment["JDK_JAVA_OPTIONS"],
        )
    }

    @Test
    fun `forces env injection when asked`() {
        val spec = specOf(LaunchTarget.Command(listOf("java", "-jar", "a.jar")), baseOptions.copy(inject = Inject.ENV))

        val built = buildProcess(spec)

        assertEquals(listOf("java", "-jar", "a.jar"), built.command)
        assertEquals("$agentOption $launchIdOption $homeOption", built.environment["JDK_JAVA_OPTIONS"])
    }

    @Test
    fun `forces javaagent injection into the first word when asked`() {
        val target = LaunchTarget.Command(listOf("./bin/MyApp", "--flag"))
        val spec = specOf(target, baseOptions.copy(inject = Inject.JAVAAGENT))

        val built = buildProcess(spec)

        assertEquals(listOf("./bin/MyApp", agentOption, launchIdOption, homeOption, "--flag"), built.command)
    }

    @Test
    fun `treats only a java file name as a java executable`() {
        val built = buildProcess(specOf(LaunchTarget.Command(listOf("/opt/javaw", "-jar", "a.jar"))))

        assertEquals(listOf("/opt/javaw", "-jar", "a.jar"), built.command)
    }

    @Test
    fun `reports environment changes with unset keys as null`() {
        val options = baseOptions.copy(env = mapOf("A" to "1"), unsetEnv = listOf("B"))
        val spec = specOf(LaunchTarget.Jar(Path.of("a.jar"), emptyList()), options)

        val built = buildProcess(spec)

        assertEquals(mapOf("A" to "1", "B" to null), built.environment)
    }

    @Test
    fun `puts the environment options after java for a jar`() {
        val spec = specOf(LaunchTarget.Jar(Path.of("MyApp.jar"), emptyList()), baseOptions.copy(environment = tokyo))

        val built = buildProcess(spec)

        val expected =
            listOf("java", agentOption, launchIdOption, homeOption, "-Duser.timezone=Asia/Tokyo", "-jar", "MyApp.jar")
        assertEquals(expected, built.command)
    }

    @Test
    fun `puts the environment options in JDK_JAVA_OPTIONS for a script`() {
        val spec = specOf(LaunchTarget.Command(listOf("./bin/MyApp")), baseOptions.copy(environment = tokyo))

        val built = buildProcess(spec)

        val expected = "$agentOption $launchIdOption $homeOption -Duser.timezone=Asia/Tokyo"
        assertEquals(expected, built.environment["JDK_JAVA_OPTIONS"])
    }

    @Test
    fun `builds the same command as before without environment flags`() {
        val spec = specOf(LaunchTarget.Jar(Path.of("MyApp.jar"), emptyList()))

        val built = buildProcess(spec)

        assertEquals(listOf("java", agentOption, launchIdOption, homeOption, "-jar", "MyApp.jar"), built.command)
    }

    @Test
    fun `builds the gradle command with the init script and the cdb plugin properties`() {
        val spec = specOf(gradleTarget.copy(gradleArgs = listOf("--offline")), gradleOptions)

        val built = buildProcess(spec)

        val expected =
            listOf(
                gradleTarget.wrapper.toString(),
                "-p",
                gradleTarget.projectFolder.toString(),
                ":app:runDemo",
                "--init-script",
                cdbHome.resolve("gradle").resolve("abc123.gradle").toString(),
                "-Pcdb.taskNames=runDemo",
                "-Pcdb.enabled=true",
                "--offline",
            )
        assertEquals(expected, built.command)
    }

    @Test
    fun `leaves the gradle process environment to gradle`() {
        val spec = specOf(gradleTarget, gradleOptions.copy(env = mapOf("A" to "1"), unsetEnv = listOf("B")))

        val built = buildProcess(spec)

        assertEquals(emptyMap<String, String?>(), built.environment)
    }

    @Test
    fun `hands the launch options to the init script without the javaagent`() {
        val options =
            gradleOptions.copy(
                jvmArgs = listOf("-Xmx2g"),
                name = "My App",
                env = mapOf("A" to "1"),
                unsetEnv = listOf("B"),
                environment = tokyo,
            )
        val target = gradleTarget.copy(appArgs = listOf("--flag"))

        val settings = gradleInitSettingsOf(target, options)

        val expectedJvmArgs =
            listOf("-Xmx2g", launchIdOption, homeOption, "-Dcdb.name=My App", "-Duser.timezone=Asia/Tokyo")
        val environment = mapOf("A" to "1", "B" to null)
        val expected = GradleInitSettings(pluginJar, target.task, expectedJvmArgs, listOf("--flag"), environment)
        assertEquals(expected, settings)
    }

    @Test
    fun `builds the jdk command from the launch config`() {
        val spec = specOf(bundleTarget.copy(appArgs = listOf("--extra")), baseOptions.copy(name = "My App"))

        val built = buildProcess(spec)

        val expected =
            listOf(
                "java",
                "-Dskiko.library.path=$bundleApp",
                agentOption,
                launchIdOption,
                homeOption,
                "-Dcdb.name=My App",
                "-cp",
                "$bundleApp/app.jar${File.pathSeparator}$bundleApp/ui.jar",
                "com.example.MainKt",
                "--from-config",
                "--extra",
            )
        assertEquals(expected, built.command)
    }

    @Test
    fun `puts --jvm-arg after the config's java options`() {
        val override = "-Dskiko.library.path=/elsewhere"
        val spec = specOf(bundleTarget, baseOptions.copy(jvmArgs = listOf(override)))

        val command = buildProcess(spec).command

        val configOption = command.indexOf("-Dskiko.library.path=$bundleApp")
        assertTrue(configOption in 1 until command.indexOf(override), "Command: $command")
    }

    private val bundleTarget: LaunchTarget.Bundle
        get() {
            val root = bundleRoot
            val app = bundleApp
            val folders = BundleFolders(app, root.resolve("Contents"), root.resolve("Contents/MacOS"))
            val bundle =
                AppBundle(
                    root,
                    "My App",
                    app.resolve("My App.cfg"),
                    root.resolve("Contents/MacOS/My App"),
                    null,
                    folders,
                )
            val config =
                LaunchConfig(
                    classpath = listOf("$app/app.jar", "$app/ui.jar"),
                    mainClass = "com.example.MainKt",
                    javaOptions = listOf("-Dskiko.library.path=$app"),
                    arguments = listOf("--from-config"),
                )
            return LaunchTarget.Bundle(bundle, config, null, BundleMode.JDK, emptyList(), copy = null)
        }

    private val pluginJar = Path.of("/opt/cdb/plugin/cdb-gradle-plugin.jar")

    private val gradleTarget =
        LaunchTarget.Gradle(
            wrapper = Path.of("/work/gradlew"),
            pluginJar = pluginJar,
            projectFolder = Path.of("/work/app"),
            task = GradleTask(":app", "runDemo"),
            gradleArgs = emptyList(),
            appArgs = emptyList(),
        )

    private val tokyo = EnvironmentSettings.NONE.copy(timeZone = "Asia/Tokyo")

    private val baseOptions =
        LaunchOptions(
            java = "java",
            jvmArgs = emptyList(),
            env = emptyMap(),
            unsetEnv = emptyList(),
            existingJavaOptions = null,
            cwd = null,
            name = null,
            dataDir = null,
            agentJar = agentJar,
            inject = null,
            launchId = "abc123",
            cdbHome = cdbHome,
            environment = EnvironmentSettings.NONE,
        )

    private val gradleOptions = baseOptions.copy(agentJar = null, cwd = Path.of("/work/app"))

    private fun specOf(
        target: LaunchTarget,
        options: LaunchOptions = baseOptions,
    ): LaunchSpec = LaunchSpec(target, options)
}
