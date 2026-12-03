package com.mitsinsar.cdb.gradle;

import org.gradle.api.provider.Property;
import org.gradle.api.provider.SetProperty;

/** The {@code cdb { }} block: which tasks get the cdb agent, and how the app is named. */
public abstract class CdbExtension {
    /** Created by the plugin through Gradle's extension container. */
    public CdbExtension() {
    }

    /**
     * When false, no listed task gets the agent. Defaults to the Gradle property cdb.enabled, else true.
     *
     * @return whether the agent is added
     */
    public abstract Property<Boolean> getEnabled();

    /**
     * The name the app shows in cdb devices; when unset the agent names it from its main class.
     *
     * @return the app's name
     */
    public abstract Property<String> getAppName();

    /**
     * The JavaExec tasks that get the agent. Defaults to the comma-separated Gradle property cdb.taskNames, else {@code ["run"]}.
     *
     * <p>Checked once every project is evaluated; the build fails when a listed name is a release or packaging
     * task ({@code runRelease}, {@code runDistributable}, {@code runReleaseDistributable},
     * {@code createDistributable}, {@code createReleaseDistributable}, or any name starting with {@code package}),
     * when the project has no task by that name, or when the task is not a {@code JavaExec}.
     *
     * <p>Set it before any listed task is created: the value is fixed the first time a task is matched against it,
     * and setting it after that fails the build.
     *
     * @return the names of the tasks that get the agent
     */
    public abstract SetProperty<String> getTaskNames();
}
