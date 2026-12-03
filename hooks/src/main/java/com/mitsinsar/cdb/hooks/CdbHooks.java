package com.mitsinsar.cdb.hooks;

import java.net.URI;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Lets an app expose named state, routes and a deep-link handler to cdb.
 *
 * <p>Registering and closing are safe from any thread. Without a cdb agent in the app nothing ever calls
 * what is registered. With one, the agent calls readers and handlers on the app's UI thread, one at a time,
 * when a {@code cdb state} or {@code cdb open} command asks.
 *
 * <p>A name has 1 to 100 characters from {@code A-Z}, {@code a-z}, {@code 0-9}, {@code .}, {@code _},
 * {@code /} and {@code -}. Registering a name again replaces the earlier entry; states and routes are
 * listed in the order their names were first registered.
 */
public final class CdbHooks {
    private CdbHooks() {
    }

    /**
     * Registers a reader whose value {@code cdb state} shows under {@code name}.
     *
     * @param name the state's name
     * @param reader called on the app's UI thread; its value is sent as JSON
     * @return the registration that removes the reader when closed
     * @throws IllegalArgumentException if {@code name} is empty, longer than 100 characters or has another character
     * @throws NullPointerException if {@code name} or {@code reader} is null
     */
    public static Registration state(String name, Supplier<?> reader) {
        HookNames.requireValid(name);
        Objects.requireNonNull(reader, "reader");
        return HookRegistry.INSTANCE.putState(name, reader);
    }

    /**
     * Registers a handler that {@code cdb open name} calls with the parameters given after the name.
     *
     * @param name the route's name
     * @param handler called on the app's UI thread with an unmodifiable map of the parameters, in order
     * @return the registration that removes the handler when closed
     * @throws IllegalArgumentException if {@code name} is empty, longer than 100 characters or has another character
     * @throws NullPointerException if {@code name} or {@code handler} is null
     */
    public static Registration route(String name, Consumer<Map<String, String>> handler) {
        HookNames.requireValid(name);
        Objects.requireNonNull(handler, "handler");
        return HookRegistry.INSTANCE.putRoute(name, handler);
    }

    /**
     * Registers the one handler that {@code cdb open} calls with a deep link. Registering another replaces it.
     *
     * @param handler called on the app's UI thread with the link
     * @return the registration that removes the handler when closed
     * @throws NullPointerException if {@code handler} is null
     */
    public static Registration links(Consumer<URI> handler) {
        Objects.requireNonNull(handler, "handler");
        return HookRegistry.INSTANCE.putLinkHandler(handler);
    }
}
