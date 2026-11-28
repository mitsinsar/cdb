plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.shadow)
}

val agentEntryPoint = "dev.cdb.agent.CdbAgent"

dependencies {
    implementation(project(":protocol"))
    compileOnly(libs.skiko.awt)
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.shadowJar {
    relocate("kotlin", "dev.cdb.shaded.kotlin")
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
    useJUnitPlatform()
    val agentJar = tasks.shadowJar.flatMap { shadowJar -> shadowJar.archiveFile }
    val hostClasses = sourceSets.test.flatMap { testSources -> testSources.java.classesDirectory }
    val agentVersion = project.version.toString()
    inputs.file(agentJar)
    jvmArgumentProviders.add {
        listOf(
            "-Dcdb.agentJar=${agentJar.get().asFile.absolutePath}",
            "-Dcdb.hostClasses=${hostClasses.get().asFile.absolutePath}",
            "-Dcdb.agentVersion=$agentVersion",
        )
    }
}
