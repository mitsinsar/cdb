package com.mitsinsar.cdb.build.publishing;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class JavadocChoiceTest {
    @Test
    @DisplayName("builds javadoc for a java project")
    void buildsJavadocForAJavaProject() {
        Set<String> appliedPlugins = Set.of("java-library");

        JavadocChoice choice = JavadocChoice.forProject(appliedPlugins::contains);

        assertEquals(JavadocChoice.JAVADOC, choice);
    }

    @Test
    @DisplayName("uses the placeholder for a kotlin project")
    void usesThePlaceholderForAKotlinProject() {
        Set<String> appliedPlugins = Set.of("java-library", "org.jetbrains.kotlin.jvm");

        JavadocChoice choice = JavadocChoice.forProject(appliedPlugins::contains);

        assertEquals(JavadocChoice.PLACEHOLDER, choice);
    }
}
