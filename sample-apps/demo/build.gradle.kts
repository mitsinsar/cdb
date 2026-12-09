plugins {
    id("org.jetbrains.kotlin.jvm")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.compose")
    application
}

kotlin {
    sourceSets.main {
        kotlin.setSrcDirs(listOf("src"))
    }
}

dependencies {
    implementation(compose.desktop.currentOs)
    implementation(compose.material3)
    implementation(files("../../hooks/build/libs/cdb-hooks.jar"))
}

application {
    mainClass.set("com.mitsinsar.cdb.demo.TasksAppKt")
    applicationName = "tasks-demo"
}

tasks.jar {
    val runtimeJarNames = configurations.runtimeClasspath.map { classpath -> classpath.joinToString(" ") { jar -> jar.name } }
    manifest.attributes("Main-Class" to application.mainClass, "Class-Path" to runtimeJarNames)
}
