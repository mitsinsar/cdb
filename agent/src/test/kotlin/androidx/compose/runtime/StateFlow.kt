package androidx.compose.runtime

internal class StateFlow<T>(
    @Volatile var value: T,
)
