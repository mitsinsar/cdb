plugins { `java-gradle-plugin` }

val buildLogicJavaRelease = 17

dependencies {
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.withType<JavaCompile>().configureEach {
    options.release.set(buildLogicJavaRelease)
    options.compilerArgs.addAll(listOf("-Xlint:all", "-Werror"))
}

gradlePlugin {
    plugins {
        register("published") {
            id = "cdb.published"
            implementationClass = "com.mitsinsar.cdb.build.publishing.PublishedPlugin"
        }
        register("release") {
            id = "cdb.release"
            implementationClass = "com.mitsinsar.cdb.build.release.ReleasePlugin"
        }
    }
}

tasks.test {
    useJUnitPlatform()
}
