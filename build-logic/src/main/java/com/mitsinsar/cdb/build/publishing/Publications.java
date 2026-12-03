package com.mitsinsar.cdb.build.publishing;

import java.util.List;
import java.util.Objects;
import org.gradle.api.Project;
import org.gradle.api.Task;
import org.gradle.api.component.AdhocComponentWithVariants;
import org.gradle.api.component.ConfigurationVariantDetails;
import org.gradle.api.plugins.JavaPluginExtension;
import org.gradle.api.publish.PublishingExtension;
import org.gradle.api.publish.maven.MavenPublication;
import org.gradle.api.tasks.TaskProvider;

final class Publications {
    static final String PUBLICATION_NAME = "maven";
    static final String PLUGIN_PUBLICATION_NAME = "pluginMaven";
    private static final String JAVA_COMPONENT = "java";
    private static final String SHADOW_COMPONENT = "shadow";
    private static final String SOURCES_JAR_TASK = "sourcesJar";
    private static final List<String> TEST_FIXTURE_VARIANTS =
            List.of("testFixturesApiElements", "testFixturesRuntimeElements");

    private final Project project;
    private final PublishingExtension publishing;
    private final CdbPublishingExtension extension;

    Publications(Project project, PublishingExtension publishing, CdbPublishingExtension extension) {
        this.project = project;
        this.publishing = publishing;
        this.extension = extension;
    }

    void create() {
        switch (PublicationShape.forProject(project.getPluginManager()::hasPlugin)) {
            case GRADLE_PLUGIN -> nameGradlePlugin();
            case SHADED -> createShaded();
            case LIBRARY -> createLibrary();
        }
    }

    private void createLibrary() {
        javaExtension().withSourcesJar();
        leaveOutTestFixtures();
        if (JavadocChoice.forProject(project.getPluginManager()::hasPlugin) == JavadocChoice.JAVADOC) {
            javaExtension().withJavadocJar();
            createFrom(JAVA_COMPONENT);
            return;
        }
        createFrom(JAVA_COMPONENT).artifact(PlaceholderJavadoc.register(project));
    }

    private void createShaded() {
        javaExtension().withSourcesJar();
        MavenPublication publication = createFrom(SHADOW_COMPONENT);
        TaskProvider<Task> sourcesJar = project.getTasks().named(SOURCES_JAR_TASK);
        publication.artifact(sourcesJar);
        publication.artifact(PlaceholderJavadoc.register(project));
    }

    private void nameGradlePlugin() {
        publishing.getPublications().withType(MavenPublication.class)
                .matching(publication -> publication.getName().equals(PLUGIN_PUBLICATION_NAME))
                .configureEach(publication -> publication.setArtifactId(extension.getArtifactId().get()));
    }

    private MavenPublication createFrom(String componentName) {
        return publishing.getPublications().create(PUBLICATION_NAME, MavenPublication.class, publication -> {
            publication.from(project.getComponents().getByName(componentName));
            publication.setArtifactId(extension.getArtifactId().get());
        });
    }

    private void leaveOutTestFixtures() {
        AdhocComponentWithVariants component =
                (AdhocComponentWithVariants) project.getComponents().getByName(JAVA_COMPONENT);
        TEST_FIXTURE_VARIANTS.stream()
                .map(name -> project.getConfigurations().findByName(name))
                .filter(Objects::nonNull)
                .forEach(variant -> component.withVariantsFromConfiguration(variant, ConfigurationVariantDetails::skip));
    }

    private JavaPluginExtension javaExtension() {
        return project.getExtensions().getByType(JavaPluginExtension.class);
    }
}
