package dev.cdb.gradle;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import org.gradle.api.DefaultTask;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.tasks.OutputFile;
import org.gradle.api.tasks.TaskAction;
import org.gradle.api.tasks.UntrackedTask;

@UntrackedTask(because = "The agent jar comes from the plugin's own classpath.")
public abstract class ExtractAgentJar extends DefaultTask {
    /** Overwritten whenever its bytes differ from the bundled agent. */
    @OutputFile
    public abstract RegularFileProperty getAgentJar();

    @TaskAction
    public void extract() throws IOException {
        byte[] bundledAgent = readBundledAgent();
        Path target = getAgentJar().get().getAsFile().toPath();
        if (hasBytes(target, bundledAgent)) {
            return;
        }
        Files.createDirectories(target.getParent());
        Files.write(target, bundledAgent);
    }

    private static byte[] readBundledAgent() throws IOException {
        try (InputStream resource = CdbPlugin.class.getResourceAsStream(CdbPlugin.AGENT_RESOURCE)) {
            if (resource == null) {
                throw new IOException("The plugin jar has no " + CdbPlugin.AGENT_RESOURCE + " resource");
            }
            return resource.readAllBytes();
        }
    }

    private static boolean hasBytes(Path file, byte[] expected) throws IOException {
        return Files.isRegularFile(file) && Arrays.equals(Files.readAllBytes(file), expected);
    }
}
