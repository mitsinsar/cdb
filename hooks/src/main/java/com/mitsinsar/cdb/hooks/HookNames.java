package com.mitsinsar.cdb.hooks;

import java.util.Objects;
import java.util.regex.Pattern;

final class HookNames {
    static final Pattern NAME_PATTERN = Pattern.compile("[A-Za-z0-9._/-]+");
    static final int MAX_NAME_LENGTH = 100;

    private HookNames() {
    }

    static void requireValid(String name) {
        Objects.requireNonNull(name, "name");
        if (name.isEmpty()) {
            throw new IllegalArgumentException("Hook name \"\" is empty.");
        }
        if (name.length() > MAX_NAME_LENGTH) {
            throw new IllegalArgumentException("Hook name \"" + name + "\" is longer than " + MAX_NAME_LENGTH + " characters.");
        }
        if (!NAME_PATTERN.matcher(name).matches()) {
            throw new IllegalArgumentException(
                    "Hook name \"" + name + "\" has a character outside A-Z, a-z, 0-9, \".\", \"_\", \"/\" and \"-\".");
        }
    }
}
