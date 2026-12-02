plugins {
    alias(libs.plugins.kotlin.jvm)
}

dependencies {
    implementation(project(":protocol"))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.test {
    useJUnitPlatform()
}
