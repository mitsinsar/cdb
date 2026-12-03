plugins {
    alias(libs.plugins.kotlin.jvm)
    id("cdb.published")
}

description = "What the cdb agent and its clients send each other: commands, results, errors and a small JSON codec."

cdbPublishing {
    artifactId.set("cdb-protocol")
}

dependencies {
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.test {
    useJUnitPlatform()
}
