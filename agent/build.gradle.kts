plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.shadow)
    id("cdb.published")
}

description = "The cdb Java agent, loaded into a Compose Desktop app so the cdb CLI can inspect and drive it."

cdbPublishing {
    artifactId.set("cdb-agent")
}

val agentEntryPoint = "com.mitsinsar.cdb.agent.CdbAgent"
val realAwtTag = "real-awt"

val hooksJar =
    configurations.create("hooksJar") {
        isCanBeConsumed = false
        isTransitive = false
    }

dependencies {
    implementation(project(":protocol"))
    compileOnly(libs.skiko.awt)
    testImplementation(project(":hooks"))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
    hooksJar(project(":hooks"))
}

tasks.jar {
    archiveClassifier.set("plain")
}

tasks.shadowJar {
    archiveClassifier.set("")
    relocate("kotlin", "com.mitsinsar.cdb.shaded.kotlin")
    relocate("com.mitsinsar.cdb.protocol", "com.mitsinsar.cdb.agent.shaded.protocol")
    minimize()
    dependencies {
        exclude(dependency("org.jetbrains:annotations"))
    }
    exclude("META-INF/*.kotlin_module", "META-INF/versions/**", "META-INF/maven/**", "META-INF/proguard/**")
    exclude("**/*.kotlin_builtins")
    manifest {
        attributes(
            "Premain-Class" to agentEntryPoint,
            "Agent-Class" to agentEntryPoint,
            "Implementation-Version" to project.version,
        )
    }
}

tasks.test {
    useJUnitPlatform {
        excludeTags(realAwtTag)
    }
    val agentJar = tasks.shadowJar.flatMap { shadowJar -> shadowJar.archiveFile }
    val hostClasses = sourceSets.test.flatMap { testSources -> testSources.java.classesDirectory }
    val agentVersion = project.version.toString()
    inputs.file(agentJar)
    inputs.files(hooksJar)
    jvmArgumentProviders.add {
        listOf(
            "-Dcdb.agentJar=${agentJar.get().asFile.absolutePath}",
            "-Dcdb.hooksJar=${hooksJar.singleFile.absolutePath}",
            "-Dcdb.hostClasses=${hostClasses.get().asFile.absolutePath}",
            "-Dcdb.agentVersion=$agentVersion",
        )
    }
}

val realAwtTest =
    tasks.register<Test>("realAwtTest") {
        description = "Runs the tests that need a real, never shown, AWT toolkit instead of a headless one."
        group = LifecycleBasePlugin.VERIFICATION_GROUP
        val testSources = sourceSets.test.get()
        testClassesDirs = testSources.output.classesDirs
        classpath = testSources.runtimeClasspath
        useJUnitPlatform {
            includeTags(realAwtTag)
        }
    }

tasks.check {
    dependsOn(realAwtTest)
}
