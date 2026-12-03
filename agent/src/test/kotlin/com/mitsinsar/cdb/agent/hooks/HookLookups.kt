package com.mitsinsar.cdb.agent.hooks

import com.mitsinsar.cdb.agent.server.ClientLink
import com.mitsinsar.cdb.agent.wait.ComposeLoaderSearch
import java.awt.EventQueue
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit

internal const val TEST_WAIT_MS = 5_000L

internal val connectedClient = ClientLink { false }

internal fun lookupInTestLoader(): AppHooksLookup =
    AppHooksLookup(AppHooksLookup::class.java.classLoader) { ComposeLoaderSearch.NotSeen }

internal fun lookupWithoutHooks(composeSearch: ComposeLoaderSearch): AppHooksLookup =
    AppHooksLookup(ClassLoader.getPlatformClassLoader()) { composeSearch }

internal fun awaitEdtIdle() {
    val idle = CompletableFuture<Unit>()
    EventQueue.invokeLater { idle.complete(Unit) }
    idle.get(TEST_WAIT_MS, TimeUnit.MILLISECONDS)
}

internal class LoaderFailingWith(
    private val error: LinkageError,
) : ClassLoader(null) {
    override fun loadClass(
        name: String,
        resolve: Boolean,
    ): Class<*> = throw error
}
