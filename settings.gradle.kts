pluginManagement {
    includeBuild("build-logic")
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
}

dependencyResolutionManagement {
    repositories {
        mavenCentral()
    }
}

rootProject.name = "cdb"

include("protocol")
include("client")
include("agent")
include("cli")
include("mcp")
include("inspector")
include("hooks")
include("gradle-plugin")
include("integration-tests")
