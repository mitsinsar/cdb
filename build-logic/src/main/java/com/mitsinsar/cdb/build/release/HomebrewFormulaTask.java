package com.mitsinsar.cdb.build.release;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.gradle.api.DefaultTask;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.InputFile;
import org.gradle.api.tasks.OutputFile;
import org.gradle.api.tasks.PathSensitive;
import org.gradle.api.tasks.PathSensitivity;
import org.gradle.api.tasks.TaskAction;
import org.gradle.work.DisableCachingByDefault;

/** Renders the Homebrew formula template with the release version and the tarball's SHA-256. */
@DisableCachingByDefault(because = "Writes one small file")
public abstract class HomebrewFormulaTask extends DefaultTask {
    @InputFile
    @PathSensitive(PathSensitivity.NONE)
    public abstract RegularFileProperty getTemplate();

    @InputFile
    @PathSensitive(PathSensitivity.NONE)
    public abstract RegularFileProperty getTarball();

    @Input
    public abstract Property<String> getVersion();

    @OutputFile
    public abstract RegularFileProperty getFormula();

    @TaskAction
    void render() {
        String sha256Hex = FileDigest.sha256Hex(getTarball().get().getAsFile().toPath());
        try {
            String template = Files.readString(getTemplate().get().getAsFile().toPath());
            Path formula = getFormula().get().getAsFile().toPath();
            Files.writeString(formula, FormulaTemplate.render(template, getVersion().get(), sha256Hex));
        } catch (IOException error) {
            throw new UncheckedIOException(error);
        }
    }
}
