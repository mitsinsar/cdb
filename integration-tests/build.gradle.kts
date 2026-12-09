import java.util.Properties

plugins {
    alias(libs.plugins.kotlin.jvm)
}

val sampleAppNames = listOf("floor", "newest")
val sampleAppsDirectory = rootProject.layout.projectDirectory.dir("sample-apps")
val sampleInstallPath = "build/install/sample-app/lib"
val composeVersionProperty = "composeVersion"
val clipboardTestsProperty = "clipboardTests"
val windowStateTestsProperty = "windowStateTests"
val nativePanelTestsProperty = "nativePanelTests"
val consumerTestsProperty = "consumerTests"
val stagingRepository = rootProject.layout.buildDirectory.dir("release/maven")
val distributableSampleName = "newest"
val distributableProperty = "cdbTestDistributable"
val distributableAppsPath = "distributable/build/compose/binaries/main/app"
val distributableApps = sampleAppsDirectory.dir("$distributableSampleName/$distributableAppsPath")
val isWindows = System.getProperty("os.name").startsWith("Windows")
val cliStartScriptName = if (isWindows) "cdb.bat" else "cdb"
val cliStartScript = rootProject.layout.projectDirectory.file("cli/build/install/cdb/bin/$cliStartScriptName")
val gradleWrapperName = if (isWindows) "gradlew.bat" else "gradlew"

// Windows looks for a relative program in the folder Gradle runs in, not in the task's working folder.
val gradleWrapper: String =
    rootProject.layout.projectDirectory
        .file(gradleWrapperName)
        .asFile.absolutePath
val consumerCacheProject = layout.projectDirectory.dir("consumer-cache")
val consumerKotlinTwoVersion = "2.1.21"

val agentJar =
    configurations.create("agentJar") {
        isCanBeConsumed = false
        isTransitive = false
    }

val pluginJar =
    configurations.create("pluginJar") {
        isCanBeConsumed = false
        isTransitive = false
    }

dependencies {
    testImplementation(gradleTestKit())
    testImplementation(project(":cli"))
    testImplementation(project(":protocol"))
    testImplementation(project(":client"))
    testImplementation(testFixtures(project(":client")))
    testImplementation(testFixtures(project(":mcp")))
    testImplementation(libs.clikt)
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
    agentJar(project(path = ":agent", configuration = "shadowRuntimeElements"))
    pluginJar(project(":gradle-plugin"))
}

fun samplePropertyOf(
    sampleName: String,
    propertyName: String,
): String {
    val properties = Properties()
    sampleAppsDirectory
        .file("$sampleName/gradle.properties")
        .asFile
        .reader()
        .use(properties::load)
    return properties.getProperty(propertyName)
}

fun composeVersionOf(sampleName: String): String = samplePropertyOf(sampleName, composeVersionProperty)

val consumerKotlinFloorVersion = samplePropertyOf("floor", "kotlinVersion")

// The consumer builds run offline against this build's dependency cache, so each Kotlin version they use is built
// once here, online, to put its plugin and compiler in that cache.
val cacheConsumerKotlin =
    listOf(consumerKotlinFloorVersion, consumerKotlinTwoVersion).map { kotlinVersion ->
        tasks.register<Exec>("cacheConsumerKotlin${kotlinVersion.replace(".", "")}") {
            inputs.dir(consumerCacheProject.dir("src"))
            inputs.files(consumerCacheProject.file("build.gradle"), consumerCacheProject.file("settings.gradle"))
            workingDir(rootProject.layout.projectDirectory)
            commandLine(
                gradleWrapper,
                "--quiet",
                "-p",
                consumerCacheProject.asFile.absolutePath,
                "-PkotlinVersion=$kotlinVersion",
                "compileKotlin",
            )
        }
    }

val installSampleApps =
    sampleAppNames.map { sampleName ->
        tasks.register<Exec>("installSampleApp${sampleName.replaceFirstChar(Char::uppercase)}") {
            val sampleDirectory = sampleAppsDirectory.dir(sampleName)
            inputs.dir(sampleAppsDirectory.dir("shared-src"))
            inputs.files(sampleDirectory.file("settings.gradle.kts"), sampleDirectory.file("build.gradle.kts"))
            inputs.file(sampleDirectory.file("gradle.properties"))
            dependsOn(":hooks:jar")
            inputs.file(rootProject.layout.projectDirectory.file("hooks/build/libs/cdb-hooks.jar"))
            outputs.dir(sampleDirectory.dir(sampleInstallPath))
            workingDir(rootProject.layout.projectDirectory)
            commandLine(gradleWrapper, "--quiet", "-p", sampleDirectory.asFile.absolutePath, "installDist")
        }
    }

