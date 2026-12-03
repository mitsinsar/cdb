package com.mitsinsar.cdb.hooks;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class AgentBridgeTest {
    private final List<Registration> registrations = new ArrayList<>();

    @AfterEach
    void closeRegistrations() {
        registrations.forEach(Registration::close);
    }

    private void registerState(String name) {
        registrations.add(CdbHooks.state(name, () -> name));
    }

    @Test
    @DisplayName("answers a copy that later registrations do not change")
    void answersACopyThatLaterRegistrationsDoNotChange() {
        Map<String, Supplier<?>> states = AgentBridge.states();

        registerState("bridge.later");

        assertFalse(states.containsKey("bridge.later"));
    }

    @Test
    @DisplayName("answers states in registration order")
    void answersStatesInRegistrationOrder() {
        registerState("bridge.first");
        registerState("bridge.second");

        List<String> names = AgentBridge.states().keySet().stream()
                .filter(name -> name.startsWith("bridge."))
                .collect(Collectors.toList());

        assertEquals(List.of("bridge.first", "bridge.second"), names);
    }

    @Test
    @DisplayName("answers no link handler when none is registered")
    void answersNoLinkHandlerWhenNoneIsRegistered() {
        assertNull(AgentBridge.links());
    }

    @Test
    @DisplayName("answers an unmodifiable map")
    void answersAnUnmodifiableMap() {
        assertThrows(UnsupportedOperationException.class, () -> AgentBridge.routes().put("bridge.route", parameters -> { }));
    }
}
