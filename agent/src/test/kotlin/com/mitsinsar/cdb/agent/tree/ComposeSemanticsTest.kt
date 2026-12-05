package com.mitsinsar.cdb.agent.tree

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsConfiguration
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.SemanticsPropertyKey
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import javax.accessibility.Accessible
import javax.accessibility.AccessibleContext

class ComposeSemanticsTest {
    private class NodeWithoutToggleableKey(
        private val config: SemanticsConfiguration,
    ) : Accessible {
        override fun getAccessibleContext(): AccessibleContext? = null

        fun getSemanticsConfig(): SemanticsConfiguration = config
    }

    @Test
    fun `reads the rest of the node when the toggleable key is missing`() {
        val config =
            SemanticsConfiguration(
                mapOf(
                    SemanticsProperties.TestTag to "size-small",
                    SemanticsProperties.Selected to true,
                    SemanticsProperties.Role to Role("RadioButton"),
                ),
            )
        val node = NodeWithoutToggleableKey(config)

        val semantics =
            ComposeSemantics
                .resolve(
                    node.javaClass,
                )?.let { members -> ComposeSemantics.read(members, node) }

        val expected =
            NodeSemantics.Read(
                contentDescriptions = null,
                texts = null,
                testTag = "size-small",
                layerKind = null,
                toggleState = null,
                isSelected = true,
                roleName = "RadioButton",
            )
        assertEquals(expected, semantics)
    }

    @Test
    fun `leaves a key unread when its getter returns something that is not a key`() {
        val propertiesClass = PropertiesWithWrongKey::class.java
        val key =
            readOptionalKey(propertiesClass, "getRole") { getterName ->
                SemanticsPropertyKey::class.java.cast(
                    propertiesClass.getMethod(getterName).invoke(PropertiesWithWrongKey()),
                )
            }

        assertNull(key)
    }

    class PropertiesWithWrongKey(
        private val role: String = "not a key",
    ) {
        fun getRole(): String = role
    }
}
