package com.mitsinsar.cdb.build.release;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class FormulaTemplateTest {
    @Test
    @DisplayName("fills the version and checksum into the formula")
    void fillsTheVersionAndChecksumIntoTheFormula() {
        String template = "url \"v@VERSION@/cdb-@VERSION@.tar.gz\"\nsha256 \"@SHA256@\"\n";

        String formula = FormulaTemplate.render(template, "1.2.3", "abc123");

        assertEquals("url \"v1.2.3/cdb-1.2.3.tar.gz\"\nsha256 \"abc123\"\n", formula);
    }

    @Test
    @DisplayName("refuses a template without both placeholders")
    void refusesATemplateWithoutBothPlaceholders() {
        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class, () -> FormulaTemplate.render("url \"@VERSION@\"\n", "1.2.3", "abc123"));

        assertEquals(ReleaseText.templateMissing("@SHA256@"), error.getMessage());
    }
}
