pluginManagement {
    val composeVersion = providers.gradleProperty("composeVersion").get()
    val kotlinVersion = providers.gradleProperty("kotlinVersion").get()

    repositories {
        gradlePluginPortal()
        mavenCentral()
        google()
    }

    plugins {
        id("org.jetbrains.kotlin.jvm") version kotlinVersion
        id("org.jetbrains.kotlin.plugin.compose") version kotlinVersion
        id("org.jetbrains.compose") version composeVersion
    }
}

dependencyResolutionManagement {
    repositories {
        mavenCentral()
        google()
    }
}

rootProject.name = "sample-app-newest"

if (providers.gradleProperty("cdbTestDistributable").isPresent) {
    include("distributable")
}
