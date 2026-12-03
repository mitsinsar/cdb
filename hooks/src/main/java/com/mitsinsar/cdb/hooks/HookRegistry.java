package com.mitsinsar.cdb.hooks;

import java.net.URI;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;

final class HookRegistry {
    static final HookRegistry INSTANCE = new HookRegistry();

    private final Object lock = new Object();
    private final Map<String, Entry<Supplier<?>>> states = new LinkedHashMap<>();
    private final Map<String, Entry<Consumer<Map<String, String>>>> routes = new LinkedHashMap<>();
    private Entry<Consumer<URI>> linkHandler;

    private HookRegistry() {
    }

    Registration putState(String name, Supplier<?> reader) {
        return put(states, name, reader);
    }

    Registration putRoute(String name, Consumer<Map<String, String>> handler) {
        return put(routes, name, handler);
    }

    Registration putLinkHandler(Consumer<URI> handler) {
        Entry<Consumer<URI>> entry = new Entry<>(handler);
        synchronized (lock) {
            linkHandler = entry;
        }
        return () -> removeLinkHandler(entry);
    }

    Map<String, Supplier<?>> statesCopy() {
        return copyOf(states);
    }

    Map<String, Consumer<Map<String, String>>> routesCopy() {
        return copyOf(routes);
    }

    Consumer<URI> linkHandler() {
        synchronized (lock) {
            return linkHandler == null ? null : linkHandler.value;
        }
    }

    private <V> Registration put(Map<String, Entry<V>> entries, String name, V value) {
        Entry<V> entry = new Entry<>(value);
        synchronized (lock) {
            entries.put(name, entry);
        }
        return () -> remove(entries, name, entry);
    }

    private <V> void remove(Map<String, Entry<V>> entries, String name, Entry<V> entry) {
        synchronized (lock) {
            entries.remove(name, entry);
        }
    }

    private void removeLinkHandler(Entry<Consumer<URI>> entry) {
        synchronized (lock) {
            if (linkHandler == entry) {
                linkHandler = null;
            }
        }
    }

    private <V> Map<String, V> copyOf(Map<String, Entry<V>> entries) {
        Map<String, V> copy = new LinkedHashMap<>();
        synchronized (lock) {
            entries.forEach((name, entry) -> copy.put(name, entry.value));
        }
        return Collections.unmodifiableMap(copy);
    }

    // One per registration, compared by identity: the same reader or handler registered twice must still tell the
    // two registrations apart, so closing the first does not remove the second.
    private static final class Entry<V> {
        private final V value;

        private Entry(V value) {
            this.value = value;
        }
    }
}
