package com.mitsinsar.cdb.build.publishing;

import org.gradle.api.provider.Property;

/** What a published module says about itself: its Maven artifact id, such as {@code cdb-client}. */
public abstract class CdbPublishingExtension {
    public abstract Property<String> getArtifactId();
}
