plugins {
    id("org.jetbrains.kotlin.jvm")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.compose")
}

val packagedAppName = "CdbSample"
val hiddenWindowJvmArgs = listOf("-Dapple.awt.UIElement=true", "-Dcdb.sample.offscreen=true")

dependencies {
    implementation(project(":"))
}

compose.desktop.application {
    mainClass = rootProject.the<JavaApplication>().mainClass.get()
    jvmArgs += hiddenWindowJvmArgs
    nativeDistributions {
        packageName = packagedAppName
        modules("java.instrument")
    }
}
