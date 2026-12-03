package com.mitsinsar.cdb.build.release;

sealed interface BundleProblem {
    String describe();

    record SnapshotVersion(String version) implements BundleProblem {
        @Override
        public String describe() {
            return ReleaseText.snapshotVersion(version);
        }
    }

    record Unsigned(String path) implements BundleProblem {
        @Override
        public String describe() {
            return ReleaseText.unsigned(path);
        }
    }

    record Missing(String componentDirectory, String fileName) implements BundleProblem {
        @Override
        public String describe() {
            return ReleaseText.missing(componentDirectory, fileName);
        }
    }
}
