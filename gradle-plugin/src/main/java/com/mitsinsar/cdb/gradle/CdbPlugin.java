package com.mitsinsar.cdb.gradle;

import com.mitsinsar.cdb.protocol.discovery.AgentPropertiesKt;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.stream.Collectors;
import org.gradle.api.Plugin;
import org.gradle.api.Project;
import org.gradle.api.provider.Provider;
import org.gradle.api.tasks.TaskProvider;
import org.gradle.api.tasks.JavaExec;

/**
 * The Gradle plugin {@code com.mitsinsar.cdb}: adds the cdb agent to the app's {@code run} task, or to the tasks
 * listed in {@code cdb { taskNames }}, so the cdb CLI can inspect and drive the app.
 */
public class CdbPlugin implements Plugin<Project> {
    static final String PLUGIN_ID = "com.mitsinsar.cdb";
    static final String EXTENSION_NAME = "cdb";
    static final String RUN_TASK_NAME = "run";
    static final String EXTRACT_TASK_NAME = "cdbAgentJar";
    static final String ENABLED_PROPERTY = "cdb.enabled";
    static final String TASK_NAMES_PROPERTY = "cdb.taskNames";
    static final String TASK_NAMES_SEPARATOR = ",";
    static final String AGENT_RESOURCE = "cdb-agent.jar";
    static final String EXTRACTED_AGENT_PATH = "cdb/cdb-agent.jar";
    static final Set<String> RELEASE_TASK_NAMES = Set.of(
            "runRelease",
            "runDistributable",
            "runReleaseDistributable",
            "createDistributable",
            "createReleaseDistributable");
    static final String PACKAGE_TASK_PREFIX = "package";

    /** Created by Gradle when the plugin is applied. */
    public CdbPlugin() {
    }

    @Override
    public void apply(Project project) {
        CdbExtension extension = createExtension(project);
        TaskProvider<ExtractAgentJar> extractTask = registerExtractTask(project);
        project.getTasks()
                .withType(JavaExec.class)
                .matching(task -> isAgentTask(task.getName(), extension))
                .configureEach(task -> task.getJvmArgumentProviders().add(newArguments(project, extension, extractTask)));
        project.getGradle().projectsEvaluated(gradle ->
                TaskNameCheck.checkListedTasks(project, extension.getTaskNames().get()));
    }

    private static boolean isAgentTask(String name, CdbExtension extension) {
        return extension.getTaskNames().get().contains(name) && !TaskNameCheck.isReleaseTask(name);
    }

    private static CdbExtension createExtension(Project project) {
        CdbExtension extension = project.getExtensions().create(EXTENSION_NAME, CdbExtension.class);
        extension.getEnabled()
                .convention(project.getProviders()
                        .gradleProperty(ENABLED_PROPERTY)
                        .map(Boolean::parseBoolean)
                        .orElse(true));
        extension.getTaskNames().convention(defaultTaskNames(project));
        // The tasks are matched when each is created, so a list changed after that would silently miss them.
        extension.getTaskNames().finalizeValueOnRead();
        return extension;
    }

    private static Provider<Set<String>> defaultTaskNames(Project project) {
        return project.getProviders()
                .gradleProperty(TASK_NAMES_PROPERTY)
                .map(CdbPlugin::parseTaskNames)
                .orElse(Set.of(RUN_TASK_NAME));
    }

    private static Set<String> parseTaskNames(String value) {
        return Arrays.stream(value.split(TASK_NAMES_SEPARATOR))
                .map(String::trim)
                .filter(name -> !name.isEmpty())
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private static TaskProvider<ExtractAgentJar> registerExtractTask(Project project) {
        return project.getTasks().register(EXTRACT_TASK_NAME, ExtractAgentJar.class, task ->
                task.getAgentJar().set(project.getLayout().getBuildDirectory().file(EXTRACTED_AGENT_PATH)));
    }

    private static AgentJvmArguments newArguments(
            Project project, CdbExtension extension, TaskProvider<ExtractAgentJar> extractTask) {
        AgentJvmArguments arguments = project.getObjects().newInstance(AgentJvmArguments.class);
        arguments.getAgentJar().set(extractTask.flatMap(ExtractAgentJar::getAgentJar));
        arguments.getEnabled().set(extension.getEnabled());
        arguments.getAppName().set(extension.getAppName());
        arguments.getCdbHome().set(project.getProviders().environmentVariable(AgentPropertiesKt.CDB_HOME_VARIABLE));
        return arguments;
    }
}
