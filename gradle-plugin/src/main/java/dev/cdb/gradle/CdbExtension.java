package dev.cdb.gradle;

import org.gradle.api.provider.Property;
import org.gradle.api.provider.SetProperty;

public abstract class CdbExtension {
    /** When false, no listed task gets the agent. Defaults to the Gradle property cdb.enabled, else true. */
    public abstract Property<Boolean> getEnabled();

    /** The name the app shows in cdb devices; when unset the agent names it from its main class. */
    public abstract Property<String> getAppName();

    /**
     * The JavaExec tasks that get the agent. Defaults to {@code ["run"]}.
     *
     * <p>Checked once every project is evaluated; the build fails when a listed name is a release or packaging
     * task ({@code runRelease}, {@code runDistributable}, {@code runReleaseDistributable},
     * {@code createDistributable}, {@code createReleaseDistributable}, or any name starting with {@code package}),
     * when the project has no task by that name, or when the task is not a {@code JavaExec}.
     *
     * <p>Set it before any listed task is created: the value is fixed the first time a task is matched against it,
     * and setting it after that fails the build.
     */
    public abstract SetProperty<String> getTaskNames();
}
