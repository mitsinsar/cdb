plugins {
    id("org.jetbrains.kotlin.jvm")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.compose")
    application
}

kotlin {
    sourceSets.main {
        kotlin.setSrcDirs(listOf("../shared-src"))
    }
}

dependencies {
    implementation(compose.desktop.currentOs)
    implementation(compose.material)
}

application {
    mainClass.set("dev.cdb.sample.SampleAppKt")
    applicationName = "sample-app"
}
