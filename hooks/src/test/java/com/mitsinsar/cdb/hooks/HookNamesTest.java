package com.mitsinsar.cdb.hooks;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class HookNamesTest {
    @Test
    @DisplayName("accepts a name of every allowed character")
    void acceptsANameOfEveryAllowedCharacter() {
        assertDoesNotThrow(() -> HookNames.requireValid("Az09._/-"));
    }

    @Test
    @DisplayName("accepts a name of 100 characters")
    void acceptsANameOf100Characters() {
        assertDoesNotThrow(() -> HookNames.requireValid("a".repeat(HookNames.MAX_NAME_LENGTH)));
    }

    @Test
    @DisplayName("refuses an empty name")
    void refusesAnEmptyName() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> HookNames.requireValid(""));

        assertEquals("Hook name \"\" is empty.", error.getMessage());
    }

    @Test
    @DisplayName("refuses a name longer than 100 characters")
    void refusesANameLongerThan100Characters() {
        String name = "a".repeat(101);

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> HookNames.requireValid(name));

        assertEquals("Hook name \"" + name + "\" is longer than 100 characters.", error.getMessage());
    }

    @Test
    @DisplayName("refuses a null name")
    void refusesANullName() {
        NullPointerException error = assertThrows(NullPointerException.class, () -> HookNames.requireValid(null));

        assertEquals("name", error.getMessage());
    }
}
