package dev.cdb.build.release;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class BundleCheckTest {
    private static final String VERSION = "1.2.3";
    private static final String CLIENT = "io/github/mitsinsar/cdb-client/1.2.3/";
    private static final String PLUGIN = "io/github/mitsinsar/cdb-gradle-plugin/1.2.3/";
    private static final String MARKER =
            "io/github/mitsinsar/cdb/io.github.mitsinsar.cdb.gradle.plugin/1.2.3/";
    private static final List<String> EXCLUDED = List.of("io/github/mitsinsar/cdb-gradle-plugin/", "io/github/mitsinsar/cdb/");

    @Test
    @DisplayName("refuses a snapshot version")
    void refusesASnapshotVersion() {
        BundleCheck.Verdict verdict = BundleCheck.check(new BundleCheck.Listing("1.2.3-SNAPSHOT", List.of(), EXCLUDED));

        assertEquals(List.of(new BundleProblem.SnapshotVersion("1.2.3-SNAPSHOT")), problemsOf(verdict));
    }

    @Test
    @DisplayName("names each file without its signature")
    void namesEachFileWithoutItsSignature() {
        List<String> paths = new ArrayList<>(signedComponent(CLIENT, "cdb-client"));
        paths.remove(CLIENT + "cdb-client-1.2.3.pom.asc");
        paths.remove(CLIENT + "cdb-client-1.2.3-sources.jar.asc");

        BundleCheck.Verdict verdict = BundleCheck.check(new BundleCheck.Listing(VERSION, paths, EXCLUDED));

        assertEquals(
                List.of(
                        new BundleProblem.Unsigned(CLIENT + "cdb-client-1.2.3-sources.jar"),
                        new BundleProblem.Unsigned(CLIENT + "cdb-client-1.2.3.pom")),
                problemsOf(verdict));
    }

    @Test
    @DisplayName("names a component without sources or javadoc")
    void namesAComponentWithoutSourcesOrJavadoc() {
        List<String> paths = new ArrayList<>(signedComponent(CLIENT, "cdb-client"));
        paths.removeIf(path -> path.contains("-sources.jar") || path.contains("-javadoc.jar"));

        BundleCheck.Verdict verdict = BundleCheck.check(new BundleCheck.Listing(VERSION, paths, EXCLUDED));

        assertEquals(
                List.of(
                        new BundleProblem.Missing(CLIENT, "cdb-client-1.2.3-sources.jar"),
                        new BundleProblem.Missing(CLIENT, "cdb-client-1.2.3-javadoc.jar")),
                problemsOf(verdict));
    }

    @Test
    @DisplayName("leaves the gradle plugin and its marker out of the bundle")
    void leavesTheGradlePluginAndItsMarkerOutOfTheBundle() {
        List<String> paths = new ArrayList<>(signedComponent(CLIENT, "cdb-client"));
        paths.add(PLUGIN + "cdb-gradle-plugin-1.2.3.jar");
        paths.add(MARKER + "io.github.mitsinsar.cdb.gradle.plugin-1.2.3.pom");

        BundleCheck.Verdict verdict = BundleCheck.check(new BundleCheck.Listing(VERSION, paths, EXCLUDED));

        assertEquals(signedComponent(CLIENT, "cdb-client"), bundledOf(verdict));
    }

    @Test
    @DisplayName("ignores maven metadata files")
    void ignoresMavenMetadataFiles() {
        List<String> paths = new ArrayList<>(signedComponent(CLIENT, "cdb-client"));
        paths.add("io/github/mitsinsar/cdb-client/maven-metadata.xml");
        paths.add("io/github/mitsinsar/cdb-client/maven-metadata.xml.sha1");

        BundleCheck.Verdict verdict = BundleCheck.check(new BundleCheck.Listing(VERSION, paths, EXCLUDED));

        assertEquals(signedComponent(CLIENT, "cdb-client"), bundledOf(verdict));
    }

    @Test
    @DisplayName("accepts a complete signed listing")
    void acceptsACompleteSignedListing() {
        List<String> paths = signedComponent(CLIENT, "cdb-client");

        BundleCheck.Verdict verdict = BundleCheck.check(new BundleCheck.Listing(VERSION, paths, EXCLUDED));

        assertEquals(paths, bundledOf(verdict));
    }

    private static List<String> signedComponent(String directory, String artifactId) {
        List<String> paths = new ArrayList<>();
        for (String suffix : List.of(".jar", "-sources.jar", "-javadoc.jar", ".pom", ".module")) {
            String file = directory + artifactId + "-" + VERSION + suffix;
            paths.add(file);
            paths.add(file + ".asc");
            paths.add(file + ".md5");
            paths.add(file + ".sha1");
        }
        return paths;
    }

    private static List<BundleProblem> problemsOf(BundleCheck.Verdict verdict) {
        assertTrue(verdict instanceof BundleCheck.Verdict.Refused, verdict.toString());
        return ((BundleCheck.Verdict.Refused) verdict).problems();
    }

    private static List<String> bundledOf(BundleCheck.Verdict verdict) {
        assertTrue(verdict instanceof BundleCheck.Verdict.Accepted, verdict.toString());
        return ((BundleCheck.Verdict.Accepted) verdict).bundledPaths();
    }
}
