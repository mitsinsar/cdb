package dev.cdb.build.publishing;

import org.gradle.api.Project;
import org.gradle.api.provider.Provider;
import org.gradle.api.publish.PublishingExtension;
import org.gradle.plugins.signing.SigningExtension;

final class SigningSetup {
    static final String KEY_PROPERTY = "signingInMemoryKey";
    static final String PASSWORD_PROPERTY = "signingInMemoryKeyPassword";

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
        signing.sign(project.getExtensions().getByType(PublishingExtension.class).getPublications());
    }
}
