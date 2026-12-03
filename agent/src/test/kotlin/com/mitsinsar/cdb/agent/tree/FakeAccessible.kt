package com.mitsinsar.cdb.agent.tree

import java.util.Locale
import javax.accessibility.Accessible
import javax.accessibility.AccessibleComponent
import javax.accessibility.AccessibleContext
import javax.accessibility.AccessibleRole
import javax.accessibility.AccessibleStateSet

internal class FakeAccessible(
    private val component: AccessibleComponent? = null,
    private val readChildren: (FakeAccessible) -> List<Accessible>,
) : Accessible {
    private val context = FakeContext()

    override fun getAccessibleContext(): AccessibleContext = context

    private inner class FakeContext : AccessibleContext() {
        override fun getAccessibleRole(): AccessibleRole = AccessibleRole.PANEL

        override fun getAccessibleStateSet(): AccessibleStateSet = AccessibleStateSet()

        override fun getAccessibleIndexInParent(): Int = 0

        override fun getAccessibleChildrenCount(): Int = readChildren(this@FakeAccessible).size

        override fun getAccessibleChild(index: Int): Accessible = readChildren(this@FakeAccessible)[index]

        override fun getLocale(): Locale = Locale.ENGLISH

        override fun getAccessibleComponent(): AccessibleComponent? = component
    }
}
