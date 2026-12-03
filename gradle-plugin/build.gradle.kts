plugins {
    `java-gradle-plugin`
    alias(libs.plugins.plugin.publish)
    id("cdb.published")
}

description = "Adds the cdb agent to a Compose Desktop app's run task."

cdbPublishing {
    artifactId.set("cdb-gradle-plugin")
}

val agentJar =
    configurations.create("agentJar") {
        isCanBeConsumed = false
        isTransitive = false
    }

dependencies {
    compileOnly(project(":protocol"))
    agentJar(project(path = ":agent", configuration = "shadowRuntimeElements"))
    testImplementation(project(":protocol"))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.processResources {
    from(agentJar) {
        into("com/mitsinsar/cdb/gradle")
        rename { "cdb-agent.jar" }
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.compilerArgs.addAll(listOf("-Xlint:all", "-Werror"))
}

gradlePlugin {
    plugins {
        register("cdb") {
            id = "com.mitsinsar.cdb"
            implementationClass = "com.mitsinsar.cdb.gradle.CdbPlugin"
            displayName = "cdb"
            description =
                "Adds the cdb agent to a Compose Desktop app's run task, so the cdb CLI can inspect and drive it."
            tags = listOf("compose", "compose-desktop", "testing", "automation", "cdb")
        }
    }
}

tasks.test {
    useJUnitPlatform()
    val pluginJar = tasks.jar.flatMap { jar -> jar.archiveFile }
    inputs.file(pluginJar)
    jvmArgumentProviders.add {
        listOf(
            "-Dcdb.pluginJar=${pluginJar.get().asFile.absolutePath}",
            "-Dcdb.version=${project.version}",
        )
    }
}
