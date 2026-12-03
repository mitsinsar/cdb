package com.mitsinsar.cdb.hooks;

import java.net.URI;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Read by the cdb agent through reflection; not for apps. Its methods are a contract: they are only ever added to.
 */
public final class AgentBridge {
    private AgentBridge() {
    }

    /**
     * Answers the registered state readers.
     *
     * @return an unmodifiable copy, in the order the names were first registered
     */
    public static Map<String, Supplier<?>> states() {
        return HookRegistry.INSTANCE.statesCopy();
    }

    /**
     * Answers the registered route handlers.
     *
     * @return an unmodifiable copy, in the order the names were first registered
     */
    public static Map<String, Consumer<Map<String, String>>> routes() {
        return HookRegistry.INSTANCE.routesCopy();
    }

    /**
     * Answers the registered link handler.
     *
     * @return the handler, or null when none is registered
     */
    public static Consumer<URI> links() {
        return HookRegistry.INSTANCE.linkHandler();
    }
}
