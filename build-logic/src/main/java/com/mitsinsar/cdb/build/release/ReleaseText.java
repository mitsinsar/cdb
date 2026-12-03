package com.mitsinsar.cdb.build.release;

final class ReleaseText {
    private ReleaseText() {
    }

    static String templateMissing(String placeholder) {
        return "The Homebrew formula template has no " + placeholder + " placeholder.";
    }

    static String snapshotVersion(String version) {
        return "Maven Central takes no SNAPSHOT versions (" + version + "); set version in gradle.properties";
    }

    static String unsigned(String path) {
        return path + " is not signed. Set signingInMemoryKey and signingInMemoryKeyPassword (docs/releasing.md).";
    }

    static String missing(String componentDirectory, String fileName) {
        return componentDirectory + " has no " + fileName + ".";
    }

    static String bundleRefused(String problems) {
        return "The Central bundle was not written:\n" + problems;
    }
}
