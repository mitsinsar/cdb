package com.mitsinsar.cdb.integration

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.nio.file.Files
import java.nio.file.Path
import java.util.zip.ZipFile
import kotlin.io.path.name

private const val LICENSE_NAME = "Apache-2.0"
private const val LICENSE_URL = "https://www.apache.org/licenses/LICENSE-2.0.txt"
private const val PROJECT_URL = "https://github.com/mitsinsar/cdb"
private const val SCM_CONNECTION = "scm:git:https://github.com/mitsinsar/cdb.git"
private const val DEVELOPER_ID = "mitsinsar"
private const val KOTLIN_FLOOR_STDLIB = "2.0.21"
private const val TEST_FIXTURES = "test-fixtures"
private const val TEST_FIXTURES_VARIANT = "testFixtures"
private const val MODULE_SUFFIX = ".module"
private val CHECKSUM_EXTENSIONS = listOf(".md5", ".sha1")
private val BUNDLE_EXCLUDED_DIRECTORIES = listOf("com/mitsinsar/cdb-gradle-plugin/", "com/mitsinsar/cdb/")

class PublishedArtifactsTest {
    @Test
    fun `stages every artifact with its pom, sources and javadoc jars`() {
        val expected =
            PUBLISHED_ARTIFACTS.flatMap { artifactId ->
                ARTIFACT_SUFFIXES.map { suffix ->
                    artifactId to
                        suffix
                }
            }

        val missing =
            expected
                .filter { (artifactId, suffix) -> StagedRepository.findComponentFile(artifactId, suffix) == null }
                .map { (artifactId, suffix) -> "$artifactId$suffix" }

        assertEquals(emptyList<String>(), missing)
    }

    @Test
    fun `writes checksums beside every jar and pom`() {
        val unchecked =
            StagedRepository
                .allFiles()
                .filter { file -> file.name.endsWith(JAR_SUFFIX) || file.name.endsWith(POM_SUFFIX) }
                .filter { file ->
                    CHECKSUM_EXTENSIONS.any { extension ->
                        !Files.exists(
                            file.resolveSibling(file.name + extension),
                        )
                    }
                }

        assertEquals(emptyList<Path>(), unchecked)
    }

    @Test
    fun `describes the project in every pom`() {
        val poms = allPoms()

        val incomplete =
            poms.filterValues { pom ->
                listOf(PROJECT_URL, SCM_CONNECTION, "<id>$DEVELOPER_ID</id>", "<description>").any { fact ->
                    fact !in
                        pom
                }
            }

        assertEquals(emptySet<String>(), incomplete.keys)
    }

    @Test
    fun `names the apache license with its url in every pom`() {
        val poms = allPoms()

        val unlicensed =
            poms.filterValues { pom ->
                "<name>$LICENSE_NAME</name>" !in pom ||
                    "<url>$LICENSE_URL</url>" !in pom
            }

        assertEquals(emptySet<String>(), unlicensed.keys)
    }

    @Test
    fun `makes the client depend on the protocol of its version and the kotlin floor`() {
        val version = StagedRepository.versionOf("cdb-client")

        val dependencies = pomDependencies(pomOf("cdb-client"))

        val expected =
            listOf("$PUBLISHED_GROUP:cdb-protocol:$version", "org.jetbrains.kotlin:kotlin-stdlib:$KOTLIN_FLOOR_STDLIB")
        assertEquals(expected, dependencies)
    }

    @Test
    fun `gives the hooks, the agent and the gradle plugin no dependency`() {
        val withDependencies =
            listOf("cdb-hooks", "cdb-agent", GRADLE_PLUGIN_ARTIFACT).filter { artifactId ->
                "<dependencies>" in
                    pomOf(artifactId)
            }

        assertEquals(emptyList<String>(), withDependencies)
    }

    @Test
    fun `stages no test fixture jar`() {
        val testFixtureFiles = StagedRepository.allFiles().filter { file -> TEST_FIXTURES in file.name }

        assertEquals(emptyList<Path>(), testFixtureFiles)
    }

    @Test
    fun `lists no test fixture dependency for the client`() {
        val clientModule = Files.readString(StagedRepository.componentFile("cdb-client", MODULE_SUFFIX))

        assertTrue(TEST_FIXTURES_VARIANT !in clientModule, clientModule)
    }

    @Test
    fun `points the plugin marker at the gradle plugin`() {
        val version = StagedRepository.versionOf(GRADLE_PLUGIN_ARTIFACT)

        val dependencies = pomDependencies(pomOf(GRADLE_PLUGIN_MARKER_ARTIFACT, GRADLE_PLUGIN_ID))

        assertEquals(listOf("$PUBLISHED_GROUP:$GRADLE_PLUGIN_ARTIFACT:$version"), dependencies)
    }

    @Test
    fun `publishes the shaded agent as its main jar`() {
        val agentJar = StagedRepository.componentFile("cdb-agent", JAR_SUFFIX)

        val hasShadedKotlin =
            ZipFile(agentJar.toFile()).use { jar ->
                jar.getEntry("com/mitsinsar/cdb/shaded/kotlin/Unit.class") !=
                    null
            }
        assertTrue(hasShadedKotlin, "Not the shaded jar: $agentJar")
        assertTrue("<packaging>" !in pomOf("cdb-agent"))
    }

    @Test
    fun `stages the gradle plugin and its marker only where the central bundle leaves them out`() {
        val root = StagedRepository.root
        val pluginFiles =
            StagedRepository
                .allFiles()
                .map { file -> root.relativize(file).toString().replace('\\', '/') }
                .filter { path -> GRADLE_PLUGIN_ARTIFACT in path || GRADLE_PLUGIN_MARKER_ARTIFACT in path }

        val outsideExcluded = pluginFiles.filter { path -> BUNDLE_EXCLUDED_DIRECTORIES.none(path::startsWith) }
        assertTrue(pluginFiles.isNotEmpty())
        assertEquals(emptyList<String>(), outsideExcluded)
    }

    @Test
    fun `puts the license and notice in every jar`() {
        val withoutLicense =
            StagedRepository.allFiles().filter { file -> file.name.endsWith(JAR_SUFFIX) }.filterNot { jar ->
                ZipFile(jar.toFile()).use { zip ->
                    zip.getEntry("META-INF/LICENSE") != null &&
                        zip.getEntry("META-INF/NOTICE") != null
                }
            }

        assertEquals(emptyList<Path>(), withoutLicense)
    }

    private fun allPoms(): Map<String, String> =
        (PUBLISHED_ARTIFACTS.associateWith { artifactId -> pomOf(artifactId) }) +
            (GRADLE_PLUGIN_MARKER_ARTIFACT to pomOf(GRADLE_PLUGIN_MARKER_ARTIFACT, GRADLE_PLUGIN_ID))

    private fun pomOf(
        artifactId: String,
        group: String = PUBLISHED_GROUP,
    ): String = Files.readString(StagedRepository.componentFile(artifactId, POM_SUFFIX, group))
}
