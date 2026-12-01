pluginManagement {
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
include("agent")
include("cli")
include("mcp")
include("gradle-plugin")
include("integration-tests")
