package dev.cdb.agent.wait

import dev.cdb.agent.edt.EdtOutcome
import dev.cdb.agent.edt.EdtRunner
import java.lang.reflect.Method

private const val RECOMPOSER_CLASS = "androidx.compose.runtime.Recomposer"
private const val RECOMPOSER_INFO_CLASS = "androidx.compose.runtime.RecomposerInfo"
private const val KOTLIN_COMPANION_FIELD = "Companion"
private const val RUNNING_RECOMPOSERS_METHOD = "getRunningRecomposers"
private const val STATE_FLOW_VALUE_METHOD = "getValue"
private const val HAS_PENDING_WORK_METHOD = "getHasPendingWork"
private const val CHANGE_COUNT_METHOD = "getChangeCount"

// Compose runtime API meant for tooling: the running recomposers come from
// Recomposer.Companion.getRunningRecomposers(), a StateFlow of RecomposerInfo, read with StateFlow.getValue(),
// RecomposerInfo.getHasPendingWork() and getChangeCount(). Their signatures name kotlinx.coroutines types, so they are
// reached by reflection by name, which also keeps the agent's relocated Kotlin types out of every call. StateFlow is
// found as the flow getter's return type, because the agent jar's relocation of "kotlin" also rewrites "kotlinx."
// string literals. Checked against Compose Desktop 1.5.12 and 1.12.2. They are read on the UI thread, in one short
// step: on Compose 1.5 getHasPendingWork() takes the recomposer's lock and then the frame clock's, while the UI thread
// sending a frame holds the frame clock's lock and waits for the recomposer's, so a read from any other thread can
// deadlock the app. The change count is incremented outside the recomposer's lock; a stale count only costs one walk
// more, or one skip or idle poll later. Any exception or LinkageError means "unreadable", never an error in the wait.
// Classes are looked up without initialising them, through the class loader of a Compose window or panel the app
// shows, so an app that loads Compose in a child class loader is read from its own copy.
internal class ComposeRecomposers(
    private val findComposeClassLoader: () -> ComposeLoaderSearch,
    private val edtRunner: EdtRunner,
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
            is RecomposerLookup.Resolved -> readOnUiThread(current.members)
        }

    private fun readOnUiThread(members: RecomposerMembers): RecomposerRead =
        when (val outcome = edtRunner.run { nullOnFailure { readAll(members) } }) {
            is EdtOutcome.Done -> readOrUnavailable(outcome.value)
            EdtOutcome.TimedOut -> RecomposerRead.UiThreadTimedOut(edtRunner.timeoutMessage)
            is EdtOutcome.Failed -> throw outcome.error
        }

    private fun readOrUnavailable(reading: RecomposerReading?): RecomposerRead {
        if (reading == null) return RecomposerRead.Unavailable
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
        return combinedReading(infos.map { info -> readOne(members.info, info) })
    }

    private fun readOne(
        access: RecomposerInfoAccess,
        info: Any?,
    ): RecomposerReading {
        val hasPendingWork = access.hasPendingWork.invoke(info) as Boolean
        val changeCount = access.changeCount.invoke(info) as Long
        return RecomposerReading(changeCount, isIdle = !hasPendingWork)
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
                hasPendingWork = infoClass.getMethod(HAS_PENDING_WORK_METHOD),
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
    val hasPendingWork: Method,
    val changeCount: Method,
)
