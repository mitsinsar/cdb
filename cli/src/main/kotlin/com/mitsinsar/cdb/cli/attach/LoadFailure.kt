package com.mitsinsar.cdb.cli.attach

import com.mitsinsar.cdb.cli.CommandFailure
import com.mitsinsar.cdb.cli.ExitCode

internal fun loadFailureOf(
    outcome: LoadOutcome,
    appLabel: String,
): CommandFailure? =
    when (outcome) {
        LoadOutcome.Loaded -> null
        is LoadOutcome.TargetTooOld -> noApp(tooOldMessage(appLabel, outcome))
        is LoadOutcome.Refused -> noApp(AttachRefusalText.refusal(appLabel, outcome.refusal))
        LoadOutcome.AttachUnavailable -> noJdkAttachFailure()
    }

private fun tooOldMessage(
    appLabel: String,
    outcome: LoadOutcome.TargetTooOld,
): String = AttachOutcomeText.targetTooOld(appLabel, outcome.targetJavaVersion, outcome.agentJavaRelease)

private fun noApp(message: String): CommandFailure = CommandFailure(ExitCode.NO_APP, message)
