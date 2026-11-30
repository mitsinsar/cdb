package androidx.compose.runtime

internal class Recomposer private constructor() {
    companion object {
        val runningRecomposers = RunningRecomposers()
    }
}

internal class RunningRecomposers {
    @Volatile
    var value: Set<RecomposerInfo> = emptySet()
}
