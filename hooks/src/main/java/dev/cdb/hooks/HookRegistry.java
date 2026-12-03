package dev.cdb.hooks;

import java.net.URI;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;

final class HookRegistry {
    static final HookRegistry INSTANCE = new HookRegistry();

    private final Object lock = new Object();
    private final Map<String, Supplier<?>> states = new LinkedHashMap<>();
    private final Map<String, Consumer<Map<String, String>>> routes = new LinkedHashMap<>();
    private Consumer<URI> linkHandler;

    private HookRegistry() {
    }

    Registration putState(String name, Supplier<?> reader) {
        return put(states, name, reader);
    }

    Registration putRoute(String name, Consumer<Map<String, String>> handler) {
        return put(routes, name, handler);
    }

    Registration putLinkHandler(Consumer<URI> handler) {
        synchronized (lock) {
            linkHandler = handler;
        }
        return () -> removeLinkHandler(handler);
    }

    Map<String, Supplier<?>> statesCopy() {
        return copyOf(states);
    }

    Map<String, Consumer<Map<String, String>>> routesCopy() {
        return copyOf(routes);
    }

    Consumer<URI> linkHandler() {
        synchronized (lock) {
            return linkHandler;
        }
    }

    private <V> Registration put(Map<String, V> entries, String name, V value) {
        synchronized (lock) {
            entries.put(name, value);
        }
        return () -> remove(entries, name, value);
    }

    private <V> void remove(Map<String, V> entries, String name, V value) {
        synchronized (lock) {
            entries.remove(name, value);
        }
    }

    private void removeLinkHandler(Consumer<URI> handler) {
        synchronized (lock) {
            if (linkHandler == handler) {
                linkHandler = null;
            }
        }
    }

    private <V> Map<String, V> copyOf(Map<String, V> entries) {
        synchronized (lock) {
            return Collections.unmodifiableMap(new LinkedHashMap<>(entries));
        }
    }
}
