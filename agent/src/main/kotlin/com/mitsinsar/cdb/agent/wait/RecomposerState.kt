package com.mitsinsar.cdb.agent.wait

internal fun interface RecomposerState {
    fun read(): RecomposerRead
}

internal sealed interface RecomposerRead {
    data class Read(
        val reading: RecomposerReading,
    ) : RecomposerRead

    data object NoComposeYet : RecomposerRead

    data class UiThreadTimedOut(
        val message: String,
    ) : RecomposerRead

    data object Unavailable : RecomposerRead
}

internal data class RecomposerReading(
    val changeCount: Long,
    val isIdle: Boolean,
)

internal fun combinedReading(readings: List<RecomposerReading>): RecomposerReading =
    RecomposerReading(
        changeCount = readings.sumOf { reading -> reading.changeCount },
        isIdle = readings.all { reading -> reading.isIdle },
    )
