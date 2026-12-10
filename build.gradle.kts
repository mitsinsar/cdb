import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension
import org.jetbrains.kotlin.gradle.dsl.KotlinVersion

plugins {
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.shadow) apply false
    alias(libs.plugins.ktlint) apply false
    alias(libs.plugins.detekt) apply false
    id("cdb.release")
}

val javaToolchainVersion = 21
val javaReleaseByModule = mapOf("protocol" to 11, "client" to 11, "agent" to 11, "cli" to 17, "mcp" to 17, "inspector" to 17, "gradle-plugin" to 11, "hooks" to 11, "integration-tests" to 17)
val headlessTestProperty = "java.awt.headless" to "true"
val hiddenTestProperty = "apple.awt.UIElement" to "true"
val modulesNeedingRealAwt = setOf("integration-tests")
val realAwtTestTaskName = "realAwtTest"
val kotlinFloorModules = setOf("protocol", "client")
val kotlinFloorVersion = KotlinVersion.KOTLIN_2_0
val kotlinFloorLibrariesVersion = "2.0.21"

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

    tasks.matching { task -> task.name == "check" }.configureEach {
        dependsOn(tasks.matching { task -> task.name == "detektTest" })
    }

    tasks.withType<Test>().configureEach {
        val needsRealAwt = project.name in modulesNeedingRealAwt || name == realAwtTestTaskName
        val (propertyName, propertyValue) = if (needsRealAwt) hiddenTestProperty else headlessTestProperty
        systemProperty(propertyName, propertyValue)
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

tasks.register("check") {
    dependsOn(gradle.includedBuild("build-logic").task(":check"))
}

configure(subprojects.filter { project -> project.name in kotlinFloorModules }) {
    pluginManager.withPlugin("org.jetbrains.kotlin.jvm") {
        extensions.configure<KotlinJvmProjectExtension> {
            coreLibrariesVersion = kotlinFloorLibrariesVersion
            compilerOptions {
                languageVersion.set(kotlinFloorVersion)
                apiVersion.set(kotlinFloorVersion)
                // The old language and API version is deliberate (older Kotlin consumers read it), so its warning is hidden.
                freeCompilerArgs.add("-Xsuppress-version-warnings")
            }
        }
    }
}
