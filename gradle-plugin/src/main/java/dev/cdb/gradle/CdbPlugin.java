package dev.cdb.gradle;

import org.gradle.api.Plugin;
import org.gradle.api.Project;

public class CdbPlugin implements Plugin<Project> {
    static final String EXTENSION_NAME = "cdb";
    static final String RUN_TASK_NAME = "run";
    static final String EXTRACT_TASK_NAME = "cdbAgentJar";
    static final String ENABLED_PROPERTY = "cdb.enabled";
    static final String AGENT_RESOURCE = "cdb-agent.jar";
    static final String EXTRACTED_AGENT_PATH = "cdb/cdb-agent.jar";

    @Override
    public void apply(Project project) {}
}
