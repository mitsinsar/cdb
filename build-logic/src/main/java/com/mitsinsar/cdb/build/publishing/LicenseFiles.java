package com.mitsinsar.cdb.build.publishing;

import org.gradle.api.Project;
import org.gradle.jvm.tasks.Jar;

final class LicenseFiles {
    private static final String LICENSE = "LICENSE";
    private static final String NOTICE = "NOTICE";

    private LicenseFiles() {
    }

    static void addToEveryJar(Project project) {
        Project root = project.getRootProject();
        project.getTasks().withType(Jar.class).configureEach(jar -> jar.metaInf(metaInf ->
                metaInf.from(root.file(LICENSE), root.file(NOTICE))));
    }
}
