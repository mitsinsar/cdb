package androidx.compose.runtime

internal interface RecomposerInfo {
    val hasPendingWork: Boolean
    val changeCount: Long
}
