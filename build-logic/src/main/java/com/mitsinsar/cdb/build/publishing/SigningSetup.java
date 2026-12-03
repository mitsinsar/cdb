package com.mitsinsar.cdb.build.publishing;

import java.util.function.Predicate;
import org.gradle.api.Project;
import org.gradle.api.execution.TaskExecutionGraph;
import org.gradle.api.provider.Provider;
import org.gradle.api.publish.PublishingExtension;
import org.gradle.plugins.signing.SigningExtension;

/** Signs the publications only in a build that bundles the release, so a key in the owner's Gradle properties does not
 * sign, or fail, every {@code check}, whose integration tests stage the artifacts too. */
public final class SigningSetup {
    public static final String RELEASE_BUNDLE_TASK = "centralBundle";
    static final String KEY_PROPERTY = "signingInMemoryKey";
    static final String PASSWORD_PROPERTY = "signingInMemoryKeyPassword";
    private static final String RELEASE_BUNDLE_TASK_PATH = ":" + RELEASE_BUNDLE_TASK;
    private static final String ONLY_FOR_RELEASE = "signs only when " + RELEASE_BUNDLE_TASK + " runs";

    private SigningSetup() {
    }

    static void signWhenKeyIsSet(Project project) {
        SigningExtension signing = project.getExtensions().getByType(SigningExtension.class);
        Provider<String> key = project.getProviders().gradleProperty(KEY_PROPERTY);
        if (!key.isPresent()) {
            // com.gradle.plugin-publish adds signing tasks of its own; without a key they must skip, not fail.
            signing.setRequired(false);
            return;
        }
        String password = project.getProviders().gradleProperty(PASSWORD_PROPERTY).getOrNull();
        signing.useInMemoryPgpKeys(key.get(), password);
        TaskExecutionGraph taskGraph = project.getGradle().getTaskGraph();
        signing.sign(project.getExtensions().getByType(PublishingExtension.class).getPublications())
                .forEach(sign -> sign.onlyIf(ONLY_FOR_RELEASE, task -> isReleaseBundling(taskGraph::hasTask)));
    }

    static boolean isReleaseBundling(Predicate<String> isInTaskGraph) {
        return isInTaskGraph.test(RELEASE_BUNDLE_TASK_PATH);
    }
}
