package com.mitsinsar.cdb.build.release;

import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.gradle.api.DefaultTask;
import org.gradle.api.GradleException;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.provider.ListProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.InputDirectory;
import org.gradle.api.tasks.OutputFile;
import org.gradle.api.tasks.PathSensitive;
import org.gradle.api.tasks.PathSensitivity;
import org.gradle.api.tasks.TaskAction;
import org.gradle.work.DisableCachingByDefault;

/**
 * Checks the staged repository and zips it for the Central Portal. Fails, listing every problem, for a
 * SNAPSHOT version, an unsigned file, or a component without its POM, jar, sources or javadoc jar.
 */
@DisableCachingByDefault(because = "The bundle is uploaded by hand and must be built fresh")
public abstract class CentralBundleTask extends DefaultTask {
    @InputDirectory
    @PathSensitive(PathSensitivity.RELATIVE)
    public abstract DirectoryProperty getStaging();

    @Input
    public abstract Property<String> getVersion();

    @Input
    public abstract ListProperty<String> getExcludedDirectories();

    @OutputFile
    public abstract RegularFileProperty getBundle();

    @TaskAction
    void writeBundle() {
        Path staging = getStaging().get().getAsFile().toPath();
        BundleCheck.Listing listing =
                new BundleCheck.Listing(getVersion().get(), stagedPaths(staging), getExcludedDirectories().get());
        BundleCheck.Verdict verdict = BundleCheck.check(listing);
        if (verdict instanceof BundleCheck.Verdict.Refused refused) {
            throw new GradleException(ReleaseText.bundleRefused(describe(refused.problems())));
        }
        zip(staging, ((BundleCheck.Verdict.Accepted) verdict).bundledPaths());
    }

    private static List<String> stagedPaths(Path staging) {
        try (Stream<Path> files = Files.walk(staging)) {
            return files.filter(Files::isRegularFile)
                    .map(file -> staging.relativize(file).toString().replace('\\', '/'))
                    .sorted()
                    .collect(Collectors.toList());
        } catch (IOException error) {
            throw new UncheckedIOException(error);
        }
    }

    private static String describe(List<BundleProblem> problems) {
        return problems.stream().map(BundleProblem::describe).collect(Collectors.joining("\n"));
    }

    private void zip(Path staging, List<String> bundledPaths) {
        Path bundle = getBundle().get().getAsFile().toPath();
        try (OutputStream output = Files.newOutputStream(bundle); ZipOutputStream zip = new ZipOutputStream(output)) {
            for (String path : bundledPaths) {
                zip.putNextEntry(new ZipEntry(path));
                Files.copy(staging.resolve(path), zip);
                zip.closeEntry();
            }
        } catch (IOException error) {
            throw new UncheckedIOException(error);
        }
    }
}
