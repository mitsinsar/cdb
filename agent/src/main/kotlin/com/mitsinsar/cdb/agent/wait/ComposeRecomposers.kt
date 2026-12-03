package com.mitsinsar.cdb.agent.wait

import java.lang.reflect.Method

private const val RECOMPOSER_CLASS = "androidx.compose.runtime.Recomposer"
private const val RECOMPOSER_INFO_CLASS = "androidx.compose.runtime.RecomposerInfo"
private const val KOTLIN_COMPANION_FIELD = "Companion"
private const val RUNNING_RECOMPOSERS_METHOD = "getRunningRecomposers"
private const val STATE_FLOW_VALUE_METHOD = "getValue"
private const val STATE_METHOD = "getState"
private const val CHANGE_COUNT_METHOD = "getChangeCount"
private val busyStateNames = setOf("PendingWork", "InactivePendingWork")

// Compose runtime API meant for tooling: the running recomposers come from
// Recomposer.Companion.getRunningRecomposers(), a StateFlow of RecomposerInfo, read with StateFlow.getValue(),
// RecomposerInfo.getState() (a StateFlow of Recomposer.State, read the same way) and getChangeCount(). Their signatures
// name kotlinx.coroutines types, so they are reached by reflection by name, which also keeps the agent's relocated
// Kotlin types out of every call. StateFlow is found as the flow getter's return type, because the agent jar's
// relocation of "kotlin" also rewrites "kotlinx." string literals.
// Never call RecomposerInfo.getHasPendingWork(): it takes the recomposer's lock and then its frame clock's, while the
// thread that drives that recomposer holds the frame clock's lock while it waits for the recomposer's, so calling it
// from any other thread can deadlock the app. Not even the UI thread is safe: some recomposers run on background
// threads. These reads take no lock at all; checked with javap on Compose Desktop 1.5.12 (runtime 1.5.12) and 1.12.2
// (androidx runtime 1.12.1): getRunningRecomposers() and getState() return a MutableStateFlow field, getValue() on it
// is an atomic read, and getChangeCount() reads a plain field. The state is derived under the recomposer's lock
// whenever work is added or done, from nearly the same checks as getHasPendingWork(); PendingWork and
// InactivePendingWork mean busy. A count or state read racily is at most one walk, skip or idle poll stale. Any
// exception or LinkageError means "unreadable", never an error in the wait. Classes are looked up without
// initialising them, through the class loader of a Compose window or panel the app shows, so an app that loads
// Compose in a child class loader is read from its own copy.
internal class ComposeRecomposers(
    private val findComposeClassLoader: () -> ComposeLoaderSearch,
) : RecomposerState {
    @Volatile
    private var lookup: RecomposerLookup = RecomposerLookup.NoComposeSeen

    override fun read(): RecomposerRead {
        val current = lookup
        if (current != RecomposerLookup.NoComposeSeen) return readWith(current)
        return when (val search = findComposeClassLoader()) {
            is ComposeLoaderSearch.Found -> readWith(resolveLookup(search.loader))
            ComposeLoaderSearch.NotSeen -> RecomposerRead.NoComposeYet
            is ComposeLoaderSearch.UiThreadTimedOut -> RecomposerRead.UiThreadTimedOut(search.message)
        }
    }

    private fun readWith(current: RecomposerLookup): RecomposerRead =
        when (current) {
            RecomposerLookup.NoComposeSeen -> RecomposerRead.NoComposeYet
            RecomposerLookup.Unavailable -> RecomposerRead.Unavailable
            is RecomposerLookup.Resolved -> readOrUnavailable(current.members)
        }

    private fun readOrUnavailable(members: RecomposerMembers): RecomposerRead {
        val reading = nullOnFailure { readAll(members) } ?: return RecomposerRead.Unavailable
        return RecomposerRead.Read(reading)
    }

    private fun resolveLookup(loader: ClassLoader): RecomposerLookup {
        val members = nullOnFailure { lookUpMembers(loader) }
        val resolved = if (members == null) RecomposerLookup.Unavailable else RecomposerLookup.Resolved(members)
        lookup = resolved
        return resolved
    }

    private fun readAll(members: RecomposerMembers): RecomposerReading {
        val running = members.running
        val infos = running.readValue.invoke(running.readFlow.invoke(running.companion)) as Collection<*>
        return combinedReading(infos.map { info -> readOne(members, info) })
    }

    private fun readOne(
        members: RecomposerMembers,
        info: Any?,
    ): RecomposerReading {
        val state = members.running.readValue.invoke(members.info.state.invoke(info)) as Enum<*>
        val changeCount = members.info.changeCount.invoke(info) as Long
        return RecomposerReading(changeCount, isIdle = state.name !in busyStateNames)
    }
}

private inline fun <T> nullOnFailure(readFromCompose: () -> T): T? =
    try {
        readFromCompose()
    } catch (ignoredChangedApi: Exception) {
        null
    } catch (ignoredMissingApi: LinkageError) {
        null
    }

private fun lookUpMembers(loader: ClassLoader): RecomposerMembers {
    val companion = Class.forName(RECOMPOSER_CLASS, false, loader).getField(KOTLIN_COMPANION_FIELD).get(null)
    val infoClass = Class.forName(RECOMPOSER_INFO_CLASS, false, loader)
    val readFlow = companion.javaClass.getMethod(RUNNING_RECOMPOSERS_METHOD)
    return RecomposerMembers(
        running =
            RunningRecomposers(
                companion = companion,
                readFlow = readFlow,
                readValue = readFlow.returnType.getMethod(STATE_FLOW_VALUE_METHOD),
            ),
        info =
            RecomposerInfoAccess(
                state = infoClass.getMethod(STATE_METHOD),
                changeCount = infoClass.getMethod(CHANGE_COUNT_METHOD),
            ),
    )
}

private sealed interface RecomposerLookup {
    data object NoComposeSeen : RecomposerLookup

    class Resolved(
        val members: RecomposerMembers,
    ) : RecomposerLookup

    data object Unavailable : RecomposerLookup
}

private class RecomposerMembers(
    val running: RunningRecomposers,
    val info: RecomposerInfoAccess,
)

private class RunningRecomposers(
    val companion: Any,
    val readFlow: Method,
    val readValue: Method,
)

private class RecomposerInfoAccess(
    val state: Method,
    val changeCount: Method,
)
