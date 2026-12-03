package dev.cdb.agent.hooks

import dev.cdb.agent.server.ClientLink
import dev.cdb.agent.wait.ComposeLoaderSearch
import java.awt.EventQueue
import java.net.URLClassLoader
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit

internal const val TEST_WAIT_MS = 5_000L

internal val connectedClient = ClientLink { false }

internal fun lookupInTestLoader(): AppHooksLookup =
    AppHooksLookup(AppHooksLookup::class.java.classLoader) { ComposeLoaderSearch.NotSeen }

internal fun lookupWithoutHooks(composeSearch: ComposeLoaderSearch): AppHooksLookup =
    AppHooksLookup(URLClassLoader(emptyArray(), null)) { composeSearch }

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
