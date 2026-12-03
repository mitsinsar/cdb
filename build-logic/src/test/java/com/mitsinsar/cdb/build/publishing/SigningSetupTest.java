package com.mitsinsar.cdb.build.publishing;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SigningSetupTest {
    @Test
    @DisplayName("signs when the build bundles the release")
    void signsWhenTheBuildBundlesTheRelease() {
        Set<String> taskGraph = Set.of(":stageMaven", ":centralBundle");

        boolean isSigning = SigningSetup.isReleaseBundling(taskGraph::contains);

        assertTrue(isSigning);
    }

    @Test
    @DisplayName("does not sign when the build only stages")
    void doesNotSignWhenTheBuildOnlyStages() {
        Set<String> taskGraph = Set.of(":stageMaven", ":integration-tests:test", ":stageRelease");

        boolean isSigning = SigningSetup.isReleaseBundling(taskGraph::contains);

        assertFalse(isSigning);
    }
}
