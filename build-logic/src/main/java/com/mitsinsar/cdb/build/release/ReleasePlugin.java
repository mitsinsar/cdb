package com.mitsinsar.cdb.build.release;

import com.mitsinsar.cdb.build.publishing.PublishedPlugin;
import com.mitsinsar.cdb.build.publishing.SigningSetup;
import java.io.File;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.stream.Collectors;
import org.gradle.api.Plugin;
import org.gradle.api.Project;
import org.gradle.api.Task;
import org.gradle.api.tasks.Delete;
import org.gradle.api.tasks.TaskProvider;
import org.gradle.api.publish.maven.tasks.PublishToMavenRepository;
import org.gradle.plugin.devel.GradlePluginDevelopmentExtension;

/** Adds the release dry run to the root project: {@code stageMaven}, {@code releaseArchives},
 * {@code homebrewFormula}, {@code stageRelease} and {@code centralBundle}. Nothing here uploads. */
public final class ReleasePlugin implements Plugin<Project> {
    static final String GROUP = "release";
    static final String CLI_PROJECT = ":cli";
    static final String ARCHIVE_BASE_NAME = "cdb";
    static final String ARCHIVES_PATH = "build/release/archives";
    static final String FORMULA_TEMPLATE_PATH = "release/homebrew/cdb.rb";
    static final String FORMULA_PATH = "build/release/homebrew/cdb.rb";
    static final String GRADLE_PLUGIN_ARTIFACT = "cdb-gradle-plugin";
    static final String PUBLISHED_PLUGIN_ID = "cdb.published";
    static final String PUBLISH_TO_STAGING_TASK = "publishAllPublicationsToStagingRepository";

    @Override
    public void apply(Project root) {
        TaskProvider<Task> stageMaven = registerStageMaven(root);
        TaskProvider<ReleaseArchivesTask> releaseArchives = registerReleaseArchives(root);
        TaskProvider<HomebrewFormulaTask> homebrewFormula = registerHomebrewFormula(root, releaseArchives);
        root.getTasks().register("stageRelease", task -> {
            describe(task, "Stages the Maven artifacts, the CLI archives and the Homebrew formula. Uploads nothing.");
            task.dependsOn(stageMaven, releaseArchives, homebrewFormula);
            List<File> outputs = List.of(stagingDirectory(root), root.file(ARCHIVES_PATH), root.file(FORMULA_PATH));
            task.doLast(done -> outputs.forEach(output -> done.getLogger().lifecycle(output.getAbsolutePath())));
        });
        registerCentralBundle(root, stageMaven);
    }

    private static TaskProvider<Task> registerStageMaven(Project root) {
        TaskProvider<Delete> cleanStaging = root.getTasks().register("cleanStagingRepository", Delete.class, delete ->
                delete.delete(stagingDirectory(root)));
        TaskProvider<Task> stageMaven = root.getTasks().register("stageMaven", task -> {
            describe(task, "Publishes every cdb artifact into " + PublishedPlugin.STAGING_PATH + ".");
            task.dependsOn(cleanStaging);
        });
        root.getSubprojects().forEach(project -> project.getPluginManager().withPlugin(PUBLISHED_PLUGIN_ID, applied -> {
            stageMaven.configure(task -> task.dependsOn(project.getTasks().named(PUBLISH_TO_STAGING_TASK)));
            project.getTasks().withType(PublishToMavenRepository.class).configureEach(publish ->
                    publish.mustRunAfter(cleanStaging));
        }));
        return stageMaven;
    }

    private static TaskProvider<ReleaseArchivesTask> registerReleaseArchives(Project root) {
        Project cli = root.project(CLI_PROJECT);
        Callable<List<Task>> cliArchives =
                () -> List.of(cli.getTasks().getByName("distTar"), cli.getTasks().getByName("distZip"));
        return root.getTasks().register("releaseArchives", ReleaseArchivesTask.class, task -> {
            describe(task, "Copies the CLI's archives into " + ARCHIVES_PATH + " with their SHA-256 files.");
            task.getArchives().from(cliArchives);
            task.getDestination().set(root.file(ARCHIVES_PATH));
        });
    }

    private static TaskProvider<HomebrewFormulaTask> registerHomebrewFormula(
            Project root, TaskProvider<ReleaseArchivesTask> releaseArchives) {
        String version = root.getVersion().toString();
        String tarballName = ARCHIVE_BASE_NAME + "-" + version + ".tar.gz";
        return root.getTasks().register("homebrewFormula", HomebrewFormulaTask.class, task -> {
            describe(task, "Renders the Homebrew formula into " + FORMULA_PATH + ".");
            task.getTemplate().set(root.file(FORMULA_TEMPLATE_PATH));
            task.getTarball().set(releaseArchives.flatMap(archives -> archives.getDestination().file(tarballName)));
            task.getVersion().set(version);
            task.getFormula().set(root.file(FORMULA_PATH));
        });
    }

    private static void registerCentralBundle(Project root, TaskProvider<Task> stageMaven) {
        String version = root.getVersion().toString();
        String groupPath = root.getGroup().toString().replace('.', '/') + "/";
        root.getTasks().register(SigningSetup.RELEASE_BUNDLE_TASK, CentralBundleTask.class, task -> {
            describe(task, "Checks the staged artifacts and zips them for the Central Portal. Uploads nothing.");
            task.dependsOn(stageMaven);
            task.getStaging().set(stagingDirectory(root));
            task.getVersion().set(version);
            task.getExcludedDirectories().add(groupPath + GRADLE_PLUGIN_ARTIFACT + "/");
            task.getExcludedDirectories().addAll(root.provider(() -> pluginMarkerDirectories(root)));
            task.getBundle().set(root.file("build/release/" + ARCHIVE_BASE_NAME + "-" + version + "-central-bundle.zip"));
        });
    }

    // Gradle publishes a plugin marker with the plugin id as its group: com.mitsinsar.cdb lands in
    // com/mitsinsar/cdb/.
    private static List<String> pluginMarkerDirectories(Project root) {
        return root.getSubprojects().stream()
                .map(project -> project.getExtensions().findByType(GradlePluginDevelopmentExtension.class))
                .filter(Objects::nonNull)
                .flatMap(gradlePlugin -> gradlePlugin.getPlugins().stream())
                .map(plugin -> plugin.getId().replace('.', '/') + "/")
                .collect(Collectors.toList());
    }

    private static File stagingDirectory(Project root) {
        return root.file(PublishedPlugin.STAGING_PATH);
    }

    private static void describe(Task task, String description) {
        task.setGroup(GROUP);
        task.setDescription(description);
    }
}
