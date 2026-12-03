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
    implementation(files("../../hooks/build/libs/cdb-hooks.jar"))
}

application {
    mainClass.set("com.mitsinsar.cdb.sample.SampleAppKt")
    applicationName = "sample-app"
}

tasks.jar {
    val runtimeJarNames = configurations.runtimeClasspath.map { classpath -> classpath.joinToString(" ") { jar -> jar.name } }
    manifest.attributes("Main-Class" to application.mainClass, "Class-Path" to runtimeJarNames)
}
