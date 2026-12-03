package com.mitsinsar.cdb.build.release;

import java.util.List;

final class FormulaTemplate {
    static final String VERSION_PLACEHOLDER = "@VERSION@";
    static final String SHA256_PLACEHOLDER = "@SHA256@";

    private FormulaTemplate() {
    }

    /** Fills the template; throws IllegalArgumentException naming a placeholder the template lacks. */
    static String render(String template, String version, String sha256Hex) {
        for (String placeholder : List.of(VERSION_PLACEHOLDER, SHA256_PLACEHOLDER)) {
            if (!template.contains(placeholder)) {
                throw new IllegalArgumentException(ReleaseText.templateMissing(placeholder));
            }
        }
        return template.replace(VERSION_PLACEHOLDER, version).replace(SHA256_PLACEHOLDER, sha256Hex);
    }
}
