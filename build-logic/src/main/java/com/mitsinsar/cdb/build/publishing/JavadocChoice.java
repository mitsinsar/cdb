package com.mitsinsar.cdb.build.publishing;

import java.util.function.Predicate;

enum JavadocChoice {
    JAVADOC,
    PLACEHOLDER;

    static final String KOTLIN_PLUGIN_ID = "org.jetbrains.kotlin.jvm";

    static JavadocChoice forProject(Predicate<String> hasPlugin) {
        if (hasPlugin.test(KOTLIN_PLUGIN_ID)) {
            return PLACEHOLDER;
        }
        return JAVADOC;
    }
}
