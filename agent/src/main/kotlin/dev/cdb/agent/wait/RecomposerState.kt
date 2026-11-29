package dev.cdb.agent.wait

internal fun interface RecomposerState {
    fun read(): RecomposerReading?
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
