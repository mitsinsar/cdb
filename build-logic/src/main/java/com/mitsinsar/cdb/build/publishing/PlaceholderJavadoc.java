package com.mitsinsar.cdb.build.publishing;

import org.gradle.api.Project;
import org.gradle.api.tasks.TaskProvider;
import org.gradle.jvm.tasks.Jar;

final class PlaceholderJavadoc {
    static final String TASK_NAME = "placeholderJavadocJar";
    private static final String README_NAME = "README.txt";
    private static final String README_TEXT =
            "This library is written in Kotlin and has no Javadoc. Its documentation is at "
                    + PomFacts.DOCUMENTATION_URL + "\n";

    private PlaceholderJavadoc() {
    }

    static TaskProvider<Jar> register(Project project) {
        return project.getTasks().register(TASK_NAME, Jar.class, jar -> {
            jar.getArchiveClassifier().set("javadoc");
            jar.from(project.getResources().getText().fromString(README_TEXT).asFile(), spec ->
                    spec.rename(fileName -> README_NAME));
        });
    }
}
