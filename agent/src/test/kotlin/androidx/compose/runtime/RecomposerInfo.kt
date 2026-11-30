package androidx.compose.runtime

internal interface RecomposerInfo {
    val state: StateFlow<Recomposer.State>
    val hasPendingWork: Boolean
    val changeCount: Long
}
