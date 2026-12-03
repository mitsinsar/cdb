package com.mitsinsar.cdb.build.publishing;

import java.io.File;
import org.gradle.api.Plugin;
import org.gradle.api.Project;
import org.gradle.api.publish.PublishingExtension;
import org.gradle.api.publish.maven.MavenPublication;
import org.gradle.plugin.devel.GradlePluginDevelopmentExtension;

/** Publishes a cdb module to the local staging repository, with a Central-ready POM and signing when a key is set. */
public final class PublishedPlugin implements Plugin<Project> {
    static final String STAGING_REPOSITORY = "staging";
    public static final String STAGING_PATH = "build/release/maven";
    static final String EXTENSION_NAME = "cdbPublishing";

    @Override
    public void apply(Project project) {
        CdbPublishingExtension extension =
                project.getExtensions().create(EXTENSION_NAME, CdbPublishingExtension.class);
        project.getPluginManager().apply("maven-publish");
        project.getPluginManager().apply("signing");
        LicenseFiles.addToEveryJar(project);
        PublishingExtension publishing = project.getExtensions().getByType(PublishingExtension.class);
        addStagingRepository(project, publishing);
        describeEveryPublication(project, publishing);
        project.getPluginManager().withPlugin(PublicationShape.PLUGIN_PUBLISH_PLUGIN_ID, applied ->
                describeGradlePlugin(project));
        project.afterEvaluate(evaluated -> {
            new Publications(evaluated, publishing, extension).create();
            SigningSetup.signWhenKeyIsSet(evaluated);
        });
    }

    private static void addStagingRepository(Project project, PublishingExtension publishing) {
        File staging = new File(project.getRootDir(), STAGING_PATH);
        publishing.getRepositories().maven(repository -> {
            repository.setName(STAGING_REPOSITORY);
            repository.setUrl(staging.toURI());
        });
    }

    private static void describeGradlePlugin(Project project) {
        GradlePluginDevelopmentExtension gradlePlugin =
                project.getExtensions().getByType(GradlePluginDevelopmentExtension.class);
        gradlePlugin.getWebsite().set(PomFacts.PROJECT_URL);
        gradlePlugin.getVcsUrl().set(PomFacts.PROJECT_URL);
    }

    private static void describeEveryPublication(Project project, PublishingExtension publishing) {
        publishing.getPublications().withType(MavenPublication.class).configureEach(publication ->
                PomSetup.describe(publication, project));
    }
}
