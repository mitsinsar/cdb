plugins {
    alias(libs.plugins.kotlin.jvm)
    application
}

dependencies {
    implementation(project(":protocol"))
    implementation(libs.clikt)
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}

application {
    mainClass.set("dev.cdb.cli.MainKt")
    applicationName = "cdb"
}

tasks.test {
    useJUnitPlatform()
}
