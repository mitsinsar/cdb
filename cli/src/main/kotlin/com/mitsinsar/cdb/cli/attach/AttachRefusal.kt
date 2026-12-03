package com.mitsinsar.cdb.cli.attach

private const val ATTACH_DISABLED_MESSAGE = "does not support the attach mechanism"
private const val DYNAMIC_LOADING_DISABLED_MESSAGE = "Dynamic agent loading is not enabled"
private const val NO_INSTRUMENT_MESSAGE = "java.instrument not found"
private const val NOT_READY_MESSAGE = "not ready to participate in attach handshake"
private const val NOT_ANSWERING_MESSAGE = "HotSpot VM not loaded"
private const val NO_REASON = "no reason given"

internal sealed interface AttachRefusal {
    data object AttachDisabled : AttachRefusal

    data object DynamicLoadingDisabled : AttachRefusal

    data object NoInstrument : AttachRefusal

    data object AgentFailedToInitialize : AttachRefusal

    data class NotReady(
        val reason: String,
    ) : AttachRefusal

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
        NOT_READY_MESSAGE in message || NOT_ANSWERING_MESSAGE in message -> AttachRefusal.NotReady(message)
        else -> AttachRefusal.Other(message)
    }
