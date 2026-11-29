plugins {
    alias(libs.plugins.kotlin.jvm)
    application
}

val agentJar =
    configurations.create("agentJar") {
        isCanBeConsumed = false
        isTransitive = false
    }

dependencies {
    implementation(project(":protocol"))
    implementation(libs.clikt)
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
    agentJar(project(path = ":agent", configuration = "shadowRuntimeElements"))
}

distributions {
    main {
        contents {
            from(agentJar) {
                into("agent")
                rename { "cdb-agent.jar" }
            }
        }
    }
}

application {
    mainClass.set("dev.cdb.cli.MainKt")
    applicationName = "cdb"
}

tasks.test {
    useJUnitPlatform()
}
