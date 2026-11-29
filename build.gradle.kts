import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension

plugins {
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.shadow) apply false
    alias(libs.plugins.ktlint) apply false
    alias(libs.plugins.detekt) apply false
}

val javaToolchainVersion = 21
val javaReleaseByModule = mapOf("protocol" to 11, "agent" to 11, "cli" to 17, "mcp" to 17, "integration-tests" to 17)

allprojects {
    version = "0.1.0-SNAPSHOT"
}

subprojects {
    apply(plugin = "org.jlleitschuh.gradle.ktlint")
    apply(plugin = "io.gitlab.arturbosch.detekt")

    extensions.configure<org.jlleitschuh.gradle.ktlint.KtlintExtension> {
        version.set(rootProject.libs.versions.ktlint.get())
    }

    extensions.configure<io.gitlab.arturbosch.detekt.extensions.DetektExtension> {
        buildUponDefaultConfig = true
        config.setFrom(rootProject.file("config/detekt/detekt.yml"))
    }
}

javaReleaseByModule.forEach { (moduleName, javaRelease) ->
    configure(subprojects.filter { project -> project.name == moduleName }) {
        pluginManager.withPlugin("org.jetbrains.kotlin.jvm") {
            extensions.configure<KotlinJvmProjectExtension> {
                jvmToolchain(javaToolchainVersion)
                compilerOptions {
                    jvmTarget.set(JvmTarget.fromTarget(javaRelease.toString()))
                    freeCompilerArgs.add("-Xjdk-release=$javaRelease")
                }
            }
        }

        tasks.withType<JavaCompile>().configureEach {
            options.release.set(javaRelease)
        }
    }
}
