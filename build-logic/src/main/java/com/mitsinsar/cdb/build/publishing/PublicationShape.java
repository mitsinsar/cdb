package com.mitsinsar.cdb.build.publishing;

import java.util.function.Predicate;

enum PublicationShape {
    LIBRARY,
    SHADED,
    GRADLE_PLUGIN;

    static final String SHADOW_PLUGIN_ID = "com.gradleup.shadow";
    static final String PLUGIN_PUBLISH_PLUGIN_ID = "com.gradle.plugin-publish";

    static PublicationShape forProject(Predicate<String> hasPlugin) {
        if (hasPlugin.test(PLUGIN_PUBLISH_PLUGIN_ID)) {
            return GRADLE_PLUGIN;
        }
        if (hasPlugin.test(SHADOW_PLUGIN_ID)) {
            return SHADED;
        }
        return LIBRARY;
    }
}
