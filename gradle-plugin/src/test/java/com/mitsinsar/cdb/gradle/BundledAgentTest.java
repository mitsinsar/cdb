package com.mitsinsar.cdb.gradle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.io.IOException;
import java.io.InputStream;
import java.util.Collections;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.jar.JarInputStream;
import java.util.jar.Manifest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class BundledAgentTest {
    private static final String AGENT_ENTRY = "com/mitsinsar/cdb/gradle/cdb-agent.jar";
    private static final String AGENT_CLASS = "com.mitsinsar.cdb.agent.CdbAgent";

    private final String pluginJarPath = System.getProperty("cdb.pluginJar");

    @Test
    @DisplayName("bundles the agent jar of the same version")
    void bundlesTheAgentJarOfTheSameVersion() throws IOException {
        try (JarFile pluginJar = new JarFile(pluginJarPath)) {
            Manifest manifest = readAgentManifest(pluginJar);

            assertEquals(
                    System.getProperty("cdb.version"),
                    manifest.getMainAttributes().getValue("Implementation-Version"));
            assertEquals(AGENT_CLASS, manifest.getMainAttributes().getValue("Agent-Class"));
        }
    }

    @Test
    @DisplayName("ships no protocol or kotlin classes")
    void shipsNoProtocolOrKotlinClasses() throws IOException {
        try (JarFile pluginJar = new JarFile(pluginJarPath)) {
            boolean hasForeignClass = Collections.list(pluginJar.entries()).stream()
                    .map(JarEntry::getName)
                    .anyMatch(name -> name.startsWith("com/mitsinsar/cdb/protocol/") || name.startsWith("kotlin/"));

            assertFalse(hasForeignClass);
        }
    }

    private Manifest readAgentManifest(JarFile pluginJar) throws IOException {
        try (InputStream entry = pluginJar.getInputStream(pluginJar.getJarEntry(AGENT_ENTRY))) {
            assertNotNull(entry);
            try (JarInputStream agentJar = new JarInputStream(entry)) {
                return agentJar.getManifest();
            }
        }
    }
}
