package androidx.compose.runtime

internal class Recomposer private constructor() {
    enum class State {
        ShutDown,
        ShuttingDown,
        Inactive,
        InactivePendingWork,
        Idle,
        PendingWork,
    }

    companion object {
        val runningRecomposers = StateFlow<Set<RecomposerInfo>>(emptySet())
    }
}