val createSampleDistributable =
    tasks.register<Exec>("createSampleDistributable") {
        val sampleDirectory = sampleAppsDirectory.dir(distributableSampleName)
        inputs.dir(sampleAppsDirectory.dir("shared-src"))
        inputs.files(sampleDirectory.file("settings.gradle.kts"), sampleDirectory.file("build.gradle.kts"))
        inputs.files(sampleDirectory.file("gradle.properties"), sampleDirectory.file("distributable/build.gradle.kts"))
        dependsOn(":hooks:jar")
        inputs.file(rootProject.layout.projectDirectory.file("hooks/build/libs/cdb-hooks.jar"))
        outputs.dir(distributableApps)
        workingDir(rootProject.layout.projectDirectory)
        commandLine(
            gradleWrapper,
            "--quiet",
            "-p",
            sampleDirectory.asFile.absolutePath,
            "-P$distributableProperty",
            ":distributable:createDistributable",
        )
    }

fun installedJarsOf(sampleName: String): List<File> {
    val libDirectory = sampleAppsDirectory.dir("$sampleName/$sampleInstallPath").asFile
    val jars = libDirectory.listFiles().orEmpty().filter { file -> file.extension == "jar" }
    return jars.sortedBy { jar -> jar.name }
}

fun sampleAppEntry(sampleName: String): String {
    val classpath = installedJarsOf(sampleName).joinToString(File.pathSeparator) { jar -> jar.absolutePath }
    return "${composeVersionOf(sampleName)}=$classpath"
}

tasks.test {
    useJUnitPlatform()
    dependsOn(":cli:installDist")
    dependsOn(":stageMaven")
    inputs.dir(stagingRepository)
    inputs.files(agentJar)
    inputs.files(pluginJar)
    installSampleApps.forEach { installTask -> inputs.files(installTask) }
    inputs.files(createSampleDistributable)
    val runsClipboardTests = project.hasProperty(clipboardTestsProperty)
    inputs.property(clipboardTestsProperty, runsClipboardTests)
    val runsWindowStateTests = project.hasProperty(windowStateTestsProperty)
    inputs.property(windowStateTestsProperty, runsWindowStateTests)
    val runsNativePanelTests = project.hasProperty(nativePanelTestsProperty)
    inputs.property(nativePanelTestsProperty, runsNativePanelTests)
    val runsConsumerTests = project.hasProperty(consumerTestsProperty)
    inputs.property(consumerTestsProperty, runsConsumerTests)
    if (runsConsumerTests) dependsOn(cacheConsumerKotlin)
    jvmArgumentProviders.add {
        listOfNotNull(
            "-Dcdb.agentJar=${agentJar.singleFile.absolutePath}",
            "-Dcdb.pluginJar=${pluginJar.singleFile.absolutePath}",
            "-Dcdb.sampleApps=${sampleAppNames.joinToString(",", transform = ::sampleAppEntry)}",
            "-Dcdb.cli=${cliStartScript.asFile.absolutePath}",
            "-Dcdb.sampleDistributableApps=${distributableApps.asFile.absolutePath}",
            "-Dcdb.rootDirectory=${rootProject.layout.projectDirectory.asFile.absolutePath}",
            "-Dcdb.showSampleWindows=true".takeIf { project.hasProperty("showSampleWindows") },
            "-Dcdb.$clipboardTestsProperty=true".takeIf { runsClipboardTests },
            "-Dcdb.$windowStateTestsProperty=true".takeIf { runsWindowStateTests },
            "-Dcdb.$nativePanelTestsProperty=true".takeIf { runsNativePanelTests },
            "-Dcdb.$consumerTestsProperty=true".takeIf { runsConsumerTests },
            "-Dcdb.consumerKotlinFloorVersion=$consumerKotlinFloorVersion",
            "-Dcdb.consumerKotlinTwoVersion=$consumerKotlinTwoVersion",
            "-Dcdb.stagingRepository=${stagingRepository.get().asFile.absolutePath}",
        )
    }
}
