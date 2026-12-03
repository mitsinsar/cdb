package com.mitsinsar.cdb.build.release;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

final class BundleCheck {
    private static final String SNAPSHOT_SUFFIX = "-SNAPSHOT";
    private static final String MAVEN_METADATA = "maven-metadata.xml";
    private static final String SIGNATURE = ".asc";
    private static final List<String> CHECKSUMS = List.of(".md5", ".sha1", ".sha256", ".sha512");
    private static final List<String> REQUIRED_SUFFIXES = List.of(".pom", ".jar", "-sources.jar", "-javadoc.jar");

    private BundleCheck() {
    }

    record Listing(String version, List<String> paths, List<String> excludedDirectories) {
    }

    sealed interface Verdict {
        record Accepted(List<String> bundledPaths) implements Verdict {
        }

        record Refused(List<BundleProblem> problems) implements Verdict {
        }
    }

    static Verdict check(Listing listing) {
        List<String> bundled = listing.paths().stream()
                .filter(path -> isBundled(path, listing.excludedDirectories()))
                .collect(Collectors.toList());
        List<BundleProblem> problems = new ArrayList<>();
        if (listing.version().endsWith(SNAPSHOT_SUFFIX)) {
            problems.add(new BundleProblem.SnapshotVersion(listing.version()));
        }
        problems.addAll(unsignedFiles(bundled));
        problems.addAll(missingFiles(bundled));
        if (problems.isEmpty()) {
            return new Verdict.Accepted(bundled);
        }
        return new Verdict.Refused(problems);
    }

    private static boolean isBundled(String path, List<String> excludedDirectories) {
        boolean isMetadata = fileNameOf(path).startsWith(MAVEN_METADATA);
        return !isMetadata && excludedDirectories.stream().noneMatch(path::startsWith);
    }

    private static List<BundleProblem> unsignedFiles(List<String> bundled) {
        return bundled.stream()
                .filter(path -> !path.endsWith(SIGNATURE) && !isChecksum(path))
                .filter(path -> !bundled.contains(path + SIGNATURE))
                .map(BundleProblem.Unsigned::new)
                .collect(Collectors.toList());
    }

    private static List<BundleProblem> missingFiles(List<String> bundled) {
        Map<String, List<String>> filesByComponent = bundled.stream()
                .collect(Collectors.groupingBy(BundleCheck::directoryOf, LinkedHashMap::new, Collectors.toList()));
        List<BundleProblem> problems = new ArrayList<>();
        filesByComponent.forEach((directory, files) -> problems.addAll(missingIn(directory, files)));
        return problems;
    }

    private static List<BundleProblem> missingIn(String directory, List<String> files) {
        String baseName = componentBaseName(directory);
        return REQUIRED_SUFFIXES.stream()
                .map(suffix -> baseName + suffix)
                .filter(fileName -> !files.contains(directory + fileName))
                .map(fileName -> (BundleProblem) new BundleProblem.Missing(directory, fileName))
                .collect(Collectors.toList());
    }

    private static String componentBaseName(String directory) {
        String[] segments = directory.split("/");
        String version = segments[segments.length - 1];
        String artifactId = segments[segments.length - 2];
        return artifactId + "-" + version;
    }

    private static boolean isChecksum(String path) {
        return CHECKSUMS.stream().anyMatch(path::endsWith);
    }

    private static String directoryOf(String path) {
        return path.substring(0, path.lastIndexOf('/') + 1);
    }

    private static String fileNameOf(String path) {
        return path.substring(path.lastIndexOf('/') + 1);
    }
}
