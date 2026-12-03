package com.mitsinsar.cdb.cli.state

import com.mitsinsar.cdb.cli.text.quoted
import com.mitsinsar.cdb.protocol.response.AppState
import com.mitsinsar.cdb.protocol.response.StateFailure

internal object StateFailureText {
    fun couldNotRead(
        state: AppState.Failed,
        appLabel: String,
    ): String = "Could not read state ${quoted(state.name)} in $appLabel: ${ending(state.failure)}."

    fun ending(failure: StateFailure): String =
        when (failure) {
            is StateFailure.Threw -> "its reader threw ${failure.exception}"
            is StateFailure.TimedOut -> "the app's UI thread did not answer within ${failure.timeoutMs} ms"
            is StateFailure.TooLarge -> "it has more than ${failure.maxValues} values"
            is StateFailure.TooDeep -> "it is nested deeper than ${failure.maxDepth} levels"
            is StateFailure.TooLong -> "its text is longer than ${failure.maxCharacters} characters in all"
        }
}
