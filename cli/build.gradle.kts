plugins {
    alias(libs.plugins.kotlin.jvm)
    application
}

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
    implementation(project(":protocol"))
    implementation(project(":client"))
    implementation(project(":inspector"))
    implementation(project(":mcp"))
    implementation(libs.clikt)
    testImplementation(testFixtures(project(":client")))
    testImplementation(testFixtures(project(":mcp")))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
    agentJar(project(path = ":agent", configuration = "shadowRuntimeElements"))
    pluginJar(project(":gradle-plugin"))
}

kotlin {
    compilerOptions {
        optIn.add("com.mitsinsar.cdb.client.InternalCdbApi")
    }
}

distributions {
    main {
        contents {
            from(agentJar) {
                into("agent")
                rename { "cdb-agent.jar" }
            }
            from(pluginJar) {
                into("plugin")
                rename { "cdb-gradle-plugin.jar" }
            }
        }
    }
}

tasks.jar {
    manifest {
        attributes("Implementation-Version" to project.version)
    }
}

tasks.distTar {
    compression = Compression.GZIP
    archiveExtension.set("tar.gz")
}

application {
    mainClass.set("com.mitsinsar.cdb.cli.MainKt")
    applicationName = "cdb"
}

tasks.test {
    useJUnitPlatform()
    val testClasses = sourceSets.test.flatMap { testSources -> testSources.kotlin.classesDirectory }
    inputs.files(agentJar)
    inputs.file(rootProject.file("docs/agents.md")).withPathSensitivity(PathSensitivity.NONE)
    jvmArgumentProviders.add {
        listOf(
            "-Dcdb.agentJar=${agentJar.singleFile.absolutePath}",
            "-Dcdb.testClasses=${testClasses.get().asFile.absolutePath}",
            "-Dcdb.repositoryRoot=${rootProject.projectDir.absolutePath}",
        )
    }
}
