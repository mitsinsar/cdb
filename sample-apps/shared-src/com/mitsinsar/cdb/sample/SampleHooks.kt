package com.mitsinsar.cdb.sample

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.rememberUpdatedState
import com.mitsinsar.cdb.hooks.CdbHooks
import com.mitsinsar.cdb.hooks.Registration

private const val BROKEN_HOOKS_PROPERTY = "cdb.sample.brokenHooks"
private const val NO_HOOKS_PROPERTY = "cdb.sample.noHooks"
private const val DIALOG_ROUTE = "dialog"
private const val DIALOG_LINK = "cdbsample://dialog"
private const val BROKEN_HOOK = "broken"
private const val BROKEN_MESSAGE = "broken on purpose"

internal data class SampleHookState(
    val count: Int,
    val isDialogOpen: Boolean,
    val lastLink: String?,
)

internal class SampleHookActions(
    val onOpenDialog: () -> Unit,
    val onLink: (String) -> Unit,
)

@Composable
internal fun SampleHooks(
    state: SampleHookState,
    actions: SampleHookActions,
) {
    if (System.getProperty(NO_HOOKS_PROPERTY).toBoolean()) return
    val latestState = rememberUpdatedState(state)
    val latestActions = rememberUpdatedState(actions)
    DisposableEffect(Unit) {
        val registrations = sampleRegistrations(latestState, latestActions) + brokenRegistrations()
        onDispose { registrations.forEach(Registration::close) }
    }
}

private fun sampleRegistrations(
    state: State<SampleHookState>,
    actions: State<SampleHookActions>,
): List<Registration> =
    listOf(
        CdbHooks.state("counter") { state.value.count },
        CdbHooks.state("dialogOpen") { state.value.isDialogOpen },
        CdbHooks.state("lastLink") { state.value.lastLink },
        CdbHooks.route(DIALOG_ROUTE) { actions.value.onOpenDialog() },
        CdbHooks.links { link -> openLink(link.toString(), actions.value) },
    )

private fun openLink(
    link: String,
    actions: SampleHookActions,
) {
    actions.onLink(link)
    if (link == DIALOG_LINK) actions.onOpenDialog()
}

private fun brokenRegistrations(): List<Registration> {
    if (!System.getProperty(BROKEN_HOOKS_PROPERTY).toBoolean()) return emptyList()
    return listOf(
        CdbHooks.state(BROKEN_HOOK) { throw IllegalStateException(BROKEN_MESSAGE) },
        CdbHooks.route(BROKEN_HOOK) { throw IllegalStateException(BROKEN_MESSAGE) },
    )
}
