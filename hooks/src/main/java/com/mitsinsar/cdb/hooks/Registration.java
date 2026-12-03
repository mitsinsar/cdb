package com.mitsinsar.cdb.hooks;

/**
 * A state, route or link handler registered with {@link CdbHooks}, removed again by {@link #close()}.
 */
public interface Registration extends AutoCloseable {
    /**
     * Removes what was registered, unless a later registration under the same name has replaced it.
     * Closing again does nothing. Never throws.
     */
    @Override
    void close();
}
