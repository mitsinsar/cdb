package dev.cdb.integration

import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.name

private const val STAGING_REPOSITORY_PROPERTY = "cdb.stagingRepository"
const val PUBLISHED_GROUP = "io.github.mitsinsar"
const val GRADLE_PLUGIN_ID = "io.github.mitsinsar.cdb"
const val GRADLE_PLUGIN_ARTIFACT = "cdb-gradle-plugin"
const val GRADLE_PLUGIN_MARKER_ARTIFACT = "$GRADLE_PLUGIN_ID.gradle.plugin"
val CENTRAL_ARTIFACTS = listOf("cdb-protocol", "cdb-client", "cdb-hooks", "cdb-agent")
val PUBLISHED_ARTIFACTS = CENTRAL_ARTIFACTS + GRADLE_PLUGIN_ARTIFACT

object StagedRepository {
    val root: Path
        get() =
            Path.of(
                checkNotNull(System.getProperty(STAGING_REPOSITORY_PROPERTY)) {
                    "System property $STAGING_REPOSITORY_PROPERTY is not set"
                },
            )

    fun allFiles(): List<Path> = Files.walk(root).use { paths -> paths.filter(Files::isRegularFile).sorted().toList() }

    fun versionOf(
        artifactId: String,
        group: String = PUBLISHED_GROUP,
    ): String =
        Files
            .list(artifactDirectory(group, artifactId))
            .use { versions ->
                versions.toList()
            }.single { path -> Files.isDirectory(path) }
            .name

    fun componentFiles(
        artifactId: String,
        group: String = PUBLISHED_GROUP,
    ): List<Path> {
        val versionDirectory = artifactDirectory(group, artifactId).resolve(versionOf(artifactId, group))
        return Files.list(versionDirectory).use { files -> files.sorted().toList() }
    }

    fun findComponentFile(
        artifactId: String,
        suffix: String,
        group: String = PUBLISHED_GROUP,
    ): Path? = componentFiles(artifactId, group).singleOrNull { file -> isComponentFile(file, artifactId, suffix) }

    fun componentFile(
        artifactId: String,
        suffix: String,
        group: String = PUBLISHED_GROUP,
    ): Path = checkNotNull(findComponentFile(artifactId, suffix, group)) { "No $artifactId$suffix staged in $root" }

    private fun artifactDirectory(
        group: String,
        artifactId: String,
    ): Path = root.resolve(group.replace('.', '/')).resolve(artifactId)

    private fun isComponentFile(
        file: Path,
        artifactId: String,
        suffix: String,
    ): Boolean {
        val name = file.name
        val classified = ARTIFACT_SUFFIXES.filter { other -> other != suffix && other.endsWith(suffix) }
        return name.startsWith("$artifactId-") && name.endsWith(suffix) && classified.none(name::endsWith)
    }
}

const val POM_SUFFIX = ".pom"
const val JAR_SUFFIX = ".jar"
const val SOURCES_SUFFIX = "-sources.jar"
const val JAVADOC_SUFFIX = "-javadoc.jar"
val ARTIFACT_SUFFIXES = listOf(POM_SUFFIX, JAR_SUFFIX, SOURCES_SUFFIX, JAVADOC_SUFFIX)
