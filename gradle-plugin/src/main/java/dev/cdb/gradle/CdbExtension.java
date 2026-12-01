package dev.cdb.gradle;

import org.gradle.api.provider.Property;

public abstract class CdbExtension {
    /** When false, run gets no agent. Defaults to the Gradle property cdb.enabled, else true. */
    public abstract Property<Boolean> getEnabled();

    /** The name the app shows in cdb devices; when unset the agent names it from its main class. */
    public abstract Property<String> getAppName();
}
