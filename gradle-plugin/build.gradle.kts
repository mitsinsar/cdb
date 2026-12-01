plugins { `java-gradle-plugin` }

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
        into("dev/cdb/gradle")
        rename { "cdb-agent.jar" }
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.compilerArgs.addAll(listOf("-Xlint:all", "-Werror"))
}

gradlePlugin {
    plugins {
        register("cdb") {
            id = "dev.cdb"
            implementationClass = "dev.cdb.gradle.CdbPlugin"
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
