package com.mitsinsar.cdb.agent.hooks

import com.mitsinsar.cdb.agent.wait.ComposeLoaderSearch
import com.mitsinsar.cdb.hooks.AgentBridge
import com.mitsinsar.cdb.hooks.CdbHooks
import com.mitsinsar.cdb.hooks.Registration
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.fail
import java.io.File
import java.net.URI
import java.net.URL
import java.net.URLClassLoader
import java.util.function.Consumer
import java.util.function.Supplier

private const val UI_THREAD_TIMEOUT = "The app's UI thread did not answer within 5000 ms"
private const val REGISTRY_CLASS = "com.mitsinsar.cdb.hooks.HookRegistry"
private const val MISSING_CLASS = "com/mitsinsar/cdb/hooks/HookRegistry"

private class LoaderHiding(
    urls: Array<URL>,
    private val hiddenClasses: Set<String>,
) : URLClassLoader(urls, getPlatformClassLoader()) {
    override fun loadClass(
        name: String,
        resolve: Boolean,
    ): Class<*> {
        if (name in hiddenClasses) throw ClassNotFoundException(name)
        return super.loadClass(name, resolve)
    }
}

class AppHooksLookupTest {
    private val registrations = mutableListOf<AutoCloseable>()
    private val testLoader: ClassLoader = javaClass.classLoader
    private val loaderWithoutHooks = ClassLoader.getPlatformClassLoader()

    @AfterEach
    fun closeRegistrations() {
        registrations.forEach(AutoCloseable::close)
    }

    private fun register(registration: Registration) {
        registrations.add(registration)
    }

    private fun childLoaderWithHooks(): URLClassLoader = childLoaderWithHooksHiding(emptySet())

    private fun childLoaderWithHooksHiding(hiddenClasses: Set<String>): URLClassLoader {
        val loader = LoaderHiding(arrayOf(File(System.getProperty("cdb.hooksJar")).toURI().toURL()), hiddenClasses)
        registrations.add(loader)
        return loader
    }

    private fun registerStateIn(
        loader: ClassLoader,
        name: String,
    ) {
        val cdbHooks = loader.loadClass(CdbHooks::class.java.name)
        val state = cdbHooks.getMethod("state", String::class.java, Supplier::class.java)
        registrations.add(state.invoke(null, name, Supplier { 1 }) as AutoCloseable)
    }

    private fun stateNamesOf(search: HookSearch): List<String> =
        (search as HookSearch.Found).hooks.states.map { reader -> reader.name }

    @Test
    fun `finds registrations made through cdb-hooks`() {
        register(CdbHooks.state("lookup.x") { 1 })

        val search = AppHooksLookup(testLoader) { fail("the compose windows were asked") }.find()

        assertTrue("lookup.x" in stateNamesOf(search))
    }

    @Test
    fun `answers absent when no loader has cdb-hooks`() {
        val search = AppHooksLookup(loaderWithoutHooks) { ComposeLoaderSearch.NotSeen }.find()

        assertEquals(HookSearch.Absent, search)
    }

    @Test
    fun `finds cdb-hooks in a child loader`() {
        val childLoader = childLoaderWithHooks()
        registerStateIn(childLoader, "lookup.child")

        val search = AppHooksLookup(loaderWithoutHooks) { ComposeLoaderSearch.Found(childLoader) }.find()

        assertEquals(listOf("lookup.child"), stateNamesOf(search))
    }

    @Test
    fun `prefers the loader that has registrations`() {
        register(CdbHooks.state("lookup.preferred") { 1 })

        val search = AppHooksLookup(childLoaderWithHooks()) { ComposeLoaderSearch.Found(testLoader) }.find()

        assertTrue("lookup.preferred" in stateNamesOf(search))
    }

    @Test
    fun `answers the first loader holding cdb-hooks when none has registrations`() {
        val search = AppHooksLookup(childLoaderWithHooks()) { ComposeLoaderSearch.Found(childLoaderWithHooks()) }.find()

        assertEquals(HookSearch.Found(AppHooks(emptyList(), emptyList(), LinkHandler.None)), search)
    }

    @Test
    fun `does not search the compose windows when the system loader has registrations`() {
        register(CdbHooks.route("lookup.route") { })

        val search = AppHooksLookup(testLoader) { fail("the compose windows were asked") }.find()

        assertTrue((search as HookSearch.Found).hooks.routes.any { route -> route.name == "lookup.route" })
    }

    @Test
    fun `answers a ui thread timeout when the compose search timed out`() {
        val search =
            AppHooksLookup(loaderWithoutHooks) { ComposeLoaderSearch.UiThreadTimedOut(UI_THREAD_TIMEOUT) }.find()

        assertEquals(HookSearch.UiThreadTimedOut(UI_THREAD_TIMEOUT), search)
    }

    @Test
    fun `answers unreadable naming the error when the bridge cannot be loaded`() {
        val loader = LoaderFailingWith(NoClassDefFoundError(MISSING_CLASS))

        val search = AppHooksLookup(loader) { ComposeLoaderSearch.NotSeen }.find()

        val reason = "AgentBridge could not be loaded: java.lang.NoClassDefFoundError: $MISSING_CLASS"
        assertEquals(HookSearch.Unreadable(reason), search)
    }

    @Test
    fun `answers unreadable naming the cause when the bridge throws`() {
        val loader = childLoaderWithHooksHiding(setOf(REGISTRY_CLASS))

        val search = AppHooksLookup(loader) { ComposeLoaderSearch.NotSeen }.find()

        val reason = "AgentBridge could not be called: java.lang.NoClassDefFoundError: $MISSING_CLASS"
        assertEquals(HookSearch.Unreadable(reason), search)
    }

    @Test
    fun `answers unreadable when the bridge answers something else`() {
        val search = hookSearchOf(BridgeAnswers(mapOf("counter" to "not a reader"), emptyMap<String, Any>(), null))

        assertEquals(HookSearch.Unreadable("AgentBridge.states() holds a value that is not a Supplier"), search)
    }

    @Test
    fun `answers unreadable when the bridge answers no map`() {
        val search = hookSearchOf(BridgeAnswers(emptyMap<String, Any>(), "routes", null))

        assertEquals(HookSearch.Unreadable("AgentBridge.routes() did not answer a map"), search)
    }

    @Test
    fun `passes the link to the registered link handler`() {
        val opened = mutableListOf<URI>()
        val answers = BridgeAnswers(emptyMap<String, Any>(), emptyMap<String, Any>(), Consumer(opened::add))
        val search = hookSearchOf(answers)

        ((search as HookSearch.Found).hooks.linkHandler as LinkHandler.Registered).handler.accept(URI("cdbsample://x"))

        assertEquals(listOf(URI("cdbsample://x")), opened)
    }

    @Test
    fun `matches the agent's bridge names to the real methods`() {
        val bridge = AgentBridge::class.java

        assertEquals(HookBridgeNames.BRIDGE_CLASS, bridge.name)
        assertEquals(Map::class.java, bridge.getMethod(HookBridgeNames.STATES_METHOD).returnType)
        assertEquals(Map::class.java, bridge.getMethod(HookBridgeNames.ROUTES_METHOD).returnType)
        assertEquals(Consumer::class.java, bridge.getMethod(HookBridgeNames.LINKS_METHOD).returnType)
    }
}
