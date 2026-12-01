package dev.cdb.gradle;

import dev.cdb.protocol.discovery.AgentProperties;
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

public abstract class AgentJvmArguments implements CommandLineArgumentProvider {
    private static final String OPTIONS_SEPARATOR = "=";

    @InputFile
    @PathSensitive(PathSensitivity.NONE)
    public abstract RegularFileProperty getAgentJar();

    @Input
    public abstract Property<Boolean> getEnabled();

    @Input
    @Optional
    public abstract Property<String> getAppName();

    @Input
    @Optional
    public abstract Property<String> getCdbHome();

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
