plugins {
    `java-library`
    id("cdb.published")
}

description = "Lets a Compose Desktop app expose state and routes to cdb."

cdbPublishing {
    artifactId.set("cdb-hooks")
}

dependencies {
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.withType<JavaCompile>().configureEach {
    options.compilerArgs.addAll(listOf("-Xlint:all", "-Werror"))
}

tasks.jar {
    archiveFileName.set("cdb-hooks.jar")
    manifest {
        attributes("Automatic-Module-Name" to "com.mitsinsar.cdb.hooks")
    }
}

tasks.test {
    useJUnitPlatform()
}
