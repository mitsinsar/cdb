plugins {
    alias(libs.plugins.kotlin.jvm)
    `java-test-fixtures`
    id("cdb.published")
}

description = "Drive a Compose Desktop app that runs the cdb agent from a Kotlin or Java test."

cdbPublishing {
    artifactId.set("cdb-client")
}

dependencies {
    api(project(":protocol"))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}

kotlin {
    compilerOptions {
        optIn.add("com.mitsinsar.cdb.client.InternalCdbApi")
    }
}

tasks.test {
    useJUnitPlatform()
}
