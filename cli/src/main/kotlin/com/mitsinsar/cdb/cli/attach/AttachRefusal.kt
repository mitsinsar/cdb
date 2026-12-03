package com.mitsinsar.cdb.cli.attach

private const val ATTACH_DISABLED_MESSAGE = "does not support the attach mechanism"
private const val DYNAMIC_LOADING_DISABLED_MESSAGE = "Dynamic agent loading is not enabled"
private const val NO_INSTRUMENT_MESSAGE = "java.instrument not found"
private const val NO_REASON = "no reason given"

internal sealed interface AttachRefusal {
    data object AttachDisabled : AttachRefusal

    data object DynamicLoadingDisabled : AttachRefusal

    data object NoInstrument : AttachRefusal

    data object AgentFailedToInitialize : AttachRefusal

    data class Other(
        val reason: String,
    ) : AttachRefusal
}

internal fun refusalOf(message: String?): AttachRefusal =
    when {
        message == null -> AttachRefusal.Other(NO_REASON)
        ATTACH_DISABLED_MESSAGE in message -> AttachRefusal.AttachDisabled
        DYNAMIC_LOADING_DISABLED_MESSAGE in message -> AttachRefusal.DynamicLoadingDisabled
        NO_INSTRUMENT_MESSAGE in message -> AttachRefusal.NoInstrument
        else -> AttachRefusal.Other(message)
    }
