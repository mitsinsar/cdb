package com.mitsinsar.cdb.build.publishing;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PomFactsTest {
    @Test
    @DisplayName("names the apache license with its url")
    void namesTheApacheLicenseWithItsUrl() {
        assertEquals("Apache-2.0", PomFacts.LICENSE_NAME);
        assertEquals("https://www.apache.org/licenses/LICENSE-2.0.txt", PomFacts.LICENSE_URL);
    }

    @Test
    @DisplayName("points the scm at the repository")
    void pointsTheScmAtTheRepository() {
        assertEquals("https://github.com/mitsinsar/cdb", PomFacts.PROJECT_URL);
        assertEquals("scm:git:https://github.com/mitsinsar/cdb.git", PomFacts.SCM_CONNECTION);
    }
}
