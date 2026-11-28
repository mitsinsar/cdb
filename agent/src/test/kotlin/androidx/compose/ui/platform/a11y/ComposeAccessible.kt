package androidx.compose.ui.platform.a11y

import javax.accessibility.Accessible
import javax.accessibility.AccessibleContext

internal class ComposeAccessible : Accessible {
    override fun getAccessibleContext(): AccessibleContext? = null
}
