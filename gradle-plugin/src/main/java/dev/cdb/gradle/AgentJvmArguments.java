package dev.cdb.gradle;

import dev.cdb.protocol.discovery.AgentProperties;
import java.util.ArrayList;
import java.util.List;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.InputFile;
import org.gradle.api.tasks.Optional;
import org.gradle.api.tasks.PathSensitive;
import org.gradle.api.tasks.PathSensitivity;
import org.gradle.process.CommandLineArgumentProvider;

public abstract class AgentJvmArguments implements CommandLineArgumentProvider {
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
        arguments.add("-javaagent:" + getAgentJar().get().getAsFile().getAbsolutePath());
        addProperty(arguments, AgentProperties.NAME, getAppName());
        addProperty(arguments, AgentProperties.HOME, getCdbHome());
        return arguments;
    }

    private static void addProperty(List<String> arguments, String name, Property<String> value) {
        if (value.isPresent()) {
            arguments.add("-D" + name + "=" + value.get());
        }
    }
}
