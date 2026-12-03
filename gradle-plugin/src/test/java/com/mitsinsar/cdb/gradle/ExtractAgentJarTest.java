package com.mitsinsar.cdb.gradle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ExtractAgentJarTest {
    @Test
    @DisplayName("names the published plugin id when the bundled agent is missing")
    void namesThePublishedPluginIdWhenTheBundledAgentIsMissing() {
        String message = ExtractAgentJar.missingAgentMessage();

        String expected = "The plugin jar has no cdb-agent.jar resource. Reinstall the com.mitsinsar.cdb plugin, "
                + "or rebuild it if it comes from source.";
        assertEquals(expected, message);
    }

    @Test
    @DisplayName("names the plugin id the build registers")
    void namesThePluginIdTheBuildRegisters() {
        String descriptor = "/META-INF/gradle-plugins/" + CdbPlugin.PLUGIN_ID + ".properties";

        assertNotNull(CdbPlugin.class.getResource(descriptor), "No plugin descriptor " + descriptor);
    }
}
