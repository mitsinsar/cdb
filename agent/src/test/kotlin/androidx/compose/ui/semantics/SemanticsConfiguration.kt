package androidx.compose.ui.semantics

class SemanticsConfiguration(
    private val values: Map<SemanticsPropertyKey<*>, Any>,
) {
    operator fun contains(key: SemanticsPropertyKey<*>): Boolean = key in values

    operator fun get(key: SemanticsPropertyKey<*>): Any = values.getValue(key)
}
