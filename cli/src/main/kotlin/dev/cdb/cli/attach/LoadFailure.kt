package dev.cdb.cli.attach

import dev.cdb.cli.CommandFailure
import dev.cdb.cli.ExitCode

private const val JAVA_HOME_PROPERTY = "java.home"

internal fun loadFailureOf(
    outcome: LoadOutcome,
    appLabel: String,
): CommandFailure? =
    when (outcome) {
        LoadOutcome.Loaded -> null
        is LoadOutcome.TargetTooOld -> noApp(tooOldMessage(appLabel, outcome))
        is LoadOutcome.Refused -> noApp(AttachRefusalText.refusal(appLabel, outcome.refusal))
        LoadOutcome.AttachUnavailable -> noApp(AttachOutcomeText.noJdkAttach(System.getProperty(JAVA_HOME_PROPERTY)))
    }

private fun tooOldMessage(
    appLabel: String,
    outcome: LoadOutcome.TargetTooOld,
): String = AttachOutcomeText.targetTooOld(appLabel, outcome.targetJavaVersion, outcome.agentJavaRelease)

private fun noApp(message: String): CommandFailure = CommandFailure(ExitCode.NO_APP, message)
