package com.mitsinsar.cdb.agent.hooks

import com.mitsinsar.cdb.agent.throwableText
import com.mitsinsar.cdb.agent.wait.ComposeLoaderSearch
import java.lang.reflect.InvocationTargetException
import java.lang.reflect.Method
import java.util.function.Consumer
import java.util.function.Supplier

// Relies on cdb-hooks' AgentBridge contract: a public class com.mitsinsar.cdb.hooks.AgentBridge whose public static
// states(), routes() and links() answer only JDK types. The agent must not link cdb-hooks (it is the app's library,
// maybe in another class loader or version), so this file finds the class by name and calls it by reflection.
internal object HookBridgeNames {
    const val BRIDGE_CLASS = "com.mitsinsar.cdb.hooks.AgentBridge"
    const val STATES_METHOD = "states"
    const val ROUTES_METHOD = "routes"
    const val LINKS_METHOD = "links"
}

private val consumerAccept: Method = Consumer::class.java.getMethod("accept", Any::class.java)

internal class AppHooksLookup(
    private val systemLoader: ClassLoader,
    private val composeLoader: () -> ComposeLoaderSearch,
) {
    fun find(): HookSearch {
        val fromSystem = searchIn(systemLoader)
        if (fromSystem.hasRegistrations()) return fromSystem
        return when (val composeSearch = composeLoader()) {
            is ComposeLoaderSearch.Found -> preferred(listOf(fromSystem, searchIn(composeSearch.loader)))
            ComposeLoaderSearch.NotSeen -> fromSystem
            is ComposeLoaderSearch.UiThreadTimedOut -> HookSearch.UiThreadTimedOut(composeSearch.message)
        }
    }

    private fun preferred(searches: List<HookSearch>): HookSearch =
        searches.firstOrNull { search -> search.hasRegistrations() }
            ?: searches.firstOrNull { search -> search != HookSearch.Absent }
            ?: HookSearch.Absent

    private fun HookSearch.hasRegistrations(): Boolean = this is HookSearch.Found && hooks.hasRegistrations
}

private fun searchIn(loader: ClassLoader): HookSearch {
    val bridge =
        try {
            Class.forName(HookBridgeNames.BRIDGE_CLASS, true, loader)
        } catch (ignoredAbsent: ClassNotFoundException) {
            return HookSearch.Absent
        } catch (error: LinkageError) {
            return bridgeFailure("loaded", error)
        }
    return runCatching { answersOf(bridge) }.fold(
        onSuccess = ::hookSearchOf,
        onFailure = { error -> bridgeFailure("called", error) },
    )
}

private fun bridgeFailure(
    failedStep: String,
    error: Throwable,
): HookSearch = HookSearch.Unreadable("AgentBridge could not be $failedStep: ${throwableText(causeOf(error))}")

private fun causeOf(error: Throwable): Throwable =
    when (error) {
        is InvocationTargetException -> error.targetException
        is ExceptionInInitializerError -> error.exception ?: error
        else -> error
    }

private fun answersOf(bridge: Class<*>): BridgeAnswers =
    BridgeAnswers(
        states = bridge.getMethod(HookBridgeNames.STATES_METHOD).invoke(null),
        routes = bridge.getMethod(HookBridgeNames.ROUTES_METHOD).invoke(null),
        links = bridge.getMethod(HookBridgeNames.LINKS_METHOD).invoke(null),
    )

internal fun hookSearchOf(answers: BridgeAnswers): HookSearch {
    val problem = bridgeProblemOf(answers) ?: return HookSearch.Found(appHooksOf(answers))
    return HookSearch.Unreadable(problem)
}

private fun appHooksOf(answers: BridgeAnswers): AppHooks =
    AppHooks(
        states = (answers.states as Map<*, *>).map(::namedReaderOf),
        routes = (answers.routes as Map<*, *>).map(::namedHandlerOf),
        linkHandler = linkHandlerOf(answers.links),
    )

private fun namedReaderOf(entry: Map.Entry<*, *>): NamedReader =
    NamedReader(entry.key as String, entry.value as Supplier<*>)

private fun namedHandlerOf(entry: Map.Entry<*, *>): NamedHandler =
    NamedHandler(entry.key as String, consumerOf(entry.value))

private fun linkHandlerOf(answer: Any?): LinkHandler {
    if (answer == null) return LinkHandler.None
    return LinkHandler.Registered(consumerOf(answer))
}

// A Consumer<*> cannot be called from Kotlin without an unchecked cast, so it is called through its interface method.
private fun <T> consumerOf(handler: Any?): Consumer<T> =
    Consumer { value ->
        try {
            consumerAccept.invoke(handler, value)
        } catch (error: InvocationTargetException) {
            throw error.targetException
        }
    }
