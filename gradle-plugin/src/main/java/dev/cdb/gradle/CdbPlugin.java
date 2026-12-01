package dev.cdb.gradle;

import dev.cdb.protocol.discovery.AgentPropertiesKt;
import org.gradle.api.Plugin;
import org.gradle.api.Project;
import org.gradle.api.tasks.TaskProvider;
import org.gradle.api.tasks.JavaExec;

public class CdbPlugin implements Plugin<Project> {
    static final String EXTENSION_NAME = "cdb";
    static final String RUN_TASK_NAME = "run";
    static final String EXTRACT_TASK_NAME = "cdbAgentJar";
    static final String ENABLED_PROPERTY = "cdb.enabled";
    static final String AGENT_RESOURCE = "cdb-agent.jar";
    static final String EXTRACTED_AGENT_PATH = "cdb/cdb-agent.jar";

    @Override
    public void apply(Project project) {
        CdbExtension extension = createExtension(project);
        TaskProvider<ExtractAgentJar> extractTask = registerExtractTask(project);
        project.getTasks()
                .withType(JavaExec.class)
                .matching(task -> RUN_TASK_NAME.equals(task.getName()))
                .configureEach(task -> task.getJvmArgumentProviders().add(newArguments(project, extension, extractTask)));
    }

    private static CdbExtension createExtension(Project project) {
        CdbExtension extension = project.getExtensions().create(EXTENSION_NAME, CdbExtension.class);
        extension.getEnabled()
                .convention(project.getProviders()
                        .gradleProperty(ENABLED_PROPERTY)
                        .map(Boolean::parseBoolean)
                        .orElse(true));
        return extension;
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
