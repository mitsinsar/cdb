package com.mitsinsar.cdb.gradle;

import com.mitsinsar.cdb.protocol.discovery.AgentProperties;
import java.util.ArrayList;
import java.util.List;
import org.gradle.api.GradleException;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.InputFile;
import org.gradle.api.tasks.Optional;
import org.gradle.api.tasks.PathSensitive;
import org.gradle.api.tasks.PathSensitivity;
import org.gradle.process.CommandLineArgumentProvider;

/**
 * The JVM arguments that load the cdb agent into a {@code JavaExec} task. The plugin adds one to each task listed in
 * {@code cdb { taskNames }}.
 */
public abstract class AgentJvmArguments implements CommandLineArgumentProvider {
    private static final String OPTIONS_SEPARATOR = "=";

    /** Created by the plugin through Gradle's {@code ObjectFactory}. */
    public AgentJvmArguments() {
    }

    /**
     * The agent jar the JVM loads with {@code -javaagent}.
     *
     * @return the agent jar
     */
    @InputFile
    @PathSensitive(PathSensitivity.NONE)
    public abstract RegularFileProperty getAgentJar();

    /**
     * Whether the task gets the agent; when false, {@link #asArguments()} answers no argument.
     *
     * @return whether the agent is added
     */
    @Input
    public abstract Property<Boolean> getEnabled();

    /**
     * The name the app shows in {@code cdb devices}; when unset the agent names it from its main class.
     *
     * @return the app's name
     */
    @Input
    @Optional
    public abstract Property<String> getAppName();

    /**
     * The folder where the agent writes its port file, from {@code CDB_HOME}; when unset the agent uses its default.
     *
     * @return the cdb home folder
     */
    @Input
    @Optional
    public abstract Property<String> getCdbHome();

    /**
     * Answers {@code -javaagent} with the agent jar and the app name and cdb home as system properties, or nothing
     * when the agent is not enabled.
     *
     * @return the JVM arguments
     * @throws GradleException when the agent jar path or the cdb home contains {@code =}, which the JVM would read as
     *     the start of the agent's options
     */
    @Override
    public List<String> asArguments() {
        List<String> arguments = new ArrayList<>();
        if (!getEnabled().get()) {
            return arguments;
        }
        String agentPath = getAgentJar().get().getAsFile().getAbsolutePath();
        requireNoEquals("The agent jar path", agentPath, "Move the project to a folder without one.");
        if (getCdbHome().isPresent()) {
            requireNoEquals("The CDB_HOME path", getCdbHome().get(), "Set CDB_HOME to a path without one.");
        }
        arguments.add("-javaagent:" + agentPath);
        addProperty(arguments, AgentProperties.NAME, getAppName());
        addProperty(arguments, AgentProperties.HOME, getCdbHome());
        return arguments;
    }

    private static void requireNoEquals(String subject, String path, String fix) {
        if (path.contains(OPTIONS_SEPARATOR)) {
            throw new GradleException(subject + " " + path + " contains \"=\", which the JVM reads as the start of "
                    + "the agent's options, so the app would not start. " + fix + " "
                    + "To run without the agent, set cdb { enabled = false }.");
        }
    }

    private static void addProperty(List<String> arguments, String name, Property<String> value) {
        if (value.isPresent()) {
            arguments.add("-D" + name + "=" + value.get());
        }
    }
}
