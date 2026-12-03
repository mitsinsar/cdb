package com.mitsinsar.cdb.build.release;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import org.gradle.api.DefaultTask;
import org.gradle.api.file.ConfigurableFileCollection;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.tasks.InputFiles;
import org.gradle.api.tasks.OutputDirectory;
import org.gradle.api.tasks.PathSensitive;
import org.gradle.api.tasks.PathSensitivity;
import org.gradle.api.tasks.TaskAction;
import org.gradle.work.DisableCachingByDefault;

/** Copies the CLI's archives into the release directory, each with a {@code .sha256} file. */
@DisableCachingByDefault(because = "Copies files")
public abstract class ReleaseArchivesTask extends DefaultTask {
    static final String CHECKSUM_EXTENSION = ".sha256";

    @InputFiles
    @PathSensitive(PathSensitivity.NAME_ONLY)
    public abstract ConfigurableFileCollection getArchives();

    @OutputDirectory
    public abstract DirectoryProperty getDestination();

    @TaskAction
    void copyWithChecksums() {
        Path destination = getDestination().get().getAsFile().toPath();
        for (File archive : getArchives().getFiles()) {
            copyWithChecksum(archive.toPath(), destination);
        }
    }

    private static void copyWithChecksum(Path archive, Path destination) {
        String fileName = archive.getFileName().toString();
        try {
            Files.copy(archive, destination.resolve(fileName), StandardCopyOption.REPLACE_EXISTING);
            String line = ChecksumLine.of(FileDigest.sha256Hex(archive), fileName);
            Files.writeString(destination.resolve(fileName + CHECKSUM_EXTENSION), line);
        } catch (IOException error) {
            throw new UncheckedIOException(error);
        }
    }
}
