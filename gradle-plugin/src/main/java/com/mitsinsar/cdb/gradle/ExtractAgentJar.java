package com.mitsinsar.cdb.gradle;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import org.gradle.api.DefaultTask;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.tasks.OutputFile;
import org.gradle.api.tasks.TaskAction;
import org.gradle.api.tasks.UntrackedTask;

/** Writes the agent jar the plugin carries into the build folder, where the JVM can load it. */
@UntrackedTask(because = "The agent jar comes from the plugin's own classpath.")
public abstract class ExtractAgentJar extends DefaultTask {
    /** Created by Gradle when the plugin registers the task. */
    public ExtractAgentJar() {
    }

    /**
     * Replaced atomically whenever its bytes differ from the bundled agent.
     *
     * @return the extracted agent jar
     */
    @OutputFile
    public abstract RegularFileProperty getAgentJar();

    /**
     * Writes the bundled agent to {@link #getAgentJar()}, unless the file already holds the same bytes.
     *
     * @throws IOException when the plugin jar has no bundled agent, or the file cannot be written
     */
    @TaskAction
    public void extract() throws IOException {
        byte[] bundledAgent = readBundledAgent();
        Path target = getAgentJar().get().getAsFile().toPath();
        if (hasBytes(target, bundledAgent)) {
            return;
        }
        Files.createDirectories(target.getParent());
        writeAtomically(target, bundledAgent);
    }

    private static void writeAtomically(Path target, byte[] content) throws IOException {
        Path temporary = Files.createTempFile(target.getParent(), target.getFileName().toString(), ".tmp");
        try {
            Files.write(temporary, content);
            Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private static byte[] readBundledAgent() throws IOException {
        try (InputStream resource = CdbPlugin.class.getResourceAsStream(CdbPlugin.AGENT_RESOURCE)) {
            if (resource == null) {
                throw new IOException(missingAgentMessage());
            }
            return resource.readAllBytes();
        }
    }

    static String missingAgentMessage() {
        return "The plugin jar has no " + CdbPlugin.AGENT_RESOURCE
                + " resource. Reinstall the " + CdbPlugin.PLUGIN_ID + " plugin, or rebuild it if it comes from source.";
    }

    private static boolean hasBytes(Path file, byte[] expected) throws IOException {
        return Files.isRegularFile(file) && Arrays.equals(Files.readAllBytes(file), expected);
    }
}
